package dev.astra.tooltips.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.astra.tooltips.LootBeam;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
    private int astra$colorLootOutline(int color) {
        var entity = (Entity) (Object) this;
        if (!entity.level().isClientSide || entity.isCurrentlyGlowing()) return color;
        int outline = LootBeam.getOutlineColor(entity);
        return outline == 0 ? color : outline & 0xFFFFFF;
    }

    @ModifyReturnValue(method = "getBoundingBoxForCulling", at = @At("RETURN"))
    private AABB astra$includeBeamInCulling(AABB box) {
        if (!((Object) this instanceof ItemEntity item) || LootBeam.getTier(item.getItem()) == null) return box;
        return box.expandTowards(0, 4.2, 0).inflate(1, 0, 1);
    }
}
