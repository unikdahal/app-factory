package dev.factory.core

/**
 * Decides whether a full-screen ad may show after a finished task.
 * Stricter than AdMob's limit of one interstitial per two user actions.
 */
class AdPacing(
    private val minSession: Int = 3,
    private val minTasks: Int = 3,
    private val minGapMillis: Long = 3 * 60_000L,
) {
    private var tasksSinceAd = 0
    private var lastShownAt: Long? = null

    /** Call when the user finishes a real task, never on launch, exit or back. */
    fun onTaskFinished() {
        tasksSinceAd++
    }

    fun mayShow(session: Int, nowMillis: Long): Boolean {
        if (session < minSession || tasksSinceAd < minTasks) return false
        val last = lastShownAt ?: return true
        return nowMillis - last >= minGapMillis
    }

    fun onShown(nowMillis: Long) {
        tasksSinceAd = 0
        lastShownAt = nowMillis
    }
}
