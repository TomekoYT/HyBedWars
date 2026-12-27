package tomeko.hybedwars.resources

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.client.gui.ScaledResolution
import net.minecraft.scoreboard.ScoreObjective
import net.minecraft.scoreboard.ScorePlayerTeam
import net.minecraft.util.EnumChatFormatting
import tomeko.hybedwars.compmc.GeneratorSchedule
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets

object ScoreboardCounter {
    private const val BACKGROUND = 0x50000000

    private fun line(): String? {
        if (!HyBedWarsConfig.spawnCounter) return null
        val data = LocationPackets.compMCData ?: return null
        if (data.gens == "none") return null

        var diamonds = data.spawnedDiamond
        var emeralds = data.spawnedEmerald
        if (HyBedWarsConfig.spawnCounterMode == 1) {
            val clock = LocationPackets.compMCClock
            val solo = data.gens == "solo"
            diamonds = GeneratorSchedule.of(GeneratorSchedule.Gen.DIAMOND, solo, data.endgame).droppedBy(clock)
            emeralds = GeneratorSchedule.of(GeneratorSchedule.Gen.EMERALD, solo, data.endgame).droppedBy(clock)
        }
        return "§bD: $diamonds §8- §2E: $emeralds"
    }

    fun render(objective: ScoreObjective, resolution: ScaledResolution) {
        val text = line() ?: return
        val font = Minecraft.getMinecraft().fontRendererObj
        val scoreboard = objective.scoreboard

        val scores = scoreboard.getSortedScores(objective)
            .filter { it.playerName != null && !it.playerName.startsWith("#") }
            .let { if (it.size > 15) it.drop(it.size - 15) else it }

        var width = font.getStringWidth(objective.displayName)
        for (score in scores) {
            val team = scoreboard.getPlayersTeam(score.playerName)
            val row = ScorePlayerTeam.formatPlayerName(team, score.playerName) + ": " + EnumChatFormatting.RED + score.scorePoints
            width = maxOf(width, font.getStringWidth(row))
        }

        val bottom = resolution.scaledHeight / 2 + scores.size * font.FONT_HEIGHT / 3
        val left = resolution.scaledWidth - maxOf(width, font.getStringWidth(text)) - 3
        Gui.drawRect(left - 2, bottom, resolution.scaledWidth - 1, bottom + font.FONT_HEIGHT, BACKGROUND)
        font.drawString(text, left, bottom, 0xFFFFFF)
    }
}
//?}
