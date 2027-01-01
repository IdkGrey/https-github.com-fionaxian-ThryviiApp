package com.thryvii.app

/** App-wide switches. Change a value here, then rebuild and run the app. */
object AppConfig {

    /**
     * true  = real accounts: login, profile, coins, garden, journal and quests are saved in
     *         Firebase. Needs internet to log in.
     * false = offline testing: everything is saved on this phone only, and any valid email with
     *         any password of 6+ characters works. Never release the app this way.
     */
    const val USE_FIREBASE = true
}
