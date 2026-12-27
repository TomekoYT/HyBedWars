package tomeko.hybedwars.compmc

import kotlin.math.abs

/**
 * What we know about the current match, built from channel messages.
 * "Live" means we are alive and receiving team data. "In match" lasts from the first team message until
 * we change server, so it still holds after being eliminated.
 */
class MatchState {
    private var data: TeamMessage? = null
    private var live = false
    private var matchId = 0
    private var anchorClock = 0
    private var anchorMillis = 0L
    private var lastMessageMillis = 0L
    private var lastTeam: String? = null

    @get:Synchronized
    var isInMatch = false
        private set

    @Synchronized
    fun accept(message: TeamMessage, nowMillis: Long) {
        if (message.clear) {
            live = false
            data = null
            return
        }

        val sameMatch = lastTeam == message.team && abs(message.clock - clockAt(nowMillis)) <= SAME_MATCH_SECONDS
        if (!sameMatch) matchId++

        // A repeat of an unchanged state may carry an old clock, so it never moves our clock backwards
        val changed = data?.content != message.content
        if (!sameMatch || changed || message.clock >= clockAt(nowMillis)) {
            anchorClock = message.clock
            anchorMillis = nowMillis
        }

        data = message
        lastTeam = message.team
        lastMessageMillis = nowMillis
        live = true
        isInMatch = true
    }

    /** We joined another server or world. The clock is kept so a rejoin is recognised as the same match. */
    @Synchronized
    fun leftWorld() {
        live = false
        isInMatch = false
        data = null
    }

    @Synchronized
    fun isLive(nowMillis: Long): Boolean = live && nowMillis - lastMessageMillis <= STALE_MILLIS

    @Synchronized
    fun matchId(): Int = matchId

    @Synchronized
    fun clockAt(nowMillis: Long): Int = anchorClock + ((nowMillis - anchorMillis) / 1000L).toInt()

    /** The latest team message, or null when not live. */
    @Synchronized
    fun data(nowMillis: Long): TeamMessage? = if (isLive(nowMillis)) data else null

    /** Your team's colour, still known after elimination. */
    @Synchronized
    fun team(): String? = if (isInMatch) lastTeam else null

    companion object {
        /** The server repeats its state every 10 seconds, so this long without a message means it stopped. */
        internal const val STALE_MILLIS = 25_000L
        private const val SAME_MATCH_SECONDS = 15
    }
}
