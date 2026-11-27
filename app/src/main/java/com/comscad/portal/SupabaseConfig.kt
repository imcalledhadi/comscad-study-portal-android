package com.comscad.portal

/**
 * ============================================================
 *  PASTE YOUR SUPABASE DETAILS HERE
 *  Use the SAME values as the website's .env file:
 *    SUPABASE_URL      = VITE_SUPABASE_URL       (https://xxxx.supabase.co)
 *    SUPABASE_ANON_KEY = VITE_SUPABASE_ANON_KEY  (anon / publishable key)
 *  Found in Supabase ▸ Project Settings ▸ API (or the "Connect" button).
 *  NEVER put the service_role / secret key here.
 * ============================================================
 */
object SupabaseConfig {
    const val SUPABASE_URL = "https://your-supabase-url.supabase.co"
    const val SUPABASE_ANON_KEY = "your-supabase-anon-key"

    /** Storage bucket used by the website (see supabase_schema.sql). */
    const val STORAGE_BUCKET = "comsats-resources"

    /** Same admin passkey as the website's AdminPage.jsx. Change both if you change it. */
    const val ADMIN_PASSKEY = "notsoeasypass"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("https://") &&
            !SUPABASE_URL.contains("your-supabase-url") &&
            !SUPABASE_ANON_KEY.contains("your-supabase-anon-key") &&
            SUPABASE_ANON_KEY.isNotBlank()

    val baseUrl: String get() = SUPABASE_URL.trimEnd('/') + "/"
}
