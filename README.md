# Level Up 2027

A personal Android app for one year of steady progress: daily habits with XP, a day plan,
run and strength training, progress charts, quests and rewards, and simple life pages
(chores, meals, career, books, trips, reviews). Everything can be edited by hand. It runs on
Android 14 or newer.

## Install and update

The app is built by GitHub Actions, not on your computer.

1. Push to `main`, or open the **Actions** tab and run **Build APK**.
2. When the run is green, download the `levelup2027-0.1.N` artifact and unzip it.
3. Copy the APK to the phone and open it. Allow installs from that source if asked.

To update, install the newer APK over the old one. Do not uninstall first: that deletes
your data.

## Back up before you update

In the app, open **More, Backup, Save backup** and keep the file somewhere safe. The file is
not encrypted. **Restore backup** replaces everything on the phone and keeps a safety copy
first.

## Signing key

Android only accepts an update signed with the same key as the installed app. The build
reads the key from repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`
and `KEY_PASSWORD`.

- Keep your own copy of the keystore and its passwords in a password manager or another
  safe place, outside this repository.
- Never commit the keystore or a password, and never paste them into a chat or an issue.
- If the key is lost, you must uninstall and install afresh. Save a backup first.
- If the key leaks, make a new one, back up, reinstall and restore.

## AI coach key

The coach is optional. Create an API key with Claude or OpenAI, ideally one with a spending
limit, then open **More, AI coach settings**, paste it and tap **Test connection**. The key is
encrypted on the phone and is not part of backups. The provider bills you for each request.
To stop using it, delete the key in the app and revoke it at the provider.

## Privacy

- Data stays on the phone. There is no account, server or analytics.
- Android cloud backup is off. Backup and CSV files leave the phone only if you move them.
- Health Connect access is read only and optional.
- The network is used for the AI coach: your goal, equipment, recent training summary,
  current routine and message go to the provider you chose, and weight only if you tick it.
  Sleep, notes, names and reviews are not sent. The app shows what will be sent before the
  first request.
- Reminders are off until you switch them on, and their lock screen text is generic.
