package dev.astra.tooltips.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.astra.tooltips.LootBeam;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean astra$outlineLoot(boolean glowing, Entity entity) {
        return glowing || LootBeam.getOutlineColor(entity) != 0;
    }
}
