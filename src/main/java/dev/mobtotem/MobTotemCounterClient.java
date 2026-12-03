package dev.mobtotem;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 명령어 없음. 설정은 config/mobtotemcounter.json.
 * 단축키(기본 K)로 결과 화면을 연다. 토템이 끝나면 채팅에도 결과를 출력한다.
 */
public final class MobTotemCounterClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("MobTotemCounter");
    private static final Gson GSON = new Gson();
    private static MobTotemCounterClient instance;

    private MtcConfig config;
    private TotemTracker tracker;
    private Path lastFile;
    private KeyMapping openKey;

    public static MobTotemCounterClient get() { return instance; }
    public MtcConfig config() { return config; }
    public TotemTracker tracker() { return tracker; }

    @Override
    public void onInitializeClient() {
        Path dir = FabricLoader.getInstance().getConfigDir();
        config = MtcConfig.load(dir.resolve("mobtotemcounter.json"));
        lastFile = dir.resolve("mobtotemcounter-last.json");
        tracker = new TotemTracker(config, loadLast());
        instance = this;

        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mobtotemcounter.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mobtotemcounter", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                tracker.tick(client);
            } catch (Throwable t) {
                LOGGER.error("Tick error", t);
            }
            while (openKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new TotemScreen());
            }
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || message == null) return;
            try {
                tracker.onChat(TextUtil.clean(message.getString()));
            } catch (Throwable t) {
                LOGGER.error("Chat error", t);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> tracker.disconnect()));

        LOGGER.info("Mob Totem Counter loaded");
    }

    static boolean isOnWynncraft() {
        ServerData sd = Minecraft.getInstance().getCurrentServer();
        return sd != null && sd.ip != null && sd.ip.toLowerCase(Locale.ROOT).contains("wynncraft");
    }

    // ───────────────────────────────── 마지막 기록 저장/불러오기

    private TotemSession loadLast() {
        try {
            if (Files.exists(lastFile)) {
                TotemSession s = GSON.fromJson(Files.readString(lastFile, StandardCharsets.UTF_8), TotemSession.class);
                if (s != null && s.endMillis != 0) {
                    if (s.boxes == null) s.boxes = new java.util.HashMap<>();
                    if (s.others == null) s.others = new java.util.HashMap<>();
                    if (s.owners == null) s.owners = new ArrayList<>();
                    return s;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to read last record: {}", e.toString());
        }
        return null;
    }

    private void saveLast(TotemSession s) {
        try {
            Files.writeString(lastFile, GSON.toJson(s), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.warn("Failed to save last record: {}", e.toString());
        }
    }

    // ───────────────────────────────── 종료 처리

    /** 세션 종료: 저장 + 채팅 출력 */
    void onSessionEnd(TotemSession s) {
        saveLast(s);
        List<Component> lines = buildSummary(s);

        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null || mc.level == null) return;
        for (Component c : lines) mc.gui.getChat().addMessage(c);
    }

    private static List<Component> buildSummary(TotemSession s) {
        List<Component> out = new ArrayList<>();
        String owners = s.owners.isEmpty() ? "" : " - " + String.join(", ", s.owners);
        out.add(Component.literal("━━ Mob Totem Result" + owners + " (" + TotemSession.time(s.durationSeconds()) + ") ━━")
                .withStyle(ChatFormatting.GOLD));
        out.add(line("Mobs killed", TotemSession.num(s.kills), Colors.WHITE));

        for (TotemSession.Tier tier : TotemSession.Tier.values()) {
            out.add(line(tier.label, TotemSession.num(s.boxCount(tier)), tier.color));
            for (Map.Entry<String, Integer> e : TotemSession.sorted(s.boxes(tier))) {
                out.add(sub(e.getKey(), e.getValue(), tier.color));
            }
        }

        MutableComponent em = line("Emeralds", TotemSession.num(s.emeralds), Colors.EMERALD);
        if (s.emeralds >= 64) {
            em.append(Component.literal(" (" + TotemSession.emeraldBreakdown(s.emeralds) + ")").withStyle(ChatFormatting.DARK_GRAY));
        }
        out.add(em);

        out.add(line("Other", TotemSession.num(s.otherCount()), Colors.OTHER));
        for (Map.Entry<String, Integer> e : TotemSession.sorted(s.others)) {
            out.add(sub(e.getKey(), e.getValue(), Colors.OTHER));
        }
        return out;
    }

    private static MutableComponent line(String label, String value, int color) {
        return Component.literal(label + ": ").withStyle(Colors.chat(color))
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE));
    }

    private static MutableComponent sub(String name, int count, int color) {
        return Component.literal("  - ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(name).withStyle(Colors.chat(color)))
                .append(Component.literal(" x" + count).withStyle(ChatFormatting.WHITE));
    }
}
