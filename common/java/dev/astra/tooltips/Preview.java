package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.List;

public final class Preview {

    public static final int WIDTH = 42;
    public static final int HEIGHT = 58;
    private static final int MARGIN = 16;
    private static final List<EntityType<?>> PREFERRED = List.of(EntityType.HORSE, EntityType.WOLF, EntityType.NAUTILUS, EntityType.LLAMA, EntityType.HAPPY_GHAST);

    private static ItemStack last = ItemStack.EMPTY;
    private static Level level;
    private static Entity entity;

    public static boolean has(ItemStack stack) {
        var current = Minecraft.getInstance().level;
        if (current == level && ItemStack.isSameItemSameComponents(stack, last)) return entity != null;
        level = current;
        last = stack.copy();
        entity = current == null ? null : create(last, current);
        return entity != null;
    }

    public static void draw(GuiGraphicsExtractor graphics, int x, int y, int boxWidth, int boxHeight, float pop, long now) {
        if (entity == null || pop <= 0.02f) return;
        var from = graphics.pose().transformPosition(x - MARGIN, y - MARGIN, new Vector2f());
        var to = graphics.pose().transformPosition(x + boxWidth + MARGIN, y + boxHeight + MARGIN, new Vector2f());
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        float length = entity instanceof ArmorStand ? width : width * (entity.getType() == EntityType.HORSE ? 1.1f : 1.5f);
        float fit = Math.min(boxHeight * 0.87f / height, boxWidth * 0.9f / length);
        if (last.is(Items.DRAGON_HEAD)) fit *= 0.68f;
        if (entity.getType() == EntityType.NAUTILUS) fit *= 0.82f;
        if (last.has(DataComponents.GLIDER)) fit *= 0.82f;
        if (boxWidth == boxHeight) fit *= entity.getType() == EntityType.HORSE ? 0.7f : 0.86f;
        if (entity instanceof EndCrystal) fit = Math.min(boxWidth, boxHeight) * 0.45f;
        // A card drawn smaller, like the sample in the settings, takes its model with it.
        fit *= (to.x - from.x) / (boxWidth + MARGIN * 2);

        var state = state(entity);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof EndCrystalRenderState crystal) crystal.ageInTicks = now % 6283000 / 50f;
        if (state instanceof LivingEntityRenderState living) {
            // An elytra hangs at the back, so its stand is turned away to show the wings.
            living.bodyRot = (last.has(DataComponents.GLIDER) ? 0 : 180) + 35 * Mth.sin(now % 6283000 / 1000f) + (Config.get().popup ? (1 - Math.min(pop, 1)) * 200 : 0);
            living.yRot = 0;
            living.xRot = 0;
        }
        // Folded, the wings are one dark slab. Half open, with a slow beat, they read as an elytra.
        if (state instanceof HumanoidRenderState worn && last.has(DataComponents.GLIDER)) {
            worn.elytraRotX = 0.3f;
            worn.elytraRotY = 0;
            worn.elytraRotZ = -1.05f + 0.12f * Mth.sin(now % 6283000 / 450f);
        }
        var tilt = new Quaternionf().rotateX(-0.2f);
        var rotation = new Quaternionf().rotateZ(Mth.PI).mul(tilt);
        float centre = height / 2;
        if (state instanceof EndCrystalRenderState crystal) {
            float bob = EndCrystalRenderer.getY(crystal.ageInTicks);
            centre = 2 + bob - (bob + 1.1f) * 0.12f;
        }
        graphics.entity(state, fit * pop, new Vector3f(0, centre, 0), rotation, tilt, Math.round(from.x), Math.round(from.y), Math.round(to.x), Math.round(to.y));
    }

    private static <T extends Entity> EntityRenderState state(T entity) {
        return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1);
    }

    private static Entity create(ItemStack stack, Level level) {
        if (stack.is(Items.END_CRYSTAL)) {
            var crystal = new EndCrystal(EntityType.END_CRYSTAL, level);
            crystal.setShowBottom(false);
            return crystal;
        }
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) return null;
        var slot = equippable.slot();
        if (slot.getType() == EquipmentSlot.Type.HAND) return null;

        LivingEntity entity;
        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            entity = new ArmorStand(EntityType.ARMOR_STAND, level);
        } else {
            var allowed = equippable.allowedEntities().orElse(null);
            if (allowed == null || allowed.size() == 0) return null;
            EntityType<?> type = allowed.get(0).value();
            for (var v : PREFERRED) {
                if (allowed.contains(v.builtInRegistryHolder())) {
                    type = v;
                    break;
                }
            }
            if (!(type.create(level, EntitySpawnReason.LOAD) instanceof LivingEntity living)) return null;
            entity = living;
        }
        entity.setItemSlot(slot, stack.copyWithCount(1));
        return entity;
    }
}
