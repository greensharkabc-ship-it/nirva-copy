// Nirva dev server: the only place the Sarvam and Bedrock keys live.
// It listens on this computer only (127.0.0.1); the emulator or a USB phone reaches it after `adb reverse tcp:8787 tcp:8787`.
// Run from this folder:  node --env-file=.env dev-server.mjs
// The same routes run on Supabase (supabase/functions/help); this local copy is for quick prompt testing.
//
//   POST /stt        body: WAV audio            -> { transcript, language, ms }
//   POST /tts        { text, lang, pace }       -> audio/wav
//   POST /plan-step  { transcript, lang, app, screen:[...], history:[...] } -> { type, target, say, task, step, total, ms }
//   GET  /health                                -> { ok, model }

import http from "node:http";
import { Readable, pipeline } from "node:stream";
import { SarvamAIClient } from "sarvamai";
import { planStep } from "../supabase/functions/_shared/planner.js";

for (const k of ["SARVAM_API_KEY", "AWS_BEARER_TOKEN_BEDROCK"]) {
  if (!process.env[k]) {
    console.error(`${k} is missing. Put it in server/.env`);
    process.exit(1);
  }
}

const PORT = Number(process.env.PORT ?? 8787);
const REGION = process.env.AWS_REGION ?? "ap-south-1"; // Mumbai: data stays in India
const MODEL = process.env.PLANNER_MODEL ?? "openai.gpt-oss-120b-1:0";
// low = fastest but invents buttons; medium = reliable (tested on Settings and Messages).
const EFFORT = process.env.PLANNER_EFFORT ?? "medium";
const sarvam = new SarvamAIClient({ apiSubscriptionKey: process.env.SARVAM_API_KEY });

// ---------- helpers ----------

class ClientError extends Error {
  constructor(status, message) { super(message); this.status = status; }
}

