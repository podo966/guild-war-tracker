package dev.mobtotem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 몹토템 한 번의 기록.
 * 범위를 벗어나도 세션은 유지되고(타이머는 계속 흐름) 집계만 멈춘다.
 * 마지막 기록은 config/mobtotemcounter-last.json에 저장된다.
 */
public final class TotemSession {

    /** 등급 (표시 순서 = 선언 순서) */
    public enum Tier {
        MYTHIC("Mythic", Colors.MYTHIC),
        FABLED("Fabled", Colors.FABLED),
        LEGENDARY("Legendary", Colors.LEGENDARY),
        RARE("Rare", Colors.RARE),
        UNIQUE("Unique", Colors.UNIQUE);

        public final String label;
        public final int color;

        Tier(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    public static final long TOTEM_DURATION_MS = 5 * 60 * 1000L;

    public long startMillis;
    /** 0이면 진행 중 */
    public long endMillis;
    /** 토템 타이머로 계산한 종료 예정 시각 */
    public long expectedEndMillis;
    public List<String> owners = new ArrayList<>();

    public int kills;
    public long emeralds;
    /** 등급 이름(Tier.name()) → (아이템 이름 → 개수) */
    public Map<String, Map<String, Integer>> boxes = new HashMap<>();
    /** 아이템박스·에메랄드가 아닌 나머지 (이름 → 개수) */
    public Map<String, Integer> others = new HashMap<>();

    /** 지금 토템이 보이는지 (저장하지 않음) */
    public transient boolean inRange;

    public TotemSession() {
        startMillis = System.currentTimeMillis();
        expectedEndMillis = startMillis + TOTEM_DURATION_MS;
    }

    public boolean active() {
        return endMillis == 0;
    }

    public void addOwner(String name) {
        if (!owners.contains(name)) owners.add(name);
    }

    public void addBox(Tier tier, String name, int count) {
        boxes.computeIfAbsent(tier.name(), k -> new HashMap<>())
                .merge(name.isEmpty() ? "(no name)" : name, count, Integer::sum);
    }

    public void addOther(String name, int count) {
        others.merge(name.isEmpty() ? "(no name)" : name, count, Integer::sum);
    }

    public Map<String, Integer> boxes(Tier tier) {
        Map<String, Integer> m = boxes.get(tier.name());
        return m == null ? Map.of() : m;
    }

    public int boxCount(Tier tier) {
        return sum(boxes(tier));
    }

    public int otherCount() {
        return sum(others);
    }

    private static int sum(Map<String, Integer> m) {
        int n = 0;
        for (int v : m.values()) n += v;
        return n;
    }

    public int remainingSeconds() {
        long ms = expectedEndMillis - System.currentTimeMillis();
        return (int) Math.max(0, (ms + 999) / 1000);
    }

    public int durationSeconds() {
        long end = endMillis == 0 ? System.currentTimeMillis() : endMillis;
        return (int) Math.max(0, (end - startMillis) / 1000);
    }

    /** 개수 내림차순, 같으면 이름순 */
    public static List<Map.Entry<String, Integer>> sorted(Map<String, Integer> map) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(map.entrySet());
        list.sort((a, b) -> {
            int c = Integer.compare(b.getValue(), a.getValue());
            return c != 0 ? c : a.getKey().compareToIgnoreCase(b.getKey());
        });
        return list;
    }

    public static String num(long n) {
        return String.format(Locale.ROOT, "%,d", n);
    }

    public static String time(int seconds) {
        if (seconds < 0) return "?";
        return (seconds / 60) + "m " + (seconds % 60) + "s";
    }

    /** 에메랄드를 Wynncraft 단위(LE/EB/E)로 */
    public static String emeraldBreakdown(long e) {
        long le = e / 4096, eb = (e % 4096) / 64, em = e % 64;
        StringBuilder sb = new StringBuilder();
        if (le > 0) sb.append(le).append(" LE ");
        if (eb > 0 || le > 0) sb.append(eb).append(" EB ");
        sb.append(em).append(" E");
        return sb.toString();
    }
}
