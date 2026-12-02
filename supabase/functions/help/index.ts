// Nirva help API on Supabase (runs in Mumbai when the phone sends `x-region: ap-south-1`).
// The phone signs in anonymously; the gateway checks its token before this code runs (verify_jwt).
//
//   POST /help/stt        body: WAV audio                                         -> { transcript, language, ms }
//   GET  /help/say?text=&lang=&pace=&voice=                                      -> audio/mpeg, streamed as it is made
//   POST /help/tts        { text, lang, pace }                                    -> audio/wav (older app builds)
//   POST /help/plan-step  { session, transcript, lang, app, screen, history }     -> { type, target, say, task, step, total, ms }
//   GET  /help/health                                                             -> { ok, model, region }
//   POST /help/delete-me                                                          -> { deleted: true } (removes this phone's account)
//
// Stored: only per-phone daily call counts (usage_daily), kept 30 days. Nothing the user said or saw.
//
// The Sarvam and Bedrock keys exist only here, as Supabase secrets. Never log what the user said or what is on their screen.
import { planStep } from "../_shared/planner.js";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL")!;
const SARVAM_KEY = Deno.env.get("SARVAM_API_KEY")!;
const planCfg = {
  token: Deno.env.get("AWS_BEARER_TOKEN_BEDROCK")!,
  region: Deno.env.get("AWS_REGION") ?? "ap-south-1",
  model: Deno.env.get("PLANNER_MODEL") ?? "openai.gpt-oss-120b-1:0",
  effort: Deno.env.get("PLANNER_EFFORT") ?? "medium",
};

/** Calls per phone per day (India time). A real user needs a fraction of this; it stops a bug or abuse from burning credits. */
const LIMITS = { plan: 300, stt: 120, tts: 400 } as const;
type Kind = keyof typeof LIMITS;

const VOICE = "ritu_hi_customer_warm";
/** Sarvam bulbul:v4-flash personas the app may ask for (the app picks; unknown names fall back to the default). */
const VOICES = new Set([
  "ritu_hi_customer_warm", "shalini_hi_companion", "suman_hi_companion", "roopa_hi_companion", "ratan_hi_latenight_warm",
  "ishita_enhi_companion", "simran_enhi_companion", "shalini_enhi_companion", "shubh_enhi_companion",
  "ishita_mr_conversational", "roopa_bn_conversational",
]);
const LANG_CODES: Record<string, string> = { hi: "hi-IN", hinglish: "hi-IN", en: "en-IN", mr: "mr-IN", bn: "bn-IN" };
/** Audio bytes backed by a plain ArrayBuffer (what File and Response accept). */
type Bytes = Uint8Array<ArrayBuffer>;
const ttsCache = new Map<string, Bytes>();
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const json = (status: number, obj: unknown) =>
  new Response(JSON.stringify(obj), { status, headers: { "Content-Type": "application/json; charset=utf-8" } });

/** Database call as the calling phone (its own token), so row-level security applies. */
async function db(req: Request, path: string, body: unknown, prefer?: string): Promise<Response> {
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    Authorization: req.headers.get("Authorization") ?? "",
    apikey: req.headers.get("apikey") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "",
  };
  if (prefer) headers.Prefer = prefer;
  const r = await fetch(`${SUPABASE_URL}/rest/v1/${path}`, { method: "POST", headers, body: JSON.stringify(body) });
  if (!r.ok) throw new Error(`db ${path} ${r.status}: ${(await r.text()).slice(0, 160)}`);
  return r;
}

async function overLimit(req: Request, kind: Kind): Promise<boolean> {
  const n = Number(await (await db(req, "rpc/bump_usage", { kind })).json());
  return n > LIMITS[kind];
}

async function stt(wav: Bytes) {
  const started = Date.now();
  const form = new FormData();
  form.append("file", new File([wav], "speech.wav", { type: "audio/wav" }));
  form.append("model", "saaras:v4");
  form.append("mode", "codemix");
  const r = await fetch("https://api.sarvam.ai/speech-to-text", { method: "POST", headers: { "api-subscription-key": SARVAM_KEY }, body: form });
  const raw = await r.text();
  if (!r.ok) throw new Error(`Sarvam STT ${r.status}: ${raw.slice(0, 160)}`);
  const j = JSON.parse(raw);
  return { transcript: j.transcript ?? "", language: j.language_code ?? null, ms: Date.now() - started };
}

async function tts(text: string, lang: string, pace: number): Promise<Bytes> {
  const key = `${lang}|${pace}|${text}`;
  const hit = ttsCache.get(key);
  if (hit) return hit;
  const r = await fetch("https://api.sarvam.ai/text-to-speech", {
    method: "POST",
    headers: { "api-subscription-key": SARVAM_KEY, "Content-Type": "application/json" },
    body: JSON.stringify({ text, language_code: LANG_CODES[lang] ?? "hi-IN", model: "bulbul:v4-flash", speaker: VOICE, pace }),
  });
  const raw = await r.text();
  if (!r.ok) throw new Error(`Sarvam TTS ${r.status}: ${raw.slice(0, 160)}`);
  const b64: string = JSON.parse(raw).audios.join("");
  const wav = Uint8Array.from(atob(b64), (c) => c.charCodeAt(0));
  if (ttsCache.size > 200) ttsCache.clear();
  ttsCache.set(key, wav);
  return wav;
}

