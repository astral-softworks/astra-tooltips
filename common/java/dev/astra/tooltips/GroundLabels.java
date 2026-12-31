package dev.astra.tooltips;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A small card over each rare item lying around, so it isn't walked past. */
public final class GroundLabels {

    private static final double RANGE = 16;
    private static final int MOST = 6;
    private static final float IN = 140;
    private static final float OUT = 160;
    private static final int GAP = 2;

    private static final class Label {
        final Tooltips.Look look = new Tooltips.Look();
        ItemStack stack;
        Vec3 at;
        int count;
        float shown;
        // How far it has been pushed up to keep clear of nearer labels.
        float lift;
        boolean wanted;
    }

    // By entity id.
    private static final Map<Integer, Label> LABELS = new HashMap<>();
    private static Object level;
    private static long time;

    private GroundLabels() {}

    public static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        var minecraft = Minecraft.getInstance();
        var config = Config.get();
        long now = Util.getMillis();
        float passed = Math.min(now - time, 100);
        time = now;
        if (level != minecraft.level) {
            LABELS.clear();
            level = minecraft.level;
        }
        if (!config.enabled || !config.groundLabels || minecraft.level == null || minecraft.player == null || minecraft.screen != null || minecraft.options.hideGui) {
            LABELS.clear();
            return;
        }
        look(minecraft, delta.getGameTimeDeltaPartialTick(false));
        if (LABELS.isEmpty()) return;

        var camera = minecraft.gameRenderer.getMainCamera();
        var eye = camera.position();
        var sorted = new ArrayList<>(LABELS.entrySet());
        sorted.sort(Comparator.comparingDouble(v -> v.getValue().at.distanceToSqr(eye)));

        // Whole screen pixels for every pixel of the card, one size under the rest of the screen, so it stays crisp.
        int gui = minecraft.getWindow().getGuiScale();
        float scale = Math.max(1, gui - 1) / (float) gui;
        var placed = new ArrayList<float[]>();
        var cards = new ArrayList<Runnable>();
        for (var entry : sorted) {
            var label = entry.getValue();
            label.shown = !config.animation ? label.wanted ? 1 : 0
                    : Mth.clamp(label.shown + (label.wanted ? passed / IN : -passed / OUT), 0, 1);
            if (label.shown <= 0) continue;
            var forward = camera.forwardVector();
            var away = label.at.subtract(eye);
            if (away.x * forward.x() + away.y * forward.y() + away.z * forward.z() < 0.3) continue;
            var point = minecraft.gameRenderer.projectPointToScreen(label.at);
            float x = (float) (point.x + 1) / 2 * graphics.guiWidth();
            float y = (float) (1 - point.y) / 2 * graphics.guiHeight();

            var name = label.stack.getHoverName().copy();
            var more = label.count > 1 ? " x" + label.count : "";
            name.append(more);
            var text = List.of(ClientTooltipComponent.create(name.getVisualOrderText()));
            Card.more = more;
            var lines = Card.wrap(label.stack, text, minecraft.font, false, true);
            Card.more = "";
            int width = 0, height = lines.size() == 1 ? -2 : 0;
            for (var line : lines) {
                width = Math.max(width, line.getWidth(minecraft.font));
                height += line.getHeight(minecraft.font);
            }
            float across = (width + 2 * Painter.padX()) * scale, down = (height + 2 * Painter.padY()) * scale;
            float left = x - across / 2, top = y - down;
            if (left > graphics.guiWidth() || left + across < 0 || top > graphics.guiHeight() || y < 0) continue;

            // Nearer labels were placed first, and stay put. This one goes up until it is clear of them.
            float free = top;
            for (boolean moved = true; moved; ) {
                moved = false;
                for (var other : placed) {
                    if (left < other[2] && left + across > other[0] && free < other[3] + GAP && free + down + GAP > other[1]) {
                        free = other[1] - down - GAP;
                        moved = true;
                    }
                }
            }
            placed.add(new float[]{left, free, left + across, free + down});
            float wanted = top - free;
            label.lift = config.animation && label.shown > 0.2f ? wanted + (label.lift - wanted) * (float) Math.exp(-passed / 90) : wanted;

            int cardWidth = width, cardHeight = height;
            float bottom = y - label.lift;
            cards.add(() -> card(graphics, label, lines, x, bottom, cardWidth, cardHeight, scale, now));
        }
        // Farthest first, so nearer cards lie on top.
        for (int i = cards.size() - 1; i >= 0; i--) cards.get(i).run();
        LABELS.values().removeIf(v -> !v.wanted && v.shown <= 0);
    }

    /** Notes which items deserve a label now. */
    private static void look(Minecraft minecraft, float partial) {
        LABELS.values().forEach(v -> v.wanted = false);
        var player = minecraft.player;
        var eye = minecraft.gameRenderer.getMainCamera().position();
        var near = minecraft.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(RANGE), v -> {
            var kind = Kind.of(v.getItem());
            return kind != Kind.COMMON && kind != Kind.UNCOMMON && v.distanceToSqr(player) <= RANGE * RANGE;
        });
        near.sort(Comparator.comparingDouble(v -> v.distanceToSqr(player)));
        var taken = new ArrayList<ItemEntity>();
        next:
        for (var item : near) {
            // Alike items in a heap share one label.
            for (var other : taken) {
                if (other.distanceToSqr(item) < 2.25 && ItemStack.isSameItemSameComponents(other.getItem(), item.getItem())) {
                    LABELS.get(other.getId()).count += item.getItem().getCount();
                    LABELS.remove(item.getId());
                    continue next;
                }
            }
            if (taken.size() == MOST) continue;
            var at = item.getPosition(partial).add(0, 0.55, 0);
            // Nothing shows through walls.
            var hit = minecraft.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) continue;
            var label = LABELS.computeIfAbsent(item.getId(), v -> new Label());
            if (label.shown <= 0) label.look.changed = Util.getMillis();
            label.stack = item.getItem().copy();
            label.count = item.getItem().getCount();
            label.at = at;
            label.wanted = true;
            taken.add(item);
        }
        // One that was picked up or hidden fades where it was.
    }

    private static void card(GuiGraphicsExtractor graphics, Label label, List<ClientTooltipComponent> lines, float x, float bottom,
                             int width, int height, float scale, long now) {
        var stack = label.stack;
        var kind = Kind.of(stack);
        var look = label.look;
        look.kind = kind;
        look.foil = Kind.foil(stack);
        look.color = look.oldColor = Config.get().color(kind);
        look.alpha = label.shown * (2 - label.shown);
        look.level = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        look.swing = stack.isDamageableItem() ? 1 : 0;
        look.leaving = !label.wanted;
        look.quiet = true;
        if (look.alpha <= 0.03f) return;

        float pixel = Tooltips.pixel();
        float grow = scale * (0.85f + 0.15f * look.alpha);
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(Math.round(x / pixel) * pixel, Math.round(bottom / pixel) * pixel);
        graphics.pose().scale(grow, grow);
        int left = -width / 2, top = -height - Painter.padY();
        Tooltips.overlay(graphics, look, lines, Minecraft.getInstance().font, left, top, width, height, width, height, now);
        graphics.pose().popMatrix();
    }
}
