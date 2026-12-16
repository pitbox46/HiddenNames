package github.pitbox46.hiddennames.client.mixin;

import github.pitbox46.hiddennames.Config;
import github.pitbox46.hiddennames.HiddenNames;
import github.pitbox46.hiddennames.client.ClientPayloadHandler;
import github.pitbox46.hiddennames.data.Animation;
import github.pitbox46.hiddennames.data.NameData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At("TAIL"))
    private void hiddenNames$extract(Entity entity, EntityRenderState state, float partialTick, double nameDistance, double scoreDistance, CallbackInfo ci) {
        if (!(entity instanceof Player player) || state.nameTag == null || !NameData.DATA.containsKey(player.getUUID())) return;
        NameData data = NameData.DATA.get(player.getUUID());
        if (!Config.RENDER_ANIMATIONS.get() && !data.getAnimation().isHidden()) return;
        Player viewer = Minecraft.getInstance().player;
        if (!data.getAnimation().isHidden() && ClientPayloadHandler.doBlocksHide() && viewer != null &&
                viewer.level().clip(new ClipContext(viewer.getEyePosition(partialTick), player.getEyePosition(partialTick), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer)).getType() != HitResult.Type.MISS) {
            state.nameTag = null;
            return;
        }
        Animation.Return result = data.getAnimation().renderer().apply(new Animation.Input(player, state.nameTag,
                HiddenNames.getCorrectedName(data.getDisplayName(), player.getTeam()), player.level().getGameTime() + player.getId() * 21L));
        state.nameTag = result.show() ? HiddenNames.getFullNameplate(result.name(), player.getTeam()) : null;
    }
}
