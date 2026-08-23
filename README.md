# SMS to Telegram

An Android 10+ app that forwards newly received carrier SMS messages to a Telegram chat through a bot. Configuration and event history remain on the device; bot credentials and stored SMS content are encrypted with an Android Keystore key.

## Features

- Enable or pause forwarding from the app.
- Configure a Telegram bot token and numeric chat ID or `@channel` destination.
- Send a test message and see all-time received, delivered, and failed counters.
- Check SMS permission and battery-optimization state.
- Review encrypted-at-rest SMS/test events for 30 days, capped at 1,000 entries.
- Forward multipart SMS and safely truncate Telegram messages at 4,096 Unicode characters.

V1 intentionally supports new text SMS only. It does not read the inbox, process MMS, retry failed Telegram calls, or act as the default SMS application.

## Build

Requirements: JDK 17 and Android SDK Platform 37.0 (`platforms;android-37.0`) with Build Tools 36.0.0. The app still targets API 36 and supports devices back to API 29.

```shell
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Configure Telegram

1. Create a bot with Telegram's `@BotFather` and copy its token.
2. Add/start the bot in the target private chat, group, or channel and grant it permission to post.
3. Enter the numeric chat ID (group IDs are usually negative) or an `@channel` username.
4. Save, send a test message, grant SMS permission, and enable forwarding.

## Signed GitHub releases

The CI workflow runs tests, lint, and a debug build on pull requests and `main`. Pushing a tag such as `v1.0.0` creates a signed GitHub Release when these repository secrets are configured:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_PASSWORD`

Encode a keystore without line wrapping, for example `base64 < release.jks | tr -d '\n'`, and store the output in `ANDROID_KEYSTORE_BASE64`. Keep an offline backup of the keystore and passwords; losing them prevents compatible future upgrades.

## Privacy and reliability

- Android backup/device transfer is disabled, and the token, SMS sender, and body are encrypted at rest.
- Telegram bots use Telegram's cloud Bot API; forwarded SMS should not be treated as end-to-end encrypted secret-chat content.
- Events are deleted after 30 days or when more than 1,000 exist. Clearing events does not reset all-time counters.
- Delivery waits for network availability, attempts Telegram once, then records success or failure. Android may delay background work, and force-stopping the app prevents broadcasts until it is opened again.
- Never paste bot tokens into issues or build logs. Revoke a token through `@BotFather` if it is exposed.

## Architecture

The app is a single Kotlin/Compose module. A protected manifest receiver stores encrypted Room events, then enqueues a network-constrained WorkManager job. DataStore holds encrypted configuration, OkHttp calls Telegram directly, and StateFlow-backed ViewModels drive the dashboard and event log.
