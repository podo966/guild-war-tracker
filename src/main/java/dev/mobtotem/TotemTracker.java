package dev.mobtotem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 매 틱 주변 엔티티를 훑는다.
 *  - "<이름>'s Mob Totem" 이름표가 보이면 세션 시작 / 집계 진행
 *  - 처치 수는 Wynncraft가 띄우는 "[+N Combat XP]" 처치 라벨 개수로 셈
 *  - 내가 버린 아이템은 세지 않음 (DropTracker)
 *  - 토템이 안 보이면 세션은 유지(타이머 계속 흐름)하되 집계만 멈춤
 *  - 타이머가 끝나거나 "... Mob Totem has run out" 메시지가 오면 세션 종료
 */
public final class TotemTracker {

    /** 플레이어 이름 + 's Mob Totem (’ 같은 굽은 따옴표도 허용) */
    private static final Pattern TOTEM = Pattern.compile("(\\S+?)['’`´]s?\\s+Mob Totem", Pattern.CASE_INSENSITIVE);
    private static final Pattern RUN_OUT = Pattern.compile("(\\S+?)['’`´]s?\\s+Mob Totem has run out", Pattern.CASE_INSENSITIVE);
    /** Wynncraft 처치 라벨: "[+123 Combat XP] ... [Self]" (내가 잡았거나 같이 잡은 몹마다 하나씩 뜸) */
    private static final String KILL_LABEL = "Combat XP]";
    /** "1m 50s", "45s", "5m" 등 (모래시계 아이콘 등 앞 글자는 무시) */
    private static final Pattern TIMER = Pattern.compile("(?:(\\d+)\\s*m)?\\s*(?:(\\d+)\\s*s)?\\s*$");

    /** 타이머가 0이 된 뒤 이만큼 더 기다렸다가 종료 (서버 시계 오차 대비) */
    private static final long END_GRACE_MS = 3000;

    private final MtcConfig config;

    private TotemSession session;
    private TotemSession last;

    private ClientLevel lastLevel;
    private boolean wasInRange;
    /** 세션이 끝난 뒤 남아 있는 토템(0초 표시 등)으로 새 세션이 바로 시작되지 않게 막음 */
    private boolean suppress;
    /** 토템이 없을 때 검사 간격용 틱 카운터 */
    private int idleTicks;
    /** 토템이 없을 때 이 틱마다 한 번만 검사 (10틱 = 0.5초) */
    private static final int IDLE_SCAN_INTERVAL = 10;

    /** 이미 본 아이템 엔티티 / 이미 본 처치 라벨 (집계 안 하는 동안에도 기록 → 나중에 다시 세지 않음) */
    /** UUID 기준이라 멀리 갔다 돌아와 다시 로드된 아이템도 이미 본 것으로 처리됨 (접속 종료 시에만 초기화) */
    private final SeenSet seenItems = new SeenSet();
    private final SeenSet seenKillLabels = new SeenSet();

    public TotemTracker(MtcConfig config, TotemSession last) {
        this.config = config;
        this.last = last;
    }

    /** 진행 중인 세션 (없으면 null) */
    public TotemSession session() {
        return session;
    }

    /** 진행 중이면 현재 세션, 아니면 마지막 기록 */
    public TotemSession currentOrLast() {
        return session != null ? session : last;
    }

    /** 접속 종료 시 */
    public void disconnect() {
        if (session != null) finish();
        seenItems.clear();
        seenKillLabels.clear();
        lastLevel = null;
        wasInRange = false;
        suppress = false;
    }

    /** 채팅 메시지 (색상 코드 제거된 문자열) */
    public void onChat(String text) {
        if (session == null) return;
        Matcher m = RUN_OUT.matcher(text);
        if (m.find()) {
            String owner = m.group(1);
            for (String o : session.owners) {
                if (o.equalsIgnoreCase(owner)) {
                    finish();
                    return;
                }
            }
        }
    }

