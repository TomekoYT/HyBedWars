package tomeko.hybedwars.mixins;

//? if 1.8.9 {
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hybedwars.location.CompMCChannel;

@Mixin(NetHandlerPlayClient.class)
abstract class CompMCNetworkMixin {
    @Inject(method = "handleJoinGame", at = @At("RETURN"))
    private void hybedwars$joinGame(S01PacketJoinGame packet, CallbackInfo ci) {
        CompMCChannel.INSTANCE.onJoinGame();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void hybedwars$customPayload(S3FPacketCustomPayload packet, CallbackInfo ci) {
        CompMCChannel.INSTANCE.onPayload(packet);
    }
}
//?}
