package dev.astra.tooltips.mixin;

import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemBeamStateMixin implements LootBeam.Holder {

    @Unique
    private int astra$beam = -1;

    @Override
    public int astra$beam() {
        return astra$beam;
    }

    @Override
    public void astra$beam(int color) {
        astra$beam = color;
    }
}
