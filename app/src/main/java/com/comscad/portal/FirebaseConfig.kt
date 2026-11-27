package com.comscad.portal

import com.google.firebase.FirebaseApp

object FirebaseConfig {
    /** Same admin passkey for the admin portal. */
    const val ADMIN_PASSKEY = "notsoeasypass"

    val isConfigured: Boolean
        get() = try {
            val app = FirebaseApp.getInstance()
            val key = app.options.apiKey
            key.isNotBlank() && !key.contains("DummyKey")
        } catch (_: Exception) {
            false
        }
}

