package tomeko.hybedwars.compmc

import java.util.Locale

/** Small lookups for names the server sends or uses. */
object CompMCNames {
    private val HOSTS = listOf("compmc.net", "rbw.overlag.link")

    /** Whether a server list address (with or without port or subdomain) is CompMC. */
    fun isCompMC(address: String?): Boolean {
        if (address == null) return false
        val host = address.trim().lowercase(Locale.ROOT).substringBeforeLast(':').trimEnd('.')
        return HOSTS.any { host == it || host.endsWith(".$it") }
    }

    /** The chat colour code of a channel team name. */
    fun colorCode(team: String?): Char =
        when (team) {
            "RED" -> 'c'
            "BLUE" -> '9'
            "GREEN" -> 'a'
            "YELLOW" -> 'e'
            "AQUA" -> 'b'
            "PINK" -> 'd'
            "GRAY" -> '8'
            else -> 'f'
        }

    class Upgrades {
        var sharpness = 0
        var protection = 0
        var maniacMiner = 0
        var cushionedBoots = 0
        var forge = 0
        var healPool = false
        val other = ArrayList<String>()
    }

    /** Reads the channel's upgrade names, e.g. "Protection IV" or "Gold Forge". */
    fun upgrades(names: List<String>): Upgrades {
        val result = Upgrades()
        for (name in names) {
            val lower = name.lowercase(Locale.ROOT)
            when {
                lower.startsWith("sharpness") -> result.sharpness = level(name)
                lower.startsWith("protection") -> result.protection = level(name)
                lower.startsWith("maniac miner") -> result.maniacMiner = level(name)
                lower.startsWith("cushioned boots") -> result.cushionedBoots = level(name)
                lower == "heal pool" -> result.healPool = true
                lower == "iron forge" -> result.forge = maxOf(result.forge, 1)
                lower == "gold forge" -> result.forge = maxOf(result.forge, 2)
                lower == "emerald forge" -> result.forge = maxOf(result.forge, 3)
                lower == "molten forge" -> result.forge = 4
                else -> result.other.add(name)
            }
        }
        return result
    }

    private fun level(name: String): Int =
        when (name.substringAfterLast(' ')) {
            "II" -> 2
            "III" -> 3
            "IV" -> 4
            else -> 1
        }
}
