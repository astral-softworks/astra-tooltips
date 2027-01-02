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
import net.minecraft.world.item.Item;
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

public final class GearComparison {

    private static final int GAP = 4;
    private static final int MAX_ENCHANTMENTS = 4;
    private static final TooltipManager.RenderState LOOK = new TooltipManager.RenderState();
    private static ItemStack comparedStack = ItemStack.EMPTY;

    private GearComparison() {}

    static ItemStack getEquipped(ItemStack stack) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (!Config.get().compare || player == null || stack.isEmpty()
                || !(minecraft.screen instanceof AbstractContainerScreen<?>)) return ItemStack.EMPTY;
        var worn = ItemStack.EMPTY;
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            worn = player.getItemBySlot(equippable.slot());
        } else {
            var toolType = getToolType(stack);
            if (toolType == null) return ItemStack.EMPTY;
            var held = player.getMainHandItem();
            if (toolType.equals(getToolType(player.getOffhandItem()))) worn = player.getOffhandItem();
            if (toolType.equals(getToolType(held))) worn = held;
            for (int slot = 0; worn.isEmpty() && slot < 9; slot++) {
                var other = player.getInventory().getItem(slot);
                if (toolType.equals(getToolType(other))) worn = other;
            }
        }
        return worn == stack || ItemStack.matches(worn, stack) ? ItemStack.EMPTY : worn;
    }

    private static String getToolType(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ItemTags.SWORDS)) return "sword";
        if (stack.is(ItemTags.PICKAXES)) return "pickaxe";
        if (stack.is(ItemTags.AXES)) return "axe";
        if (stack.is(ItemTags.SHOVELS)) return "shovel";
        if (stack.is(ItemTags.HOES)) return "hoe";
        if (stack.is(ItemTags.SPEARS)) return "spear";
        for (var item : new Item[]{Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.MACE, Items.SHIELD, Items.FISHING_ROD}) {
            if (stack.is(item)) return item.getDescriptionId();
        }
        return null;
    }

    public static List<ClientTooltipComponent> addComparison(ItemStack stack, List<ClientTooltipComponent> lines) {
        var equipped = getEquipped(stack);
        if (equipped.isEmpty()) return lines;
        var result = new ArrayList<>(lines);
        result.add(createLine(Component.translatable("astra_tooltips.compare.against",
                equipped.getHoverName()).withStyle(ChatFormatting.GRAY)));
        int before = result.size();
        addStat(result, stack, equipped, Attributes.ARMOR, 1);
        addStat(result, stack, equipped, Attributes.ARMOR_TOUGHNESS, 1);
        addStat(result, stack, equipped, Attributes.KNOCKBACK_RESISTANCE, 10);
        addStat(result, stack, equipped, Attributes.ATTACK_DAMAGE, 1);
        addStat(result, stack, equipped, Attributes.ATTACK_SPEED, 1);
        var block = getTestBlock(stack);
        if (block != null) addDifference(result, stack.getDestroySpeed(block) - equipped.getDestroySpeed(block),
                Component.translatable("astra_tooltips.compare.mining"));
        if (stack.isDamageableItem() && equipped.isDamageableItem()) {
            addDifference(result, getRemainingDurability(stack) - getRemainingDurability(equipped),
                    Component.translatable("astra_tooltips.compare.durability"));
        }
        addEnchantments(result, stack, equipped, ChatFormatting.GREEN, "+ ");
        addEnchantments(result, equipped, stack, ChatFormatting.RED, "- ");
        if (result.size() == before) result.add(createLine(Component.translatable("astra_tooltips.compare.same").withStyle(ChatFormatting.GRAY)));
        return result;
    }

    private static BlockState getTestBlock(ItemStack stack) {
        if (stack.is(ItemTags.PICKAXES)) return Blocks.STONE.defaultBlockState();
        if (stack.is(ItemTags.AXES)) return Blocks.OAK_LOG.defaultBlockState();
        if (stack.is(ItemTags.SHOVELS)) return Blocks.DIRT.defaultBlockState();
        if (stack.is(ItemTags.HOES)) return Blocks.HAY_BLOCK.defaultBlockState();
        return null;
    }

    private static int getRemainingDurability(ItemStack stack) {
        return stack.getMaxDamage() - stack.getDamageValue();
    }

    static ItemAttributeModifiers getModifiers(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    }

    private static double getAttributeValue(ItemStack stack, Holder<Attribute> attribute) {
        double sum = 0;
        for (var entry : getModifiers(stack).modifiers()) {
            if (entry.attribute().equals(attribute) && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) sum += entry.modifier().amount();
        }
        return sum;
    }

    private static void addStat(List<ClientTooltipComponent> lines, ItemStack stack, ItemStack equipped, Holder<Attribute> attribute,
            int scale) {
        addDifference(lines, (getAttributeValue(stack, attribute) - getAttributeValue(equipped, attribute)) * scale,
                Component.translatable(attribute.value().getDescriptionId()));
    }

    private static void addDifference(List<ClientTooltipComponent> lines, double difference, Component name) {
        if (Math.abs(difference) < 0.005) return;
        var number = new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(difference);
        lines.add(createLine(Component.literal((difference > 0 ? "+" : "") + number + " ").append(name).withStyle(difference > 0
                ? ChatFormatting.GREEN : ChatFormatting.RED)));
    }

    private static void addEnchantments(List<ClientTooltipComponent> lines, ItemStack has, ItemStack lacks, ChatFormatting color,
            String sign) {
        var others = EnchantmentHelper.getEnchantmentsForCrafting(lacks);
        int shown = 0;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(has).entrySet()) {
            if (shown == MAX_ENCHANTMENTS || entry.getIntValue() <= others.getLevel(entry.getKey())) continue;
            var name = Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString();
            lines.add(createLine(Component.literal(sign + name).withStyle(color)));
            shown++;
        }
    }

    private static ClientTooltipComponent createLine(Component text) {
        return ClientTooltipComponent.create(text.getVisualOrderText());
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack hovered, int boxLeft, int boxTop, int boxRight, int boxBottom,
            float alpha, long changed, boolean closing) {
        if (!closing) comparedStack = getEquipped(hovered);
        if (comparedStack.isEmpty() || alpha <= 0.03f) return;
        var minecraft = Minecraft.getInstance();
        var text = new ArrayList<ClientTooltipComponent>();
        for (var line : Screen.getTooltipFromItem(minecraft, comparedStack)) text.add(createLine(line));
        text.add(1, createLine(Component.translatable("astra_tooltips.compare.used").withStyle(ChatFormatting.GRAY)));
        var lines = TooltipCard.wrap(comparedStack, text, font, false, false);
        int width = 0, height = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            width = Math.max(width, line.getWidth(font));
            height += line.getHeight(font);
        }

        int totalWidth = width + 2 * TooltipRenderer.getPaddingX(), totalHeight = height + 2 * TooltipRenderer.getPaddingY();
        int x, y = Math.max(2, Math.min(boxTop, graphics.guiHeight() - totalHeight - 2));
        if (boxLeft - GAP - totalWidth >= 2) x = boxLeft - GAP - totalWidth;
        else if (boxRight + GAP + totalWidth <= graphics.guiWidth() - 2) x = boxRight + GAP;
        else {
            x = Math.max(2, Math.min(boxLeft, graphics.guiWidth() - totalWidth - 2));
            if (boxBottom + GAP + totalHeight <= graphics.guiHeight() - 2) y = boxBottom + GAP;
            else if (boxTop - GAP - totalHeight >= 2) y = boxTop - GAP - totalHeight;
            else return;
        }

        var tier = Tier.of(comparedStack);
        LOOK.tier = tier;
        LOOK.foil = Tier.hasFoil(comparedStack);
        LOOK.color = LOOK.oldColor = SigilTheme.getColor(comparedStack, tier);
        LOOK.alpha = alpha;
        LOOK.durability = comparedStack.isDamageableItem() ? getRemainingDurability(comparedStack) / (float) comparedStack.getMaxDamage()
                : 1;
        LOOK.durabilityVisibility = comparedStack.isDamageableItem() ? 1 : 0;
        LOOK.changedAt = changed;
        LOOK.closing = closing;
        LOOK.secondary = true;
        graphics.nextStratum();
        TooltipManager.drawOverlay(graphics, LOOK, lines, font, x + TooltipRenderer.getPaddingX(), y + TooltipRenderer.getPaddingY(), width,
                height, width, height, Util.getMillis());
    }
}
