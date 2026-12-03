package dev.mobtotem;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.UUID;

/**
 * 한 번 본 엔티티의 UUID 기록.
 * 엔티티는 멀리 갔다가 돌아와서 다시 로드돼도 UUID가 같으므로, 이미 본 아이템·처치 라벨을 다시 세지 않게 해준다.
 * 메모리가 계속 늘지 않도록 최대 개수를 넘으면 가장 오래된 것부터 지운다.
 */
final class SeenSet {
    private static final int MAX = 20000;
    private final LinkedHashSet<UUID> set = new LinkedHashSet<>();

    /** 처음 보는 UUID면 기록하고 true */
    boolean add(UUID id) {
        if (!set.add(id)) return false;
        if (set.size() > MAX) {
            Iterator<UUID> it = set.iterator();
            for (int i = 0; i < MAX / 10 && it.hasNext(); i++) {
                it.next();
                it.remove();
            }
        }
        return true;
    }

    boolean contains(UUID id) {
        return set.contains(id);
    }

    void clear() {
        set.clear();
    }
}
