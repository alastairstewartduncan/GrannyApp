# Granny App

A simple Android app for Granny in Longridge, Lancashire. It has big text, big buttons, and one tap to everything.

At the top is a big red **🆘 Help** button. She confirms once, and every family member gets a text saying she needs help, with a map link to where she is. The same box has **Ring 999** and **Ring** buttons for her first family contact.

The home screen opens with **Today**: the Longridge weather, what's on today with a "leave by" time (plus a warning if that's before 9:30am, when her bus pass isn't free yet), the lawn verdict, and this month's garden job. It also shows bin night, market day, the next tablet, anything new from family and the newest family photo. **🔊 Read it to me** reads the whole lot aloud, including family messages.

| Home button | What it does |
|---|---|
| 🚌 **Buses** | A live map showing her location, her nearest stop, and buses gliding along in real time. A short list shows the closest buses ("1 to Preston, 0.4 miles away, coming closer"). **Times** opens the timetable for her stop. Tap any 🚏 to make it "my stop". |
| 📅 **What's on** | The next two weeks from a family-run calendar, plus her u3a groups built in (tick them in Family settings). Each event shows a "leave by" time and has buttons for **Buses** and **Map**. She gets a reminder the evening before and a "time to get ready" alert 15 minutes before she should leave. |
| 🌷 **Garden** | **"Mow the lawn today?"**, a green, amber or red answer from the local rain, frost and forecast ("Wait until 2pm, then it should be dry until 6pm"). There's an **I mowed today** button with a mowing log ("Last mowed 6 days ago, 23 mows this year"), a lawn calendar month by month (feeding, scarifying, aerating, moss and leaves), and garden jobs for the month to tick off. It also has a 3-day forecast with frost warnings, a "frost tonight" alert in the evening, and a **My garden** photo diary. **What to sow and plant** lists this month's sowing and bulb planting for a Lancashire garden, with **I've planted this** to keep her own planting list. |
| 🥾 **Walks** | **I'm going for a walk**: she picks how long. If she hasn't tapped **I'm back home** by then, the phone asks her. 20 minutes later it texts her family where she set off from. There's also a walk log ("14 walks, about 38 miles this year"), today's weather and sunset time, what to look out for this month, and seven local walks with a map, buses and a "send my location" button. Some walks, including Longridge Fell from Jeffrey Hill to Spire Hill, have **big-print directions**, one step at a time with Read it to me, and how to get home by bus. Family: please walk these and correct the steps in `walks/Walks.kt`. |
| 💊 **Tablets** | Tablet alarms that ring like an alarm clock, even on a locked phone, and **say out loud** which tablet to take ("It's 8pm. Time to take your blood pressure tablet. With water."). She presses **I've taken it** or **Remind me in 10 minutes**, and today's tablets tick off. Appointments (doctor, dentist) go in here too: they show in What's on and ring with a spoken "time to get ready". |
| 💌 **From the family** | The family wall: photos, voice notes (big ▶ Play button) and messages (with **Read it to me**). Family upload them to the `family-feed` folder of this repo (see its README). The phone checks every few hours and tells her when something new arrives. |
| 🔍 **What's this?** | Photograph a bird, flower, plant or bug. With a Claude API key in Family settings, the app names it in plain words and reads the answer out. Without one, or as a second opinion, **Ask Google Lens** sends the photo to Lens. Also on the Garden screen. |
| 📰 **Longridge news** | Local headlines (Google News), with **Read me the headlines**, plus her town's market days as family typed them in. |
| 🛡 **Is it a scam?** | Plain scam tips (read aloud if she likes), **Ring my bank safely (159)**, **Report a scam text (7726)**, and **Was this real? Ask family**. She can also press Share on any worrying text, email or screenshot and pick this app, and it goes to family to check. |
| 📞 **Family** | A huge **Call** button for each person, plus **Text** and **Where I am** (texts a map link). |
| 🧶 **My crafts** | A photo book (take, view and share), plus a big **row counter** for knitting and crochet that keeps the screen on, and **My projects**: each with its own row count, notes (pattern, wool, needle size) and a **Finished!** list. |

