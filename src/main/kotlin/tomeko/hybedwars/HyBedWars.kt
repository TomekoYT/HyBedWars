package tomeko.hybedwars

//? if ornithe {
import net.ornithemc.osl.entrypoints.api.ModInitializer
//?} else {
/*import net.fabricmc.api.ClientModInitializer
*///?}
import tomeko.hybedwars.commands.*
import tomeko.hybedwars.config.*
import tomeko.hybedwars.location.*
import tomeko.hybedwars.resources.*
import tomeko.hybedwars.restylers.*
import tomeko.hybedwars.timers.*
import tomeko.hybedwars.teammates.*
import tomeko.hybedwars.utils.*

class HyBedWars
//? if ornithe {
    : ModInitializer
//?} elif fabric {
/*: ClientModInitializer
*///?}
{
    override
    fun
    //? if ornithe {
            init(
        //?} else {
        /*onInitializeClient(
    *///?}
    ) {
        Debug.forceLog("Initializing...")
        HyBedWarsCommand.register()

        HyBedWarsConfig.register()

        HeightLimitData.register()
        HeightLimitRenderer.register()

        ResourcesHUD.register()
        UpgradesHUD.register()
        //? if 1.8.9
        DiamondDisplayHUD.register()
        HeightLimitHUD.register()

        LocationPackets.register()

        //? if 1.8.9
        ColoredBeds.register()

        ItemTracker.register()

        BlockNotifier.register()

        TeammateDeathNotifier.register()

        HardcoreHearts.register()

        TeammatesHUD.register()
        TeammateArrows.register()

        SessionTrackerHUD.register()
        TimersHUD.register()

        Debug.forceLog("Initialized!")
    }
}