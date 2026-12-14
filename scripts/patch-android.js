#!/usr/bin/env node
/* Adds the home-screen widget, the notification icon and version numbers to the generated android/ project.
   Run after `npx cap add android`. Safe to run more than once. */
const fs = require("fs");
const path = require("path");

const root = path.resolve(__dirname, "..");
const appId = JSON.parse(fs.readFileSync(path.join(root, "capacitor.config.json"), "utf8")).appId;
const app = path.join(root, "android", "app");
/* the widget sources live in android-extras/ (some uploads end up as android-extras/android-extras/) */
let extras = path.join(root, "android-extras");
if (!fs.existsSync(path.join(extras, "java")) && fs.existsSync(path.join(extras, "android-extras", "java"))) extras = path.join(extras, "android-extras");
const main = path.join(app, "src", "main");
if (!fs.existsSync(main)) { console.error("android/ not found. Run: npx cap add android"); process.exit(1); }

/* 1. Java widget providers, with the real package name */
const javaDir = path.join(main, "java", ...appId.split("."));
fs.mkdirSync(javaDir, { recursive: true });
const srcDir = path.join(extras, "java");
for (const f of fs.readdirSync(srcDir).filter((n) => n.endsWith(".java"))) {
  fs.writeFileSync(path.join(javaDir, f), fs.readFileSync(path.join(srcDir, f), "utf8").split("__APP_ID__").join(appId));
}

/* 2. Resources */
function copyDir(from, to) {
  fs.mkdirSync(to, { recursive: true });
  for (const f of fs.readdirSync(from)) fs.copyFileSync(path.join(from, f), path.join(to, f));
}
for (const d of ["layout", "xml", "drawable", "values"]) {
  copyDir(path.join(extras, "res", d), path.join(main, "res", d));
}

/* 3. Register the widgets in AndroidManifest.xml */
const mf = path.join(main, "AndroidManifest.xml");
const widgets = [
  ["FactWidgetProvider", "fact", "GeoBharat fact", []],
  ["QuizWidgetProvider", "quiz", "GeoBharat quick quiz", [appId + ".QUIZ_ANSWER", appId + ".QUIZ_NEXT"]],
  ["StreakWidgetProvider", "streak", "GeoBharat streak", []],
  ["NewsWidgetProvider", "news", "GeoBharat news", []],
  ["RevisionWidgetProvider", "rev", "GeoBharat revise", [appId + ".REV_ANSWER", appId + ".REV_NEXT"]],
];
{
  let xml = fs.readFileSync(mf, "utf8");
  for (const [cls, key, label, extra] of widgets) {
    if (xml.includes("." + cls)) continue;
    const acts = ["android.appwidget.action.APPWIDGET_UPDATE", ...extra].map((a) => `                <action android:name="${a}" />`).join("\n");
    const receiver = `
        <receiver android:name=".${cls}" android:exported="true" android:label="${label}">
            <intent-filter>
${acts}
            </intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/${key}_widget_info" />
        </receiver>
`;
    xml = xml.replace("</application>", receiver + "    </application>");
  }
  fs.writeFileSync(mf, xml);
}

/* 3b. AdMob application id (Google's public test id until you set ADMOB_APP_ID to your own) */
{
  const adApp = process.env.ADMOB_APP_ID || "ca-app-pub-3940256099942544~3347511713";
  let x = fs.readFileSync(mf, "utf8");
  if (!x.includes("com.google.android.gms.ads.APPLICATION_ID")) {
    x = x.replace("</application>", `        <meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="${adApp}" />\n    </application>`);
    fs.writeFileSync(mf, x);
  }
}

/* 4. Version numbers (override with VERSION_CODE and VERSION_NAME) */
const gradle = path.join(app, "build.gradle");
let g = fs.readFileSync(gradle, "utf8");
const code = process.env.VERSION_CODE || "1";
const name = process.env.VERSION_NAME || "1.0.0";
g = g.replace(/versionCode\s+\d+/, `versionCode ${code}`).replace(/versionName\s+"[^"]*"/, `versionName "${name}"`);
fs.writeFileSync(gradle, g);

console.log(`Patched android project for ${appId} (versionCode ${code}, versionName ${name}).`);