Deno.serve(async (req) => {
  const route = new URL(req.url).pathname.split("/").filter(Boolean).pop();
  const started = Date.now();
  try {
    if (req.method === "GET" && route === "health") {
      return json(200, { ok: true, model: planCfg.model, region: Deno.env.get("SB_REGION") ?? null });
    }
    if (req.method === "POST" && route === "stt") {
      // Refuse oversized audio before reading it into memory or counting it.
      if (Number(req.headers.get("content-length") ?? 0) > 1_000_000) return json(413, { error: "audio too long" });
      if (await overLimit(req, "stt")) return json(429, { error: "daily limit" });
      const wav = new Uint8Array(await req.arrayBuffer());
      if (wav.length > 1_000_000) return json(413, { error: "audio too long" });
      const r = await stt(wav);
      console.log(`stt ${(wav.length / 1024).toFixed(0)} KB ${r.ms} ms`);
      return json(200, r);
    }

    if (req.method === "GET" && route === "say") {
      // Streamed MP3: the phone starts playing the first words while the rest is still being made.
      const q = new URL(req.url).searchParams;
      const text = q.get("text") ?? "";
      const lang = q.get("lang") ?? "hinglish";
      const pace = Math.min(2, Math.max(0.5, Number(q.get("pace") ?? 1) || 1));
      const voice = VOICES.has(q.get("voice") ?? "") ? q.get("voice")! : VOICE;
      if (!text.trim() || text.length > 500) return json(400, { error: "text must be 1-500 characters" });
      // Check the daily limit while Sarvam starts; saves a round trip on every line.
      const [over, r] = await Promise.all([
        overLimit(req, "tts"),
        fetch("https://api.sarvam.ai/text-to-speech/stream", {
          method: "POST",
          headers: { "api-subscription-key": SARVAM_KEY, "Content-Type": "application/json" },
          body: JSON.stringify({ text, language_code: LANG_CODES[lang] ?? "hi-IN", model: "bulbul:v4-flash", speaker: voice, pace, output_audio_codec: "mp3", output_audio_bitrate: "64k" }),
        }),
      ]);
      if (over) { r.body?.cancel(); return json(429, { error: "daily limit" }); }
      if (!r.ok || !r.body) throw new Error(`Sarvam stream ${r.status}: ${(await r.text()).slice(0, 160)}`);
      console.log(`say ${text.length} chars ${voice} headers ${Date.now() - started} ms`);
      return new Response(r.body, { headers: { "Content-Type": "audio/mpeg", "Cache-Control": "no-store" } });
    }
    if (req.method !== "POST") return json(404, { error: "not found" });

    if (route === "tts") {
      if (await overLimit(req, "tts")) return json(429, { error: "daily limit" });
      const { text, lang = "hinglish", pace = 0.85 } = await req.json();
      if (typeof text !== "string" || !text.trim() || text.length > 500) return json(400, { error: "text must be 1-500 characters" });
      const wav = await tts(text, lang, pace);
      console.log(`tts ${text.length} chars ${Date.now() - started} ms`);
      return new Response(wav, { headers: { "Content-Type": "audio/wav" } });
    }

    if (route === "plan-step") {
      if (await overLimit(req, "plan")) return json(429, { error: "daily limit" });
      const body = await req.json();
      const r = await planStep(body, planCfg);
      // Privacy promise: nothing the user said or saw is stored or logged, only the step type and timing.
      console.log(`plan ${body.screen?.length ?? 0} elements -> ${r.type} ${r.ms} ms`);
      return json(200, r);
    }

    if (route === "delete-me") {
      // "Delete my data": removes this phone's anonymous account; its daily counts go with it (on delete cascade).
      const who = await fetch(`${SUPABASE_URL}/auth/v1/user`, {
        headers: { Authorization: req.headers.get("Authorization") ?? "", apikey: req.headers.get("apikey") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "" },
      });
      if (!who.ok) return json(401, { error: "not signed in" });
      const { id } = await who.json();
      if (typeof id !== "string" || !UUID.test(id)) return json(400, { error: "bad request" });
      const admin = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
      const del = await fetch(`${SUPABASE_URL}/auth/v1/admin/users/${id}`, {
        method: "DELETE",
        headers: { Authorization: `Bearer ${admin}`, apikey: admin },
      });
      if (!del.ok && del.status !== 404) throw new Error(`delete user ${del.status}`);
      console.log("delete-me done");
      return json(200, { deleted: true });
    }

    return json(404, { error: "not found" });
  } catch (e) {
    const msg = e instanceof Error ? e.message : String(e);
    console.error(`${route}: ${msg}`);
    // Bad input from the phone gets a short reason; Sarvam/Bedrock/database details stay in the function log.
    if (e instanceof SyntaxError || e instanceof RangeError) return json(400, { error: "bad request" });
    return json(502, { error: "upstream failed" });
  }
});
