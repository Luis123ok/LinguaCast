package io.github.luis123ok.linguacast.session

/**
 * Settings for online meetings, which travel through Supabase Realtime "broadcast" channels.
 *
 * The URL and the *publishable* (anon) key are meant to be shipped inside client apps: they only allow
 * joining Realtime channels, and this project stores no data in Supabase. To use your own project, create
 * a free one at https://supabase.com and paste its values here (Project Settings → API).
 */
object RelayConfig {
    const val SUPABASE_URL: String = "https://lpesrtirfakawptzbybz.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY: String = "sb_publishable__GMBmDVaNV5PdnMK--XvyA_rV0xZEQ3"

    /** Public address of the Web app, used to build links people can open to join a meeting. */
    const val WEB_APP_URL: String = "https://luis123ok.github.io/LinguaCast/"

    val isConfigured: Boolean get() = SUPABASE_URL.isNotBlank() && SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    fun shareLink(roomCode: String): String = "$WEB_APP_URL?room=${RoomCode.normalize(roomCode)}"

    internal fun webSocketUrl(): String {
        val base = SUPABASE_URL.trim().trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$base/realtime/v1/websocket?apikey=$SUPABASE_PUBLISHABLE_KEY&vsn=1.0.0"
    }
}
