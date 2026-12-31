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

    @Unique
    private boolean astra$runes;

    @Unique
    private float astra$ground;

    @Override
    public float astra$ground() {
        return astra$ground;
    }

    @Override
    public boolean astra$runes() {
        return astra$runes;
    }

    @Override
    public Kind astra$kind() {
        return astra$kind;
    }

    @Override
    public void astra$beam(Kind kind, boolean runes, float ground) {
        astra$ground = ground;
        astra$kind = kind;
        astra$runes = runes;
    }
}
