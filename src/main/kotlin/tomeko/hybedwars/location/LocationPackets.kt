package tomeko.hybedwars.location

import net.hypixel.data.type.ServerType
import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.clientbound.ClientboundHelloPacket
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket
//? if ornithe {
import net.ornithemc.osl.networking.api.client.ClientConnectionEvents
//?} else {
/*import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
*///?}
import tomeko.hybedwars.compmc.CompMCNames
import tomeko.hybedwars.compmc.MatchState
import tomeko.hybedwars.compmc.TeamMessage
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.utils.Debug

object LocationPackets {
    var handlingRespawn = false

    var onHypixel = false
        get() = HyBedWarsConfig.enabled && field
        private set

    var onCompMC = false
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
        get() = HyBedWarsConfig.enabled && field
        private set

    var currentMode: String? = null
        private set

    var currentMapName: String? = null
        private set

    val compMCMatch = MatchState()

    private var compMCJoins = 0

    val compMCData: TeamMessage?
        get() = if (onCompMC) compMCMatch.data(now()) else null

    val compMCClock: Int
        get() = compMCMatch.clockAt(now())

    val showTeamModules: Boolean
        get() = !onCompMC || compMCData != null

    private fun now(): Long = System.nanoTime() / 1_000_000L

    fun onJoinGame(address: String?) {
        onCompMC = CompMCNames.isCompMC(address)
        compMCJoins++
        compMCMatch.leftWorld()
        updateCompMC()
    }

    fun onTeamMessage(message: TeamMessage) {
        compMCMatch.accept(message, now())
        updateCompMC()
    }

    private fun updateCompMC() {
        if (!onCompMC) return

        val inMatch = compMCMatch.isInMatch
        inBedwars = true
        inGame = inMatch
        inLobby = !inMatch
        currentServerName = if (inMatch) "compmc-match-${compMCMatch.matchId()}" else "compmc-lobby-$compMCJoins"
        val solo = compMCData?.gens == "solo"
        currentMode = if (!inMatch) null else if (solo) "BEDWARS_EIGHT_ONE" else "BEDWARS_FOUR_FOUR"
    }

    fun register() {
        HypixelModAPI.getInstance().createHandler(ClientboundHelloPacket::class.java) { onHypixel = true }
//? if ornithe {
        ClientConnectionEvents.DISCONNECT.register { disableServers() }
        //?} else {
        /*ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> disableServers() }
        *///?}
        HypixelModAPI.getInstance().createHandler(ClientboundLocationPacket::class.java, ::onLocationPacket)
        HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)
    }

    fun disableServers(
    ) {
        onHypixel = false
        onCompMC = false
        compMCMatch.leftWorld()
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