# Granny App

A simple Android app for Granny in Longridge, Lancashire. It has big text, big buttons, and one tap to everything.

| Home button | What it does |
|---|---|
| 🚌 **Buses** | A live map showing her location, her nearest stop, and buses gliding along in real time. A short list shows the closest buses ("1 to Preston, 0.4 miles away, coming closer"). **Times** opens the timetable for her stop. Tap any 🚏 to make it "my stop". |
| 📅 **What's on** | The next two weeks from a family-run calendar (u3a, WI, crafts). Each event has buttons for **Buses** and **Map**. A reminder appears the evening before. |
| 📞 **Family** | A huge **Call** button for each person, plus **Text** and **Where I am** (texts a map link). |
| 🥾 **Walks** | Local walks (Alston Reservoirs, Longridge Fell, Chipping, Ribchester, Beacon Fell, the Tolkien Trail). Each one shows its distance, how hilly it is, how to get there, and a map. There's a **Send my location to family** button. |
| 🧶 **My crafts** | A photo book. She can take a photo or add one from the gallery, see them in large size, and share them with family. |

**Family settings** sit at the bottom of the home screen, and you **press and hold** to open them, so Granny won't open them by accident.

## Setting it up for Granny

1. **Get the app.** Every push builds an APK on GitHub (Actions, then **Android build**, then the **GrannyApp-apk** artifact). Copy it to her phone and open it. Android will ask you to allow installing from that source.
2. **Get a live bus key.** It's free. Register at <https://data.bus-data.dft.gov.uk/> (the Department for Transport's Bus Open Data Service) and copy your API key. Then either:
   - paste it into Family settings on her phone, or
   - add it as the repository secret `BODS_API_KEY`, so every build has it built in (for local builds, use `BODS_API_KEY=...` in `local.properties`).
3. **Add family phone numbers** in Family settings.
4. **Add her diary.** Make a Google Calendar (for example "Granny's groups") and add the u3a walking, card making, WI meeting and other dates, including repeats like "2nd Tuesday". In Google Calendar's settings, copy the **Secret address in iCal format** and paste it into Family settings. You can update the calendar from your own phone, and her app picks up the changes.
5. Open **Buses** once, allow location, and check the stop. Tap a different 🚏 if her usual stop isn't the nearest one.

## Where the data comes from

- **Live bus positions:** the Bus Open Data Service SIRI-VM feed, refreshed every 15 seconds. Each bus glides to its new position so the movement looks continuous.
- **Bus stops:** the NaPTAN list for Lancashire. It's downloaded once and kept on the phone, and it's trimmed to about 20 miles around Longridge.
- **Timetables:** the **Times** button opens bustimes.org for her stop.
- **Map:** OpenStreetMap, which needs no key.
- **Walks:** a hand-written list in `app/src/main/java/com/grannyapp/walks/Walks.kt`. The distances and start points are approximate, so check them and edit as you like.

## Building

This is standard Android (Kotlin and Jetpack Compose; min Android 8.0). Run `./gradlew assembleDebug` with the Android SDK installed. Unit tests (calendar repeats, bus feed parsing, bus stop file) run with `./gradlew testDebugUnitTest`.
