package com.ikshana.vikiran.ui

/**
 * The main screen stays blank of a result until the person asks for one.
 * A check runs for a few seconds, then the zone is shown. Another tap starts again.
 */
enum class ReadingPhase {
    IDLE,
    CHECKING,
    READY,
}

object ReadingFlow {
    /** Long enough for one cell read and a short Bluetooth listen. */
    const val CHECK_WINDOW_MS = 4_000L

    fun onStart(current: ReadingPhase): ReadingPhase = ReadingPhase.CHECKING

    fun onCheckFinished(current: ReadingPhase): ReadingPhase =
        if (current == ReadingPhase.CHECKING) ReadingPhase.READY else current
}
