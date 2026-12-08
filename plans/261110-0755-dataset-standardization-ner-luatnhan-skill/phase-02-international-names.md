# Phase 02: Xây Dựng Từ Điển Tên Riêng Quốc Tế (Âu Mỹ, Nhật Bản, Anime)

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Mục Tiêu (Objective)
Giải quyết triệt để vấn đề "Tên riêng nước ngoài, Nhật, Hàn một số truyện chưa dịch", thiết lập bộ từ điển tên riêng chuẩn hóa cho các bộ truyện có bối cảnh hoặc nhân vật ngoại lai (phương Tây, Cthulhu, Nhật Bản, Anime).

## 2. Danh Sách Tác Phẩm Cần Chuẩn Hóa Tên Ngoại Lai

### 2.1. Bộ 08: Theo Tử Thần Bắt Đầu (`08_theo_tu_than_bat_dau`)
- Bối cảnh: Thế giới Manga/Anime **Bleach** (Sứ Mạng Thần Chết - Tite Kubo).
- Nhân vật chính & phụ:
  - 黑崎一护 -> Kurosaki Ichigo (thay vì Hắc Kỳ Nhất Hộ)
  - 朽木露琪亚 -> Kuchiki Rukia (thay vì Hủ Mộc Lộ Kỳ Á)
  - 蓝染惣右介 -> Aizen Sousuke (thay vì Lam Nhiễm)
  - 浦原喜助 -> Urahara Kisuke (thay vì Phố Nguyên Hỉ Trợ)
  - 更木剑八 -> Zaraki Kenpachi (thay vì Canh Mộc Kiếm Bát)
  - 山本元柳斋重国 -> Yamamoto Genryusai Shigekuni
  - 日番谷冬狮郎 -> Hitsugaya Toshiro
  - 井上织姬 -> Inoue Orihime
  - 斩月 -> Zangetsu / Trảm Nguyệt
  - 尸魂界 -> Thi Hồn Giới (Soul Society)
  - 虚圈 -> Hư Cương (Hueco Mundo)
  - 护廷十三队 -> Hộ Đình Thập Tam Đội (Gotei 13)

### 2.2. Bộ 06: Ta Tế Bào Ngục Giam (`06_ta_te_bao_nguc_giam`)
- Bối cảnh: Western Gothic, Steampunk, Cthulhu Mythos, Học viện Hiệp sĩ.
- Nhân vật & thực thể:
  - 卡斯 -> Cass (thay vì Tạp Tư)
  - 索菲娅 -> Sophia (thay vì Tác Phỉ Á)
  - 登普斯 -> Demps (thay vì Đăng Phổ Tư)
  - 米娅 -> Mia (thay vì Mễ Á)
  - 温菲尔德 -> Winfield
  - 大瘟疫长 -> Đại Ôn Dịch Trưởng (Great Plague Doctor)
  - 圣城 -> Thánh Thành (Holy City)
  - 骑士学院 -> Học Viện Hiệp Sĩ (Knight Academy)

### 2.3. Bộ 07: Địa Ngục Rạp Chiếu Phim (`07_dia_nguc_rap_chieu_phim`)
- Bối cảnh: Rạp chiếu phim kinh dị vô hạn lưu, nhiều bộ phim bối cảnh Nhật Bản / Thế giới.
- Nhân vật & thực thể:
  - 贞子 -> Sadako (thay vì Trinh Tử)
  - 伽椰子 -> Kayako (thay vì Già Da Tử)
  - 佐伯俊雄 -> Saeki Toshio (thay vì Tá Bác Tuấn Hùng)
  - 佐藤 -> Sato
  - 铃木 -> Suzuki
  - 田中 -> Tanaka
  - 浅川 -> Asakawa

### 2.4. Bộ 05: Hành Trình Vu Sư (`05_hanh_trinh_vu_su`)
- Bối cảnh: Vu sư phương Tây (Wizarding world phong cách Harry Potter / D&D).
- Nhân vật & thực thể:
  - 格林 -> Glenn / Grimm (thay vì Cách Lâm)
  - 安格 -> Ange (thay vì An Cách)
  - 诺里斯 -> Norris (thay vì Nặc Lý Tư)
  - 爱丽丝 -> Alice (thay vì Ái Lệ Ti)
  - 拉菲 -> Lafite
  - 黑索塔 -> Tháp Black Isotta / Hắc Sách Tháp

### 2.5. Bộ 04: Gen Đại Thời Đại (`04_gen_dai_thoi_dai`)
- Bối cảnh: Tương lai khoa huyễn, liên minh đa quốc gia.
- Nhân vật phương Tây:
  - 理查德 -> Richard (thay vì Lý Tra Đức)
  - 米勒 -> Miller (thay vì Mễ Lặc)
  - 安贾 -> Anja
  - 大卫 -> David

## 3. Tệp Tin Tạo & Tác Động
- `tools/international_ner_dictionary.py`: Module tra cứu tên riêng quốc tế theo từng bộ truyện.
- `tools/novel_knowledge_base.py`: Cập nhật bảng tri thức tên riêng toàn diện.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] 100% tên nhân vật chính yếu trong 5 bộ ngoại lai được chuyển sang tên chuẩn quốc tế/Romaji.
- [ ] Không còn tên bị sót Hán tự hoặc biến thành Hán Việt tối nghĩa gây khó chịu cho người đọc.
