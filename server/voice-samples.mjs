// Make a listening page to pick Nirva's voice: same line, several Sarvam voices, English letters vs Hindi letters.
// Run: node --env-file=.env voice-samples.mjs   then open out/voices/index.html
import { writeFile } from "node:fs/promises";

const VOICES = [
  ["ritu_hi_customer_warm", "Ritu", "woman", "current voice"],
  ["shalini_hi_companion", "Shalini", "woman", "companion"],
  ["suman_hi_companion", "Suman", "woman", "companion"],
  ["roopa_hi_companion", "Roopa", "woman", "companion"],
  ["ishita_enhi_companion", "Ishita", "woman", "Hindi+English mix"],
  ["simran_enhi_companion", "Simran", "woman", "Hindi+English mix"],
  ["shalini_enhi_companion", "Shalini (mix)", "woman", "Hindi+English mix"],
  ["shubh_enhi_companion", "Shubh", "man", "Hindi+English mix"],
  ["ratan_hi_latenight_warm", "Ratan", "man", "warm"],
];
const LINES = {
  roman: "Neeche baayein photo wala button dabaiye. Shabash, ab apni photo chuniye.",
  hindi: "नीचे बाएँ फ़ोटो वाला बटन दबाइए। शाबाश, अब अपनी फ़ोटो चुनिए।",
};

async function clip(speaker, text) {
  const t = Date.now();
  const r = await fetch("https://api.sarvam.ai/text-to-speech/stream", {
    method: "POST",
    headers: { "api-subscription-key": process.env.SARVAM_API_KEY, "Content-Type": "application/json" },
    body: JSON.stringify({ text, language_code: "hi-IN", model: "bulbul:v4-flash", speaker, pace: 0.9, output_audio_codec: "mp3", output_audio_bitrate: "64k" }),
  });
  const reader = r.body.getReader(); const parts = []; let first = 0;
  for (;;) { const { done, value } = await reader.read(); if (done) break; if (!first) first = Date.now() - t; parts.push(value); }
  if (!r.ok) throw new Error(`${speaker} ${r.status} ${Buffer.concat(parts).toString().slice(0, 120)}`);
  return { mp3: Buffer.concat(parts), first };
}

const rows = [];
for (const [id, name, who, note] of VOICES) {
  const row = { id, name, who, note };
  for (const [k, text] of Object.entries(LINES)) {
    try { const c = await clip(id, text); await writeFile(`out/voices/${id}-${k}.mp3`, c.mp3); row[k] = c.first; }
    catch (e) { row[k] = null; console.error(e.message); }
  }
  rows.push(row);
  console.log(name.padEnd(14), "roman", row.roman, "ms | hindi", row.hindi, "ms");
}

const card = (r, i) => `
<article>
  <header><span class="num">${i + 1}</span><h2>${r.name}</h2><span class="tag">${r.who} · ${r.note}</span></header>
  <div class="pair">
    ${["roman", "hindi"].map((k) => r[k] == null ? `<p class="miss">not available</p>` : `
    <figure><figcaption>${k === "roman" ? "English letters (how Nirva writes now)" : "Hindi letters"}</figcaption>
      <audio controls preload="none" src="${r.id}-${k}.mp3"></audio><small>starts in ${(r[k] / 1000).toFixed(2)} s</small></figure>`).join("")}
  </div>
</article>`;
await writeFile("out/voices/index.html", `<!doctype html><html lang="hi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Nirva voices</title>
<link href="https://fonts.googleapis.com/css2?family=Anek+Devanagari:wght@500;700&display=swap" rel="stylesheet">
<style>
:root{--parchi:#FFE680;--ink:#1F1A17;--pencil:#5C534C;--rani:#D1106F;--paper:#FFFCF5;--rule:#E6E1D8}
*{box-sizing:border-box}body{margin:0;background:var(--paper);color:var(--ink);font-family:"Anek Devanagari",system-ui,sans-serif;font-size:18px;line-height:1.4}
main{max-width:860px;margin:0 auto;padding:24px 16px 64px}h1{font-size:34px;margin:0 0 4px}.lead{color:var(--pencil);margin:0 0 20px}
.line{background:var(--parchi);border:2px solid var(--ink);border-radius:16px 16px 16px 4px;padding:12px 16px;margin:0 0 24px}
article{border:2px solid var(--ink);border-radius:16px;padding:14px 16px;margin:0 0 14px;background:#fff}
header{display:flex;align-items:baseline;gap:10px;flex-wrap:wrap}h2{margin:0;font-size:24px}.num{background:var(--ink);color:var(--parchi);border-radius:999px;min-width:32px;height:32px;display:inline-grid;place-items:center;font-weight:700}
.tag{color:var(--pencil);font-size:16px}.pair{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px;margin-top:10px}
figure{margin:0}figcaption{font-size:15px;color:var(--pencil);margin-bottom:4px}audio{width:100%}small{color:var(--pencil);font-size:14px}.miss{color:var(--pencil)}
</style></head><body><main>
<h1>Nirva ki awaaz chuniye</h1><p class="lead">Each voice says the same line twice. Listen to both and tell me the number you like, and whether the Hindi-letters version sounds better.</p>
<div class="line">“${LINES.roman}”<br><span style="color:var(--pencil)">${LINES.hindi}</span></div>
${rows.map(card).join("")}
</main></body></html>`);
console.log("open out/voices/index.html");
