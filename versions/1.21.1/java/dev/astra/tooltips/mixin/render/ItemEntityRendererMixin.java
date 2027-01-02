package dev.astra.tooltips.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.astra.tooltips.LootBeam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    private static final String RENDER = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void astra$submitBeam(ItemEntity item, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            CallbackInfo info) {
        var tier = LootBeam.getTier(item.getItem());
        if (tier == null) return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        LootBeam.submit(pose, tier, LootBeam.hasRunes(item.getItem()), LootBeam.ground(item), LootBeam.getBehindOffset(item),
                item.getAge() + partial, item.bobOffs, camera.getPosition().subtract(item.getPosition(partial)), camera.rotation());
    }

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true)
    private int astra$lightUpLoot(int light, ItemEntity item) {
        return LootBeam.getTier(item.getItem()) == null ? light : LightTexture.FULL_BRIGHT;
    }
}
