# Phase 01: Core Vietnamese Phonetics Hardening

Status: 🟡 Planned
Owner: VieNeu TTS Audio Specialist
Dependencies: None

## 1. Mục tiêu
Sửa dứt điểm 5 khiếm khuyết trong phát âm tiếng Việt của `VieNeuPhonemizer.kt`:
1. Xóa bỏ dấu gạch nối rác `'-'` trong vần `anh` và `ach` (`"e-"` -> `"ɛ"`).
2. Xử lý triệt để các âm tiết mở có âm đệm (`oa`, `oe`, `uê`, `uy`) bằng cách loại bỏ điều kiện chặn sai lầm `rest.length > 2`.
3. Sửa lỗi nhận diện từ `"gì"`, `"gi"`, `"gỉ"`, `"gĩ"`, `"gị"` từ `ɣˈi` (ghì) thành `zˈi` (gì chuẩn).
4. Khắc phục vần `"uơ"` trong `"thuở"`, `"quở"` thành `twˈəː` / `kwˈəː` tránh rụng chữ `'ơ'`.
5. Chặn hoàn toàn hiện tượng rò rỉ nguyên âm lọt vào vị trí phụ âm cuối (`finalCons`).
6. Mở rộng ký hiệu `%` -> `phần trăm`, `/` -> `phần`, và chuẩn hóa dấu hai chấm sau số chương (`Chương 1:` -> `Chương 1, `).

## 2. Chi tiết Kỹ thuật Triển khai

### 2.1. Loại bỏ dấu `'-'` trong `anh` và `ach`
Trong `VieNeuPhonemizer.kt`:
```kotlin
if (rest == "anh") return formatSyllable(initial, "ɛ", "ɲ", tone)
if (rest == "ach") return formatSyllable(initial, "ɛ", "c", tone)
```

### 2.2. Xử lý âm tiết mở có âm đệm
Trước khi bóc tách nguyên âm hạt nhân:
```kotlin
when (rest) {
    "oa" -> return formatSyllable(initial + "w", "aː", "", tone)
    "oe" -> return formatSyllable(initial + "w", "ɛ", "", tone)
    "uê" -> return formatSyllable(initial + "w", "e", "", tone)
    "uy" -> return formatSyllable(initial + "w", "i", "", tone)
    "uơ" -> return formatSyllable(initial + "w", "əː", "", tone)
}
```
Và đối với các từ có phụ âm cuối đi kèm:
```kotlin
if ((rest.startsWith("oa") || rest.startsWith("oe") || rest.startsWith("oă") ||
     rest.startsWith("uê") || rest.startsWith("uy") || rest.startsWith("uâ")) &&
    rest.length >= 2) {
    glide = "w"
    rest = rest.substring(1)
}
```

### 2.3. Sửa lỗi nhận diện từ `"gì"` và nhóm `"gi"` ngắn
```kotlin
when {
    rest == "gi" -> {
        initial = "z"
        nucleus = "i"
        rest = ""
    }
    rest.startsWith("gi") && rest.length > 2 && isVowelChar(rest[2]) -> {
        initial = "z"
        rest = rest.substring(2)
    }
}
```

### 2.4. Ngăn chặn nguyên âm trôi vào `finalCons`
```kotlin
val validFinalsMap = mapOf(
    "nh" to "ɲ", "ng" to "ŋ", "ch" to "c",
    "c" to (if (nucleus == "ɔ" || nucleus == "o") "k" else "c"),
    "t" to "t̪", "p" to "p", "m" to "m", "n" to "n",
    "i" to "j", "y" to "j", "o" to "w", "u" to "w"
)
finalCons = validFinalsMap[rest] ?: ""
```

## 3. Tiêu chí Hoàn thành
- Kiểm thử các từ: `gì`, `khỏe`, `hoa`, `hòa`, `huế`, `thuê`, `thủy`, `duy`, `tuy`, `thuở`, `chiến tranh`, `sách`, `cảnh`, `bánh`.
- 100% từ tiếng Việt phát âm đúng cấu trúc âm tiết, không chứa ký tự `'-'`, không rơi rụng nguyên âm.
