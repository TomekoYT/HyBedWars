package tomeko.hybedwars.location

//? if 1.8.9 {
import io.netty.buffer.Unpooled
import net.minecraft.client.Minecraft
import net.minecraft.network.PacketBuffer
import net.minecraft.network.play.client.C17PacketCustomPayload
import net.minecraft.network.play.server.S3FPacketCustomPayload
import tomeko.hybedwars.compmc.TeamMessage
import tomeko.hybedwars.utils.Debug

object CompMCChannel {
    private const val CHANNEL = "compmc:team"

    fun onJoinGame() {
        val mc = Minecraft.getMinecraft()
        LocationPackets.onJoinGame(mc.currentServerData?.serverIP)
        if (!LocationPackets.onCompMC) return

        val channels = Unpooled.wrappedBuffer(CHANNEL.toByteArray(Charsets.UTF_8))
        mc.netHandler?.addToSendQueue(C17PacketCustomPayload("REGISTER", PacketBuffer(channels)))
    }

    fun onPayload(packet: S3FPacketCustomPayload) {
        if (packet.channelName != CHANNEL) return
        val json = packet.bufferData.toString(Charsets.UTF_8)
        Minecraft.getMinecraft().addScheduledTask(Runnable {
            if (!LocationPackets.onCompMC) return@Runnable
            val message = TeamMessage.parse(json)
            if (message != null) LocationPackets.onTeamMessage(message)
            else Debug.log("Ignored channel message: $json")
        })
    }
}
//?}
