package dev.mobtotem;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 내가 버린 아이템 판별. (다른 플레이어가 버린 아이템은 Wynncraft에서 보이지 않으므로 신경 쓰지 않음)
 *
 * 서버는 "누가 던졌는지"를 클라이언트에 보내주지 않으므로, 마인크래프트가 아이템을 던지는
 * 고정된 방식을 이용한다: 던진 아이템은 정확히 [플레이어 위치, 눈 높이 - 0.3]에서 생긴다.
 * Q키/인벤토리 던지기 순간의 내 위치를 기록해 두고, 아이템 생성 패킷의 정확한 생성 위치가
 * 그 점과 일치하면 내가 버린 것으로 본다. 몹 드롭은 몹 위치에서 생기므로 걸리지 않는다.
 */
public final class DropTracker {
    private DropTracker() {}

    private record Spawn(double x, double y, double z, double vx, double vy, double vz, long time) {}

    private record LocalDrop(double x, double y, double z, long time) {}

    /** 내가 버린 뒤 이 시간 안에 생긴 아이템만 비교 */
    private static final long LOCAL_WINDOW_MS = 3000;
    /** 내가 버린 위치와의 허용 오차 (블록) */
    private static final double LOCAL_TOLERANCE = 0.35;

    /** 엔티티 id → 생성 정보 (네트워크 스레드에서도 기록될 수 있어 동시성 맵 사용) */
    private static final Map<Integer, Spawn> SPAWNS = new ConcurrentHashMap<>();
    private static final Deque<LocalDrop> LOCAL_DROPS = new ArrayDeque<>();

    /** 아이템 엔티티 생성 패킷 수신 시 */
    public static void onItemSpawn(int id, double x, double y, double z, double vx, double vy, double vz) {
        if (SPAWNS.size() > 4096) SPAWNS.clear();
        SPAWNS.put(id, new Spawn(x, y, z, vx, vy, vz, System.currentTimeMillis()));
    }

    /** Q키·인벤토리 던지기 직전에 호출 (메인 스레드) */
    public static void onLocalDrop(ItemStack stack, Player player) {
        if (stack == null || stack.isEmpty() || player == null) return;
        LOCAL_DROPS.addLast(new LocalDrop(player.getX(), player.getEyeY() - 0.3, player.getZ(), System.currentTimeMillis()));
        while (LOCAL_DROPS.size() > 64) LOCAL_DROPS.removeFirst();
    }

    /** 월드 이동 시 */
    public static void clear() {
        SPAWNS.clear();
        LOCAL_DROPS.clear();
    }

    /** 마지막 판정 설명 (debugChat용) */
    public static String lastReason = "";

    /** 새로 보인 아이템이 내가 버린 것이면 true (메인 스레드) */
    public static boolean isMyDrop(ItemEntity item) {
        lastReason = "";
        long now = System.currentTimeMillis();
        while (!LOCAL_DROPS.isEmpty() && now - LOCAL_DROPS.peekFirst().time() > LOCAL_WINDOW_MS) LOCAL_DROPS.removeFirst();

        Spawn s = SPAWNS.remove(item.getId());
        if (s == null) {
            // 생성 패킷을 못 봤으면(이미 있던 아이템 등) 막 생긴 아이템일 때만 현재 위치로 대신 판단
            if (item.tickCount > 2) return false;
            Vec3 p = item.position(), v = item.getDeltaMovement();
            s = new Spawn(p.x, p.y, p.z, v.x, v.y, v.z, now);
        }

        // 내가 버린 위치와 일치
        Iterator<LocalDrop> it = LOCAL_DROPS.iterator();
        while (it.hasNext()) {
            LocalDrop d = it.next();
            if (Math.abs(s.x() - d.x()) <= LOCAL_TOLERANCE
                    && Math.abs(s.z() - d.z()) <= LOCAL_TOLERANCE
                    && Math.abs(s.y() - d.y()) <= LOCAL_TOLERANCE) {
                it.remove();
                lastReason = "your drop";
                return true;
            }
        }

        lastReason = String.format(java.util.Locale.ROOT, "spawn %.2f %.2f %.2f", s.x(), s.y(), s.z());
        return false;
    }
}
