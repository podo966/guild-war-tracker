package dev.mobtotem;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/mobtotemcounter.json (게임 시작 시 1회 읽음, 없으면 기본값으로 생성) */
public final class MtcConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public String _readme = "Changes apply after restarting the game. "
            + "Model data values are the custom_model_data floats of each item box tier. "
            + "The key to open the result screen can be changed in Options > Controls (Mob Totem Counter). "
            + "Only the last result is kept (mobtotemcounter-last.json).";

    /** Wynncraft 서버에 접속했을 때만 동작 */
    public boolean onlyOnWynncraft = true;

    /** 토템 진행 중 화면에 카운터 표시 */
    public boolean hudEnabled = true;
    public int hudX = 4;
    public int hudY = 4;

    /** true면 토템 중 새 아이템이 생길 때마다 채팅에 판정 결과 표시 (파일에 저장하지 않음, 점검용) */
    public boolean debugChat = false;

    /** 아이템박스 등급별 custom_model_data floats 값 */
    public float mythicModelData = 2725f;
    public float fabledModelData = 2723f;
    public float legendaryModelData = 2724f;
    public float rareModelData = 2726f;
    public float uniqueModelData = 2728f;

    public static MtcConfig load(Path file) {
        MtcConfig cfg = null;
        try {
            if (Files.exists(file)) {
                cfg = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), MtcConfig.class);
            }
        } catch (Exception e) {
            MobTotemCounterClient.LOGGER.warn("Failed to read config, using defaults: {}", e.toString());
        }
        if (cfg == null) cfg = new MtcConfig();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(cfg), StandardCharsets.UTF_8);
        } catch (Exception e) {
            MobTotemCounterClient.LOGGER.warn("Failed to write config: {}", e.toString());
        }
        return cfg;
    }
}
