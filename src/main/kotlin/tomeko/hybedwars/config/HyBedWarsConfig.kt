package tomeko.hybedwars.config

import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.*
//? if 1.8.9
import tomeko.hybedwars.restylers.ColoredBeds
import tomeko.hybedwars.utils.Constants
import tomeko.hybedwars.utils.NotifySounds

object HyBedWarsConfig : Config(
    "${Constants.MOD_ID}.json",
    Constants.MOD_ICON,
    Constants.MOD_NAME,
    Category.HYPIXEL
) {
    val DEPENDENCIES: List<Pair<String, List<String>>> = listOf(
        "blockNotify" to listOf("blockNumber", "blockNotifySound"),
        "teammateArrows" to listOf("teammateArrowsThroughWalls", "teammateArrowSize", "teammateArrowCustomColor"),
        "teammateArrowCustomColor" to listOf("teammateArrowColor"),
        "teammateDeathSound" to listOf("teammateDeathSoundType"),
    )

    fun register() {
        preload()
        for ([condition, dependencies] in DEPENDENCIES) {
            for (dependency in dependencies) {
                addDependency(dependency, condition)
            }
        }

        //? if 1.8.9 {
        addDependency("spawnCounterMode", "spawnCounter")
        for (slider in listOf("teammateHotbarsX", "teammateHotbarsY", "teammateHotbarsSize")) {
            addDependency(slider, "teammateHotbars")
        }
        //?}

        //? if 1.8.9
        addCallback("coloredBeds") { ColoredBeds.reloadRenderers() }
        addCallback("blockNotifySound") { NotifySounds.play(blockNotifySound, survivalOnly = false) }
        addCallback("teammateDeathSoundType") { NotifySounds.play(teammateDeathSoundType, survivalOnly = false) }
    }

    @MasterToggle
    var enabled: Boolean = true


    private const val CATEGORY_TEAMMATES = "Teammates"

    private const val SUBCATEGORY_TEAMMATE_ARROWS = "Teammate Arrows"

    @Switch(
        title =
            "Teammate Arrows",
        description = "Show an arrow in your team's color above your teammates' heads.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrows = true

    @Checkbox(
        title =
            "Show Through Walls",
        description = "Keep the arrows visible when your teammates are behind blocks.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowsThroughWalls = true

    @Slider(
        title =
            "Arrow Size (%)",
        description = "How big the arrows above your teammates are.",
        min = 50f, max = 200f,
        step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowSize = 100

    @Checkbox(
        title =
            "Custom Arrow Color",
        description = "Use your own color for the arrows instead of your team's color.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowCustomColor = false

    @Color(
        title = "Arrow Color",
        description = "The color of the arrows when Custom Arrow Color is enabled.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowColor = PolyColor(0xFF55FF55.toInt(), false, 0f)


    private const val SUBCATEGORY_DEATH_SOUND = "Death Sound"

    @Switch(
        title =
            "Teammate Death Sound",
        description = "Plays a sound when a teammate dies in Hypixel BedWars.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_DEATH_SOUND
    )
    var teammateDeathSound = false

    @Dropdown(
        title =
            "Teammate Death Sound Type",
        description = "Choose what sound to play when a teammate dies.",
        options = ["Hypixel Ding", "Golem Hit", "Blaze Hit", "Anvil Land", "Horse Death", "Ghast Scream", "Guardian Floop", "Cat Meow", "Dog Bark"],
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_DEATH_SOUND
    )
    var teammateDeathSoundType = 1


    //? if 1.8.9 {
    private const val SUBCATEGORY_HOTBARS = "Teammate Hotbars (CompMC only)"

    @Switch(
        title = "Teammate Hotbars",
        description = "Show your teammates' hotbars.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_HOTBARS
    )
    var teammateHotbars = true

    @Slider(
        title = "Horizontal Position (%)",
        min = 0f, max = 100f, step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_HOTBARS
    )
    var teammateHotbarsX = 0

    @Slider(
        title = "Vertical Position (%)",
        min = 0f, max = 100f, step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_HOTBARS
    )
    var teammateHotbarsY = 60

    @Slider(
        title = "Size (%)",
        min = 50f, max = 150f, step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_HOTBARS
    )
    var teammateHotbarsSize = 75
    //?}


    private const val CATEGORY_RESOURCES = "Resources"

    private const val SUBCATEGORY_SHOP = "Shop"

    @Switch(
        title =
            "Use Middle Click in Shop",
        description = "Replace left click with middle click in the BedWars item shop",
        category = CATEGORY_RESOURCES,
        subcategory = SUBCATEGORY_SHOP
    )
    var middleClickInBedwarsShop = true


    //? if 1.8.9 {
    private const val SUBCATEGORY_COUNTER = "Spawn Counter (CompMC only)"

    @Switch(
        title = "Scoreboard Diamond & Emerald Counter",
        description = "Add a line under the scoreboard with how many diamonds and emeralds have spawned.",
        category = CATEGORY_RESOURCES,
        subcategory = SUBCATEGORY_COUNTER
    )
    var spawnCounter = true

    @Dropdown(
        title = "Counted",
        description = "All generators: what really dropped on the whole map. Per generator: what one has dropped if never full.",
        options = ["All Generators", "Per Generator"],
        category = CATEGORY_RESOURCES,
        subcategory = SUBCATEGORY_COUNTER
    )
    var spawnCounterMode = 0
    //?}


    private const val CATEGORY_LOCATION = "Location"

    private const val SUBCATEGORY_BLOCK_NOTIFIER = "Block Notifier"

    @Switch(
        title =
            "Notify When Blocks Run Out",
        description = "Play a sound when your blocks are running out.",
        category = CATEGORY_LOCATION,
        subcategory = SUBCATEGORY_BLOCK_NOTIFIER
    )
    var blockNotify = false

    @Slider(
        title =
            "Warn At (Blocks Left)",
        description = "Play the sound when the blocks in your hand drop to this number or less.",
        min = 4f, max = 20f,
        step = 1f,
        category = CATEGORY_LOCATION,
        subcategory = SUBCATEGORY_BLOCK_NOTIFIER
    )
    var blockNumber = 10

    @Dropdown(
        title =
            "Block Notify Sound",
        description = "Choose what sound to play.",
        options = ["Hypixel Ding", "Golem Hit", "Blaze Hit", "Anvil Land", "Horse Death", "Ghast Scream", "Guardian Floop", "Cat Meow", "Dog Bark"],
        category = CATEGORY_LOCATION,
        subcategory = SUBCATEGORY_BLOCK_NOTIFIER
    )
    var blockNotifySound = 0


    private const val CATEGORY_POTION_EFFECTS = "Potion Effects"

    private const val SUBCATEGORY_MINING_FATIGUE = "Mining Fatigue"

    @Switch(
        title =
            "Notify Mining Fatigue",
        description = "Send a notification when you get mining fatigue.",
        category = CATEGORY_POTION_EFFECTS,
        subcategory = SUBCATEGORY_MINING_FATIGUE
    )
    var notifyMiningFatigue = true


    private const val CATEGORY_RESTYLERS = "Restylers"

    private const val SUBCATEGORY_HEIGHT_OVERLAY = "Height Overlay"

    @Switch(
        title =
            "Height Overlay",
        description = "Darken blocks on height limit in Hypixel BedWars",
        category = CATEGORY_RESTYLERS,
        subcategory = SUBCATEGORY_HEIGHT_OVERLAY
    )
    var heightOverlay = true

    @Slider(
        title =
            "Opacity (%)",
        description = "How dark the blocks at the height limit are in Hypixel BedWars",
        min = 0f, max = 100f,
        step = 1f,
        category = CATEGORY_RESTYLERS,
        subcategory = SUBCATEGORY_HEIGHT_OVERLAY
    )
    var heightOverlayOpacity = 67


    //? if 1.8.9
    private const val SUBCATEGORY_COLORED_BEDS = "Colored Beds"

    //? if ornithe {
    @Switch(
        title = "Colored Beds",
        description = "Make beds a different color depending on the team they are on.",
        category = CATEGORY_RESTYLERS,
        subcategory = SUBCATEGORY_COLORED_BEDS
    )
    var coloredBeds = true
    //?}


    private const val SUBCATEGORY_HEARTS = "Hardcore Hearts"

    @Switch(
        title =
            "Hardcore Hearts When Bed Is Broken",
        description = "Show hardcore hearts after your bed is destroyed in Hypixel BedWars, as a reminder that you won't respawn.",
        category = CATEGORY_RESTYLERS,
        subcategory = SUBCATEGORY_HEARTS
    )
    var hardcoreHearts = true


    private const val SUBCATEGORY_HIDE_ARMOR = "Hide Armor"

    @Switch(
        title =
            "Hide Armor",
        description = "Hide leather armor in Hypixel BedWars games.",
        category = CATEGORY_RESTYLERS,
        subcategory = SUBCATEGORY_HIDE_ARMOR
    )
    var hideArmor = false


    private const val CATEGORY_DEBUG = "Debug"

    @Info(
        title =
            "Probably should stay disabled",
        category = CATEGORY_DEBUG,
    )
    var debugModeInfo: Nothing? = null

    @Switch(
        title =
            "Debug Mode",
        category = CATEGORY_DEBUG,
    )
    var debugModeEnabled = false
        get() = enabled && field

    @Slider(
        title =
            "Debug Mode Height",
        min = 0f, max = 100f,
        step = 1f,
        category = CATEGORY_DEBUG
    )
    var debugModeHeight = 100
}
