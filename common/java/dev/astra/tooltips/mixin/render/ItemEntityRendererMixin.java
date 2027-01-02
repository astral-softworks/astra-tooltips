package dev.astra.tooltips.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void astra$extractBeam(ItemEntity item, ItemEntityRenderState state, float partial, CallbackInfo info) {
        var tier = LootBeam.getTier(item.getItem());
        ((LootBeam.Holder) state).astra$beam(tier, LootBeam.hasRunes(item.getItem()), tier != null ? LootBeam.ground(item) : 0,
                tier != null ? LootBeam.getBehindOffset(item) : 0);
        if (tier != null && state.outlineColor == 0) state.outlineColor = LootBeam.getOutlineColor(item, tier);
        if (tier != null) state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
    private void astra$submitBeam(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera,
            CallbackInfo info) {
        var tier = ((LootBeam.Holder) state).astra$kind();
        if (tier != null) LootBeam.submit(pose, tier, ((LootBeam.Holder) state).astra$runes(),
                ((LootBeam.Holder) state).astra$ground(), ((LootBeam.Holder) state).astra$behind(), state.ageInTicks, state.bobOffset,
                camera.pos.subtract(state.x, state.y, state.z), camera.orientation);
    }
}
