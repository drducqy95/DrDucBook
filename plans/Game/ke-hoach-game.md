# Kế hoạch game RPG 2D nhúng Legado: demo Cổ Chân Nhân, chế độ Canon

Mục tiêu: có khung xương gameplay chạy được **không cần AI**, đồng thời mọi quyết định của game tự sinh dữ liệu để huấn luyện Needle.

## 0. Quyết định đã chốt

| Hạng mục | Chọn |
|---|---|
| Truyện demo | Cổ Chân Nhân, giới hạn ở **Arc 1: Thanh Mao Sơn** |
| Chế độ chơi | **Canon** (cốt truyện chính khóa theo chương) |
| Engine | Kotlin SurfaceView, tilemap lưới 32x32, A* |
| AI | Needle fine-tune (.cact), chạy qua `Director` interface, có fallback luật cứng |

Lưu ý bản quyền: Cổ Chân Nhân là tác phẩm còn bản quyền. Dùng cho demo cá nhân/nội bộ thì ổn, nhưng không nên phân phối công khai kèm nhân vật, tên và văn bản gốc. Thiết kế dưới đây tách **dữ liệu truyện** (Character DB, trích dẫn) khỏi **code**, để sau này đổi truyện hoặc thay bằng nội dung tự đặt tên mà không sửa engine.

Tên nhân vật, cổ trùng, địa danh trong ví dụ bên dưới chỉ là minh họa. Phải đối chiếu với bản dịch bạn đang dùng khi dựng Character DB.

## 1. Nguyên tắc cốt lõi

1. **Game chạy được khi không có AI.** `RuleDirector` đóng vai Needle. Khi Needle sẵn sàng thì thay vào, không sửa engine.
2. **Model chỉ chọn lệnh trong tập hữu hạn.** Mọi ID lấy từ Registry (enum). Không sinh văn bản tự do để điều khiển engine.
3. **Engine quyết định cuối.** Mọi lệnh qua `CommandValidator`. Sai ID hoặc sai điều kiện thì bị từ chối và rơi về luật cứng.
4. **Nhân quả nằm trong bảng luật**, không nằm trong trọng số model. Model chọn *khi nào* và *loại phản ứng*, bảng luật quyết định *hậu quả cụ thể*.
5. **Canon là ràng buộc cứng.** Cốt truyện chính do `StorySpine` quản lý, Director không được phá.
6. **Mọi quyết định ghi log theo định dạng train.**

## 2. Chế độ Canon: thiết kế

### 2.1 Người chơi là ai

Chọn một trong hai (cần chốt, xem mục 10):

- **A. Nhập vai nhân vật chính** theo đúng diễn biến chương. Người chơi tự do di chuyển, nói chuyện, chiến đấu trong khuôn khổ từng cảnh, nhưng các mốc chính xảy ra đúng như truyện.
- **B. Nhân vật phụ vô danh** (một đệ tử cùng học đường) sống trong thế giới canon, có thể gặp nhân vật chính và các NPC khác mà không làm đổi cốt truyện chính.

Khuyến nghị cho MVP: **B**, vì dễ giữ canon nhất (người chơi không nằm trên đường găng của cốt truyện) và vẫn có tương tác với nhân vật gốc.

### 2.2 Hai lớp trạng thái

| Lớp | Ai điều khiển | Nội dung |
|---|---|---|
| **Canon layer** | `StorySpine` (cố định theo chương) | Vị trí và trang bị mốc của NPC chính, vật phẩm then chốt, sự kiện chính, ai sống ai chết |
| **Side layer** | Người chơi + Director + bảng nhân quả | Thiện cảm, vật phẩm phụ, nhiệm vụ phụ, sự kiện nhỏ, trận đánh phụ |

### 2.3 Quy tắc giữ canon

