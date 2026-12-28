package tomeko.hybedwars.timers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
//? if 1.8.9 {
import net.minecraft.util.IChatComponent as Component
import tomeko.hybedwars.event.ClientReceiveMessageEvents
import tomeko.hybedwars.event.ClientTickEvents
//?} else {
/*import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.network.chat.Component
*///?}
import net.minecraft.client.Minecraft
import org.polyfrost.compose.composables.NodeSpacer
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.fillWidth
import org.polyfrost.compose.composables.height
import org.polyfrost.compose.layout.PolyAlign
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants
import tomeko.hybedwars.utils.removeFormatting
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.text.get

class SessionTrackerHUD : Hud("${Constants.MOD_ID}_session_tracker.json", "BedWars Session Tracker", Category.INFO) {
    private enum class Seg { HEADING, LABEL, VALUE, SEPARATOR }

    private class Stats(
        var gameKills: Int = 0, var gameFinals: Int = 0, var gameBeds: Int = 0,
        var kills: Int = 0, var deaths: Int = 0,
        var finalKills: Int = 0, var finalDeaths: Int = 0,
        var bedsBroken: Int = 0, var bedsLost: Int = 0,
        var wins: Int = 0, var losses: Int = 0, var winstreak: Int = 0,
        var sessionMs: Long = 0L, var gameMs: Long = 0L, var finishedMs: Long = 0L, var finishedGames: Int = 0
    )

