// Nirva's next-step planner (AWS Bedrock). Plain JavaScript so both runtimes share one copy:
// the Supabase Edge Function (Deno) and the local dev server (server/dev-server.mjs, Node).

const LANG_RULE = {
  hinglish: "Hinglish: Hindi words in Roman letters mixed with common English words, e.g. 'Neeche baayein gol clip wala button dabaiye.'",
  hi: "Hindi in Devanagari script, simple everyday words.",
  en: "Simple, short English.",
  mr: "Hindi in Devanagari script, simple everyday words.",
  bn: "Hindi in Devanagari script, simple everyday words.",
};

function systemPrompt(lang) {
  return `You are Nirva's step planner. Nirva helps older adults in India use their Android phone, one tap at a time.
You get: what the user said, the app they are in, the screen as a numbered list of elements, and the steps already done.
Decide the single next step. Reply with ONE JSON object and nothing else:
{"type":"guide|scroll|done|ask|unsupported|stop","target":<element number or null>,"say":"<one short sentence for the user>","task":"<task name, 2-5 words>","step":<this step number>,"total":<estimated total steps>}
Rules:
- guide: point at exactly one element the user must tap next. "target" MUST be a number of an element marked [tap] in the list.
- In "say", describe the button by where it is and how it looks (neeche baayein, upar daayein, gol, clip wala, camera wala). Never use technical names, ids or English menu jargon. At most 14 words.
- scroll: the option the user needs is probably further down this list but not visible yet. Tell the user to slide the screen up. target null.
  Before choosing scroll, read every element: if one matches what the user needs, even by a different name (aeroplane = airplane = flight mode, photo = gallery = image, video call = camera icon), guide to it instead.
  If "Steps already done" shows two scrolls in a row or "end of list", do not choose scroll again: choose unsupported and say kindly that you can't find it on this screen.
- Prefer tapping menu items over searching or typing; typing is hard for older users.
- done: the task the user asked for is complete on this screen, or the next action is the user's own personal choice (like picking which photo). Say so kindly.
- ask: only when what the user WANTS is unclear; one short question in "say". Never ask what is on the screen: you can see it.
- unsupported: you cannot help with this on this screen; say what to open instead if obvious.
- stop: the screen or request involves payment, bank, UPI, OTP, PIN or password. Never guide. Warn kindly not to share OTP or PIN.
- Never invent elements. Never tap or guide towards sending money.
- Language for "say" and "task": ${LANG_RULE[lang] ?? LANG_RULE.hinglish} Always use this language, even when the user speaks another one; it is the language they chose in Nirva.`;
}

function screenText(app, screen) {
  const lines = screen.map((e) => {
    const label = [e.text, e.desc].filter(Boolean).join(" / ") || "(no label)";
    return `${e.i}. ${e.cls} "${label}"${e.clickable ? " [tap]" : ""} at ${e.where}`;
  });
  return `App: ${app}\nScreen elements:\n${lines.join("\n")}`;
}

function parseStep(text) {
  const start = text.indexOf("{");
  const end = text.lastIndexOf("}");
  if (start < 0 || end <= start) throw new Error("planner returned no JSON");
  return JSON.parse(text.slice(start, end + 1));
}

async function converse(cfg, system, user) {
  const res = await fetch(`https://bedrock-runtime.${cfg.region}.amazonaws.com/model/${encodeURIComponent(cfg.model)}/converse`, {
    method: "POST",
    headers: { Authorization: `Bearer ${cfg.token}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      system: [{ text: system }],
      messages: [{ role: "user", content: [{ text: user }] }],
      inferenceConfig: { maxTokens: 1500, temperature: 0.1 },
      additionalModelRequestFields: { reasoning_effort: cfg.effort },
    }),
  });
  const raw = await res.text();
  if (!res.ok) throw new Error(`Bedrock HTTP ${res.status}: ${raw.slice(0, 160)}`);
  return JSON.parse(raw);
}

/**
 * Decide the single next step for the user.
 * @param {{transcript: string, lang?: string, app?: string, screen?: Array<object>, history?: string[]}} req
 * @param {{token: string, region?: string, model?: string, effort?: string}} cfg
 *   effort: "low" is fastest but invents buttons; "medium" is reliable (tested on Settings and Messages).
 */
export async function planStep({ transcript, lang = "hinglish", app = "unknown", screen = [], history = [] }, cfg) {
  cfg = { region: "ap-south-1", model: "openai.gpt-oss-120b-1:0", effort: "medium", ...cfg };
  const started = Date.now();
  const user = `${screenText(app, screen)}\n\nUser said: "${transcript}"\nSteps already done: ${history.length ? history.map((h, n) => `${n + 1}. ${h}`).join(" | ") : "none"}\nWrite "say" in: ${LANG_RULE[lang] ?? LANG_RULE.hinglish}\nNext step JSON:`;
  let body, step;
  for (let attempt = 1; ; attempt++) {
    body = await converse(cfg, systemPrompt(lang), user);
    const text = (body.output?.message?.content ?? []).map((p) => p.text).filter(Boolean).join("\n");
    try { step = parseStep(text); break; } catch (err) {
      // gpt-oss thinks before it answers; rarely the thinking runs long and no JSON comes out. Ask once more.
      if (attempt >= 2) throw new Error(`${err.message} (stop=${body.stopReason}, out=${body.usage?.outputTokens})`);
    }
  }

  // Server-side check; the phone checks again before drawing anything.
  const tappable = new Set(screen.filter((e) => e.clickable).map((e) => e.i));
  if (step.type === "guide" && !tappable.has(step.target)) {
    return { type: "unsupported", target: null, say: step.say, task: step.task, step: step.step, total: step.total, note: "target not tappable", ms: Date.now() - started };
  }
  return { ...step, ms: Date.now() - started, usage: body.usage };
}