1. **Plot armor:** NPC có cờ `plot_armor` không thể chết hoặc mất vật phẩm then chốt trước mốc quy định. Khi máu về ngưỡng thấp, engine tự kích hoạt chạy trốn, người cứu, hoặc kết thúc trận.
2. **Khóa mốc (beat lock):** mỗi mốc cốt truyện có điều kiện bắt đầu (chương, vị trí, tag). Khi đủ điều kiện, engine phát cảnh mốc bất kể Director đề xuất gì.
3. **Đồng bộ canon (reconciliation):** khi chuyển chương, các thuộc tính canon của NPC chính (vị trí, trang bị, cảnh giới) bị **ghi đè** theo dữ liệu chương mới. Side layer giữ nguyên.
4. **Hậu quả có trần:** luật nhân quả ở chế độ canon chỉ được tác động Side layer. Luật nào đụng Canon layer bị validator từ chối.
5. **Lệch hướng mềm:** hành động có nguy cơ phá canon (ví dụ tấn công NPC then chốt) sẽ được chuyển hướng bằng cơ chế hợp lý trong truyện (NPC né, người khác can thiệp, cảnh bị ngắt), không báo lỗi thô.

### 2.4 Lợi ích cho huấn luyện

Canon biến nhãn từ "thế nào cũng được" thành **có đáp án kiểm chứng**: NPC nào xuất hiện ở đâu, mặc gì, làm gì ở chương N đều tra được từ Character DB. Nhờ vậy `SCENE_SETUP` có thể chấm điểm tự động.

## 3. Khung xương gameplay

### 3.1 Vòng lặp

```
Render thread (60 FPS)      : vẽ tilemap, sprite, bong bóng thoại
Simulation tick (10-20 Hz)  : di chuyển, FSM NPC, va chạm, kiểm tra trigger
Director (async coroutine)  : chỉ chạy tại Decision Point (mục 4)
ConsequenceQueue            : đếm ngược tick, kích hoạt sự kiện đã hẹn
StorySpine                  : kiểm tra mốc canon mỗi khi đổi chương/vùng/tag
```

### 3.2 Module (module Gradle riêng, nói chuyện với Legado qua một interface)

| Module | Trách nhiệm |
|---|---|
| `GameState` | Toàn bộ trạng thái, serialize JSON. Nguồn sự thật duy nhất |
| `Registry` | Danh sách cố định: biome, npc, prop, skill, tag, emote, behavior, beat |
| `StorySpine` | Danh sách mốc canon theo chương, plot armor, đồng bộ canon |
| `World` | Tilemap `IntArray[32][32]`, vật cản, vùng (zone) đặt tên |
| `ActorSystem` | Entity, FSM hành vi, A*, aggro/proximity |
| `InteractionSystem` | Nút Giao lưu, 5 kiểu tương tác, menu |
| `CombatSystem` | Đấu trường theo lượt đơn giản, chọn chiêu, telegraph |
| `ConsequenceSystem` | Tag, bảng luật nhân quả, hàng đợi |
| `Director` | `decide(request): List<Command>`. Cài đặt: `RuleDirector`, `NeedleDirector`, `ReplayDirector` |
| `CommandValidator` | Kiểm tra schema, enum, điều kiện tiên quyết, ràng buộc canon |
| `DecisionLogger` | Ghi (request, commands, outcome) ra jsonl |
| `LegadoBridge` | Cung cấp `chapterIndex`, `chapterText` |

### 3.3 GameState (rút gọn)

```json
{
  "story_id": "gu_zhen_ren",
  "arc": "thanh_mao_son",
  "chapter": 12,
  "tick": 1280,
  "player": {"role": "side_disciple", "pos": [10, 12], "hp": 0.8, "items": [], "tags": []},
  "map": {"biome_id": "clan_plaza", "weather": "CLEAR", "danger": 1},
  "npcs": [
    {"id": "npc_xxx", "pos": [20, 15], "fsm": "PATROL", "affinity": 0,
     "gear_id": "gear_ch12", "plot_armor": true}
  ],
  "props": [{"id": "prop_xxx", "pos": [12, 8], "state": "AVAILABLE"}],
  "spine": {"current_beat": "beat_xx", "locked_beats": ["beat_xx", "beat_yy"]},
  "queue": [{"in_ticks": 600, "rule": "RUMOR_SPREADS"}]
}
```

### 3.4 FSM của NPC

