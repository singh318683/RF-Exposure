package com.ikshana.vikiran.ui

/**
 * Welcome is shown on first launch, and again when the info button asks for it.
 * `seen == null` means the saved flag has not been read yet.
 */
fun shouldShowWelcome(seen: Boolean?, replay: Boolean): Boolean? = when {
    seen == null -> null
    replay -> true
    else -> !seen
}
