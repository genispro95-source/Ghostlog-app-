# Ghost Log — deleted / unsent message keeper (Android)

Keeps a private copy of the messages you **receive**, so when someone deletes or
unsends one it is still here. PIN-locked (default **0000**). Shows no notifications
of its own. Everything stays on your phone — nothing is sent anywhere.

## What it shows
For each captured message: **app name · chat · time · the text**.
A red **deleted?** badge marks messages whose notification vanished within a few
seconds (a strong sign it was unsent). Toggle **All / Deleted only** at the top.

## How it works (and its honest limits)
Android lets an app with **Notification Access** read incoming notifications. Ghost
Log logs each message notification the moment it arrives. If the sender deletes it,
the chat app removes it but Ghost Log's copy stays.
- It can only capture what actually arrived **as a notification**. If a chat was
  muted, or you already had that chat open, there may be no notification to catch.
- Long messages are kept as far as the notification expands them.
- It captures messages from a built-in list of chat apps (WhatsApp, Instagram,
  Telegram, Signal, Messenger, Snapchat, Discord, SMS, Viber, Teams, …). To add
  more, edit the `messaging` set in `LoggerService.kt`.

## Build it into an installable APK
You need **Android Studio** on a computer (Windows/Mac/Linux). Phones can't compile
this on their own.
1. Install Android Studio (free).
2. **File ▸ Open** and choose this `GhostLog` folder. Let it sync (it downloads
   Gradle and the libraries the first time).
3. Plug in your phone with USB debugging on, or use **Build ▸ Build APK**.
4. Install the APK on your phone (allow "install from unknown sources" if asked).

No computer? Upload this folder to a free online builder (e.g. a GitHub repo with
the "Android CI" action, or a service like Codemagic) and download the APK it makes.

## First run on the phone
1. Open **Ghost Log**, enter PIN **0000**.
2. Tap **Open settings** and switch **Ghost Log** on under Notification Access.
3. Done. New messages start appearing. Change the PIN from the ⋮ menu.

## Only for your own phone
Use this on a phone you own, to keep your own received messages. Reading someone
else's messages or putting this on a device that isn't yours may be illegal.