`IDLE, PATROL, GATHER, GUARD, HIDE, AMBUSH, CHASE, FLEE, FOLLOW, TALK, COMBAT, SCRIPTED`

`SCRIPTED` là trạng thái dành cho cảnh mốc canon: NPC bị engine điều khiển theo kịch bản, Director không được can thiệp.

## 4. Decision Point (khi nào gọi Director)

Chỉ có 5 loại. Tick thế giới do luật cứng xử lý.

| Loại | Kích hoạt | Đầu vào | Đầu ra mong đợi |
|---|---|---|---|
| `SCENE_SETUP` | Mở bản đồ mới / đổi chương | Đoạn truyện + Character DB rút gọn + mốc canon | 1 `configure_map`, N `spawn_npc`, M `spawn_prop`, `set_npc_goal`, `lock_story_beat` |
| `PROXIMITY` | Player vào bán kính NPC lần đầu | State cục bộ + tính cách NPC | 1 `set_proximity_reaction` |
| `SOCIAL` | Bấm 1 trong 5 nút giao lưu | State + hành động + vật phẩm | 1 `resolve_social` (+ `update_relationship`) |
| `COMBAT_MOVE` | Đến lượt NPC | State trận | 1 `select_combat_move` |
| `WORLD_EVENT` | Chuyển vùng hoặc mốc chương | Tag + queue | 0..2 `enqueue_consequence` |

## 5. Bộ 10 hàm (tools)

Enum lấy từ Registry. Cột *Điều kiện* là thứ `CommandValidator` kiểm tra.

| # | Hàm | Tham số | Điều kiện |
|---|---|---|---|
| 1 | `configure_map` | biome_id, weather, danger (1-5) | biome tồn tại, khớp vùng canon của chương |
| 2 | `spawn_npc` | npc_id, zone, fsm_state, gear_id, plot_armor | npc_id có trong Character DB, gear hợp lệ cho chương, NPC canon phải khớp StorySpine |
| 3 | `spawn_prop` | prop_id, zone, guard_npc_id? | prop có trong Registry, zone đi được |
| 4 | `set_npc_goal` | npc_id, goal (`MOVE_TO`/`PATROL`/`GATHER`/`GUARD`/`HIDE`/`FOLLOW_PLAYER`), target_id, speed | npc và target đang tồn tại, npc không ở `SCRIPTED` |
| 5 | `set_proximity_reaction` | npc_id, radius (1-6), emote, speech_key, action | speech_key thuộc kho câu thoại của NPC |
| 6 | `resolve_social` | npc_id, interaction, outcome (`ACCEPT`/`REFUSE`/`DEMAND_MORE`/`BETRAY`), join_party, start_combat | outcome hợp lệ; NPC plot armor không được `join_party` hoặc bị đánh trái canon |
| 7 | `select_combat_move` | npc_id, skill_id, stance, telegraph | skill thuộc danh sách của NPC, đủ tài nguyên (chân nguyên/cổ trùng) |
| 8 | `enqueue_consequence` | rule_id, delay_ticks, params | rule có trong bảng luật, chỉ tác động Side layer |
| 9 | `update_relationship` | npc_id, delta (-30..30), add_tag? | tag có trong Registry |
| 10 | `lock_story_beat` | beat_id, condition | beat có trong StorySpine, đúng thứ tự mốc |

Câu thoại chọn bằng `speech_key` từ kho đã duyệt, không để model viết tự do.

## 6. Chuỗi nhân quả hành động

### 6.1 Mô hình

```
Hành động player → Sự kiện → Tag cộng/trừ → Luật nhân quả khớp tag
   → ConsequenceQueue (delay) → Spawn/đổi hành vi (Side layer)
   → Phản ứng của player → (lặp lại)

Song song: StorySpine kiểm tra mốc canon và có quyền ghi đè.
```

### 6.2 Định dạng luật (`causal_rules.json`)

