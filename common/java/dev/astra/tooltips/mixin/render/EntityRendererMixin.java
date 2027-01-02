package dev.astra.tooltips.mixin.render;

import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "getBoundingBoxForCulling", at = @At("RETURN"), cancellable = true)
    private void astra$includeBeamInCulling(Entity entity, CallbackInfoReturnable<AABB> info) {
        if (entity instanceof ItemEntity item && LootBeam.getTier(item.getItem()) != null) {
            info.setReturnValue(info.getReturnValue().expandTowards(0, 4.2, 0).inflate(1, 0, 1));
        }
    }
}
