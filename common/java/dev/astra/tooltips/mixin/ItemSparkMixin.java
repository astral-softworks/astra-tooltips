package dev.astra.tooltips.mixin;

import dev.astra.tooltips.LootBeam;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemSparkMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void astra$particles(CallbackInfo info) {
        var item = (ItemEntity) (Object) this;
        // In singleplayer the world's own side ticks here too, on another thread.
        if (item.level().isClientSide()) LootBeam.particles(item);
    }
}