    companion object {
        fun register() {
            ensureRegistered()
            HudManager.register(SessionTrackerHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }

        private const val SUBCATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_STATS = "Stats"
        private const val SUBCATEGORY_FORMATTING = "Formatting"

        private val LINES = listOf(
            "Game Header", "Game Kills", "Game Finals", "Game Beds", "Spacer 1",
            "Session Header", "Kills", "Finals", "Beds", "Wins", "Spacer 2",
            "Winstreak", "Win Rate", "Session Games", "Session Time", "Game Time", "Avg Game Time"
        )

        private val GAME_END = Regex("(?<team>\\w+)\\s+-(\\s+(?:\\[[^]]*]\\s+)?(\\w+)).")
        private val BED_BREAK =
            Regex("^BED DESTRUCTION > (?<team>\\w+) (?:Bed|Square|Star|Heart) .* (?:by|for|to|seeing) (?<player>\\w+)[!.']")
        private val FINAL_KILL = Regex("^(?<killed>\\w+)[' ].* (?<killer>\\w+)[.!'].+FINAL KILL!")
        private val KILL =
            Regex("^(?<killed>\\w+) .*(?:by|for|to|with|from|of|against|fighting) (?<killer>\\w+)(?:[.!]$|')")
        private val SELF_KILL = Regex("^(?<killed>\\w+) (?:fell into|fell to|died\\.)")
        private val PLAYER_CHAT = Regex("^(?:\\[.*?]\\s*)*\\w{3,16}(?::| ») .*$")
        private val TEAM_COLOURS = setOf("Red", "Blue", "Green", "Yellow", "Aqua", "White", "Pink", "Gray")

        private val EXAMPLE = Stats(
            gameKills = 3, gameFinals = 5, gameBeds = 2,
            kills = 12, deaths = 20, finalKills = 24, finalDeaths = 2, bedsBroken = 7, bedsLost = 2,
            wins = 6, losses = 2, winstreak = 3,
            sessionMs = 3_183_000L, gameMs = 718_000L, finishedMs = 3_184_000L, finishedGames = 8
        )

        private var registered = false
        private var live = Stats()
        private var participating = false
        private var gameServer: String? = null
        private var lastTickNanos = System.nanoTime()

        private val inGameSession: Boolean
            get() = LocationPackets.inBedwars && LocationPackets.inGame

        private val playing: Boolean
            get() = participating && inGameSession && LocationPackets.currentServerName == gameServer

        private fun ensureRegistered() {
            if (registered) return
            registered = true

            ClientReceiveMessageEvents.GAME.register(::onGameMessage)
            ClientTickEvents.START_CLIENT_TICK.register { tick() }
        }

        private fun onGameMessage(component: Component, fromActionBar: Boolean) {
            if (fromActionBar) return

            handleMessage(
                //? if 1.8.9 {
                component.unformattedText
                //?} else {
                /*component.string
                *///?}
            )
        }

        private fun ownName(): String? {
            val mc =
                //? if 1.8.9 {
                Minecraft.getMinecraft()
            //?} else {
            /*Minecraft.getInstance()
            *///?}

            //? if 1.8.9 {
            val id = mc.session?.profile?.id
            val entry = mc.netHandler?.playerInfoMap?.firstOrNull { it.gameProfile.id == id }
            return entry?.gameProfile?.name ?: mc.session?.username
            //?} else {
            /*val id = mc.user.profileId
            val entry = mc.connection?.onlinePlayers?.firstOrNull { it.profile.id() == id }
            return entry?.profile?.name() ?: mc.user.name
            *///?}
        }

        private fun tick() {
            val now = System.nanoTime()
            val delta = ((now - lastTickNanos) / 1_000_000L).coerceIn(0L, 1000L)
            lastTickNanos = now

            if (!LocationPackets.inBedwars) return

            if (LocationPackets.onCompMC && LocationPackets.inGame && gameServer != LocationPackets.currentServerName) startGame()

            if (playing) {
                live.sessionMs += delta
                live.gameMs += delta
            }
        }

        private fun finishGame(win: Boolean) {
            if (!participating) return
            participating = false

            if (win) {
                live.wins++
                live.winstreak++
            } else {
                live.losses++
                live.winstreak = 0
            }
            live.finishedGames++
            live.finishedMs += live.gameMs
        }

        private fun MatchResult.group(name: String): String? = groups[name]?.value

        private fun String?.isMe(me: String): Boolean = this != null && equals(me, ignoreCase = true)

        private fun startGame() {
            live.gameKills = 0
            live.gameFinals = 0
            live.gameBeds = 0
            live.gameMs = 0L
            participating = true
            gameServer = LocationPackets.currentServerName
        }

        private fun startIfMissed() {
            if (!participating && gameServer != LocationPackets.currentServerName) startGame()
        }

        private fun isStartMessage(message: String): Boolean =
            (message.contains("Protect your bed and destroy the enemy beds.")
                    || message.contains("Every few seconds brings a new surprise!")) // One Block mode
                    && !message.contains(":")
                    && !message.contains("SHOUT")

        private fun handleMessage(raw: String) {
            if (!inGameSession) return
            val message = raw.removeFormatting().trim()
            if (message.isNotEmpty() && !PLAYER_CHAT.matches(message)) handleLine(message)
        }

        private fun handleLine(message: String) {
            if (isStartMessage(message)) {
                startGame()
                return
            }

            val me = ownName() ?: return

            BED_BREAK.find(message)?.let {
                startIfMissed()
                if (it.group("team") == "Your") live.bedsLost++
                if (it.group("player").isMe(me)) {
                    live.bedsBroken++
                    live.gameBeds++
                }
                return
            }

            if (message.endsWith("FINAL KILL!")) {
                FINAL_KILL.find(message)?.let {
                    startIfMissed()
                    if (it.group("killer").isMe(me)) {
                        live.finalKills++
                        live.gameFinals++
                    }
                    if (it.group("killed").isMe(me)) live.finalDeaths++
                }
                return
            }

            KILL.find(message)?.let {
                startIfMissed()
                if (it.group("killer").isMe(me)) {
                    live.kills++
                    live.gameKills++
                }
                if (it.group("killed").isMe(me)) live.deaths++
                return
            }

            SELF_KILL.find(message)?.let {
                startIfMissed()
                if (it.group("killed").isMe(me)) live.deaths++
                return
            }

            if (participating && GAME_END.findAll(message).any { it.group("team") in TEAM_COLOURS }) {
                finishGame(Regex("\\b${Regex.escape(me)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(message))
            }
        }

        fun resetSession() {
            live = Stats(gameKills = live.gameKills, gameFinals = live.gameFinals, gameBeds = live.gameBeds)
        }

        private fun ratio(good: Int, bad: Int): String =
            BigDecimal(good.toDouble() / (if (bad == 0) 1 else bad)).setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString()

        private fun winRate(wins: Int, losses: Int): String {
            if (wins + losses == 0) return "N/A"
            return String.format(Locale.ROOT, "%.2f", wins * 100.0 / (wins + losses)).trimEnd('0').trimEnd('.') + "%"
        }

        private fun time(ms: Long): String {
            val total = (ms / 1000L).toInt()
            return if (total >= 3600) String.format(
                Locale.ROOT,
                "%d:%02d:%02d",
                total / 3600,
                total % 3600 / 60,
                total % 60
            )
            else String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60)
        }
    }

    @Button(
        title = "Reset Session",
        description = "Clear the kills, finals, beds, wins, losses and timers tracked this session.",
        text = "Reset",
        subcategory = SUBCATEGORY_GENERAL
    )
    fun resetButton() {
        resetSession()
    }

    @Switch(
        title = "Show In BedWars Lobby",
        description = "Also show the tracker while in a BedWars lobby, not only in games.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showInLobby = true

    @Switch(
        title = "Show Title",
        description = "Show Session Tracker HUD title",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showTitle = true

    @DraggableList(
        title = "Line Order",
        description = "Drag the lines into the order they're listed in. Spacers are the blank lines between groups.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var lineOrder: Array<String> = LINES.toTypedArray()

    @Switch(
        title = "Show Game Stats",
        description = "Show your stats in your current game.",
        subcategory = SUBCATEGORY_STATS
    )
    var showGameStats = true

    @Switch(
        title = "Show Session Stats",
        description = "Show overall session stats.",
        subcategory = SUBCATEGORY_STATS
    )
    var showSessionStats = true

    @Switch(
        title = "Show Winstreak",
        description = "Show your current winstreak.",
        subcategory = SUBCATEGORY_STATS
    )
    var showWinstreak = true

    @Switch(
        title = "Show Win Rate",
        description = "Show your win rate.",
        subcategory = SUBCATEGORY_STATS
    )
    var showWinRate = true

    @Switch(
        title = "Show Session Games",
        description = "Show how many games you've played in this session.",
        subcategory = SUBCATEGORY_STATS
    )
    var showSessionGames = true

    @Switch(
        title = "Show Session Time",
        description = "Show the duration of your entire session.",
        subcategory = SUBCATEGORY_STATS
    )
    var showSessionTime = true

    @Switch(
        title = "Show Game Time",
        description = "Show the duration of your current game.",
        subcategory = SUBCATEGORY_STATS
    )
    var showGameTime = true

    @Switch(
        title = "Show Average Game Time",
        description = "Show the average duration of your games.",
        subcategory = SUBCATEGORY_STATS
    )
    var showAverageTime = true

    @Color(
        title = "Heading Color",
        description = "Color for the Game and Session headings.",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var headingColor: PolyColor = PolyColor(0xFFFFFF55.toInt())

    @Color(
        title = "Label Color",
        description = "Color for labels like Kills and WLR.",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var labelColor: PolyColor = PolyColor(0xFFFFFFFF.toInt())

    @Color(
        title = "Value Color",
        description = "Color for the numbers.",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var valueColor: PolyColor = PolyColor(0xFF55FF55.toInt())

    @Color(
        title = "Separator Color",
        description = "Color for the / between two stats.",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var separatorColor: PolyColor = PolyColor(0xFFAAAAAA.toInt())

    private val visible: Boolean
        get() = HyBedWarsConfig.debugModeEnabled || (LocationPackets.inBedwars && (LocationPackets.inGame || showInLobby))

    private fun buildLines(example: Boolean): List<List<Pair<Seg, String>>> {
        if (!example && !visible) return emptyList()

        val s = if (example) EXAMPLE else live

        fun heading(text: String) = listOf(Seg.HEADING to text)
        fun row(label: String, value: Any, label2: String? = null, value2: String? = null) =
            buildList {
                add(Seg.LABEL to "$label:")
                add(Seg.VALUE to value.toString())
                if (label2 != null && value2 != null) {
                    add(Seg.SEPARATOR to "/")
                    add(Seg.LABEL to "$label2:")
                    add(Seg.VALUE to value2)
                }
            }

        val byKey = mapOf(
            "Game Header" to heading("Game"),
            "Game Kills" to row("Kills", s.gameKills),
            "Game Finals" to row("Finals", s.gameFinals),
            "Game Beds" to row("Beds", s.gameBeds),
            "Spacer 1" to emptyList(),
            "Session Header" to heading("Session"),
            "Kills" to row("Kills", s.kills, "KDR", ratio(s.kills, s.deaths)),
            "Finals" to row("Finals", s.finalKills, "FKDR", ratio(s.finalKills, s.finalDeaths)),
            "Beds" to row("Beds", s.bedsBroken, "BBLR", ratio(s.bedsBroken, s.bedsLost)),
            "Wins" to row("Wins", s.wins, "WLR", ratio(s.wins, s.losses)),
            "Spacer 2" to emptyList(),
            "Winstreak" to row("Winstreak", s.winstreak),
            "Win Rate" to row("Win Rate", winRate(s.wins, s.losses)),
            "Session Games" to row("Session Games", s.wins + s.losses),
            "Session Time" to row("Session Time", time(s.sessionMs)),
            "Game Time" to row("Game Time", time(s.gameMs)),
            "Avg Game Time" to row(
                "AVG Game Time",
                time(if (s.finishedGames > 0) s.finishedMs / s.finishedGames else 0L)
            )
        )

        val hidden = buildSet {
            if (!showGameStats) {
                add("Game Header")
                add("Game Kills")
                add("Game Finals")
                add("Game Beds")
            }
            if (!showSessionStats) {
                add("Session Header")
                add("Kills")
                add("Finals")
                add("Beds")
                add("Wins")
            }
            if (!showWinstreak) add("Winstreak")
            if (!showWinRate) add("Win Rate")
            if (!showSessionGames) add("Session Games")
            if (!showSessionTime) add("Session Time")
            if (!showGameTime) add("Game Time")
            if (!showAverageTime) add("Avg Game Time")
        }

        val order = lineOrder.filter { it in byKey }.distinct()
        val shown = (order + LINES.filter { it !in order }).filter { it !in hidden }.mapNotNull { byKey[it] }

        return buildList {
            for (line in shown) {
                if (line.isEmpty() && (isEmpty() || last().isEmpty())) continue
                add(line)
            }
            if (lastOrNull()?.isEmpty() == true) removeAt(lastIndex)
        }
    }

    private var linesState: MutableState<List<List<Pair<Seg, String>>>> = mutableStateOf(buildLines(true))
    private var titleState: MutableState<Boolean> = mutableStateOf(showTitle)

    init {
        ensureRegistered()
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "Kills, finals, beds, wins and timers for this BedWars session."

    override fun update(): Boolean {
        linesState.value = buildLines(!isReal || (HudManager.isEditing && !visible))
        titleState.value = showTitle
        return true
    }

    override fun updateFrequency(): Long = 200_000_000L

    override fun hasBackground(): Boolean =
        (visible || HudManager.isEditing || !isReal) && (linesState.value.isNotEmpty() || titleState.value)

    @Composable
    override fun Content() {
        val lines = linesState.value
        val titleVisible = titleState.value

        if (!visible && !HudManager.isEditing && isReal) return
        if (lines.isEmpty() && !titleVisible) return

        val scale = textScale
        val shadow = showShadow
        val lineHeight = McFontQueue.measureTextHeight(scale)
        val spaceWidth = McFontQueue.measureTextWidth(" ", scale)

        val contentWidth = lines
            .filter { it.isNotEmpty() }
            .maxOfOrNull { line ->
                line.fold(0f) { width, [seg, text] ->
                    val renderedText = if (seg == Seg.HEADING) "§l$text" else text
                    width + McFontQueue.measureTextWidth(renderedText, scale)
                } + spaceWidth * (line.size - 1)
            } ?: 0f

        val titleWidth = McFontQueue.measureTextWidth("§lBed", scale) + McFontQueue.measureTextWidth("§lWars", scale)
        val titleSideSpace = ((contentWidth - titleWidth) / 2f).coerceAtLeast(0f)

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            NodeColumn(gap = 0f) {
                if (titleVisible) {
                    NodeRow(gap = 0f) {
                        NodeSpacer(width = titleSideSpace)

                        NodeMcText("§lBed", color = PolyColor(0xFFFFFFFF.toInt()), shadow = shadow, scale = scale)
                        NodeMcText("§lWars", color = PolyColor(0xFFFF5555.toInt()), shadow = shadow, scale = scale)

                        NodeSpacer(width = titleSideSpace)
                    }

                    NodeBox(modifier = PolyModifier.size(1f, lineHeight)) {}
                }

                for (line in lines) {
                    if (line.isEmpty()) {
                        NodeBox(modifier = PolyModifier.size(1f, lineHeight)) {}
                        continue
                    }

                    NodeRow(gap = spaceWidth) {
                        for ([seg, text] in line) {
                            when (seg) {
                                Seg.HEADING -> NodeMcText(
                                    "§l$text",
                                    color = headingColor,
                                    shadow = shadow,
                                    scale = scale
                                )

                                Seg.LABEL -> NodeMcText(text, color = labelColor, shadow = shadow, scale = scale)
                                Seg.VALUE -> NodeMcText(text, color = valueColor, shadow = shadow, scale = scale)
                                Seg.SEPARATOR -> NodeMcText(
                                    text,
                                    color = separatorColor,
                                    shadow = shadow,
                                    scale = scale
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as SessionTrackerHUD).also {
        it.linesState = mutableStateOf(linesState.value)
        it.lineOrder = lineOrder.copyOf()
    }
}
