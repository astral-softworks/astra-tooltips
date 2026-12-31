package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Over a rare item lying around stands a slim beacon beam in the color of its rarity, with the game's own
 * particles around the item: potion swirls, enchanting table letters, end rod glints or smoke.
 */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        Kind astra$kind();

        void astra$beam(Kind kind);
    }

    /** How high a beam reaches, in blocks. Like a beacon's, it just goes up out of sight. */
    public static final int HEIGHT = 48;

    private LootBeam() {}

    /** Whether an item is worth a beam. */
    static boolean rare(ItemStack stack) {
        var kind = Kind.of(stack);
        return kind != Kind.COMMON && kind != Kind.UNCOMMON;
    }

    /** The rarity to draw a beam for, or null for none. */
    public static Kind kind(ItemStack stack) {
        var config = Config.get();
        return config.enabled && config.lootBeams && rare(stack) ? Kind.of(stack) : null;
    }

    /** The beacon's own beam, only thinner. The rarer the item, the thicker. */
    public static void submit(PoseStack pose, SubmitNodeCollector collector, Kind kind, float age) {
        var config = Config.get();
        float solid = switch (kind) {
            case EPIC, CURSED -> 0.065f;
            case ENCHANTED -> 0.055f;
            default -> 0.045f;
        };
        pose.pushPose();
        // The beacon centers itself in a block, the item is already at its own center.
        pose.translate(-0.5, 0, -0.5);
        BeaconRenderer.submitBeaconBeam(pose, collector, BeaconRenderer.BEAM_LOCATION, 1,
                config.animation ? age % 40 : 0, 0, HEIGHT, ARGB.opaque(config.color(kind)), solid, solid * 1.7f);
        pose.popPose();
    }

    /** A few of the game's particles, once a tick. They follow the video settings like any other. */
    public static void particles(ItemEntity item) {
        var kind = kind(item.getItem());
        var config = Config.get();
        if (kind == null || !config.animation) return;
        var random = ThreadLocalRandom.current();
        var swirl = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, ARGB.opaque(config.color(kind)));
        if (random.nextInt(4) == 0) around(item, swirl, 0.3, 0);
        if (kind == Kind.CURSED) {
            if (random.nextInt(3) == 0) around(item, ParticleTypes.SMOKE, 0.25, 0.02);
            return;
        }
        if (kind == Kind.EPIC && random.nextInt(5) == 0) around(item, ParticleTypes.END_ROD, 0.3, 0.035);
        if (!EnchantmentHelper.getEnchantmentsForCrafting(item.getItem()).isEmpty() && random.nextInt(3) == 0) {
            // A letter starts at the offset given as its speed and flies in to the item.
            item.level().addParticle(ParticleTypes.ENCHANT, item.getX(), item.getY() + 0.4, item.getZ(),
                    random.nextDouble(-0.9, 0.9), random.nextDouble(0.1, 0.9), random.nextDouble(-0.9, 0.9));
        }
    }

    private static void around(ItemEntity item, ParticleOptions particle, double wide, double rise) {
        var random = ThreadLocalRandom.current();
        item.level().addParticle(particle, item.getX() + random.nextDouble(-wide, wide), item.getY() + random.nextDouble(0.05, 0.4),
                item.getZ() + random.nextDouble(-wide, wide), 0, rise, 0);
    }
}
