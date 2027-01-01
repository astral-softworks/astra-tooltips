package dev.astra.tooltips;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Gear beside the gear in use: what is better, what is worse, and the other card to check it against. */
public final class Compare {

    private static final int GAP = 4;
    private static final int ENCHANTMENTS = 4;
    private static final Tooltips.Look LOOK = new Tooltips.Look();
    // Kept so that the second card can fade out with the first.
    private static ItemStack beside = ItemStack.EMPTY;

    private Compare() {}

    /** The item in use that does the same job, or nothing if there is none or nothing to tell apart. */
    static ItemStack used(ItemStack stack) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (!Config.get().compare || player == null || stack.isEmpty() || !(minecraft.screen instanceof AbstractContainerScreen<?>)) return ItemStack.EMPTY;
        var worn = ItemStack.EMPTY;
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            worn = player.getItemBySlot(equippable.slot());
        } else {
            var job = job(stack);
            if (job == null) return ItemStack.EMPTY;
            var held = player.getMainHandItem();
            if (job.equals(job(player.getOffhandItem()))) worn = player.getOffhandItem();
            if (job.equals(job(held))) worn = held;
            for (int slot = 0; worn.isEmpty() && slot < 9; slot++) {
                var other = player.getInventory().getItem(slot);
                if (job.equals(job(other))) worn = other;
            }
        }
        return worn == stack || ItemStack.matches(worn, stack) ? ItemStack.EMPTY : worn;
    }

    private static String job(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ItemTags.SWORDS)) return "sword";
        if (stack.is(ItemTags.PICKAXES)) return "pickaxe";
        if (stack.is(ItemTags.AXES)) return "axe";
        if (stack.is(ItemTags.SHOVELS)) return "shovel";
        if (stack.is(ItemTags.HOES)) return "hoe";
        if (stack.is(ItemTags.SPEARS)) return "spear";
        for (var item : new net.minecraft.world.item.Item[]{Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.MACE, Items.SHIELD, Items.FISHING_ROD}) {
            if (stack.is(item)) return item.getDescriptionId();
        }
        return null;
    }

    /** The hovered item's lines, followed by how it differs from the one in use. */
    public static List<ClientTooltipComponent> add(ItemStack stack, List<ClientTooltipComponent> lines) {
        var used = used(stack);
        if (used.isEmpty()) return lines;
        var result = new ArrayList<>(lines);
        result.add(line(Component.translatable("astra_tooltips.compare.against", used.getHoverName()).withStyle(ChatFormatting.GRAY)));
        int before = result.size();
        stat(result, stack, used, Attributes.ARMOR, 1);
        stat(result, stack, used, Attributes.ARMOR_TOUGHNESS, 1);
        stat(result, stack, used, Attributes.KNOCKBACK_RESISTANCE, 10);
        stat(result, stack, used, Attributes.ATTACK_DAMAGE, 1);
        stat(result, stack, used, Attributes.ATTACK_SPEED, 1);
        var block = mined(stack);
        if (block != null) change(result, stack.getDestroySpeed(block) - used.getDestroySpeed(block), Component.translatable("astra_tooltips.compare.mining"));
        if (stack.isDamageableItem() && used.isDamageableItem()) {
            change(result, left(stack) - left(used), Component.translatable("astra_tooltips.compare.durability"));
        }
        enchantments(result, stack, used, ChatFormatting.GREEN, "+ ");
        enchantments(result, used, stack, ChatFormatting.RED, "- ");
        if (result.size() == before) result.add(line(Component.translatable("astra_tooltips.compare.same").withStyle(ChatFormatting.GRAY)));
        return result;
    }

    private static BlockState mined(ItemStack stack) {
        if (stack.is(ItemTags.PICKAXES)) return Blocks.STONE.defaultBlockState();
        if (stack.is(ItemTags.AXES)) return Blocks.OAK_LOG.defaultBlockState();
        if (stack.is(ItemTags.SHOVELS)) return Blocks.DIRT.defaultBlockState();
        if (stack.is(ItemTags.HOES)) return Blocks.HAY_BLOCK.defaultBlockState();
        return null;
    }

    private static int left(ItemStack stack) {
        return stack.getMaxDamage() - stack.getDamageValue();
    }

    private static double amount(ItemStack stack, Holder<Attribute> attribute) {
        double sum = 0;
        for (var entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().equals(attribute) && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) sum += entry.modifier().amount();
        }
        return sum;
    }

    private static void stat(List<ClientTooltipComponent> lines, ItemStack stack, ItemStack used, Holder<Attribute> attribute, int scale) {
        change(lines, (amount(stack, attribute) - amount(used, attribute)) * scale, Component.translatable(attribute.value().getDescriptionId()));
    }

    private static void change(List<ClientTooltipComponent> lines, double by, Component name) {
        if (Math.abs(by) < 0.005) return;
        var number = new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(by);
        lines.add(line(Component.literal((by > 0 ? "+" : "") + number + " ").append(name).withStyle(by > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)));
    }

    /** Enchantments the first has at a higher level than the second. */
    private static void enchantments(List<ClientTooltipComponent> lines, ItemStack has, ItemStack lacks, ChatFormatting color, String sign) {
        var others = EnchantmentHelper.getEnchantmentsForCrafting(lacks);
        int shown = 0;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(has).entrySet()) {
            if (shown == ENCHANTMENTS || entry.getIntValue() <= others.getLevel(entry.getKey())) continue;
            var name = Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString();
            lines.add(line(Component.literal(sign + name).withStyle(color)));
            shown++;
        }
    }

    private static ClientTooltipComponent line(Component text) {
        return ClientTooltipComponent.create(text.getVisualOrderText());
    }

    /** The card of the item in use, next to the box of the hovered item's card. */
    static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack hovered, int boxLeft, int boxTop, int boxRight, int boxBottom, float alpha, long changed, boolean closing) {
        if (!closing) beside = used(hovered);
        if (beside.isEmpty() || alpha <= 0.03f) return;
        var minecraft = Minecraft.getInstance();
        var text = new ArrayList<ClientTooltipComponent>();
        for (var line : Screen.getTooltipFromItem(minecraft, beside)) text.add(line(line));
        text.add(1, line(Component.translatable("astra_tooltips.compare.used").withStyle(ChatFormatting.GRAY)));
        var lines = Card.wrap(beside, text, font, false, false);
        int width = 0, height = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            width = Math.max(width, line.getWidth(font));
            height += line.getHeight(font);
        }

        // Left of the hovered card, else right of it, else under or over it. Nowhere to go, no second card.
        int across = width + 2 * Painter.padX(), down = height + 2 * Painter.padY();
        int x, y = Math.max(2, Math.min(boxTop, graphics.guiHeight() - down - 2));
        if (boxLeft - GAP - across >= 2) x = boxLeft - GAP - across;
        else if (boxRight + GAP + across <= graphics.guiWidth() - 2) x = boxRight + GAP;
        else {
            x = Math.max(2, Math.min(boxLeft, graphics.guiWidth() - across - 2));
            if (boxBottom + GAP + down <= graphics.guiHeight() - 2) y = boxBottom + GAP;
            else if (boxTop - GAP - down >= 2) y = boxTop - GAP - down;
            else return;
        }

        var kind = Kind.of(beside);
        LOOK.kind = kind;
        LOOK.foil = Kind.foil(beside);
        LOOK.color = LOOK.oldColor = Sigil.color(beside, kind);
        LOOK.alpha = alpha;
        LOOK.level = beside.isDamageableItem() ? left(beside) / (float) beside.getMaxDamage() : 1;
        LOOK.swing = beside.isDamageableItem() ? 1 : 0;
        LOOK.changed = changed;
        LOOK.leaving = closing;
        LOOK.quiet = true;
        graphics.nextStratum();
        Tooltips.overlay(graphics, LOOK, lines, font, x + Painter.padX(), y + Painter.padY(), width, height, width, height, Util.getMillis());
    }
}