```json
{
  "rule_id": "RUMOR_SPREADS",
  "layer": "SIDE",
  "requires_tags": ["witnessed_theft"],
  "forbids_tags": ["rumor_cleared"],
  "trigger": "ON_MAP_CHANGE",
  "delay_ticks": [300, 900],
  "effect": {"spawn_group": "guard_patrol", "count": [2, 3], "fsm": "PATROL"},
  "clears_on": ["player_apologizes", "time_passed"],
  "adds_tags_on_clear": ["reputation_shady"]
}
```

### 6.3 Chuỗi mẫu cho MVP (6-8 chuỗi, đều ở Side layer)

| Hành động gốc | Tag | Hậu quả (sau delay) | Cách giải |
|---|---|---|---|
| Lấy trộm vật phẩm của NPC phụ | `witnessed_theft` | Đội tuần tra tìm người chơi | Trả lại hoặc né |
| Tặng quà đúng sở thích | `favor_<npc>` | NPC chịu trò chuyện thêm, mở thoại mới | Duy trì thiện cảm |
| Trả giá quá thấp cho NPC tham | `insulted_<npc>` | NPC mai phục ở vùng ra | Tránh hoặc đánh |
| Cứu NPC phụ đang bị đuổi | `ally_<npc>` | NPC xuất hiện giúp ở trận sau | Tự động |
| Nhặt vật phẩm hiếm | `treasure_known` | NPC khác đổi hướng đến vùng đó | Giữ hoặc bỏ |
| Đến sớm một khu vực then chốt | `early_arrival` | Cảnh bị ngắt hoặc NPC chặn đường (giữ canon) | Quay lại đúng thời điểm |

### 6.4 Quy tắc để chuỗi huấn luyện được

- Mỗi luật là **hàm thuần** của (state, tag): cùng đầu vào thì cùng đầu ra.
- Độ sâu chuỗi tối đa 3 bước trong MVP.
- Mọi luật có điều kiện kết thúc (`clears_on`).
- Model không tự tạo `rule_id`, chỉ chọn trong danh sách luật khả dụng tại thời điểm đó.
- Luật Side layer không được thay đổi dữ kiện Canon layer.

## 7. Sinh dữ liệu huấn luyện

### 7.1 Hai nguồn

**Nguồn A: mô phỏng headless (nhãn đúng luật)**
1. Chạy game không đồ họa với bot player (ngẫu nhiên có trọng số: đi, nói, tặng, cướp, đánh).
2. `RuleDirector` ra quyết định theo tính cách + luật + StorySpine.
3. `DecisionLogger` ghi cặp (request, commands). Chạy hàng chục nghìn lượt, lọc trùng, cân bằng mẫu.

**Nguồn B: chương truyện → dàn cảnh (đáp án tra được nhờ canon)**
1. Cắt chương thành đoạn 300-500 chữ.
2. Dựng **Character DB** theo từng chương (NPC xuất hiện, vị trí, trang bị, tính cách) bằng pipeline NER + duyệt tay.
3. Dùng LLM lớn sinh lệnh dàn cảnh, ép qua `CommandValidator`, đối chiếu Character DB, loại mẫu sai.
4. Duyệt tay khoảng 10% mẫu, nhất là nhóm khó.

### 7.2 Định dạng mẫu (jsonl)

```json
{"type":"SOCIAL",
 "input":{"npc":{"id":"npc_a","personality":{"greed":0.9,"honor":-0.8},"affinity":-5,"plot_armor":false},
          "player":{"hp":0.3},"action":"TRADE","offer":"few_coins","ask":"rare_item"},
 "output":[{"fn":"resolve_social","args":{"npc_id":"npc_a","interaction":"TRADE","outcome":"BETRAY","join_party":false,"start_combat":true}},
           {"fn":"update_relationship","args":{"npc_id":"npc_a","delta":-15,"add_tag":"insulted_npc_a"}}]}
```

### 7.3 Phân bổ khởi điểm

| Loại | Số mẫu | Nguồn chính |
|---|---|---|
| SCENE_SETUP | 1.200 | B |
| PROXIMITY | 500 | A |
| SOCIAL | 900 | A |
| COMBAT_MOVE | 500 | A |
| WORLD_EVENT | 400 | A + bảng luật |

