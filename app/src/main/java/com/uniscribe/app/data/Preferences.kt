package com.uniscribe.app.data

import android.content.Context
import androidx.core.content.edit

/** First-run flags (kept in SharedPreferences; not synced anywhere). */
interface UserPreferences {
    var disclosureAccepted: Boolean
}

class SharedUserPreferences(context: Context) : UserPreferences {
    private val prefs = context.applicationContext.getSharedPreferences("uniscribe_prefs", Context.MODE_PRIVATE)

    override var disclosureAccepted: Boolean
        get() = prefs.getBoolean(KEY_DISCLOSURE, false)
        set(value) = prefs.edit { putBoolean(KEY_DISCLOSURE, value) }

    private companion object {
        const val KEY_DISCLOSURE = "ai_disclosure_accepted"
    }
}