    public void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        // 렉 줄이기: 진행 중인 토템이 없으면 0.5초에 한 번만 주변을 검사
        if (session == null && level == lastLevel && ++idleTicks < IDLE_SCAN_INTERVAL) return;
        idleTicks = 0;

        // 월드(서버) 이동: 엔티티 번호가 새로 매겨지므로 기록 초기화, 첫 틱은 집계하지 않음
        boolean baseline = false;
        if (level != lastLevel) {
            // (던전 등 다른 차원에 갔다 와도 같은 아이템을 다시 세지 않도록 기록은 지우지 않음)
            lastLevel = level;
            DropTracker.clear();
            baseline = true;
        }

        List<Entity> totemEntities = new ArrayList<>(2);
        List<String> owners = new ArrayList<>(2);
        List<Entity> timerEntities = new ArrayList<>(2);
        List<Integer> timerValues = new ArrayList<>(2);
        List<ItemEntity> newItems = new ArrayList<>();
        int newKills = 0;

        for (Entity e : level.entitiesForRendering()) {

            // ── 아이템
            if (e instanceof ItemEntity item) {
                if (!seenItems.contains(e.getUUID())) {
                    ItemStack stack = item.getItem();
                    if (!stack.isEmpty()) { // 데이터가 아직 안 왔으면 다음 틱에 다시 봄
                        seenItems.add(e.getUUID());
                        newItems.add(item);
                    }
                }
                continue;
            }

            // 렉 줄이기: 아이템과 텍스트 디스플레이 말고는 바로 건너뜀
            if (!(e instanceof Display.TextDisplay display)) continue;

            // ── 토템 이름표 / 타이머 / 처치 라벨
            Component raw = display.getText();
            if (raw == null) continue;
            String text = TextUtil.clean(raw.getString());
            if (text.isEmpty()) continue;

            if (text.contains(KILL_LABEL)) {
                if (seenKillLabels.add(e.getUUID())) newKills++;
                continue;
            }
            Matcher m = TOTEM.matcher(text);
            if (m.find()) {
                totemEntities.add(e);
                owners.add(m.group(1));
                int t = parseTimer(text.substring(m.end()));
                if (t >= 0) {
                    timerEntities.add(e);
                    timerValues.add(t);
                }
            } else if (text.length() <= 20) {
                int t = parseTimer(text);
                if (t >= 0) {
                    timerEntities.add(e);
                    timerValues.add(t);
                }
            }
        }

        boolean visible = !totemEntities.isEmpty() && (!config.onlyOnWynncraft || MobTotemCounterClient.isOnWynncraft());

        // 보이는 토템들의 남은 시간 중 가장 긴 값
        int timer = -1;
        if (visible) {
            for (Entity t : totemEntities) timer = Math.max(timer, nearestTimer(t, timerEntities, timerValues));
        }

        long now = System.currentTimeMillis();

        if (session == null) {
            if (!visible) {
                suppress = false;
            } else if (!suppress || timer >= 10) {
                // 새 토템 시작
                suppress = false;
                session = new TotemSession();
                wasInRange = false;
            }
        }

