/* Daily current-affairs builder for GeoBharat.
   Runs in GitHub Actions (see .github/workflows/current-affairs.yml).
   Asks Claude (with web search) for today's UPSC-relevant India news, in English and Hindi,
   and merges it into www/ca/ca.json. Needs the ANTHROPIC_API_KEY secret. */
const fs = require("fs");
const path = require("path");

const FILE = path.join(__dirname, "..", "www", "ca", "ca.json");
const MODEL = process.env.CA_MODEL || "claude-sonnet-5-5";
const COUNT = parseInt(process.env.CA_COUNT || "8", 10);
const KEEP_DAYS = 90;
const TAGS = ["POL", "ECO", "ENV", "IR", "SCI", "SOC", "SEC"];

function istDate() {
  const d = new Date(Date.now() + 5.5 * 3600 * 1000);
  return d.toISOString().slice(0, 10);
}
function norm(s) { return String(s || "").toLowerCase().replace(/[^a-z0-9]+/g, " ").trim(); }
function readExisting() {
  try { const j = JSON.parse(fs.readFileSync(FILE, "utf8")); if (j && Array.isArray(j.items)) return j; } catch (e) {}
  return { updated: null, items: [] };
}

async function callClaude(prompt) {
  if (process.env.CA_MOCK_RESPONSE) return JSON.parse(fs.readFileSync(process.env.CA_MOCK_RESPONSE, "utf8"));
  const key = process.env.ANTHROPIC_API_KEY;
  if (!key) throw new Error("ANTHROPIC_API_KEY is not set");
  const messages = [{ role: "user", content: prompt }];
  let last = null;
  for (let turn = 0; turn < 4; turn++) {
    const res = await fetch("https://api.anthropic.com/v1/messages", {
      method: "POST",
      headers: { "content-type": "application/json", "x-api-key": key, "anthropic-version": "2023-06-01" },
      body: JSON.stringify({
        model: MODEL, max_tokens: 12000, messages,
        tools: [{ type: "web_search_20250305", name: "web_search", max_uses: 10, user_location: { type: "approximate", country: "IN", timezone: "Asia/Kolkata" } }]
      })
    });
    const body = await res.json();
    if (!res.ok) throw new Error("API error " + res.status + ": " + JSON.stringify(body).slice(0, 400));
    last = body;
    if (body.stop_reason === "pause_turn") { messages.push({ role: "assistant", content: body.content }); continue; }
    break;
  }
  return last;
}

function extractItems(resp) {
  const text = (resp.content || []).filter(b => b.type === "text").map(b => b.text).join("\n");
  const a = text.indexOf("["), b = text.lastIndexOf("]");
  if (a < 0 || b <= a) throw new Error("No JSON array in the reply");
  return JSON.parse(text.slice(a, b + 1));
}
function clean(it) {
  const two = x => Array.isArray(x) && x.length === 2 && x.every(v => typeof v === "string" && v.trim().length > 0);
  if (!it || !TAGS.includes(it.g) || !two(it.t) || !two(it.s)) return null;
  if (!Array.isArray(it.k) || it.k.length !== 2 || !it.k.every(l => Array.isArray(l) && l.length >= 2 && l.every(v => typeof v === "string"))) return null;
  if (typeof it.u !== "string" || !/^https?:\/\//.test(it.u)) return null;
  return { g: it.g, t: it.t.map(s => s.trim()), s: it.s.map(s => s.trim()), k: it.k.map(l => l.slice(0, 5).map(s => s.trim())), src: String(it.src || "").slice(0, 60), u: it.u };
}

(async () => {
  const date = istDate();
  const old = readExisting();
  const recent = old.items.slice(0, 25).map(i => "- " + i.t[0]).join("\n") || "(none)";
  const prompt = `You are an editor preparing daily current-affairs notes for UPSC Civil Services aspirants.
Today's date in India is ${date}.

Use web search to find the most important India-related news from the last 48 hours: government decisions and Cabinet approvals, bills and laws, Supreme Court and High Court judgments, international relations and agreements, economy and RBI, environment and climate, science and space, defence and security, reports and indices, schemes, important appointments and awards.
Pick the ${COUNT} items that matter most for UPSC Prelims and Mains, with a mix of topics.

Rules:
- Report only facts you found in sources you actually retrieved. Do not invent names, numbers or dates. If sources disagree, leave that detail out.
- Skip anything already covered:
${recent}
- Each item needs the URL of a source you retrieved, and the publisher name.
- Write every item in English and in simple standard Hindi (Devanagari). Keep proper names and acronyms standard.

Output ONLY a JSON array (no markdown fences, no commentary) of ${COUNT} objects shaped exactly like:
{"g":"POL|ECO|ENV|IR|SCI|SOC|SEC","t":["title in English","शीर्षक हिंदी में"],"s":["Why in news: 2-3 sentences in English","खबर में क्यों: 2-3 वाक्य हिंदी में"],"k":[["key point","key point","key point"],["मुख्य बिंदु","मुख्य बिंदु","मुख्य बिंदु"]],"src":"publisher","u":"https://source-url"}
g codes: POL polity and governance, ECO economy, ENV environment and geography, IR international relations, SCI science and technology, SOC society, culture and awards, SEC internal and external security.`;

  const resp = await callClaude(prompt);
  const fresh = extractItems(resp).map(clean).filter(Boolean);
  if (fresh.length < 3) throw new Error("Too few valid items: " + fresh.length);

  const seen = new Set(old.items.map(i => norm(i.t[0])));
  const urls = new Set(old.items.map(i => i.u));
  let n = 0;
  const added = [];
  for (const it of fresh) {
    if (seen.has(norm(it.t[0])) || urls.has(it.u)) continue;
    seen.add(norm(it.t[0])); urls.add(it.u);
    added.push(Object.assign({ id: date + "-" + (++n), d: date }, it));
  }
  if (!added.length) { console.log("Nothing new to add."); return; }
  const cutoff = new Date(Date.now() - KEEP_DAYS * 86400000).toISOString().slice(0, 10);
  const items = added.concat(old.items).filter(i => i.d >= cutoff).slice(0, 200);
  fs.mkdirSync(path.dirname(FILE), { recursive: true });
  fs.writeFileSync(FILE, JSON.stringify({ updated: new Date().toISOString(), items }, null, 1));
  console.log("Added " + added.length + " items, total " + items.length);
})().catch(e => { console.error(e.message); process.exit(1); });
