package com.glasslauncher.data

import android.content.Context

/**
 * Counts uncaught crashes. After a few failed starts the launcher comes up in a
 * stripped down mode, so a repeating crash can never leave the phone without a
 * working home screen.
 */
class CrashTracker(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordCrash(error: Throwable? = null) {
        val editor = prefs.edit()
            .putInt(KEY_CRASHES, prefs.getInt(KEY_CRASHES, 0) + 1)
            .putLong(KEY_LAST_CRASH, System.currentTimeMillis())
        // The reason and the place of the crash are kept, so the launcher can say
        // what went wrong instead of only that something did.
        if (error != null) {
            editor.putString(KEY_REASON, LoadError.describe(error))
            editor.putString(KEY_TRACE, LoadError.trace(error))
        }
        editor.commit()
    }

    /** The reason of the last crash, or an empty text when there was none. */
    fun lastCrashReason(): String = prefs.getString(KEY_REASON, "").orEmpty()

    /** The place of the last crash: the first lines of the stack trace. */
    fun lastCrashTrace(): String = prefs.getString(KEY_TRACE, "").orEmpty()

    /**
     * True when the launcher crashed since it last stayed up. The notice is only
     * worth showing for a crash the user has not seen yet.
     */
    fun hasFreshCrash(): Boolean {
        val crash = prefs.getLong(KEY_LAST_CRASH, 0L)
        val good = prefs.getLong(KEY_LAST_GOOD, 0L)
        return crash > 0L && crash > good
    }

    /** Forgets that a crash was shown, so the notice comes back after a new one. */
    fun clearCrashNotice() {
        prefs.edit().putLong(KEY_LAST_GOOD, System.currentTimeMillis()).commit()
    }

    /** How many crashes have been recorded since the last reset. */
    fun crashCount(): Int = prefs.getInt(KEY_CRASHES, 0)

    /** Wall clock time of the last recorded crash, or 0 when there was none. */
    fun lastCrashAt(): Long = prefs.getLong(KEY_LAST_CRASH, 0L)

    fun clearCrashes() {
        prefs.edit().putInt(KEY_CRASHES, 0).commit()
    }

    /** True when the launcher should start in safe mode. */
    fun shouldStartSafeMode(): Boolean = prefs.getInt(KEY_CRASHES, 0) >= CRASH_LIMIT

    /**
     * A launcher that stayed up for a while is healthy again, so one counted crash
     * is forgiven. Three crashes in a row are a real problem, three crashes spread
     * over months are not.
     */
    fun noteSuccessfulStart() {
        val crashes = prefs.getInt(KEY_CRASHES, 0)
        if (crashes > 0) prefs.edit().putInt(KEY_CRASHES, crashes - 1).commit()
    }

    companion object {
        /** How many failed starts are allowed before safe mode kicks in. */
        const val CRASH_LIMIT = 3
        private const val PREFS_NAME = "glass_launcher_crash"
        private const val KEY_CRASHES = "crash_count"
        private const val KEY_LAST_CRASH = "last_crash"
        private const val KEY_REASON = "last_crash_reason"
        private const val KEY_TRACE = "last_crash_trace"
        private const val KEY_LAST_GOOD = "last_good_start"
    }
}
