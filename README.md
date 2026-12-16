# OmniMessenger Android — Milestone 3

Native Android starter for a local-first notification inbox with manual approval before every quick reply.

## Included
- Premium dark Jetpack Compose interface with emerald accents.
- Android notification-listener service.
- In-memory inbox for notification content exposed by Android.
- Quick-reply detection using RemoteInput.
- A second confirmation step before handing a reply to the source app.
- GitHub Actions workflow to build a debug APK.

## Build
The GitHub Actions workflow builds the debug APK and uploads it as the `OmniMessenger-debug-apk` artifact. The APK output is normally `app/build/outputs/apk/debug/app-debug.apk`.

## Enable
Install the APK, open OmniMessenger, tap **Notification access**, and enable it in Android settings.

## Important limitations
Android exposes only notification content supplied by each source app. Quick reply is available only when the notification exposes a compatible free-form RemoteInput action. A successful PendingIntent handoff does not guarantee delivery. Notification content and active reply actions are held in memory only and are not persisted. This is a development milestone, not a verified production release; it has not yet been compiled or device-tested here.
