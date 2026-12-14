# GeoBharat

India geography quiz and learning app. Six levels (Class 6-8 to UPSC), endless questions that never repeat, 14 lessons that match your level, Hindi and English, a scoreboard and a daily reminder. Works offline.

This repository builds three things from one code base:

| What | How |
| --- | --- |
| **Web app / PWA** | `www/` folder, published with GitHub Pages |
| **Android app** (Play Store) | Capacitor wrapper, built by GitHub Actions |
| **Android home-screen widget and daily notification** | `android-extras/` and the Capacitor Local Notifications plugin |

```
www/                 the app (index.html, manifest, service worker, icons, privacy.html)
assets/              icon and splash sources; Android icons are generated from these
android-extras/      home-screen widget (Java + XML) added to the Android project
scripts/             patch-android.js adds the widget and version numbers
store/               Play Store icon, feature graphic, screenshots
.github/workflows/   android.yml (APK + AAB) and pages.yml (web version)
STORE_LISTING.md     text and answers to paste into Play Console
```

The Android project (`android/`) is not stored in the repo. It is created fresh by `npx cap add android` each build.

---

## Part 1: Put it on GitHub

1. Create an account at github.com if you do not have one.
2. Click **New repository**. Name it `geobharat`, keep it **Public** (needed for free GitHub Pages), do not add a README.
3. On your computer, open a terminal in this folder and run:
   ```
   git init
   git add .
   git commit -m "GeoBharat first version"
   git branch -M main
   git remote add origin https://github.com/YOUR-USERNAME/geobharat.git
   git push -u origin main
   ```
   (No computer terminal? On the repo page click **Add file > Upload files**, drag in everything from this folder, including the hidden `.github` folder, and commit.)
4. Edit these placeholders: `YOUR NAME` in `LICENSE`, `YOUR-EMAIL@example.com` in `www/privacy.html`.

### Turn on the web version
Repo **Settings > Pages > Build and deployment > Source: GitHub Actions**. Then open the **Actions** tab, choose **Publish web version** and click **Run workflow**. In a minute your game is live at `https://YOUR-USERNAME.github.io/geobharat/`, and your privacy policy is at `.../privacy.html`. Phones can use **Add to Home screen** to install it as an app.

---

## Part 2: Build the Android app

### 2a. Change the app ID (important)
Open `capacitor.config.json`. `"appId": "com.geobharat.quiz"` must be **unique on the whole Play Store and can never be changed after you publish**. Use something you own, for example `io.github.YOUR-USERNAME.geobharat`. Use only lowercase letters, numbers and dots.

### 2b. Make a signing key (once, keep it safe)
You need a Java JDK installed (or do this in any Linux/Mac/Windows terminal that has `keytool`).
```
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
Remember the passwords. **Back up `upload.jks` somewhere safe, and never commit it to GitHub.**

Turn it into text for GitHub:
- Mac/Linux: `base64 -w0 upload.jks > upload.jks.b64` (on Mac use `base64 -i upload.jks -o upload.jks.b64`)
- Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload.jks")) | Out-File upload.jks.b64`

### 2c. Add four secrets
Repo **Settings > Secrets and variables > Actions > New repository secret**:

| Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | the whole text inside `upload.jks.b64` |
| `KEYSTORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `upload` |
| `KEY_PASSWORD` | the key password |

### 2d. Run the build
Open **Actions > Build Android app > Run workflow**. After about 8-12 minutes you get two downloads under **Artifacts**:
- `geobharat-apk-debug`: install on your phone to test (the widget and notifications work here).
- `geobharat-aab-for-play-store`: the signed file you upload to the Play Store.

To make a numbered release instead, push a tag: `git tag v1.0.0 && git push --tags`. The files are attached to a GitHub release automatically. Each run increases the Android `versionCode` automatically, which Play requires for every update.

### Test on your phone
1. Download the debug APK on the phone, tap it and allow installation from this source.
2. Open the app, go to the reminder box, switch it on, allow notifications, press **Test** and you should get a notification within a second.
3. Long-press the home screen, choose **Widgets > GeoBharat**, and drag the widget out.

---

## Part 3: Publish on the Play Store

1. Create a Google Play developer account at play.google.com/console (one-time fee of 25 USD, identity check needed).
2. **Create app**: name `GeoBharat - India Geography`, language, App (not game), Free.
3. Fill in the store page, graphics and questionnaires. Everything you need to paste is in **STORE_LISTING.md**.
4. **Testing and release > Production** (or **Closed testing** first), **Create new release**. Accept Play App Signing, then upload `geobharat-signed.aab`.
5. Add release notes, for example "First release".
6. Send the app for review. First review usually takes from a few hours to a few days.

**Important rule for new personal accounts:** Google currently requires a closed test with at least 12 testers who stay opted in for 14 days before you can apply for production access. Start the closed test early, ask friends and classmates to join with their Gmail addresses, and then apply for production. Organisation accounts do not have this rule. Check the current requirement in Play Console, because Google can change it.

---

## Run or change the app on your computer
- Edit `www/index.html`, open it in any browser to try it.
- Build locally (needs Node 22, JDK 21 and Android Studio):
  ```
  npm install
  npx cap add android
  npx @capacitor/assets generate --android
  node scripts/patch-android.js
  npx cap sync android
  npx cap open android
  ```

## Practice tab features
- **Daily challenge**: 5 questions, the same set for everyone each day at the chosen level.
- **Timed mock test**: 20 or 50 mixed questions on one timer, with a score for each topic at the end.
- **Revise mistakes**: wrong answers are saved and come back; a correct answer removes them.
- **Flashcards**: decks from bookmarks, mistakes or the current level. Bookmark any question with the star in a quiz.
- **Map quiz**: tap the state or union territory on a simple tile map, by name or by capital. The map is schematic, not to scale.
- **Share score**: makes a score card image and opens the phone's share sheet (WhatsApp and others). Set `SHARE_URL` near the top of the Practice code in `www/index.html` to your Play Store link once it is live.
- **Badges**: 15 badges for games played, streaks, daily challenges, mock tests, the map quiz, lessons and more.

## How the pieces work
- **Questions**: a built-in bank plus an offline generator that makes new questions from fact tables, so questions never run out and never repeat. Seen questions are remembered on the device.
- **Lessons**: 14 hand-written lessons shown by level, plus a fact list. Inside Claude the app can also write fresh lessons; the Play Store app uses the built-in ones.
- **Notification**: the app calls the Capacitor Local Notifications plugin to schedule a repeating daily alarm at the time you choose. It survives the app being closed and, with the plugin's receiver, a phone restart. In a normal browser it falls back to the web Notification API while the page is open.
- **Widget**: `FactWidgetProvider.java` shows one of 35 facts, changing every day. The arrow shows the next fact. Add more facts to the `FACTS` array.

## Known limits
- Daily alerts use exact alarms where allowed. Some phone makers (Xiaomi, Oppo, Vivo, Realme) stop background alarms unless the user allows **Autostart** or turns off battery optimisation for the app.
- Offline lessons are in English with Hindi fact lists. Full Hindi lessons are available only when the app runs inside Claude.
- The content was written from general knowledge and checked by reading, not against a textbook. Check figures against your syllabus before relying on them in an exam.

## Round 2 additions
- Full built-in lessons in Hindi for every topic (works offline).
- 7 new topics: Agriculture, Water Resources, Minerals and Energy, Industries, Transport and Trade, Population, Natural Hazards (with 84 new questions, category "Economy & People").
- Learn > "By NCERT class": chapters of Class 9-12 geography books mapped to lessons and practice questions.

## Round 3: modes, UPSC, ranked, ads

### What changed
- Quiz now has **Unranked** (no timer, no competition) and **Ranked** (timed 10-question duel against another player, same questions for both, correct answers score 100 plus up to 50 for speed, rating goes up or down).
- **UPSC is split** into Prelims (80+ new hard questions in UPSC format: "Consider the following statements", pairs, Statement-I/II) and Mains (40 analytical questions, each with an answer-writing pointer).
- After any quiz, the star beside a question saves it to **Marked questions** (Practice tab).

### Turn on real-player ranked matches (Firebase, free)
1. Go to console.firebase.google.com, Add project (name GeoBharat, turn Analytics off).
2. Build > Authentication > Get started > Sign-in method > **Anonymous** > Enable.
3. Build > Realtime Database > Create database (any region) > start in locked mode. Then open the **Rules** tab and paste:
```
{
  "rules": {
    "queue": { "$lv": { ".read": "auth != null", ".write": "auth != null" } },
    "matches": { "$m": { ".read": "auth != null", ".write": "auth != null" } },
    "ratings": {
      ".read": "auth != null",
      ".indexOn": ["r"],
      "$uid": { ".write": "auth != null && auth.uid === $uid" }
    },
    "weekly": {
      "$week": {
        ".read": "auth != null",
        ".indexOn": ["p"],
        "$uid": {
          ".write": "auth != null && auth.uid === $uid",
          ".validate": "newData.hasChildren(['n','p','g']) && newData.child('n').isString() && newData.child('n').val().length <= 14 && newData.child('p').isNumber() && newData.child('p').val() <= 100000"
        }
      }
    }
  }
}
```
4. Project settings (gear) > General > Your apps > add a **Web app** (</>) > copy the `firebaseConfig` block.
5. In `www/index.html` find `var FIREBASE_CONFIG=null;` and replace `null` with that block, e.g. `var FIREBASE_CONFIG={apiKey:"...",authDomain:"...",databaseURL:"...",projectId:"...",appId:"..."};`
6. Upload the changed file to GitHub and rebuild.
Until you do this, Ranked plays against a practice opponent (half-weight rating).
Notes: rules above are simple and can be cheated by a determined user; fine for a launch, tighten later. Old finished matches pile up in the database, delete the `matches` node now and then (it is small).

### Ads (AdMob) and earning
1. Create an account at admob.google.com, add your app (Android). Until the app is on Play Store, AdMob may ask you to link it later; you can add it as "not yet published".
2. Create an ad unit: **Banner**. Note the **App ID** (ca-app-pub-xxxx~yyyy) and the **Ad unit ID** (ca-app-pub-xxxx/zzzz).
3. In GitHub: Settings > Secrets and variables > Actions > New secret named `ADMOB_APP_ID` with the App ID.
4. In `www/index.html` set `var ADS={banner:"YOUR AD UNIT ID",test:false};`. Use `test:true` first to check that ads appear (it shows Google test ads).
5. Rebuild. Play Console > App content: declare that the app contains ads and answer the Advertising ID question (yes).
6. In AdMob > Privacy & messaging, create a GDPR/consent message (needed for users in Europe). Payments: AdMob pays once you reach 100 USD, add your bank details and tax info.
Never tap your own live ads: use test mode while testing, or your account can be banned.

## Round 4
- **Challenge a friend** (Practice tab): play 10 seeded questions, then share a link. The link opens the web version (GitHub Pages) where the friend plays the same questions and sees who won. No server needed.
- **Spaced revision**: a wrong answer comes back after 1, 3, 7 and 14 days. The Revise card shows how many are due today.
- **Full mock exam** (Practice tab): one clock (1.2 min per question, 100 questions for UPSC Prelims), question palette, mark for review, +2 / −0.67 marking, topic breakdown and full review with stars.

## Round 5
- Dark mode toggle (moon button next to the language switch; follows the phone setting the first time).
- Class 12 chapters Migration, Human Development, Human Settlements, Planning, International Trade and Selected Issues now have lessons (English and Hindi) and practice questions.
- "Your weak spots" card (Practice tab) finds the topics you miss most and starts a round on them.
- "Fact of the day" card, and new badges: 14-day streak, 30-day streak, Challenger.

## Round 6: News tab (current affairs for UPSC)
The News tab shows UPSC-relevant India news in English and Hindi, showing only the newest day's stories (older ones disappear), with topic filters and a star to save stories (saved stories are kept on the phone for good). The app ships with a starter set and works offline from the last copy it downloaded.

To get new stories every morning (6:00 IST):
1. Create an API key at console.anthropic.com (Settings > API keys). Set a small monthly spend limit there.
2. On GitHub: Settings > Secrets and variables > Actions > New repository secret. Name `ANTHROPIC_API_KEY`, value = the key.
3. Actions tab > "Daily current affairs" > Run workflow once to test. After that it runs by itself, commits `www/ca/ca.json` and republishes the web version. The app downloads the new file from your GitHub Pages address, so the Android app updates without a new APK.
Without the secret the job does nothing and the app just keeps the last stories. Summaries are AI-assisted and link to their sources, so users should check the source before relying on details.

## Round 7: more to learn, more to practise
- 8 new topics with lessons in English and Hindi: Islands of India, Wildlife and Protected Areas, Energy Resources, Climate Change and India, Location/Latitude/Time, Cities and Urbanisation, Heritage and Tourism, Indian Ocean and Maritime India (96 practice questions).
- 160 more general questions across Class 6-8, 9-10, 11-12, college and PCS levels. The bank is now about 620 questions.

## Round 8: more home-screen widgets
Long-press the home screen > Widgets > GeoBharat. Four widgets now exist:
- **Did you know?** (existing): a new geography fact each day, tap the arrow for the next one.
- **Quick quiz** (4x3): a question you can answer right on the home screen. It shows right/wrong with a one-line fact, and the arrow gives another question. Follows the phone language (English/Hindi). Uses 60 bundled questions (`android-extras/java/QuizBank.java`).
- **Streak** (4x2): current streak and how many questions are due for revision. Filled in by the app each time you play.
- **News** (4x2): top three headlines from the News tab (English/Hindi by phone language). Filled in whenever the app opens or refreshes the news.

How it works: the app writes small values with the Capacitor **Preferences** plugin (`gb_streak`, `gb_due`, `gb_news`), and the widgets read them. `scripts/patch-android.js` now copies every widget and registers it, so nothing manual is needed. The Streak and News widgets show a friendly hint until the app has been opened once after the update.

**You must:** upload the changed files (`package.json`, `scripts/patch-android.js`, `android-extras/`, `www/`) and rebuild. The widget code compiles against stand-ins here, but I could not run a real Android build, so check the first build's Actions log and try each widget on a phone.

## Round 9: Paper Lab (Practice tab)
- **Check paper:** add up to 6 photos of a test or exam paper (question paper, marked answers or handwritten answers). The AI reads it, gives the answer key, marks what you attempted, lists strong and weak topics and tips, with a question-by-question review.
- **New paper:** makes a fresh paper in the style of UPSC Prelims (statement, match-the-list and Statement I/II questions), UPPSC Prelims (more direct and Uttar Pradesh content), or UPSC / UPPSC Mains (descriptive questions with marks, word limit and answer outline). Choose subject, topics, 10 or 20 questions and standard or hard. Prelims-style papers play in the normal quiz screen (no timer, with the star for Marked questions). Papers are saved on the phone (Saved tab, up to 12).
- **AI access:** in the web page inside Claude it uses your Claude account. In the installed Android app and the GitHub web version, open Paper Lab and paste your own Anthropic API key (console.anthropic.com > API keys). It is stored only on that device and sent only to Anthropic. A paper usually costs a few rupees or less; set a small spend limit in the console.
- AI can misread handwriting or make mistakes, and the "style of" papers are AI-written, not real past papers. Verify important answers from a standard book.

## Round 10: ten new things
- **Today's news quiz** (Practice): 5 fresh bilingual questions made from the latest news notes. `scripts/fetch-ca.js` now makes a second AI call (no web search, small cost) after the news and stores the last 3 days of questions as `quiz` in `www/ca/ca.json`. A seed quiz is included. If the quiz call fails, the news still publishes.
- **Weekly leaderboard** (Quiz > Ranked screen): every round of 5 or more questions earns points (10 per correct answer, +20 for a perfect round, ranked duels add their points). Points are kept on the phone and reset every Monday. With Firebase switched on (see the ranked section above, and note the new `weekly` rules) the top 10 of the week are shown; without it the player still sees their own points. **You must** paste the updated rules into Firebase.
- **Streak freeze:** one freeze every 7 days keeps the streak alive across exactly one missed day. It is used automatically when you play after missing a day (a toast says so). The Streak widget also understands it.
- **Map practice:** two new tile-map modes, "Guess from a clue" (36 clues) and "Neighbours" (tap any state that shares a border with the named one).
- **Write answer** (Paper Lab, 4th tab): a Mains question (10 built-in, or any question from a saved descriptive paper, via "Write this answer"), a box with a live word counter, and AI feedback: score, strengths, gaps, a stronger introduction and tips. The last 20 answers are kept on the device. Needs the same AI access as the rest of Paper Lab.
- **Study plan** (top of Practice): set the exam date and time per day (30 / 60 / 90 minutes). Each day shows a checklist (lesson on a weak topic, 10 practice questions, revision, news, and for 90 minutes a Mains answer) that ticks itself as you do the tasks.
- **Revise widget** (Android, 4x3): re-asks up to 5 questions you got wrong, answer right on the home screen. The app pushes them as `gb_rev`. New files: `android-extras/java/RevisionWidgetProvider.java`, `android-extras/res/xml/rev_widget_info.xml`, a line in `geobharat_widget_strings.xml` and in `scripts/patch-android.js`.
- Not done on purpose: offline download pack and the rating prompt / share card.

**You must:** upload the changed files (`www/`, `scripts/`, `android-extras/`) and rebuild; paste the new Firebase rules if you use Firebase. Tested here in a browser with mocks; the new Android widget compiles against stand-ins but was not run on a real phone.


## Round 11: real-outline map and fresh news

- The Practice map is now drawn from state outlines traced from a political map of India (simplified, not to scale, not an official boundary). Tiny territories are dots.
- The News tab and the News widget show only the newest day. Old stories vanish; starred ones stay in Saved. The News widget downloads `ca/ca.json` from GitHub Pages by itself about once an hour, so it changes even if the app is not opened.
- For the news to change every day, the repo secret `ANTHROPIC_API_KEY` must be set and the "Daily current affairs" workflow must run (Actions, Run workflow, to test). Without it `ca/ca.json` stays as uploaded. It now keeps 7 days.
