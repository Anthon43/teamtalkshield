# TeamTalk Shield

A read-only Android monitor for TeamTalk 5 servers, made for Anthony.

## What it does

- Saves several TeamTalk servers (host, TCP/UDP port, nickname, username, password).
- Connects to one or more servers and shows live status.
- Shows users online, joins, leaves, channel moves, channel chat and private messages to the account.
- Keeps a local event log (Room database) with filter and search.
- Detects spam (message rate and repeated text) and bad words. Both are separate log event types.
- Sends optional alerts for server up/down, watched users, keywords, spam and bad words. All off by default.

Passwords are stored with the Android Keystore (EncryptedSharedPreferences).
Monitoring runs in a foreground service so it continues with the screen off.

## What it does not do

- No voice, video, file transfer or admin actions.
- No talk-back chat. The Chat tab is read-only.
- It cannot see other users' private messages. TeamTalk sends those only to the recipient.

## Build

Requirements: JDK 17, Android SDK with platform 35.

```
sh gradlew assembleDebug
sh gradlew testDebugUnitTest
```

The Gradle wrapper jar (`gradle/wrapper/gradle-wrapper.jar`) is not in this repository.
To use `./gradlew`, run `gradle wrapper --gradle-version 8.9` once, or open the folder in Android Studio.
On a fresh clone, run `chmod +x gradlew` before `./gradlew`.

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Or open the folder in Android Studio and press Run.

## Project layout

- `app/src/main/java/com/anthony/teamtalkshield/data` – Room entities, DAOs, settings, password store.
- `app/src/main/java/com/anthony/teamtalkshield/protocol` – TeamTalk text protocol parser and TCP/TLS client.
- `app/src/main/java/com/anthony/teamtalkshield/detect` – spam and bad word rules.
- `app/src/main/java/com/anthony/teamtalkshield/monitor` – connection engine and foreground service.
- `app/src/main/java/com/anthony/teamtalkshield/ui` – Compose screens and theme.
- `app/src/main/assets/badwords.txt` – default bad word list.
- `app/src/test` – unit tests for the parser and the detection rules.

## TeamTalk protocol note

The official TeamTalk Java SDK is not on Maven and needs native libraries, so this app uses a small
native Kotlin client for the TeamTalk TCP text protocol (the same approach as public text clients).
Only voice and video use the binary UDP protocol, and this app does not use those.
