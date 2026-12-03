package dev.mobtotem;

import net.minecraft.ChatFormatting;

/** 화면/HUD용 ARGB 색상 (마인크래프트 기본 색상 코드와 같은 색) */
public final class Colors {
    private Colors() {}

    public static final int MYTHIC = 0xFFAA00AA;     // 짙은 보라 (§5)
    public static final int FABLED = 0xFFFF5555;     // 빨강 (§c)
    public static final int LEGENDARY = 0xFF55FFFF;  // 하늘색 (§b)
    public static final int RARE = 0xFFFF55FF;       // 보라 (§d)
    public static final int UNIQUE = 0xFFFFFF55;     // 노랑 (§e)
    public static final int EMERALD = 0xFF55FF55;    // 연두 (§a)
    public static final int OTHER = 0xFFAAAAAA;      // 회색 (§7)
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GOLD = 0xFFFFAA00;
    public static final int DARK_GRAY = 0xFF555555;

    /** 채팅용 */
    public static ChatFormatting chat(int argb) {
        return switch (argb) {
            case MYTHIC -> ChatFormatting.DARK_PURPLE;
            case FABLED -> ChatFormatting.RED;
            case LEGENDARY -> ChatFormatting.AQUA;
            case RARE -> ChatFormatting.LIGHT_PURPLE;
            case UNIQUE -> ChatFormatting.YELLOW;
            case EMERALD -> ChatFormatting.GREEN;
            case OTHER -> ChatFormatting.GRAY;
            case GOLD -> ChatFormatting.GOLD;
            case DARK_GRAY -> ChatFormatting.DARK_GRAY;
            default -> ChatFormatting.WHITE;
        };
    }
}