/** The whole body, refusing anything over `max` bytes (a stuck or hostile client can't fill the laptop's memory). */
function readBody(req, max = 256 * 1024) {
  return new Promise((resolve, reject) => {
    if (Number(req.headers["content-length"] ?? 0) > max) return reject(new ClientError(413, "body too large"));
    const chunks = [];
    let size = 0;
    req.on("data", (c) => {
      size += c.length;
      if (size > max) { reject(new ClientError(413, "body too large")); req.destroy(); return; }
      chunks.push(c);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

async function readJson(req) {
  try { return JSON.parse((await readBody(req)).toString("utf8")); } catch (e) {
    if (e instanceof ClientError) throw e;
    throw new ClientError(400, "body must be JSON");
  }
}

function sendJson(res, status, obj) {
  // The phone may have hung up, or audio may already be streaming: nothing more can be sent on this reply.
  if (res.headersSent || res.destroyed) { res.destroy(); return; }
  const body = JSON.stringify(obj);
  res.writeHead(status, { "Content-Type": "application/json; charset=utf-8", "Content-Length": Buffer.byteLength(body) });
  res.end(body);
}

// Never log request bodies in full: they can contain what the user said and what is on their screen.
function log(route, msg) {
  console.log(`${new Date().toISOString().slice(11, 19)} ${route} ${msg}`);
}

// ---------- speech to text (Sarvam Saaras) ----------

async function stt(wav) {
  const started = Date.now();
  const file = new File([wav], "speech.wav", { type: "audio/wav" });
  const r = await sarvam.speechToText.transcribe({ file, model: "saaras:v4", mode: "codemix" });
  return { transcript: r.transcript ?? "", language: r.language_code ?? null, ms: Date.now() - started };
}

// ---------- text to speech (Sarvam Bulbul), cached for repeated lines ----------

const VOICES = { hi: "ritu_hi_customer_warm", hinglish: "ritu_hi_customer_warm", en: "ritu_hi_customer_warm", mr: "ritu_hi_customer_warm", bn: "ritu_hi_customer_warm" };
const LANG_CODES = { hi: "hi-IN", hinglish: "hi-IN", en: "en-IN", mr: "mr-IN", bn: "bn-IN" };
const ttsCache = new Map();
/** Same list as the Supabase function: the phone may pick a voice, but only one of these. */
const ALLOWED_VOICES = new Set([
  "ritu_hi_customer_warm", "shalini_hi_companion", "suman_hi_companion", "roopa_hi_companion", "ratan_hi_latenight_warm",
  "ishita_enhi_companion", "simran_enhi_companion", "shalini_enhi_companion", "shubh_enhi_companion",
  "ishita_mr_conversational", "roopa_bn_conversational",
]);

async function tts({ text, lang = "hinglish", pace = 0.85 }) {
  if (typeof text !== "string" || !text.trim() || text.length > 500) throw new ClientError(400, "text must be 1-500 characters");
  pace = Math.min(2, Math.max(0.5, Number(pace) || 0.85));
  const key = `${lang}|${pace}|${text}`;
  if (ttsCache.has(key)) return { wav: ttsCache.get(key), cached: true, ms: 0 };
  const started = Date.now();
  const r = await sarvam.textToSpeech.convert({
    text,
    language_code: LANG_CODES[lang] ?? "hi-IN",
    model: "bulbul:v4-flash",
    speaker: VOICES[lang] ?? VOICES.hinglish,
    pace,
  });
  const wav = Buffer.from(r.audios.join(""), "base64");
  if (ttsCache.size > 200) ttsCache.clear();
  ttsCache.set(key, wav);
  return { wav, cached: false, ms: Date.now() - started };
}

// ---------- planner (Bedrock): shared with the Supabase Edge Function ----------

const planCfg = { token: process.env.AWS_BEARER_TOKEN_BEDROCK, region: REGION, model: MODEL, effort: EFFORT };

// ---------- server ----------

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, "http://localhost");
  try {
    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { ok: true, model: MODEL, region: REGION });
    }
    if (req.method === "POST" && url.pathname === "/stt") {
      const wav = await readBody(req, 1_000_000); // same cap as the Supabase function (about 30 s of speech)
      const r = await stt(wav);
      log("/stt", `${(wav.length / 1024).toFixed(0)} KB -> ${r.ms} ms, ${r.transcript.length} chars`);
      return sendJson(res, 200, r);
    }
    if (req.method === "GET" && url.pathname === "/say") {
      // Same as the Supabase function's /say: streamed MP3, so the phone starts playing while the rest is made.
      const q = url.searchParams;
      const text = q.get("text") ?? "";
      const lang = q.get("lang") ?? "hinglish";
      const pace = Math.min(2, Math.max(0.5, Number(q.get("pace") ?? 1) || 1));
      const voice = ALLOWED_VOICES.has(q.get("voice") ?? "") ? q.get("voice") : VOICES.hinglish;
      if (!text.trim() || text.length > 500) return sendJson(res, 400, { error: "text must be 1-500 characters" });
      const started = Date.now();
      const r = await fetch("https://api.sarvam.ai/text-to-speech/stream", {
        method: "POST",
        headers: { "api-subscription-key": process.env.SARVAM_API_KEY, "Content-Type": "application/json" },
        body: JSON.stringify({ text, language_code: LANG_CODES[lang] ?? "hi-IN", model: "bulbul:v4-flash", speaker: voice, pace, output_audio_codec: "mp3", output_audio_bitrate: "64k" }),
      });
      if (!r.ok || !r.body) throw new Error(`Sarvam stream ${r.status}: ${(await r.text()).slice(0, 160)}`);
      log("/say", `${text.length} chars ${voice} -> headers ${Date.now() - started} ms`);
      if (res.destroyed) { r.body.cancel().catch(() => {}); return; } // the phone stopped waiting before audio arrived
      res.writeHead(200, { "Content-Type": "audio/mpeg", "Cache-Control": "no-store" });
      // A dropped Sarvam stream (or the phone hanging up) must end this reply only, never crash the server.
      return pipeline(Readable.fromWeb(r.body), res, (err) => { if (err) log("/say", `stream ended early: ${err.code ?? err.message}`); });
    }
    if (req.method === "POST" && url.pathname === "/tts") {
      const body = await readJson(req);
      const r = await tts(body);
      log("/tts", `${body.text?.length ?? 0} chars -> ${r.cached ? "cached" : r.ms + " ms"}`);
      res.writeHead(200, { "Content-Type": "audio/wav", "Content-Length": r.wav.length });
      return res.end(r.wav);
    }
    if (req.method === "POST" && url.pathname === "/plan-step") {
      const body = await readJson(req);
      const r = await planStep(body, planCfg);
      log("/plan-step", `${body.app} ${body.screen?.length ?? 0} elements, history ${body.history?.length ?? 0} -> ${r.type} target=${r.target} ${r.ms} ms`);
      return sendJson(res, 200, r);
    }
    sendJson(res, 404, { error: "not found" });
  } catch (err) {
    log(url.pathname, `error: ${err.message}`);
    // The phone gets a short reason only; Sarvam/Bedrock error details stay in this log.
    if (err instanceof ClientError || err instanceof RangeError) sendJson(res, err.status ?? 400, { error: err.message });
    else sendJson(res, 502, { error: "upstream failed" });
  }
});

// Laptop only: the emulator and a USB phone reach it through `adb reverse tcp:8787 tcp:8787`.
// Never 0.0.0.0: anyone on the same Wi-Fi could spend your Sarvam and Bedrock credits.
const HOST = process.env.HOST ?? "127.0.0.1";
server.listen(PORT, HOST, () => console.log(`Nirva dev server on http://${HOST}:${PORT} (planner ${MODEL} in ${REGION})`));
