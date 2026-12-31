package dev.astra.tooltips.mixin;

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
public abstract class ItemBeamMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void astra$note(ItemEntity item, ItemEntityRenderState state, float partial, CallbackInfo info) {
        var kind = LootBeam.kind(item.getItem());
        ((LootBeam.Holder) state).astra$beam(kind, LootBeam.runes(item.getItem()), kind != null ? LootBeam.ground(item) : 0,
                kind != null ? LootBeam.behind(item) : 0);
        // The game's own glowing outline, unless something else has already given the item one.
        if (kind != null && state.outlineColor == 0) state.outlineColor = LootBeam.outline(item, kind);
        // Lit like the beam it stands in, or it turns into a black shape against it at night.
        if (kind != null) state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
    private void astra$beam(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo info) {
        var kind = ((LootBeam.Holder) state).astra$kind();
        if (kind != null) LootBeam.submit(pose, kind, ((LootBeam.Holder) state).astra$runes(),
                ((LootBeam.Holder) state).astra$ground(), ((LootBeam.Holder) state).astra$behind(), state.ageInTicks, state.bobOffset,
                camera.pos.subtract(state.x, state.y, state.z), camera.orientation);
    }
}
