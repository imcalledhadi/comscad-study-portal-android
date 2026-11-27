package com.comscad.portal

import android.app.Application
import com.comscad.portal.data.Portal
import com.comscad.portal.data.Prefs
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class PortalApp : Application() {
    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = Prefs(this)
        FirebaseApp.initializeApp(this)
        // Silently sign in anonymously so requests have an authenticated token
        runCatching {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser == null) {
                auth.signInAnonymously()
            }
        }
        Portal.init(this)
    }

    companion object {
        lateinit var instance: PortalApp
            private set
    }
}
