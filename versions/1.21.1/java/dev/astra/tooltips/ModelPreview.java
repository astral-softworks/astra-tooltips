package dev.astra.tooltips;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;

public final class ModelPreview {

    public static final int WIDTH = 42;
    public static final int HEIGHT = 58;

    private static ItemStack last = ItemStack.EMPTY;
    private static Level level;
    private static Entity entity;

    public static boolean hasModel(ItemStack stack) {
        var current = Minecraft.getInstance().level;
        if (current == level && ItemStack.isSameItemSameComponents(stack, last)) return entity != null;
        level = current;
        last = stack.copy();
        entity = current == null ? null : createEntity(last, current);
        return entity != null;
    }

    public static void draw(GuiGraphicsExtractor graphics, int x, int y, int boxWidth, int boxHeight, float pop, long now) {
        if (entity == null || pop <= 0.02f) return;
        boolean elytra = last.getItem() instanceof ElytraItem;
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        float length = entity instanceof ArmorStand ? width : width * (entity.getType() == EntityType.HORSE ? 1.1f : 1.5f);
        float fit = Math.min(boxHeight * 0.87f / height, boxWidth * 0.9f / length);
        if (last.is(Items.DRAGON_HEAD)) fit *= 0.68f;
        if (elytra) fit *= 0.72f;
        if (boxWidth == boxHeight) fit *= entity.getType() == EntityType.HORSE ? 0.7f : 0.86f;

        float partial = 1;
        float centre = height / 2;
        if (entity instanceof EndCrystal crystal) {
            fit = Math.min(boxWidth, boxHeight) * 0.45f;
            float age = now % 6283000 / 50f;
            crystal.time = (int) age;
            partial = age - crystal.time;
            float bob = EndCrystalRenderer.getY(crystal, partial);
            centre = 2 + bob - (bob + 1.1f) * 0.12f;
        }
        if (entity instanceof LivingEntity living) {
            float turn = (elytra ? 0 : 180) + 35 * Mth.sin(now % 6283000 / 1000f)
                    + (Config.get().popup ? (1 - Math.min(pop, 1)) * 200 : 0);
            living.setYRot(turn);
            living.yBodyRot = living.yBodyRotO = living.yHeadRot = living.yHeadRotO = turn;
        }
        if (elytra) {
            float fall = 0.54f + 0.07f * Mth.sin(now % 6283000 / 450f);
            entity.setDeltaMovement(Mth.sqrt(1 - fall * fall), -fall, 0);
        }
        render(graphics, x + boxWidth / 2f, y + boxHeight / 2f, fit * pop, centre, partial);
    }

    private static void render(GuiGraphicsExtractor graphics, float x, float y, float scale, float centre, float partial) {
        var pose = graphics.pose().stack();
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var tilt = new Quaternionf().rotateX(-0.2f);
        pose.pushPose();
        pose.translate(x, y, 50);
        pose.scale(scale, scale, -scale);
        pose.translate(0, centre, 0);
        pose.mulPose(new Quaternionf().rotateZ(Mth.PI).mul(tilt));
        Lighting.setupForEntityInInventory();
        dispatcher.overrideCameraOrientation(tilt.conjugate(new Quaternionf()).rotateY(Mth.PI));
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0, 0, 0, 0, partial, pose, graphics.base.bufferSource(),
                LightTexture.FULL_BRIGHT));
        graphics.base.flush();
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    private static Entity createEntity(ItemStack stack, Level level) {
        if (stack.is(Items.END_CRYSTAL)) {
            var crystal = new EndCrystal(EntityType.END_CRYSTAL, level);
            crystal.setShowBottom(false);
            return crystal;
        }
        if (stack.getItem() instanceof AnimalArmorItem armor) {
            var animal = armor.getBodyType() == AnimalArmorItem.BodyType.CANINE ? EntityType.WOLF.create(level)
                    : EntityType.HORSE.create(level);
            animal.setItemSlot(EquipmentSlot.BODY, stack.copyWithCount(1));
            return animal;
        }
        var equipable = Equipable.get(stack);
        if (equipable == null || equipable.getEquipmentSlot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return null;
        var stand = new ArmorStand(EntityType.ARMOR_STAND, level) {
            @Override
            public boolean isFallFlying() {
                return true;
            }
        };
        stand.setItemSlot(equipable.getEquipmentSlot(), stack.copyWithCount(1));
        return stand;
    }
}
