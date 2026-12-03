# Mob Totem Counter

A simple Wynncraft mod that counts the **item boxes, emeralds and other drops** you get while a **Mob Totem** is active.

When the totem runs out, you get a summary in chat. You can also open a detailed result screen at any time.

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-green) ![Loader](https://img.shields.io/badge/Loader-Fabric-blue)

---

## Features

- **Automatic:** starts counting as soon as a Mob Totem is near you. You don't need a command or any setup.
- **Item boxes by tier:** Mythic, Fabled, Legendary, Rare and Unique, each with a list of which items dropped.
- **Emeralds:** emerald blocks count as 64. The total is also shown in LE / EB / E.
- **Other:** ingredients, materials and every other drop, listed by name.
- **Kills:** the mobs you killed or shared a kill on.
- **HUD:** live counts for each tier in the top-left corner while the totem is active.
- **Result screen:** press **K**. It shows the active totem, or your last totem when none is active. Click a tier or *Other* to expand or collapse its item list. The last result is kept after restarting the game.
- **Leaving the totem's range doesn't stop the timer.** Counting pauses while you are away and resumes when you come back.
- **Items you drop yourself are not counted.**
- **Items that were already on the ground are not counted again** when you walk away and come back.

| Colour | Category |
|---|---|
| Dark purple | Mythic |
| Red | Fabled |
| Aqua | Legendary |
| Light purple | Rare |
| Yellow | Unique |
| Lime | Emeralds |
| Gray | Other |

---

## Installation

1. Install **Fabric Loader** for Minecraft **1.21.11**.
2. Download **[Fabric API](https://modrinth.com/mod/fabric-api)**.
3. Download `mob-totem-counter-x.x.x.jar` from the **[Releases](../../releases)** page.
4. Put both jars in your `.minecraft/mods` folder.

Works with or without Wynntils.

---

## Usage

1. Place a Mob Totem, or join someone else's.
2. Kill mobs. The counter appears in the top-left corner.
3. When the totem runs out, the result is posted in chat.
4. Press **K** to see the full breakdown. You can change the key in *Options → Controls → Mob Totem Counter*.

---

## Settings

`.minecraft/config/mobtotemcounter.json` (restart the game after editing)

| Option | Default | Description |
|---|---|---|
| `hudEnabled` | `true` | Show the counter while a totem is active |
| `hudX`, `hudY` | `4`, `4` | HUD position |
| `onlyOnWynncraft` | `true` | Only work on Wynncraft |
| `debugChat` | `false` | Show in chat whether each new item was counted or ignored (for bug reports) |

---

## Notes

- Only items that drop **while the totem is in sight** are counted.
- Kills are counted from Wynncraft's `[+XP Combat XP]` kill labels.
- Only the last result is saved, so the mod's files don't keep growing over time.
- This is a client-side mod. It only reads what is already shown on your screen and doesn't send anything to the server.

---

## 한국어

몹토템이 켜져 있는 동안 떨어진 **아이템박스(등급별), 에메랄드, 재료 등 기타 아이템**을 세어 주는 Wynncraft 모드입니다.

- **자동 시작:** 몹토템 근처에 가면 바로 세기 시작하고, 토템이 끝나면 채팅에 결과가 나옵니다.
- **결과 화면:** **K 키**로 엽니다. 진행 중인 토템, 또는 마지막 토템 기록을 자세히 볼 수 있습니다. 등급과 기타 항목은 클릭해서 접고 펼 수 있습니다.
- **범위를 벗어났을 때:** 토템 타이머는 계속 흐르고 집계만 멈춥니다. 다시 돌아오면 이어서 셉니다.
- **내가 버린 아이템**은 세지 않습니다.
- 멀리 갔다가 돌아와서 **다시 로드되는 이미 떨어져 있던 아이템**은 다시 세지 않습니다.
- **설치:** Minecraft 1.21.11 Fabric과 Fabric API가 필요합니다. Releases에서 받은 jar를 `mods` 폴더에 넣으면 됩니다.
