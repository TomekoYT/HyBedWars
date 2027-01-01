package tomeko.hybedwars.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if 1.8.9 {
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S07PacketRespawn;
//?} else {
/*import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import tomeko.hybedwars.location.LocationPackets;

@Mixin(
        //? if 1.8.9
        NetHandlerPlayClient.class
        //? else
        //ClientPacketListener.class
)
abstract class RespawnMixin {
    @WrapMethod(method = "handleRespawn")
    private void hybedwars$handleRespawn(
            //? if 1.8.9
            S07PacketRespawn packet,
            //? else
            //ClientboundRespawnPacket packet,
            Operation<Void> original
    ) {
        LocationPackets.INSTANCE.setHandlingRespawn(true);
        try {
            original.call(packet);
        } finally {
            LocationPackets.INSTANCE.setHandlingRespawn(false);
        }
    }
}