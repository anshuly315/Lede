# Cloud backup: one-time setup

Lede's automatic backups can also go to **Google Drive, OneDrive, Dropbox and Nextcloud (or any
WebDAV server)**. The rows are in *Settings → Feeds & sync → Online copy*. Each automatic backup
(and *Back up now*) is sent to every service that is turned on, and the same number of copies is
kept there as in the folder.

Nextcloud needs nothing beyond your own server login. The other three need an app registration,
made once by the app's owner on each company's developer site. All three are free, and none of them
reviews an app that only its owner uses. Until a registration is made, that service's row says
*Needs a free app key first*.

The values below are public IDs, not secrets: Lede signs in with PKCE, so no secret goes in the app.

---

## Nextcloud / WebDAV (no setup)

On the phone: tap **Nextcloud**, then enter:

- **Server address**: your Nextcloud's address, such as `https://cloud.example.com`. Lede adds the
  WebDAV path (`/remote.php/dav/files/<user>`) itself. For another WebDAV service (Koofr, a NAS, …)
  paste its full WebDAV address. Any address containing `remote.php`, `dav` or `webdav` is used as is.
- **User name**.
- **App password**: in Nextcloud, go to *Settings → Security → Devices & sessions → Create new app
  password*. Use this instead of your main password.

Lede checks the login, makes a `Lede` folder and saves the details.

---

## Dropbox (about 10 minutes)

1. Go to <https://www.dropbox.com/developers/apps> and tap **Create app**.
2. Choose **Scoped access**, then **App folder**. Lede then sees only its own folder, `Apps/<name>`.
3. Give it a name. It must be unique across Dropbox, for example `Lede-Anshul`. The folder gets this name.
4. On the **Permissions** tab, tick `files.content.write` and `files.content.read`
   (`account_info.read` is already ticked). Tap **Submit**.
5. On the **Settings** tab:
   - Under **OAuth 2 → Redirect URIs**, add `lede.cloud://dropbox`.
   - Set **Allow public clients (Implicit Grant & PKCE)** to *Allow*.
   - Copy the **App key**.
6. Put the key in `app/src/main/java/me/ash/reader/brief/backup/cloud/CloudKeys.kt`
   (`DROPBOX_APP_KEY`), or send it to Claude to add.

The app can stay in *Development* status. That covers personal use, so nothing needs to be submitted to Dropbox.

---

## OneDrive (about 15 minutes)

Microsoft no longer lets a personal account register an app on its own. The registration has to
live in a Microsoft Entra *directory*. The free way to get one is a free Azure account
(<https://azure.microsoft.com/free>). Microsoft may ask for a card to check your identity, but this
needs no paid service. If you already have a work or Microsoft 365 developer directory, use that.

1. Go to <https://entra.microsoft.com>, then **Applications → App registrations → New registration**.
2. **Name**: `Lede`.
3. **Supported account types**: *Personal Microsoft accounts only*. If you want work accounts too,
   choose *Accounts in any organizational directory and personal Microsoft accounts*.
4. **Redirect URI**: choose the platform *Public client/native (mobile & desktop)* and enter
   `lede.cloud://onedrive`. Tap **Register**.
5. Copy the **Application (client) ID** from the Overview page.
6. Optional: under **API permissions**, add Microsoft Graph's delegated `Files.ReadWrite.AppFolder`
   and `offline_access` (`User.Read` is already there). Lede asks for them at sign-in anyway.
7. Put the ID in `CloudKeys.kt` (`ONEDRIVE_CLIENT_ID`), or send it to Claude.

Backups go to *Apps → Lede* in OneDrive (Lede's app folder). Lede can't see anything else.

---

## Google Drive (about 20 minutes)

Google needs no key inside the app. It recognises Lede by its **package name** and the **SHA-1
fingerprint of its signing key**. Every Lede build (Android Studio, Nightly, release) is signed with
the same release key, so there is one fingerprint and three package names.

1. **Find the SHA-1.** In Android Studio, open the Gradle panel and run *app → Tasks → android →
   signingReport* (or run `gradlew :app:signingReport`). Copy the `SHA1` line of any variant. They
   are all the same. Another way: `keytool -list -v -keystore <your .jks file>`.
2. Go to <https://console.cloud.google.com>. **Create a project** named `Lede`.
3. Go to **APIs & Services → Library**, search for **Google Drive API**, and tap **Enable**.
4. Go to **Google Auth Platform** (the OAuth consent screen) and tap **Get started**:
   - App name `Lede`, your email as the support email.
   - **Audience**: *External*. Add your own email as the contact.
5. Under **Data access → Add or remove scopes**, add `.../auth/drive.file` (*See, edit, create and
   delete only the specific Google Drive files you use with this app*). Save.
6. Under **Audience**, tap **Publish app** so it moves to *In production*. With only `drive.file`,
   Google doesn't verify the app. You'll see an "unverified app" notice once when signing in; tap
   *Continue*. If you leave it in *Testing*, add yourself as a test user, but Google then drops the
   access every 7 days.
7. Go to **Clients → Create client → Android**, three times, each with the same SHA-1:
   - `com.ay.lede` (release)
   - `com.ay.lede.nightly` (Nightly)
   - `com.ay.lede.dev` (built from Android Studio)

   You don't need to copy anything back into the app.

Backups go to a `Lede backups` folder in Drive. With `drive.file`, Lede only sees the files it made.
To remove Lede's access completely, go to *myaccount.google.com → Security → Your connections to
third-party apps*.

---

## Restoring

Nothing new is needed. Use *Restore from backup* and pick the newest `Lede-backup-….zip` from the
Drive, OneDrive, Dropbox or Nextcloud app in the file picker. You can also download the file first.
