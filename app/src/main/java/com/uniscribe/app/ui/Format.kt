package com.uniscribe.app.ui

import androidx.annotation.StringRes
import com.uniscribe.app.R
import com.uniscribe.app.ai.AiErrorKind

const val PRIVACY_POLICY_URL = "https://uniscribe-placeholder.web.app/privacy.html"

/** mm:ss, or h:mm:ss from one hour on. */
fun formatElapsed(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** Message for a failure; null kind means the recorder itself failed. */
@StringRes
fun errorMessageRes(kind: AiErrorKind?): Int = when (kind) {
    null -> R.string.record_failed
    AiErrorKind.NO_NETWORK -> R.string.error_no_network
    AiErrorKind.TIMEOUT -> R.string.error_timeout
    AiErrorKind.QUOTA -> R.string.error_quota
    AiErrorKind.APP_CHECK -> R.string.error_app_check
    AiErrorKind.EMPTY_TRANSCRIPT -> R.string.error_empty
    AiErrorKind.FILE_TOO_LARGE -> R.string.error_too_large
    AiErrorKind.INVALID_RESPONSE -> R.string.error_invalid
    AiErrorKind.UNKNOWN -> R.string.error_unknown
}
