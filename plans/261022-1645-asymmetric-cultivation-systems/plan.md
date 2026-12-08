# KẾ HOẠCH MILESTONE P116: HỆ THỐNG CƠ CHẾ TU LUYỆN BẤT ĐỐI XỨNG CHUYÊN SÂU (ASYMMETRIC CULTIVATION ENGINE)

> **Mã kế hoạch:** `P116-ASYMMETRIC-CULTIVATION-SYSTEMS`  
> **Nguyên tắc thiết kế tối cao:** *"Mỗi Đạo là một vũ trụ riêng. Không thể dùng chung một logic đả tọa đơn điệu cho tất cả các hệ thống. Thần Đạo sống nhờ Dân, Phật Đạo tiến nhờ Độ, Thể Tu mạnh nhờ Đau Đớn, Ma Đạo cuồng nhờ Sát, Nho Đạo tôn nhờ Văn."*

---

## 1. THẦN ĐẠO CHUYÊN SÂU: HƯƠNG HỎA TÍN NGƯỠNG & HỆ THỐNG CỬU PHẨM THẦN CHỨC

Thần Đạo hoàn toàn không dùng kinh mạch để hấp thu linh khí thiên địa. Toàn bộ sinh mệnh, thọ nguyên và uy năng của Thần linh gắn chặt với **Lực Tín Ngưỡng (`faithPoints`)** và **Công Đức (`meritPoints`)**.

```mermaid
flowchart TD
    Devotees["Dân Làng / Tín Đồ Hàng Tháng\n(Tự động dâng hương theo dân số & độ phồn vinh)"] --> FaithPool["Kho Lực Tín Ngưỡng (faithPoints)"]
    Petitions["Nguyện Vọng Bách Tính (Divine Petitions)\n• Cầu mưa dập hạn hán\n• Trừ tà diệt yêu thú\n• Cầu mùa màng bội thu\n• Cầu tự / Trị dịch bệnh"] --> Action{"Thần Linh Hiển Linh\n(Tiêu hao Thần Lực)"}
    Action -->|Thành công| Rewards["Nhận Đại Lượng Tín Ngưỡng + Công Đức\nTăng Số Lượng Tín Đồ (+20% đến +100%)"]
    Action -->|Phớt lờ / Thất bại| Penalty["Tín Đồ Bỏ Đi (-30%)\nMiếu Bị Hoang Phế\nThần Lực Suy Giảm"]

    FaithPool --> Breakthrough{"Điều Kiện Đột Phá Thần Chức:\n1. Tín Ngưỡng Đạt Ngưỡng\n2. Đủ Điểm Công Đức\n3. Sắc Phong Chiếu Thư / Vạn Dân Biểu"}
    Breakthrough --> NextRank["Thăng Cấp Thần Chức Cửu Phẩm\nMở Rộng Lãnh Địa & Thần Thông Mới"]
```

---

## 2. PHẬT ĐẠO CHUYÊN SÂU: BỒ ĐỀ CÔNG ĐỨC & 3 ĐẠI HỆ PHÁI

Phật Môn không tranh giành thiên địa linh khí với thế gian, mà tu dưỡng **Bồ Đề Tâm** và **Vô Lượng Công Đức (`meritPoints`)**.

```mermaid
flowchart TD
    subgraph ThreeBuddhistBranches["3 Đại Hệ Phái Phật Môn"]
        Zen["1. THIỀN TÔNG (Tâm Pháp Huệ Giác)\n• Tu Tâm Kiến Tính, tham thiền ngộ đạo\n• Trấn áp Tâm Ma, Phạm Âm Phục Ma\n• Khắc chế huyễn thuật & linh hồn"]
        Tantra["2. MẬT TÔNG (Kim Cương La Hán)\n• Kim Cương Bất Hoại Thân\n• Phục Ma Kim Cương Xử, trảm yêu trừ ma\n• Sức phòng ngự và thể phách cận chiến tối thượng"]
        PureLand["3. TỊNH ĐỘ TÔNG (Vãng Sinh Nguyện Lực)\n• Tụ tụng Phật Hiệu, độ hóa oan hồn\n• Tạo lập Tây Phương Tịnh Thổ\n• Triệu hồi Hộ Pháp Chư Thiên trợ chiến"]
    end

    Merit["Hành Vi Tích Lũy Công Đức:\n1. Siêu độ oan hồn chiến trường cổ (+50-200 Merit)\n2. Hóa giải sát niệm Ma tu quy y (+300 Merit)\n3. Tụng kinh Đại Bi / Lăng Nghiêm (+20 Merit/tháng)\n4. Cứu giúp thiên tai nạn dân (+100 Merit)"] --> KarmaResolution["Hóa Giải 100% Nghiệp Báo (karmaDebt = 0)"]
    KarmaResolution --> BuddhaBreakthrough["Đột Phá Cảnh Giới Phật Đạo:\nSa Di -> Tỳ Khưu -> La Hán (Kim Thân) -> Bồ Tát -> Như Lai"]
```

