package dev.mobtotem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** 토템 진행 중 왼쪽 위에 등급별 카운터 표시 */
public final class Hud {
    private Hud() {}

    private static final int BG = 0x80000000;

    private record Line(String text, int color) {}

    public static void render(GuiGraphics g) {
        MobTotemCounterClient mod = MobTotemCounterClient.get();
        if (mod == null || !mod.config().hudEnabled) return;
        TotemSession s = mod.tracker().session();
        if (s == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen instanceof TotemScreen) return;

        List<Line> lines = new ArrayList<>();
        String title = "Mob Totem  " + TotemSession.time(s.remainingSeconds()) + " left";
        lines.add(new Line(title, Colors.GOLD));
        if (!s.inRange) lines.add(new Line("Out of range - paused", Colors.DARK_GRAY));
        lines.add(new Line("Kills: " + TotemSession.num(s.kills), Colors.WHITE));
        for (TotemSession.Tier tier : TotemSession.Tier.values()) {
            lines.add(new Line(tier.label + ": " + TotemSession.num(s.boxCount(tier)), tier.color));
        }
        lines.add(new Line("Emeralds: " + TotemSession.num(s.emeralds), Colors.EMERALD));
        lines.add(new Line("Other: " + TotemSession.num(s.otherCount()), Colors.OTHER));

        Font font = mc.font;
        int x = mod.config().hudX, y = mod.config().hudY;
        int lh = font.lineHeight + 1;
        int w = 0;
        for (Line line : lines) w = Math.max(w, font.width(line.text()));
        g.fill(x - 2, y - 2, x + w + 2, y + lines.size() * lh + 1, BG);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i).text(), x, y + i * lh, lines.get(i).color(), true);
        }
    }
}
