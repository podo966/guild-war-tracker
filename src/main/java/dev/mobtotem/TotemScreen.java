package dev.mobtotem;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 단축키로 여는 결과 화면.
 * 몹토템 진행 중이면 현재 상황, 아니면 마지막 기록을 보여준다.
 * 등급/Other 제목을 클릭하면 아이템 목록을 접었다 폈다 한다. 마우스 휠로 스크롤.
 */
public final class TotemScreen extends Screen {

    /** section이 null이 아니면 클릭으로 접고 펴는 제목 줄 */
    private record Line(String text, int color, int indent, String section) {}

    private record Hit(int y1, int y2, String section) {}

    private static final int PANEL_BG = 0xC0101010;
    private static final int PANEL_BORDER = 0xFF404040;
    private static final int HOVER_BG = 0x30FFFFFF;
    private static final String OTHER_SECTION = "OTHER";

    /** 접힌 항목 (게임을 끄기 전까지 유지) */
    private static final Set<String> COLLAPSED = new HashSet<>();

    private double scroll;

    // 마지막으로 그린 위치 (클릭 판정용)
    private final List<Hit> hits = new ArrayList<>();
    private int areaLeft, areaRight, areaTop, areaBottom;

    public TotemScreen() {
        super(Component.literal("Mob Totem Counter"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 20;
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            String section = sectionAt(event.x(), event.y());
            if (section != null) {
                if (!COLLAPSED.remove(section)) COLLAPSED.add(section);
                return true;
            }
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    private String sectionAt(double mx, double my) {
        if (mx < areaLeft || mx > areaRight || my < areaTop || my > areaBottom) return null;
        for (Hit h : hits) {
            if (my >= h.y1() && my < h.y2()) return h.section();
        }
        return null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int lh = font.lineHeight + 3;
        int panelW = Math.min(360, width - 20);
        int left = (width - panelW) / 2;
        int top = 16;
        int bottom = height - 16;

        g.fill(left - 1, top - 1, left + panelW + 1, bottom + 1, PANEL_BORDER);
        g.fill(left, top, left + panelW, bottom, PANEL_BG);

        // 고정 머리말
        TotemSession s = MobTotemCounterClient.get().tracker().currentOrLast();
        int y = top + 6;
        g.drawString(font, "Mob Totem Counter", left + 8, y, Colors.GOLD, true);
        y += lh;
        g.drawString(font, status(s), left + 8, y, s != null && s.active() ? Colors.EMERALD : Colors.OTHER, true);
        y += lh + 3;
        g.fill(left + 6, y - 3, left + panelW - 6, y - 2, PANEL_BORDER);

        // 스크롤 영역
        List<Line> lines = body(s);
        areaLeft = left;
        areaRight = left + panelW;
        areaTop = y;
        areaBottom = bottom - 6;
        int contentH = lines.size() * lh;
        int maxScroll = Math.max(0, contentH - (areaBottom - areaTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        hits.clear();
        String hovered = null;
        g.enableScissor(areaLeft, areaTop, areaRight, areaBottom);
        int ly = areaTop - (int) scroll;
        for (Line line : lines) {
            if (line.section() != null) {
                hits.add(new Hit(ly - 1, ly + lh - 1, line.section()));
                boolean hover = mouseX >= areaLeft && mouseX <= areaRight && mouseY >= Math.max(ly - 1, areaTop)
                        && mouseY < Math.min(ly + lh - 1, areaBottom);
                if (hover) {
                    hovered = line.section();
                    g.fill(left + 4, ly - 1, left + panelW - 8, ly + lh - 2, HOVER_BG);
                }
            }
            if (ly + lh >= areaTop && ly <= areaBottom) {
                g.drawString(font, line.text(), left + 8 + line.indent() * 12, ly, line.color(), true);
            }
            ly += lh;
        }
        g.disableScissor();

        // 스크롤바
        if (maxScroll > 0) {
            int areaH = areaBottom - areaTop;
            int barH = Math.max(12, areaH * areaH / contentH);
            int barY = areaTop + (int) ((areaH - barH) * (scroll / maxScroll));
            g.fill(left + panelW - 5, barY, left + panelW - 2, barY + barH, 0xFF808080);
        }

        // 아래 안내
        String hint = hovered != null ? "Click to " + (COLLAPSED.contains(hovered) ? "expand" : "collapse")
                : "Click a category to expand / collapse";
        g.drawString(font, hint, left + panelW - font.width(hint) - 6, bottom + 4, Colors.DARK_GRAY, false);
    }

    private static String status(TotemSession s) {
        if (s == null) return "No mob totem record yet";
        String owners = s.owners.isEmpty() ? "" : String.join(", ", s.owners) + "  |  ";
        if (s.active()) {
            return "Active  |  " + owners + TotemSession.time(s.remainingSeconds()) + " left"
                    + (s.inRange ? "" : "  (out of range - paused)");
        }
        String when = new SimpleDateFormat("MM-dd HH:mm").format(new Date(s.startMillis));
        return "Last totem  |  " + owners + when + "  |  " + TotemSession.time(s.durationSeconds());
    }

    private static List<Line> body(TotemSession s) {
        List<Line> out = new ArrayList<>();
        if (s == null) {
            out.add(new Line("Use a mob totem and the results will appear here.", Colors.OTHER, 0, null));
            return out;
        }

        out.add(new Line("Mobs killed: " + TotemSession.num(s.kills), Colors.WHITE, 0, null));
        out.add(new Line("", Colors.WHITE, 0, null));

        for (TotemSession.Tier tier : TotemSession.Tier.values()) {
            section(out, tier.name(), tier.label, s.boxCount(tier), s.boxes(tier), tier.color);
        }
        out.add(new Line("", Colors.WHITE, 0, null));

        String em = "Emeralds: " + TotemSession.num(s.emeralds);
        if (s.emeralds >= 64) em += "  (" + TotemSession.emeraldBreakdown(s.emeralds) + ")";
        out.add(new Line(em, Colors.EMERALD, 0, null));
        out.add(new Line("", Colors.WHITE, 0, null));

        section(out, OTHER_SECTION, "Other", s.otherCount(), s.others, Colors.OTHER);
        return out;
    }

    /** 접고 펼 수 있는 항목: 제목 줄 + (펼쳐져 있으면) 아이템 목록 */
    private static void section(List<Line> out, String key, String label, int total,
                                Map<String, Integer> items, int color) {
        boolean collapsed = COLLAPSED.contains(key);
        String arrow = items.isEmpty() ? "   " : (collapsed ? "▶ " : "▼ ");
        String kinds = items.isEmpty() ? "" : "  (" + items.size() + (items.size() == 1 ? " kind)" : " kinds)");
        out.add(new Line(arrow + label + ": " + TotemSession.num(total) + kinds, color, 0, items.isEmpty() ? null : key));
        if (collapsed) return;
        for (Map.Entry<String, Integer> e : TotemSession.sorted(items)) {
            out.add(new Line(e.getKey() + "  x" + e.getValue(), color, 1, null));
        }
    }
}
