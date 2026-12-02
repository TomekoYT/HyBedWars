package tomeko.hybedwars.location

import net.hypixel.data.type.ServerType
import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.clientbound.ClientboundHelloPacket
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket
//? if forge {
/*import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.FMLCommonHandler
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent
import net.minecraftforge.fml.common.network.FMLNetworkEvent
*///?} elif ornithe {
import net.ornithemc.osl.networking.api.client.ClientConnectionEvents
//?} else {
/*import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
*///?}
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.utils.Debug

object HypixelPackets {
    var onHypixel = false
        //? if !forge
        get() = HyBedWarsConfig.enabled && field
        private set

    var currentServerName: String? = null
        private set

    var currentServerType: ServerType? = null
        private set

    var inGame = false
        private set

    var inLobby = false
        private set

    var inBedwars = false
        //? if !forge
        get() = HyBedWarsConfig.enabled && field
        private set

    var currentMode: String? = null
        private set

    var currentMapName: String? = null
        private set

    fun register() {
        HypixelModAPI.getInstance().createHandler(ClientboundHelloPacket::class.java, { onHypixel = true })
        //? if forge {
        /*MinecraftForge.EVENT_BUS.register(this)
        *///?} elif ornithe {
        ClientConnectionEvents.DISCONNECT.register { disableHypixel() }
        //?} else {
        /*ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> disableHypixel() }
        *///?}
        HypixelModAPI.getInstance().createHandler(ClientboundLocationPacket::class.java, ::onLocationPacket)
        HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)
    }

    //? if forge {
    /*@SubscribeEvent
    *///?}
    fun disableHypixel(
        //? if forge {
        /*event: FMLNetworkEvent.ClientDisconnectionFromServerEvent
        *///?}
    ) {
        onHypixel = false
        disableAll()
    }

    private fun onLocationPacket(packet: ClientboundLocationPacket) {
        Debug.log("onHypixel: $onHypixel")

        if (!packet.serverType.isPresent) {
            disableAll()
            return
        }

        currentServerName = packet.serverName
        currentServerType = packet.serverType.get()
        inGame = !packet.lobbyName.isPresent

        val serverTypeName = packet.serverType.get().name
        Debug.log("serverTypeName: $serverTypeName <")

        inLobby = packet.lobbyName.isPresent

        inBedwars = serverTypeName == "Bed Wars"

        if (!packet.map.isPresent) {
            disableMaps()
        } else {
            currentMapName = packet.map.orElse(null)
            Debug.log("mapName: $currentMapName <")
        }

        if (!packet.mode.isPresent) {
            disableModes()
            return
        }

        val modeName = packet.mode.get()
        currentMode = modeName
        Debug.log("modeName: $modeName <")
    }

    private fun disableAll() {
        currentServerName = null
        disableServerTypes()
        disableMaps()
        disableModes()
    }

    private fun disableServerTypes() {
        currentServerType = null
        inGame = false
        inLobby = false
        inBedwars = false
    }

    private fun disableMaps() {
        currentMapName = null
    }

    private fun disableModes() {
        currentMode = null
    }
}