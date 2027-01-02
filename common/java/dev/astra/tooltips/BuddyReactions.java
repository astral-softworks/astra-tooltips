package dev.astra.tooltips;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

final class BuddyReactions {

    private static final long DOZE = 8000;

    enum Mood { IDLE, SNIFF, YUCK, HIDE, CRY }

    record BuddyState(Mood mood, int helmet, boolean asleep, long age) {}

    private static final BuddyState CALM = new BuddyState(Mood.IDLE, -1, false, 0);
    private static BuddyState feeling = CALM;

    private BuddyReactions() {}

    static BuddyState getState() {
        return feeling;
    }

    static void clear() {
        feeling = CALM;
    }

    static void update(ItemStack stack, long age) {
        clear();
        if (!Config.get().reactions || stack.isEmpty()) return;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        var mood = Mood.IDLE;
        if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= stack.getMaxDamage() * 0.15f) mood = Mood.CRY;
        else if (id.contains("tnt") || id.equals("creeper_head") || id.equals("end_crystal") || id.equals("fire_charge")) mood = Mood.HIDE;
        else if (id.equals("rotten_flesh") || id.equals("spider_eye") || id.equals("poisonous_potato")
                || id.equals("pufferfish")) mood = Mood.YUCK;
        else if (stack.has(DataComponents.FOOD)) mood = Mood.SNIFF;
        var worn = stack.get(DataComponents.EQUIPPABLE);
        boolean armor = stack.isDamageableItem() && worn != null && worn.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
        boolean asleep = age > DOZE && (mood == Mood.IDLE || mood == Mood.SNIFF);
        feeling = new BuddyState(mood, armor ? getHelmetColor(id) : -1, asleep, age);
    }

    private static int getHelmetColor(String id) {
        if (id.startsWith("netherite")) return 0x5A4E55;
        if (id.startsWith("diamond")) return 0x5FE0D8;
        if (id.startsWith("golden")) return 0xF7D54A;
        if (id.startsWith("leather")) return 0xA9683E;
        if (id.startsWith("chainmail")) return 0x8D949C;
        if (id.startsWith("turtle")) return 0x4DBB55;
        if (id.startsWith("copper")) return 0xD97B52;
        return 0xD6DADF;
    }
}
