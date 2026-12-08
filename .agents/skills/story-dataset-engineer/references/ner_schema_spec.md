# Đặc Tả Cú Pháp Thực Thể (NER Schema Specification)

## 1. Định Dạng Chuẩn
```text
[Từ tiếng Trung nguyên tác]=[Bản dịch tiếng Việt chuẩn]
```

## 2. Tiêu Chí Hợp Lệ (Validation Rules)
1. Vế trái (`raw`):
   - Phải chứa các ký tự Hán tự hợp lệ `[\u4e00-\u9fff]`, chữ số hoặc ký tự bảng chữ cái.
   - Không chứa dấu gạch chéo `/`, `//`, hoặc dấu phẩy `,`.
   - Không chứa khoảng trắng thừa ở hai đầu.
2. Dấu bằng (`=`):
   - Ngăn cách duy nhất giữa nguyên tác và bản dịch.
3. Vế phải (`dịch`):
   - Phải là bản dịch tiếng Việt chuẩn xác hoặc tên riêng đã được quốc tế hóa (Romaji / Tây phương).
   - Tuyệt đối không chứa chú thích trong ngoặc đơn `(...)`.
   - Tuyệt đối không chứa giải thích tiểu sử sau dấu gạch chéo `//`.

## 3. Ví Dụ Mẫu
```text
姜离=Khương Ly
周明云=Chu Minh Vân
出云公主=Xuất Vân Công Chúa
楚芸=Sở Vân
黑崎一护=Kurosaki Ichigo
朽木露琪亚=Kuchiki Rukia
卡斯=Cass
索菲娅=Sophia
格林=Glenn
理查德=Richard
贞子=Sadako
```
