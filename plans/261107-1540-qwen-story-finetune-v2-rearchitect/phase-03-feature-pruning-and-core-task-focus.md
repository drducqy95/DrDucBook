# Phase 03: Feature Pruning & Core Task Focus Architecture

Status: ⬜ Pending  
Dependencies: Phase 01, Phase 02

---

## 1. Objective

Cắt tỉa toàn bộ các tính năng dư thừa làm loãng tài nguyên mô hình, chỉ tập trung tối đa tham số của mô hình vào **3 nhiệm vụ cốt lõi: Dịch thuật, Đọc hiểu và Tóm tắt văn bản**. Chuẩn hoá Prompt và Chat Template cho từng nhiệm vụ.

---

## 2. Phân Tách Trách Nhiệm & Cắt Tỉa Tính Năng

```mermaid
graph TD
    subgraph Eliminated["Tính Năng Cắt Bỏ Hoàn Toàn"]
        E1["JSON Schema Extraction"]
        E2["Entity NER Extraction dạng JSON"]
        E3["Viết Code / Math Solving"]
        E4["Function Calling / Agent Tool use"]
    end
    
    subgraph SpecializedDelegation["Đã Có Model Chuyên Dụng Đảm Nhận"]
        S1["NER & Quan hệ nhân vật -> DrDuc MiniRBT-h288 (0.002s)"]
        S2["Từ điển nhanh & Hán Việt -> QuickDict Trie (0.0001s)"]
    end
    
    subgraph CoreFocus["3 Năng Lực Cốt Lõi Qwen Story v2"]
        C1["1. Dịch Thuật Văn Học (Zh/En/Ja/Ko <-> Vi)"]
        C2["2. Đọc Hiểu & Phân Tích Cốt Truyện"]
        C3["3. Tóm Tắt Chương Hồi (Summarization)"]
    end
```

### 2.1. Tại sao cắt bỏ JSON NER & Code?
- Việc ép mô hình nhỏ (0.5B / 1.5B) vừa học dịch văn xuôi mượt mà vừa phải nhả ra JSON schema chuẩn xác khiến attention layers bị phân mảnh.
- Dự án Legado đã tích hợp thành công mô hình ONNX siêu nhẹ **DrDuc MiniRBT-h288** chuyên trách trích xuất thực thể và quan hệ nhân vật chỉ mất 2ms trên Android. Qwen hoàn toàn không cần làm việc này!

---

## 3. Quy Chuẩn Prompt Template Cho 3 Nhiệm Vụ Cốt Lõi

### 3.1. Nhiệm Vụ 1: Dịch Thuật Văn Học Chuyên Sâu (Translation)
- **System Prompt:**
  ```text
  Expert literary translator into fluent Vietnamese.
  Rules:
  1. Translating person/place names into standard Sino-Vietnamese (Hán-Việt) for Chinese/Korean/Japanese works, or standard localized names for Western fantasy.
  2. Use natural Vietnamese pronouns suited to context (ta/ngươi, huynh/đệ, sư đồ, bệ hạ/thần).
  3. Strictly adhere to provided Glossary entries. Output ONLY translation text without notes.
  ```
- **User Prompt Format:**
  ```text
  Glossary:
  赵奇 => Triệu Kỳ
  主神 => Chủ Thần

  Dịch sang tiếng Việt:
  赵奇感到很苦恼，真的很苦恼。
  ```
- **Assistant Response:**
  ```text
  Triệu Kỳ cảm thấy vô cùng phiền não, thật sự rất phiền não.
  ```

### 3.2. Nhiệm Vụ 2: Đọc Hiểu & Phân Tích Cốt Truyện (Reading Comprehension)
- **System Prompt:**
  ```text
  Chuyên gia phân tích văn học và cốt truyện tiểu thuyết. Trả lời chính xác, ngắn gọn dựa trên văn bản được cung cấp.
  ```
- **User Prompt Format:**
  ```text
  Đoạn văn:
  [Trích đoạn tác phẩm]

  Câu hỏi: Nhân vật A sử dụng chiêu thức gì và mục đích nhằm vào ai?
  ```
- **Assistant Response:**
  ```text
  Nhân vật A sử dụng chiêu thức [Tên chiêu thức] nhằm mục đích [Mục đích].
  ```

### 3.3. Nhiệm Vụ 3: Tóm Tắt Chương Hồi (Summarization)
- **System Prompt:**
  ```text
  Chuyên gia tóm tắt diễn biến tiểu thuyết. Trích xuất các sự kiện chính thành gạch đầu dòng cô đọng, khách quan.
  ```
