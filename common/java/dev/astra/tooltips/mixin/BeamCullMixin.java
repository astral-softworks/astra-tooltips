package dev.astra.tooltips.mixin;

import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The beam stays up when you look above the item it stands on. */
@Mixin(EntityRenderer.class)
public abstract class BeamCullMixin {

    @Inject(method = "getBoundingBoxForCulling", at = @At("RETURN"), cancellable = true)
    private void astra$tall(Entity entity, CallbackInfoReturnable<AABB> info) {
        if (entity instanceof ItemEntity item && LootBeam.kind(item.getItem()) != null) {
            info.setReturnValue(info.getReturnValue().expandTowards(0, LootBeam.HEIGHT, 0).inflate(1, 0, 1));
        }
    }
}