---

## 3. THỂ TU & HOANG CỔ YÊU THỂ: THỐI THỂ CỰC HẠN & 5 TẦNG NHỤC THÂN

Thể Tu khinh thường thuật pháp phù phiếm, coi **Nhục Thân Chính Là Món Pháp Bảo Mạnh Nhất Càn Khôn**.

```mermaid
flowchart TD
    subgraph BodyTraining["3 Phương Pháp Luyện Thể Khắc Nghiệt"]
        FireThunder["1. Lôi Hỏa Thối Thể (Địa Hỏa Sơn / Lôi Đình Trì)\nDẫn sấm sét và nham thạch thiêu đốt thể phách\nĐau đớn tột cùng nhưng tăng mạnh Độ Cứng Cốt Cách"]
        MedicinalCauldron["2. Dược Dục Hoán Cốt (Ngâm Vạc Thuốc Bách Thảo & Yêu Huyết)\nNấu vạc đồng chứa nọc độc, linh dược và huyết mạch hung thú\nPhá hủy thớ cơ cũ, tái sinh kinh mạch thép"]
        ExtremeLoad["3. Cực Hạn Gánh Nặng & Sinh Tử Chiến\nChiến đấu cận chiến tay không với Yêu Thú\nVượt qua cực hạn sinh tử của cơ bắp"]
    end

    BodyTraining --> VitalBlood["Tích Lũy Khí Huyết Tinh Hoa (vitalBloodQi)"]
    VitalBlood --> BodyStages{"5 Tầng Đột Phá Thể Tu:\n1. Luyện Bì -> 2. Đoán Cốt -> 3. Hoán Huyết -> 4. Thần Ma Thể -> 5. Nhục Thân Thành Thánh"}
```

---

## 4. LỘ TRÌNH TRIỂN KHAI 6 PHASES (MILESTONE P116)

| Task ID | Nội dung công việc | Trạng thái |
|---|---|---|
| **T116.1** | Phase 01: Thiết kế Cơ chế Thần Đạo (Tín đồ dâng hương, Hệ thống Nguyện vọng Hiển linh & Cửu phẩm Thần chức) | `TODO` |
| **T116.2** | Phase 02: Thiết kế Cơ chế Phật Đạo (Siêu độ vong hồn, hóa giải sát nghiệp, 3 hệ phái Thiền/Mật/Tịnh) | `TODO` |
| **T116.3** | Phase 03: Thiết kế Cơ chế Thể Tu (Địa Hỏa Lôi Thể, Dược Dục Hoán Cốt & 5 Tầng Nhục Thân Thành Thánh) | `TODO` |
| **T116.4** | Phase 04: Thiết kế Cơ chế Ma Đạo (Huyết Trì, Vạn Hồn Phiên, Cửu U Ma Kiếp & Nghiệp Báo phản phệ) & Nho Đạo | `TODO` |
| **T116.5** | Phase 05: Xây dựng UI Dialogs chuyên biệt: `DivineShrineDialog`, `BuddhistZenDialog`, `BodyRefiningCauldronDialog` | `TODO` |
| **T116.6** | Phase 06: Viết Unit Tests kiểm thử toàn bộ cơ chế bất đối xứng, biên dịch APK Debug và upload Drive + Telegram | `TODO` |