Khoảng 15% là **mẫu khó**: thiếu thông tin, ID gần giống nhau, hai luật cùng khớp, NPC plot armor bị thử thách, trường hợp nên trả lệnh rỗng.

### 7.4 Chống rò rỉ

Tách train/val/test **theo chương** (ví dụ train chương đầu, val và test ở các chương sau), không chia ngẫu nhiên từng mẫu.

## 8. Đánh giá và ngưỡng đạt (đặt trước khi train)

| Chỉ số | Mục tiêu khởi điểm |
|---|---|
| JSON hợp lệ | ≥ 99% |
| ID tồn tại trong registry | ≥ 98% |
| Qua `CommandValidator` ngay lần đầu | ≥ 95% |
| Chọn đúng hàm (so với RuleDirector) | ≥ 90% |
| Khớp Character DB ở SCENE_SETUP (NPC, trang bị đúng chương) | ≥ 85% |
| **Vi phạm canon** (phá mốc, giết NPC plot armor, sai thứ tự) | **0 sau validator** |
| Độ trễ p95 trên máy tầm trung | tự đặt sau M0 |

Bộ eval chạy tự động bằng `ReplayDirector`. Thất bại thì rơi về luật cứng và được ghi lại để bổ sung dữ liệu.

## 9. Lộ trình xây khung xương

| Mốc | Làm gì | Tiêu chí qua |
|---|---|---|
| **M0** Spike AI | Chạy Needle gốc trên máy thật với 50 đoạn truyện, đo độ trễ, RAM, tỉ lệ JSON hợp lệ | Quyết định đi tiếp hay đổi model |
| **M1** Dữ liệu truyện | Chọn phạm vi Arc 1, dựng Character DB và danh sách mốc `StorySpine` cho đúng phạm vi | Duyệt tay xong, tra được NPC theo chương |
| **M2** Lõi không đồ họa | `GameState`, `Registry`, FSM, `ConsequenceSystem`, `RuleDirector`, `CommandValidator`, `StorySpine` | Mô phỏng 1.000 lượt không lỗi, 0 vi phạm canon, mọi chuỗi nhân quả kết thúc |
| **M3** Logger và dataset | `DecisionLogger`, bot player, sinh jsonl, bộ eval | 5.000+ mẫu sạch, eval chạy tự động |
| **M4** Engine 2D | SurfaceView, tilemap, joystick, va chạm, sprite khối đơn giản | 60 FPS ổn định |
| **M5** NPC và giao lưu | A*, FSM trên màn hình, nút Giao lưu, 5 kiểu tương tác bằng `RuleDirector` | Chơi hết 1 màn không cần AI |
| **M6** Chiến đấu và mốc | Đấu trường đơn giản, cảnh mốc `SCRIPTED`, đồng bộ canon khi đổi chương | Vòng lặp: gặp → nói/đánh → hậu quả → mốc canon |
| **M7** Huấn luyện | LoRA, quantize, đo theo mục 8 | Đạt ngưỡng |
| **M8** Tích hợp | `NeedleDirector`, quét ngầm theo chương, cache, lưu game, fallback | Không giật, pin chấp nhận được |

M1 đến M3 làm **trước đồ họa** để luật và dữ liệu ổn định sớm, vì đổi luật sau khi có dữ liệu thì phải sinh lại.

## 10. Phạm vi MVP và việc cần chốt

**MVP:** Arc 1 Thanh Mao Sơn, 3 bản đồ, 5 NPC (đều có hồ sơ canon), 6 chuỗi nhân quả Side layer, 1 kiểu combat, chế độ Canon.

**Cần chốt:**

1. Người chơi là nhân vật chính (A) hay nhân vật phụ vô danh (B). Khuyến nghị B.
2. Phạm vi chương chính xác của Arc 1 dùng cho demo.
3. Mức độ cho phép "lệch hướng mềm" trong canon (mục 2.3.5) và cách diễn đạt khi bị chặn.
4. Kích thước tối đa prompt của Needle, từ đó quyết định mức rút gọn Character DB.
5. Lưu game: lưu `GameState` JSON theo từng truyện, kèm phiên bản `StorySpine`.
