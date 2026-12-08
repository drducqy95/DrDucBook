# Kế Hoạch Chi Tiết: Engine Hoạt Cảnh & Chuyển Động Hào Quang Quỷ Cốc Bát Hoang (Tale of Immortal Visual FX & Kinematics)

Created: 2026-10-22T10:22:00+07:00
Status: 🟡 Planning / In Progress
Milestone: P108

## 1. Phân Tích Chuyên Sâu Engine Đồ Họa Quỷ Cốc Bát Hoang (Tale of Immortal)

Tựa game **Quỷ Cốc Bát Hoang (鬼谷八荒 - Tale of Immortal)** của Lightning Games sử dụng engine **Unity 2D** kết hợp với **Spine 2D Skeletal Animation**, **Shuriken Particle System** và các shader tùy biến theo phong cách Thủy Mặc Tiên Hiệp (Traditional Ink Wash & Daoist Celestial Radiance).

Khi một nhân vật tu sĩ xuất hiện ở màn hình lập hội (Standing Portrait Showcase), hệ thống chuyển động và hoạt cảnh hào quang được cấu thành từ **4 tầng động lực học (Kinematic Layers)** chuẩn mực:

```
┌────────────────────────────────────────────────────────────────────────┐
│           CẤU TRÚC 4 TẦNG ĐỘNG LỰC HỌC QUỶ CỐC BÁT HOANG               │
├────────────────────────────────────────────────────────────────────────┤
│ TẦNG 1: CHUYỂN ĐỘNG HÔ HẤP & PHIÊU DẬT CỦA NHÂN VẬT (Body Kinematics)  │
│ • Đạo khu phiêu dật: Thân hình dao động nhẹ theo trục Y (Sine wave,   │
│   biên độ 8dp, chu kỳ 4.0s) tạo cảm giác ngự phong lơ lửng.           │
│ • Nhịp thở lồng ngực: Co giãn nhẹ theo trục Y (Scale 1.000 -> 1.015).  │
│ • Tà áo & dải lụa: Dao động góc nghiêng Z nhẹ (±0.8°) tạo thần thái.  │
├────────────────────────────────────────────────────────────────────────┤
│ TẦNG 2: BÁT QUÁI TRẬN ĐỒ & THẦN QUANG QUAY 2 CHIỀU (Rotating Mandala) │
│ • Vòng ngoài (360° Thuận): 8 Quẻ Bát Quái (Càn, Đoài, Ly, Chấn, Tốn,   │
│   Khảm, Cấn, Khôn) khắc nét cổ thư xoay chậm 30s/vòng.                 │
│ • Vòng trong (360° Nghịch): Phù văn Đạo môn cổ xoay ngược chiều 20s.   │
│ • Thần Quang Chiếu Diệu (God Rays): 12 nan quạt ánh sáng tỏa từ        │
│   đan điền quay chậm 45s, hòa trộn Screen/Plus tạo chiều sâu vũ trụ.   │
├────────────────────────────────────────────────────────────────────────┤
│ TẦNG 3: HÀO QUANG CẢNH GIỚI NHỊP THỞ & BA ĐỘNG KHÍ (Pulsing Qi Halo)   │
│ • Radial Gradient từ đan điền co giãn tuần hoàn nhịp thở (0.85 -> 1.15)│
│ • Sóng xung kích chân khí (Qi Shockwave Ripples): Vòng tròn lan tỏa từ │
│   tâm ra ngoài và tan biến ở chu vi (chu kỳ 2.5s).                     │
│ • Biến thiên sắc thái theo Cảnh Giới:                                  │
│   - Luyện Khí / Trúc Cơ: Thanh Lam U Tĩnh (#38BDF8, #0284C7)           │
│   - Kim Đan / Nguyên Anh: Kim Quang Thuần Dương (#FFD700, #F59E0B)      │
│   - Hóa Thần / Đăng Tiên: Tử Hà Đông Lai (#A855F7, #7C3AED)            │
│   - Ma Đạo / Tâm Ma: Huyết Sát Ma Diễm (#EF4444, #7F1D1D, #450A0A)     │
├────────────────────────────────────────────────────────────────────────┤
│ TẦNG 4: HỆ THỐNG HẠT MỊ LỰC & MA DIỄM / LÔI ĐÌNH (Particle System)     │
│ • Hạt Mị Lực (Tiên Tư / Xuất Chúng): 20 hạt tinh tú (✦) và cánh hoa sen│
│   trôi từ dưới lên với độ dập dềnh ngang (sinusoidal drift) xoay góc Z.│
│ • Chế độ Ma Đạo: Hạt tàn tro ma hỏa bốc thẳng lên kèm các tia Huyết    │
│   Lôi (Red Lightning Arcs) giật lóe chớp nhoáng (100ms) quanh cơ thể.  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Kiến Trúc Kỹ Thuật Trên Android Jetpack Compose

Để đạt được chuyển động mượt mà 60 FPS mà không làm nặng GPU/CPU điện thoại, chúng ta sử dụng:
1. **Master Clock Animation Coordinator:**
   - Sử dụng một bộ `rememberInfiniteTransition()` duy nhất điều phối toàn bộ các chu kỳ:
     - `bodyBreathPhase`: Float từ `0f` đến `1f` (chu kỳ 4.000ms).
     - `outerRingRotation`: Float từ `0f` đến `360f` (chu kỳ 30.000ms).
     - `innerRingRotation`: Float từ `360f` đến `0f` (chu kỳ 20.000ms).
     - `godRaysRotation`: Float từ `0f` đến `360f` (chu kỳ 45.000ms).
     - `pulseScale`: Float từ `0.85f` đến `1.15f` (chu kỳ 3.000ms).
     - `qiWavePhase`: Float từ `0f` đến `1f` (chu kỳ 2.500ms).
     - `particleTick`: Float từ `0f` đến `1f` (chu kỳ 5.000ms).
2. **Body Kinematics GraphicsLayer:**
   - Áp dụng trực tiếp lên `Box` chứa lập hội của nhân vật:
     ```kotlin
     graphicsLayer {
         translationY = sin(bodyBreathPhase * 2 * PI.toFloat()) * 8.dp.toPx()
         scaleY = 1.0f + 0.015f * sin(bodyBreathPhase * 2 * PI.toFloat())
         rotationZ = 0.8f * sin(bodyBreathPhase * 2 * PI.toFloat() + 0.5f)
     }
     ```
   - Chuyển động lơ lửng ngự phong này biến bức ảnh 2D tĩnh thành một tu sĩ đang hô hấp và bay bổng sống động!
3. **Canvas 2 Tầng (Background & Foreground):**
   - **Tầng Nền (`DaoistBackgroundAuraCanvas`):** Vẽ phía sau nhân vật:
     - God Rays tỏa sáng.
     - Sóng chân khí lan tỏa.
     - Vòng Bát Quái với 8 quẻ chuẩn dịch lý toán học (Càn ☰, Đoài ☱, Ly ☲, Chấn ☳, Tốn ☴, Khảm ☵, Cấn ☶, Khôn ☷).
     - Vòng Thái Cực Âm Dương xoay ngược chiều.
     - Hào quang đan điền tỏa nhịp thở.
   - **Tầng Tiền Cảnh (`DaoistForegroundEffectCanvas`):** Vẽ phía trước nhân vật:
     - 20 hạt tinh tú và cánh hoa bay bổng bồng bềnh theo Mị Lực.
     - Huyết Lôi chớp giật và tàn tro ma hỏa khi ở trạng thái Ma Đạo.
     - Lớp sương khói chân mây mờ ảo ở chân tu sĩ.

---

## 3. Các Giai Đoạn Triển Khai (Phases)

| Phase | Trọng Tâm | Chi Tiết Kỹ Thuật |
|-------|-----------|-------------------|
| **01** | **Domain Models & State Contract** | Khai báo `GameDialog.CharacterPortraitShowcase` (chứa `character`, cờ `isDemonicAura`), `GameIntent.OpenPortraitShowcase`, `GameIntent.TogglePortraitAuraStyle` trong `GameContract.kt` |
| **02** | **Quỷ Cốc Kinematics Engine (`DaoistAuraEngine.kt`)** | Xây dựng bộ renderer Canvas 2 tầng với đầy đủ: Chuyển động hô hấp ngự phong, Vòng Bát Quái 8 quẻ xoay thuận, Vòng Thái Cực xoay nghịch, God Rays 12 tia, Sóng xung kích đan điền, Hạt tinh quang Mị Lực và Huyết Lôi Ma Đạo |
| **03** | **Pop-up Lập Hội Cổ Phong (`CharacterPortraitDialog.kt`)** | Khung tranh Họa Quyển gấm lụa 4 góc vân mây, ảnh lập hội đứng sắc nét, bảng thần vị danh xưng thư pháp, nút chuyển đổi Chính Đạo/Ma Đạo, nút ngọc bội đóng |
| **04** | **Wiring & Trigger Points** | Gắn trigger click avatar tại `CharacterProfileSheet` (AppearanceTab) và `EastWorldTopBar` trên bản đồ thế giới; kết nối handler trong `GameViewModel.kt` & `EasternWorldMapScreen.kt` |
| **05** | **Testing, Verification & Release** | Viết unit tests kiểm thử trạng thái showcase & toggle aura; compile check; build APK Debug; upload Google Drive & Telegram Release Card |

---

## 4. Tiêu Chí Nghiệm Thu Đồ Họa
- [ ] Nhân vật có chuyển động hô hấp ngự phong (bobbing + breathing scale + tà áo lắc nhẹ) mượt mà 60 FPS.
- [ ] Vòng Bát Quái chuẩn 8 quẻ và vòng phù văn quay ngược chiều nhau tạo chiều sâu tu tiên huyền diệu.
- [ ] Hào quang cảnh giới tỏa sáng theo nhịp thở và đổi màu chuẩn theo cấp bậc cảnh giới.
- [ ] Mị lực cao kích hoạt hạt tinh quang lấp lánh và cánh hoa sen bay bổng bồng bềnh.
- [ ] Chuyển đổi Ma Đạo kích hoạt hào quang Huyết Sát bốc lên cùng hiệu ứng tia sét giật chớp nhoáng.
- [ ] Toàn bộ text thần vị danh xưng rõ ràng, tương phản 100% trong cả Light Mode và Dark Mode.
- [ ] 100% Unit Tests passed, đóng gói APK biên dịch thành công.