        if (session != null) {
            if (visible) {
                for (String o : owners) session.addOwner(o);
                if (timer >= 0) session.expectedEndMillis = now + timer * 1000L;
            }
            session.inRange = visible;

            // 집계: 토템이 보이고, 직전 틱에도 보였을 때만 (막 다시 들어온 틱의 아이템은 원래 있던 것일 수 있음)
            if (visible && wasInRange && !baseline) {
                session.kills += newKills;
                for (ItemEntity item : newItems) classify(item, level);
            }
            wasInRange = visible;

            if (now >= session.expectedEndMillis + END_GRACE_MS) finish();
        }
    }

    private void finish() {
        TotemSession s = session;
        session = null;
        wasInRange = false;
        suppress = true;
        if (s == null) return;
        s.endMillis = Math.min(System.currentTimeMillis(), s.expectedEndMillis);
        s.inRange = false;
        last = s;
        MobTotemCounterClient.get().onSessionEnd(s);
    }

    // ───────────────────────────────── 분류

    private void classify(ItemEntity entity, ClientLevel level) {
        ItemStack stack = entity.getItem();
        int count = stack.getCount();
        String name = itemName(entity, stack);

        if (DropTracker.isMyDrop(entity)) { // 내가 버린 아이템
            debug("IGNORED " + name + " x" + count + " (" + DropTracker.lastReason + ")");
            return;
        }
        debug("COUNTED " + name + " x" + count + " (" + DropTracker.lastReason + ")");

        TotemSession.Tier tier = boxTier(stack);
        if (tier != null) {
            session.addBox(tier, name, count);
        } else if (stack.is(Items.EMERALD)) {
            session.emeralds += count;
        } else if (stack.is(Items.EMERALD_BLOCK)) {
            session.emeralds += 64L * count;
        } else {
            session.addOther(name, count);
        }
    }

    private void debug(String msg) {
        if (!config.debugChat) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null) mc.gui.getChat().addMessage(Component.literal("[MTC] " + msg));
    }

    private TotemSession.Tier boxTier(ItemStack stack) {
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd == null) return null;
        for (Float f : cmd.floats()) {
            if (f == null) continue;
            if (same(f, config.mythicModelData)) return TotemSession.Tier.MYTHIC;
            if (same(f, config.fabledModelData)) return TotemSession.Tier.FABLED;
            if (same(f, config.legendaryModelData)) return TotemSession.Tier.LEGENDARY;
            if (same(f, config.rareModelData)) return TotemSession.Tier.RARE;
            if (same(f, config.uniqueModelData)) return TotemSession.Tier.UNIQUE;
        }
        return null;
    }

    private static boolean same(float a, float b) {
        return Math.abs(a - b) < 0.01f;
    }

    /** 아이템 커스텀 네임 → 엔티티 이름표 → 기본 이름 순 */
    private static String itemName(ItemEntity entity, ItemStack stack) {
        String s0 = stackCustomName(stack);
        if (!s0.isEmpty()) return s0;
        Component entityName = entity.getCustomName();
        if (entityName != null) {
            String s = TextUtil.clean(entityName.getString());
            if (!s.isEmpty()) return s;
        }
        return TextUtil.clean(stack.getHoverName().getString());
    }

    /** 아이템의 커스텀 네임 (없으면 빈 문자열) */
    public static String stackCustomName(ItemStack stack) {
        Component custom = stack.get(DataComponents.CUSTOM_NAME);
        return custom == null ? "" : TextUtil.clean(custom.getString());
    }

    // ───────────────────────────────── 이름표 읽기

    /** "1m 50s" → 110, 형식이 아니면 -1 */
    private static int parseTimer(String text) {
        String t = text.trim();
        if (t.isEmpty()) return -1;
        Matcher m = TIMER.matcher(t);
        if (!m.find() || (m.group(1) == null && m.group(2) == null)) return -1;
        // 타이머 앞에 다른 글자(아이콘 제외)가 붙어 있으면 타이머가 아님
        String before = t.substring(0, m.start()).replaceAll("[^A-Za-z0-9]", "");
        if (!before.isEmpty()) return -1;
        int min = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
        int sec = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        return min * 60 + sec;
    }

    /** 토템 이름표에서 가장 가까운(4블록 이내) 타이머 */
    private static int nearestTimer(Entity totem, List<Entity> timers, List<Integer> values) {
        Vec3 pos = totem.position();
        double best = 16.0;
        int value = -1;
        for (int i = 0; i < timers.size(); i++) {
            double d = timers.get(i).position().distanceToSqr(pos);
            if (d <= best) {
                best = d;
                value = values.get(i);
            }
        }
        return value;
    }
}