**Family settings** sit at the bottom of the home screen, and you **press and hold** to open them, so Granny won't open them by accident.

## Setting it up for Granny

1. **Get the app.** Every push builds an APK on GitHub (Actions, then **Android build**, then the **GrannyApp-apk** artifact). Copy it to her phone and open it. Android will ask you to allow installing from that source.
2. **Get a live bus key.** It's free. Register at <https://data.bus-data.dft.gov.uk/> (the Department for Transport's Bus Open Data Service) and copy your API key. Then either:
   - paste it into Family settings on her phone, or
   - add it as the repository secret `BODS_API_KEY`, so every build has it built in (for local builds, use `BODS_API_KEY=...` in `local.properties`).
3. **Add family phone numbers** in Family settings. While you're there, tick her **u3a groups**, set how long she needs to get to things, and choose a **text size**.
4. **Add her diary.** Make a Google Calendar (for example "Granny's groups") and add the u3a walking, card making, WI meeting and other dates, including repeats like "2nd Tuesday". In Google Calendar's settings, copy the **Secret address in iCal format** and paste it into Family settings. You can update the calendar from your own phone, and her app picks up the changes.
5. In Family settings, also set her **bin days** (one known collection date and how often), **market days**, and optionally a **Claude API key** for "What's this?". Add her tablets in **Tablets**, and when asked, allow alarms to show on the locked screen.
6. Open **Buses** once, allow location, and check the stop. Tap a different 🚏 if her usual stop isn't the nearest one.

## Overnight updates

Every change merged to `main` builds a new version and publishes it as a GitHub Release (`v<number>`, with `granny.apk` attached). Each night at around 2:30am, on Wi-Fi, her phone:

1. refreshes the saved diary and bus stop list,
2. checks the latest Release, and if it's newer, downloads it and installs it.

What to expect on her phone:

- **The first install** is by hand, from the APK. Then, in Family settings, tap **Allow this app to install its updates** and switch it on.
- **On Android 12 or newer,** later updates should install without her doing anything. (Android lets an app update itself silently once it's the app that installed itself, so the very first overnight update may still ask.)
- **If Android asks for permission,** a notification appears: "A new version of the app is ready. Tap here, then tap Update." She (or you) taps it in the morning.
- **The repo is private,** so the phone needs a read-only token to see the Releases. Create a [fine-grained token](https://github.com/settings/personal-access-tokens/new) for this repo only, with Contents set to read-only, and paste it into Family settings. Alternatively, make the repo public and leave the token blank.
- **"Check for updates now"** in Family settings runs the check straight away. It also shows the result of the last night's check.

All builds are signed with the same key (`app/granny-signing.jks`), because Android only accepts an update signed like the installed app. If you installed a build from before this was added, uninstall it once and install a new one.

## Where the data comes from

- **Live bus positions:** the Bus Open Data Service SIRI-VM feed, refreshed every 15 seconds. Each bus glides to its new position so the movement looks continuous.
- **Bus stops:** the NaPTAN list for Lancashire. It's downloaded once and kept on the phone, and it's trimmed to about 20 miles around Longridge.
- **Timetables:** the **Times** button opens bustimes.org for her stop.
- **Map:** OpenStreetMap, which needs no key.
- **Weather:** Open-Meteo for Longridge. It needs no key, and it includes the last two days of rain so the lawn advice knows whether the grass is wet.
- **u3a dates:** the meeting patterns published on the Longridge u3a groups page (November 2026), in `app/src/main/java/com/grannyapp/events/U3a.kt`. Check them against the monthly bulletin.
- **Lawn and garden calendars, nature notes:** written for a north-west England garden, in `app/src/main/java/com/grannyapp/garden/GardenCalendar.kt`.
- **Walks:** a hand-written list in `app/src/main/java/com/grannyapp/walks/Walks.kt`. The distances and start points are approximate, so check them and edit as you like.

## Building

This is standard Android (Kotlin and Jetpack Compose; min Android 8.0). Run `./gradlew assembleDebug` with the Android SDK installed. Unit tests (calendar repeats, bus feed parsing, bus stop file) run with `./gradlew testDebugUnitTest`.
