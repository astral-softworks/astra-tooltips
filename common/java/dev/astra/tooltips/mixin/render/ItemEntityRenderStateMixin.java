package dev.astra.tooltips.mixin.render;

import dev.astra.tooltips.LootBeam;
import dev.astra.tooltips.Tier;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements LootBeam.Holder {

    @Unique
    private Tier astra$kind;

    @Unique
    private boolean astra$runes;

    @Unique
    private float astra$ground;

    @Unique
    private float astra$behind;

    @Override
    public float astra$behind() {
        return astra$behind;
    }

    @Override
    public float astra$ground() {
        return astra$ground;
    }

    @Override
    public boolean astra$runes() {
        return astra$runes;
    }

    @Override
    public Tier astra$kind() {
        return astra$kind;
    }

    @Override
    public void astra$beam(Tier tier, boolean runes, float ground, float behind) {
        astra$behind = behind;
        astra$ground = ground;
        astra$kind = tier;
        astra$runes = runes;
    }
}
