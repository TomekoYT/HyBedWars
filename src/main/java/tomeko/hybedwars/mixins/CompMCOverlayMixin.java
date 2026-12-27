package tomeko.hybedwars.mixins;

//? if 1.8.9 {
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.scoreboard.ScoreObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hybedwars.resources.ScoreboardCounter;
import tomeko.hybedwars.teammates.TeammateHotbars;

@Mixin(GuiIngame.class)
abstract class CompMCOverlayMixin {
    @Inject(method = "renderScoreboard", at = @At("TAIL"))
    private void hybedwars$spawnCounter(ScoreObjective objective, ScaledResolution resolution, CallbackInfo ci) {
        ScoreboardCounter.INSTANCE.render(objective, resolution);
    }

    @Inject(method = "renderGameOverlay", at = @At("TAIL"))
    private void hybedwars$teammateHotbars(float partialTicks, CallbackInfo ci) {
        TeammateHotbars.INSTANCE.render();
    }
}
//?}
