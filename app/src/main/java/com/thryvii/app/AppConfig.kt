package com.thryvii.app

/** App-wide switches. Change a value here, then rebuild and run the app. */
object AppConfig {

    /**
     * true  = real accounts: login and profile are saved in Firebase (needs internet to log in).
     * false = offline testing: login and profile are saved on this phone only, and any valid
     *         email with any password of 6+ characters works. Never release the app this way.
     */
    const val USE_FIREBASE_LOGIN = true
}
