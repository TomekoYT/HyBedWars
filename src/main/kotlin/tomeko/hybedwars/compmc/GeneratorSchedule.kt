package tomeko.hybedwars.compmc

/**
 * Diamond and middle emerald generator timings, as written in CompMC's generators.md (2026-12-10).
 * All times are match clock seconds. Change the numbers here if the server changes them.
 */
class GeneratorSchedule private constructor(gen: Gen, solo: Boolean, endgame: Boolean) {
    enum class Gen { DIAMOND, EMERALD }

    private val tierStarts =
        if (gen == Gen.DIAMOND) intArrayOf(0, 360, 1080) else intArrayOf(0, 720, 1440)

    private val drops: IntArray

    init {
        val intervals = when {
            gen == Gen.DIAMOND -> intArrayOf(30, 23, 12)
            solo -> intArrayOf(65, 50, 35)
            else -> intArrayOf(55, 40, 27)
        }

        val times = ArrayList<Int>()
        var start = 0
        var due = when {
            gen == Gen.DIAMOND -> 30
            solo -> 95
            else -> 35
        }
        if (endgame) {
            // Starts straight at tier III, with no drop at the start
            start = ENDGAME_START
            due = start + intervals[2]
        } else if (gen == Gen.DIAMOND) {
            times.add(0)
        } else if (solo) {
            times.add(30) // extra emerald, does not touch the countdown
        }

        for (second in start + 1..HORIZON) {
            val tier = tierAt(second)
            val upgrade = !endgame && tier > 1 && tierStarts[tier - 1] == second
            if (upgrade || second == due) {
                times.add(second)
                due = second + intervals[tier - 1]
            }
        }
        drops = times.sorted().toIntArray()
    }

    /** Current tier, 1 to 3. */
    fun tierAt(clock: Int): Int = tierStarts.count { clock >= it }.coerceAtLeast(1)

    /** Seconds until the next drop, never 0 (like the holograms). -1 past the horizon. */
    fun secondsUntilDrop(clock: Int): Int = drops.firstOrNull { it > clock }?.let { it - clock } ?: -1

    /** Items one generator has dropped by this time, if it never reached its cap. */
    fun droppedBy(clock: Int): Int = drops.count { it <= clock }

    companion object {
        const val BED_GONE = 1800
        private const val ENDGAME_START = 1770
        private const val HORIZON = 4 * 60 * 60

        private val cache = HashMap<Triple<Gen, Boolean, Boolean>, GeneratorSchedule>()

        @Synchronized
        fun of(gen: Gen, solo: Boolean, endgame: Boolean): GeneratorSchedule =
            cache.getOrPut(Triple(gen, solo, endgame)) { GeneratorSchedule(gen, solo, endgame) }
    }
}
