# Phase 03: Native Sea-G2P C-ABI JNI Bridge (Optional Rust Engine)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

---

## 1. Objective
Thiết kế kiến trúc tích hợp `sea-g2p` C-ABI (`sea_g2p_open`, `sea_g2p_phonemize`, `sea_g2p_close`) thông qua JNI FFI, cho phép app tự động tận dụng core Rust khi có tệp từ điển `sea_g2p.bin` trong gói tài nguyên mở rộng.

---

## 2. Architecture & Design

### 2.1 C-ABI Interface
```c
// sea_g2p.h
typedef struct sea_g2p sea_g2p;
sea_g2p *sea_g2p_open(const char *dict_path);
char *sea_g2p_phonemize(const sea_g2p *g, const char *text, int punc_norm);
void sea_g2p_string_free(char *s);
void sea_g2p_close(sea_g2p *g);
const char *sea_g2p_last_error(void);
```

### 2.2 Kotlin JNI Bridge (`SeaG2pNativeBridge.kt`)
```kotlin
object SeaG2pNativeBridge {
    private var nativeHandle: Long = 0L
    val isAvailable: Boolean get() = nativeHandle != 0L

    fun initIfAvailable(dictFile: File): Boolean { ... }
    fun phonemize(text: String, puncNorm: Boolean): String? { ... }
    fun close() { ... }
}
```

### 2.3 Router Strategy
- Nếu `SeaG2pNativeBridge.isAvailable == true` -> Dùng Rust Core C-ABI.
- Mặc định hoặc khi chưa nạp `sea_g2p.bin` -> Tự động dùng `SeaG2pKotlinEngine` (Đã chuẩn hóa 100% ở Phase 01).

---

## 3. Implementation Steps
1. [ ] Tạo JNI wrapper interface trong `io.legado.app.model.tts.seag2p`.
2. [ ] Thiết kế cơ chế phát hiện tệp `sea_g2p.bin` trong thư mục `tts_models/`.
3. [ ] Cấu hình fallback mượt mà sang `VieNeuPhonemizer` khi thư viện native chưa nạp.
