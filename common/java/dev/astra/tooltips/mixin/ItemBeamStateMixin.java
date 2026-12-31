package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Kind;
import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemBeamStateMixin implements LootBeam.Holder {

    @Unique
    private Kind astra$kind;

    @Override
    public Kind astra$kind() {
        return astra$kind;
    }

    @Override
    public void astra$beam(Kind kind) {
        astra$kind = kind;
    }
}
