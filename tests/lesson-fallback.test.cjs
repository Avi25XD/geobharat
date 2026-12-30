// Run with Playwright and Chrome installed: node --test tests/lesson-fallback.test.cjs
const { test, before, after } = require("node:test");
const assert = require("node:assert/strict");
const path = require("node:path");
const { chromium } = require("playwright");

let browser;
before(async () => {
  browser = await chromium.launch({ channel: "chrome" });
});
after(async () => { await browser?.close(); });

async function learn(t, mode, locale = "en-IN") {
  const page = await browser.newPage({ locale, serviceWorkers: "block" });
  t.after(() => page.close());
  page.setDefaultTimeout(5000);
  await page.route("**/*", route => route.request().url() === "https://lesson.test/"
    ? route.fulfill({ path: path.join(__dirname, "../www/index.html"), contentType: "text/html" })
    : route.abort());
  await page.addInitScript(mode => {
    if (mode === "offline") return;
    let attempts = 0;
    window.claude = { use: async () => async (_, options) => {
      if (mode === "retry-empty") return { text: ++attempts === 1 ? "Saved lesson" : "  " };
      if (++attempts > 1) return { text: "Reconnected lesson" };
      if (mode === "empty-final") {
        options.onText({ text: "First paragraph" });
        return { text: "" };
      }
      if (mode === "partial") options.onText({ text: "First paragraph" });
      throw new TypeError("Failed to fetch");
    }};
  }, mode);
  await page.goto("https://lesson.test/");
  await page.click("#tabLearn");
  return page;
}

for (const locale of ["en-IN", "hi-IN"]) {
  test("a dropped connection shows the built-in lesson and allows retry in " + locale, async t => {
    const offline = await learn(t, "offline", locale);
    await offline.locator("#tgrid button").first().click();
    const expected = await offline.innerText("#lesson");
    assert.ok(expected.length > 0);

    const page = await learn(t, "drop", locale);
    const topic = page.locator("#tgrid button").first();
    await topic.click();
    const text = await page.innerText("#lesson");
    assert.ok(text.length > 0, "empty lesson after connection loss");
    assert.equal(text, expected);
    assert.equal(await page.innerText("#rStatus"), await offline.innerText("#rStatus"));
    assert.ok(await page.isVisible("#rFoot"));
    await page.click("#lBack");
    await topic.click();
    assert.equal(await page.innerText("#lesson"), "Reconnected lesson");
  });
}

test("a partial lesson survives a dropped connection", async t => {
  const page = await learn(t, "partial");
  await page.locator("#tgrid button").first().click();
  assert.equal(await page.innerText("#lesson"), "First paragraph");
});

test("a custom topic keeps the connection error instead of unrelated notes", async t => {
  const page = await learn(t, "drop");
  await page.fill("#customTopic", "Example topic");
  await page.click("#customGo");
  assert.equal(await page.innerText("#lesson"), "");
  assert.match(await page.innerText("#rStatus"), /connection/);
});

test("an empty final response keeps the streamed paragraph", async t => {
  const page = await learn(t, "empty-final");
  await page.locator("#tgrid button").first().click();
  assert.equal(await page.innerText("#lesson"), "First paragraph");
  assert.equal(await page.evaluate(() => localStorage.getItem("geobharat-lessons")), null);
});

test("a blank second explanation leaves the cached lesson intact", async t => {
  const page = await learn(t, "retry-empty");
  const topic = page.locator("#tgrid button").first();
  await topic.click();
  assert.equal(await page.innerText("#lesson"), "Saved lesson");
  await page.click("#lMore");
  await page.click("#lBack");
  await topic.click();
  assert.equal(await page.innerText("#lesson"), "Saved lesson");
});
