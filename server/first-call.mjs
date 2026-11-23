// First Sarvam call: Bulbul speaks one of Nirva's lines in Hindi and saves it as a WAV file.
// Run from this folder:  node --env-file=.env first-call.mjs
// The key is read from the environment only; never hardcode, print or commit it.
import { SarvamAIClient } from "sarvamai";
import fs from "node:fs";

if (!process.env.SARVAM_API_KEY) {
  console.error("SARVAM_API_KEY is missing. Put it in voice/.env");
  process.exit(1);
}

const client = new SarvamAIClient({ apiSubscriptionKey: process.env.SARVAM_API_KEY });

const text = "नमस्ते। फ़ोन में कहीं अटक जाएँ, तो डॉट दबाइए और बोलिए। हम आराम से मदद करेंगे।";

try {
  const started = Date.now();
  const response = await client.textToSpeech.convert({
    text,
    language_code: "hi-IN",
    model: "bulbul:v4-flash",
    speaker: "ritu_hi_customer_warm", // warm, patient Hindi voice
    pace: 0.85, // Nirva speaks slowly by default (DESIGN.md / Settings "Dheere")
  });
  const ms = Date.now() - started;
  const audio = Buffer.from(response.audios.join(""), "base64");
  fs.mkdirSync("out", { recursive: true });
  fs.writeFileSync("out/namaste.wav", audio);
  console.log(`Saved out/namaste.wav: ${(audio.length / 1024).toFixed(0)} KB, generated in ${ms} ms (request ${response.request_id})`);
} catch (error) {
  // Print only the status and message, never request headers (they carry the key).
  console.error(`Sarvam call failed: ${error.statusCode ?? ""} ${error.message}`);
  process.exit(1);
}
