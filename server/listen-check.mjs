// Speech to text check: Saaras turns a WAV file into text.
// Run from this folder:  node --env-file=.env listen-check.mjs [path/to/audio.wav]
// Default input is the Hindi line made by first-call.mjs, so this is a round trip: Bulbul speaks, Saaras listens.
import { SarvamAIClient } from "sarvamai";
import fs from "node:fs";

if (!process.env.SARVAM_API_KEY) {
  console.error("SARVAM_API_KEY is missing. Put it in voice/.env");
  process.exit(1);
}

const client = new SarvamAIClient({ apiSubscriptionKey: process.env.SARVAM_API_KEY });
const file = process.argv[2] ?? "out/namaste.wav";

// "transcribe" keeps the speaker's own script; "codemix" writes Hinglish the way people speak it.
for (const mode of ["transcribe", "codemix"]) {
  try {
    const started = Date.now();
    const response = await client.speechToText.transcribe({
      file: fs.createReadStream(file),
      model: "saaras:v4",
      mode,
    });
    const ms = Date.now() - started;
    console.log(`[${mode}] ${ms} ms, language ${response.language_code ?? "?"}: ${response.transcript}`);
  } catch (error) {
    console.error(`[${mode}] Sarvam call failed: ${error.statusCode ?? ""} ${error.message}`);
  }
}
