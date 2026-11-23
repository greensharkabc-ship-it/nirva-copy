// Checks whether the Bedrock API key works: lists text models per region, then asks one small model
// a Nirva-style question. Run from this folder:  node --env-file=.env bedrock-check.mjs
// The key is read from AWS_BEARER_TOKEN_BEDROCK and never printed.

const key = process.env.AWS_BEARER_TOKEN_BEDROCK;
if (!key) {
  console.error("AWS_BEARER_TOKEN_BEDROCK is missing. Put it in voice/.env");
  process.exit(1);
}
const auth = { Authorization: `Bearer ${key}` };
const regions = process.env.AWS_REGION ? [process.env.AWS_REGION] : ["ap-south-1", "us-east-1", "us-west-2"];

const question =
  "A 70-year-old user in India said: 'Mujhe Ravi ko WhatsApp par photo bhejni hai'. " +
  "In one short Hinglish sentence, tell them the first button to tap.";

// Small, cheap models to try, in order. Cross-region inference profile ids start with us./apac./global.
const candidates = (region) => [
  "openai.gpt-oss-20b-1:0",
  "openai.gpt-oss-120b-1:0",
  region.startsWith("ap-") ? "apac.amazon.nova-micro-v1:0" : "us.amazon.nova-micro-v1:0",
  "amazon.nova-micro-v1:0",
];

async function listModels(region) {
  const res = await fetch(`https://bedrock.${region}.amazonaws.com/foundation-models?byOutputModality=TEXT`, { headers: auth });
  if (!res.ok) return { ok: false, status: res.status, detail: (await res.text()).slice(0, 160) };
  const body = await res.json();
  const ids = (body.modelSummaries ?? []).map((m) => m.modelId);
  return { ok: true, status: res.status, ids };
}

async function converse(region, modelId) {
  const started = Date.now();
  const res = await fetch(`https://bedrock-runtime.${region}.amazonaws.com/model/${encodeURIComponent(modelId)}/converse`, {
    method: "POST",
    headers: { ...auth, "Content-Type": "application/json" },
    body: JSON.stringify({
      messages: [{ role: "user", content: [{ text: question }] }],
      inferenceConfig: { maxTokens: 300, temperature: 0.2 },
    }),
  });
  const ms = Date.now() - started;
  const text = await res.text();
  if (!res.ok) return { ok: false, status: res.status, ms, detail: text.slice(0, 200) };
  const body = JSON.parse(text);
  const parts = body.output?.message?.content ?? [];
  const answer = parts.map((p) => p.text).filter(Boolean).join(" ").trim();
  return { ok: true, status: res.status, ms, answer, usage: body.usage };
}

for (const region of regions) {
  const list = await listModels(region);
  if (!list.ok) {
    console.log(`[${region}] list models: HTTP ${list.status} ${list.detail}`);
  } else {
    const pick = (p) => list.ids.filter((id) => id.startsWith(p)).slice(0, 6).join(", ") || "none";
    console.log(`[${region}] list models: OK, ${list.ids.length} text models. OpenAI: ${pick("openai.")} | Anthropic: ${pick("anthropic.")} | Amazon: ${pick("amazon.nova")}`);
  }
  for (const modelId of candidates(region)) {
    const r = await converse(region, modelId);
    if (r.ok) {
      console.log(`[${region}] ${modelId}: OK in ${r.ms} ms, tokens in/out ${r.usage?.inputTokens}/${r.usage?.outputTokens}\n    -> ${r.answer}`);
      break;
    }
    console.log(`[${region}] ${modelId}: HTTP ${r.status} ${r.detail}`);
  }
}