- **User Prompt Format:**
  ```text
  Tóm tắt các sự kiện chính trong chương sau:
  [Nội dung toàn bộ chương 1]
  ```
- **Assistant Response (Định dạng Structured Markdown siêu nhẹ):**
  ```text
  ### TÓM TẮT:
  Triệu Kỳ bất ngờ dung hợp hai thần vị chí cao Sáng Thế Thần và Tạo Vật Chủ nhưng thiếu hụt thần lực, do đó quyết định mô phỏng Chủ Thần không gian để thu hút người chơi khai mở thế giới ảo.

  ### DIỄN BIẾN CHÍNH:
  - Triệu Kỳ dung hợp thần vị nhưng suýt nổ tung linh hồn.
  - Tạo ra lượng tử trí năng phó não và Văn Học Chi Thần Deneir.
  - Quyết định mở server Vô Hạn Trò Chơi làm bàn đạp thu thập thần lực chúng sinh.
  ```

---

## 3.4. Cơ Chế Nạp Tóm Tắt Không Cần JSON Vào App (Structured Markdown Ingestion)

App sẽ nạp và xử lý tóm tắt theo 2 tầng kiến trúc rõ ràng:

### Tầng 1: Hiển Thị Cho Độc Giả (Reader BottomSheet)
- **Đường dẫn:** `GenerateChapterSummaryUseCase` $\to$ `ChapterSummarySheet.kt`.
- **Cách nạp:** Lưu trực tiếp chuỗi text/Markdown vào SQLite `AiArtifact(output = summary)`.
- **Hiển thị:** Thư viện Jetpack Compose `AiGeneratedMessageContent` render trực tiếp Markdown với định dạng tiêu đề, gạch đầu dòng và khoảng cách dòng chuẩn đẹp mà không cần parse qua JSON.

### Tầng 2: Nạp Vào Bộ Nhớ Truyện & Timeline Cốt Truyện (Story Memory Ingestion)
- **Đường dẫn:** `TranslationStoryMemoryUseCase` $\to$ `AiTranslationStoryTimeline`.
- **Bộ Parser siêu nhẹ (Không phụ thuộc GSON/JsonSyntaxException):**
  ```kotlin
  fun parseStructuredChapterSummary(rawText: String): Pair<String, List<String>> {
      val summaryRegex = Regex("""(?i)###\s*(?:TÓM TẮT|SUMMARY)[:\s]*([\s\S]*?)(?=###|$)""")
      val eventsRegex = Regex("""(?i)###\s*(?:DIỄN BIẾN|EVENTS|SỰ KIỆN)[:\s]*([\s\S]*?)(?=###|$)""")

      val summary = summaryRegex.find(rawText)?.groupValues?.get(1)?.trim()
          ?: rawText.substringBefore("###").trim()

      val events = eventsRegex.find(rawText)?.groupValues?.get(1)?.trim()
          ?.lines()
          ?.map { it.trim().removePrefix("-").removePrefix("*").trim() }
          ?.filter { it.isNotBlank() }
          ?: emptyList()

      return Pair(summary, events)
  }
  ```
- **Lợi ích kiến trúc:**
  1. **Zero JSON Crash:** Khi LLM bị ngắt token giữa chừng do `max_new_tokens`, bộ regex scanner vẫn đọc trọn vẹn các dòng sự kiện đã hoàn thành mà không bao giờ bị văng lỗi `MalformedJsonException`.
  2. **Tiết kiệm 40% Token:** Bỏ toàn bộ các dấu ngoặc nhọn `{}`, ngoặc vuông `[]`, escaping quotes `\"`, key string `"description"`.
  3. **Tập trung trí lực:** Toàn bộ attention heads của mô hình 0.5B/1.5B tập trung sinh câu văn tiếng Việt cô đọng, giàu hình ảnh thay vì phải căng thẳng cân bằng dấu đóng mở ngoặc nhọn.

---

## 4. Test Criteria & Acceptance
- [ ] Không có mẫu huấn luyện nào chứa cú pháp JSON, code Python, hoặc bài toán số học.
- [ ] Chat Template thống nhất cho cả 3 tác vụ, tự động kích hoạt dựa trên từ khóa prompt (Dịch, Câu hỏi đọc hiểu, Tóm tắt).
- [ ] Tỷ lệ tuân thủ định dạng đạt 100% (không sinh thêm lời chào, không chém gió ngoài phạm vi).
