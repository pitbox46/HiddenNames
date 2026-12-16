package github.pitbox46.hiddennames.client.mixin;

import github.pitbox46.hiddennames.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
    private void hiddenNames$showOwn(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.getCameraEntity() && Config.SHOW_OWN.get() && !mc.gui.hud.isHidden() && !entity.isInvisibleTo(mc.player) && !entity.isVehicle() && (!entity.isDiscrete() || distance < 1024)) cir.setReturnValue(true);
    }
}
