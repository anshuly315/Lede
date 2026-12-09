package me.ash.reader.brief.backup.cloud

/**
 * Lede's app keys for the cloud services that need one (see docs/cloud-backup-setup.md). They are
 * public-client IDs, not secrets (the sign-in uses PKCE), so they can live in the repository.
 * While one is blank, its tile says "Needs setup" and can't be connected.
 * Google Drive needs none here: Google matches the app by package name and signing fingerprint.
 */
internal object CloudKeys {
    /** Dropbox App Console → your app → Settings → App key. */
    const val DROPBOX_APP_KEY = ""

    /** Microsoft Entra admin center → App registrations → your app → Application (client) ID. */
    const val ONEDRIVE_CLIENT_ID = ""
}
