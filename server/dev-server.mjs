// Nirva dev server: the only place the Sarvam and Bedrock keys live.
// The Android emulator reaches it at http://10.0.2.2:8787 (the Mac's localhost).
// Run from this folder:  node --env-file=.env dev-server.mjs
// The same routes run on Supabase (supabase/functions/help); this local copy is for quick prompt testing.
//
//   POST /stt        body: WAV audio            -> { transcript, language, ms }
//   POST /tts        { text, lang, pace }       -> audio/wav
//   POST /plan-step  { transcript, lang, app, screen:[...], history:[...] } -> { type, target, say, task, step, total, ms }
//   GET  /health                                -> { ok, model }

import http from "node:http";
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

function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on("data", (c) => chunks.push(c));
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function sendJson(res, status, obj) {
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

async function tts({ text, lang = "hinglish", pace = 0.85 }) {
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
      const wav = await readBody(req);
      const r = await stt(wav);
      log("/stt", `${(wav.length / 1024).toFixed(0)} KB -> ${r.ms} ms, ${r.transcript.length} chars`);
      return sendJson(res, 200, r);
    }
    if (req.method === "POST" && url.pathname === "/tts") {
      const body = JSON.parse((await readBody(req)).toString("utf8"));
      const r = await tts(body);
      log("/tts", `${body.text?.length ?? 0} chars -> ${r.cached ? "cached" : r.ms + " ms"}`);
      res.writeHead(200, { "Content-Type": "audio/wav", "Content-Length": r.wav.length });
      return res.end(r.wav);
    }
    if (req.method === "POST" && url.pathname === "/plan-step") {
      const body = JSON.parse((await readBody(req)).toString("utf8"));
      const r = await planStep(body, planCfg);
      log("/plan-step", `${body.app} ${body.screen?.length ?? 0} elements, history ${body.history?.length ?? 0} -> ${r.type} target=${r.target} ${r.ms} ms`);
      return sendJson(res, 200, r);
    }
    sendJson(res, 404, { error: "not found" });
  } catch (err) {
    log(url.pathname, `error: ${err.message}`);
    sendJson(res, 502, { error: err.message });
  }
});

server.listen(PORT, () => console.log(`Nirva dev server on http://localhost:${PORT} (planner ${MODEL} in ${REGION})`));
