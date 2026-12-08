# Kế hoạch khắc phục lỗi phát âm và rơi tiếng TTS đa ngữ

Ngày lập: 2026-10-17  
Trạng thái: Tiếng Việt đã được xác nhận ổn; đã nối bộ thay thế phát âm vào tổng hợp local và cài quy tắc riêng cho Jiraiya trên Piper tiếng Việt; chờ người dùng nghe xác nhận lượt phát mới

## 1. Mục tiêu

Khôi phục chất lượng đọc tiếng Việt trước (đang bị mất thanh, méo âm, mang giọng ngoại quốc), sau đó mới khắc phục từ ngoại ngữ bị phát âm méo hoặc bị nuốt. Phải phân biệt lỗi luận âm/token, giới hạn model, lỗi cache và lỗi nối các đoạn audio.

Kế hoạch này bổ sung cho kế hoạch G2P đa ngữ hiện có. Cần xác minh các giả định tương thích theo model trước khi mở rộng từ điển hoặc tuyên bố một giọng tiếng Việt hỗ trợ đọc ngoại ngữ tự nhiên.

## 2. Bằng chứng hiện có và giả thuyết

- Trên LDPlayer, app debug dùng `local-tts:135671b09229037d348be052:0`, model `Piper - ngochuyennew`, ngôn ngữ `vi`, sample rate 22050 Hz.
- Log đọc Naruto gần nhất ghi nhận `LocalTtsReadAloudService` bắt đầu phát bằng engine Piper lúc 06:34:38 và nhận lệnh `pause` lúc 06:34:40. Không có `FATAL EXCEPTION` hoặc lỗi tổng hợp/Piper/ONNX trong phiên này; log không cho biết nguyên nhân người dùng tạm dừng.
- Bốn WAV mới khớp chính xác cache namespace v7 cho các đoạn quanh vị trí 3476–3619 của chương Naruto. Chúng đều là PCM16 mono 22050 Hz, dài 1,03–2,87 giây, header/kích thước hợp lệ và không có mẫu clipping; nội dung gồm tiếng Việt cùng tên riêng Latin như Jiraiya.
- Người dùng đã xác nhận nghe tiếng Việt ổn sau hotfix. WAV kiểm tra xác nhận đường mixed-text đã tổng hợp được và không làm rơi toàn bộ đoạn; cách phát âm riêng của tên ngoại ngữ chưa được xác nhận bằng nghe.
- Đây là hồi quy của cả đường tiếng Việt: phiên bản trước gọi `OfflineTts.generate(text)` của sherpa-onnx, để runtime Piper/eSpeak xử lý văn bản theo `espeak.voice = vi`; phiên bản hiện tại đổi sang `PiperDirectOnnxEngine`, tự tạo token bằng `CascadingG2pFrontend.textToPaddedTokens()` rồi đưa thẳng vào ONNX. Thay đổi này bỏ qua bộ luận âm tiếng Việt đã đi cùng runtime.
- `ngochuyennew.onnx.json` khai báo `phoneme_type: espeak`, `espeak.voice: vi` và có symbol ID cho các chữ số 1–6. Vì vậy không nên quy lỗi mất thanh cho việc model thiếu token số; cần xác minh thứ tự/ý nghĩa phone-tone mà G2P mới tạo có khớp chính xác đầu vào lúc huấn luyện và runtime cũ hay không.
- WAV cache mới có cấu trúc hợp lệ và log không báo lỗi ONNX/audio sink. Điều đó loại trừ lỗi file PCM rõ ràng, nhưng không loại trừ chuỗi phone/tone sai: model vẫn có thể sinh WAV hợp lệ nhưng phát âm tiếng Việt méo hoặc sai thanh.
- `PiperDirectOnnxEngine` dùng acoustic model tiếng Việt. G2P đa ngữ không làm acoustic model này trở thành model đa ngữ.
- Luồng tiếng Anh có thể bị heuristic `isForeign` bắt trước từ điển tiếng Anh. Quy tắc coda ngoại ngữ đang dùng mapping và thanh điệu tiếng Việt; các coda như `d/v/g/b` có thể bị biến thành âm tắc gần `t/p/k`, đồng thời ép tone.
- Một số đường xử lý script không giữ ký tự lạ trong cùng token: Kana không bao gồm Kanji, Hangul không bao gồm ký tự Latin/Hanja; tiếng Trung chưa có G2P tương ứng. Harmonizer có thể đổi phone không nhận biết thành `_`, làm mất âm mà không báo lỗi rõ.

**Giả thuyết chính:** nguyên nhân ưu tiên điều tra là việc thay runtime Piper/eSpeak tiếng Việt bằng G2P tự viết và cấp token thẳng cho ONNX; mapping phone, vị trí tone hoặc quy tắc tách âm tiết không tương đương frontend model đã được huấn luyện, làm tiếng Việt mất thanh và nghe như người nước ngoài. Ngoại ngữ còn có các lỗi riêng về phân loại script/coda/fallback phone. Ranh giới AudioTrack chỉ giải thích hụt ở điểm nối, không giải thích chất giọng sai trong toàn bộ câu.

## 3. Nguyên tắc thiết kế đích

1. Giữ đường tiếng Việt chuẩn là mặc định; mọi thay G2P/runtime phải chứng minh tương đương âm vị và chất lượng nghe trước khi thay thế.
2. Mỗi engine/model công bố rõ ngôn ngữ, script, phone inventory và định dạng đầu vào mà nó thực sự hỗ trợ.
3. Không coi việc G2P chuyển được chữ thành token là bằng chứng model phát âm đúng ngôn ngữ đó.
4. Tách quy tắc tiếng Việt (tone, coda, thanh mẫu) khỏi quy tắc tiếng Anh, Nhật, Hàn, Trung và Latin Tây Âu.
5. Phân tích đầu vào theo span/script; không bỏ phần ký tự không thuộc script dự kiến. Mọi phần không hỗ trợ phải được phát hiện và ghi log, không âm thầm đổi sang blank.
6. Chỉ dùng giọng tiếng Việt để đọc ngoại ngữ như một fallback xấp xỉ có chủ đích; với yêu cầu phát âm tự nhiên, định tuyến sang voice/model phù hợp ngôn ngữ hoặc multilingual model đã được xác minh.

## 4. Các giai đoạn khắc phục

### Giai đoạn 0 — Chặn hồi quy tiếng Việt (ưu tiên P0)

- So sánh trực tiếp implementation hiện tại với phiên bản `PiperOnnxTtsEngine` trước khi chuyển sang `PiperDirectOnnxEngine`; xác nhận cùng model, text, voice, tốc độ và thiết bị.
- Khôi phục tạm đường `OfflineTts.generate(text)`/eSpeak tiếng Việt cho model Piper tiếng Việt nếu nó cho chất lượng đúng baseline. Giữ đường ONNX trực tiếp ở trạng thái thử nghiệm cho đến khi G2P mới đạt parity; không dùng một bộ G2P đa ngữ chưa xác minh thay cho tiếng Việt mặc định.
- Nếu cần giữ pure ONNX, chỉ mở lại sau khi có frontend tiếng Việt tái tạo đúng chuỗi eSpeak/đầu vào huấn luyện (hoặc được xác minh tương đương trên bộ câu đối chứng). Việc giảm cold-start hay bỏ asset runtime không được xem là tiêu chí thay thế cho chất lượng tiếng nói.
- Không chỉnh noise/length scale hoặc AudioTrack để che lỗi phát âm trước khi đối chiếu chuỗi token.

**Cổng qua:** tiếng Việt trên Piper trở lại chất lượng baseline, hoặc có bằng chứng token-level xác định được sai khác cần sửa trong direct G2P.

### Giai đoạn 1 — Tạo ca tái hiện và giữ baseline

- Chọn bộ câu tiếng Việt trước: đủ sáu thanh trên cùng vần (ví dụ `ma/mà/má/mả/mã/mạ`), các thanh mẫu đầu/cuối phổ biến, nguyên âm đôi/ba, phụ âm đầu/coda và một đoạn văn dài. Giữ bộ câu này làm chuẩn hồi quy.
- Bổ sung các câu ngắn có văn bản và kỳ vọng phát âm cố định cho tiếng Anh (`level`, `world`, `Godzilla`, `Medvedev`); Nhật Kana và Kanji+Kana; Hangul có xen Latin; tiếng Trung Hanzi; một câu trộn Việt–ngoại ngữ.
- Trên LDPlayer, ghi lại model/voice/engine, cấu hình tốc độ, cache key, logcat và WAV cho đúng từng câu. Đảm bảo câu kiểm tra thật sự có trong file WAV mới, không chỉ dựa trên file mới nhất trong cache.
- So sánh đường runtime cũ và direct G2P theo chuỗi đầu vào → phone → token ID → WAV → playback. Ghi riêng lỗi mất dấu, sai phone, méo âm, rơi ký tự, cắt đầu/cuối và khoảng ngắt giữa đoạn.
- Lưu baseline tiếng Việt (WAV và hash) để dùng kiểm tra hồi quy.

**Cổng qua:** tái hiện được hồi quy tiếng Việt bằng đúng bản app/model; biết khác biệt bắt đầu ở frontend, token ID, acoustic model hay playback. Nếu WAV tốt nhưng playback mất đoạn, chuyển ca đó sang nhánh xử lý AudioTrack.

### Giai đoạn 2 — Khôi phục parity G2P tiếng Việt

- Chạy frontend eSpeak tiếng Việt của runtime cũ trên bộ câu chuẩn để lấy chuỗi tham chiếu; đối chiếu phone, vị trí tone, token ID và cách đặt blank/BOS/EOS với `CascadingG2pFrontend` + `PiperPhonemeHarmonizer`.
- Kiểm tra các quy tắc thanh, âm đầu, nguyên âm, âm cuối và thứ tự tone/coda bằng output thực tế; xác minh Unicode NFC/NFD để dấu tổ hợp không bị rơi.
- Đối chiếu từng symbol đầu ra với `phoneme_id_map` của chính model đang dùng; ghi nhận mọi phép fallback, ghép nhiều ký tự thành một symbol, blank, phone thiếu hoặc ID không đúng. Không chấp nhận fallback im lặng cho phone tiếng Việt.
- Chỉ sửa đường tiếng Việt trong giai đoạn này; chưa ghép thêm English/Kana/Hangul vào pipeline chuẩn. Chạy nghe A/B cùng text, voice, tốc độ, model và thiết bị.

**Cổng qua:** token sequence khớp frontend chuẩn hoặc sai khác đã được chứng minh tương đương; sáu thanh và các âm đầu/cuối nghe phân biệt rõ; chất lượng tiếng Việt không kém baseline.

### Giai đoạn 3 — Sửa phân luồng G2P đa ngữ và bảo toàn nội dung

- Ưu tiên nhận diện ngôn ngữ/script và phân đoạn hỗn hợp trước khi áp heuristic phát âm theo từ.
- Với tiếng Anh, tra từ điển/LTS trước heuristic `isForeign`; giữ rõ nhánh xử lý tên riêng/từ chưa biết.
- Nhật: giữ Kanji trong span và nối với Kana; bổ sung bộ đọc Kanji phù hợp hoặc chuyển span sang engine/model hỗ trợ. Không trả về chuỗi rỗng khi gặp ký tự không phải Kana.
- Hàn: giải mã Hangul theo âm tiết nhưng giữ nguyên phần Latin/Hanja xen trong token.
- Trung: chọn rõ phương án G2P (ví dụ pinyin có thanh) hoặc báo không hỗ trợ; không để Hanzi rơi vào fallback blank.
- Harmonizer phải phân biệt phone không hợp lệ với phone hợp lệ có mapping `_`; phát diagnostic có ký tự/phone/span nguồn và không xóa im lặng các phần có nghĩa.

**Cổng qua:** đầu vào và đầu ra G2P giữ được toàn bộ span có thể hỗ trợ; không còn trường hợp ký tự ngoại ngữ biến mất mà không có diagnostic.

### Giai đoạn 4 — Tách inventory/ngữ âm theo ngôn ngữ

- Chỉ áp tone và quy tắc coda tiếng Việt cho tiếng Việt.
- Tạo mapping phone theo inventory của từng acoustic model. Không tái sử dụng `viCodaMappings` hoặc ép tone tiếng Việt cho từ không thanh điệu.
- Kiểm tra mọi phone đầu ra đều có symbol ID hợp lệ trong model đích; thống kê phone bị unknown trước khi chạy tổng hợp.
- Giữ một nhánh fallback rõ ràng cho từ ngoại ngữ chưa có từ điển; không tự suy diễn rằng quy tắc Latin đơn giản cho kết quả phát âm chuẩn.

**Cổng qua:** token/phone đầu ra hợp lệ theo model được chọn; không còn coda tiếng Anh bị thay bằng coda tiếng Việt ngoài chủ ý.

### Giai đoạn 5 — Chọn chiến lược voice/model theo khả năng thật

- Lập ma trận `engine + model + voice → language/script/phone inventory` dựa trên metadata và phép thử nghe, không dựa trên việc dùng chung một pipeline.
- Ưu tiên voice/model đúng ngôn ngữ hoặc model đa ngữ đã kiểm chứng cho từng span. Với câu hỗn hợp, định tuyến theo span nếu chuyển engine không làm mất ngữ cảnh; nếu không, dùng một model đa ngữ phù hợp.
- Khi chỉ có model tiếng Việt, hiển thị/ghi nhận đây là phát âm ngoại ngữ xấp xỉ. Không quảng bá là voice native và không âm thầm làm rơi span không hỗ trợ.
- Đánh giá riêng khả năng của Valtec và ZeroTTS; không suy ra tương thích từ Piper chỉ vì chúng có thể nhận token/transliteration.

**Cổng qua:** mỗi tổ hợp engine/model có khai báo hỗ trợ và fallback xác định; chưa hỗ trợ phải có hành vi rõ ràng, không phải âm thanh hỏng không chẩn đoán được.

### Giai đoạn 6 — Cache và đường phát audio

- Kiểm tra cache fingerprint có chứa phiên bản frontend, từ điển/rules, model ID, voice và tham số synthesis. Nếu thiếu dấu phiên bản G2P thì tăng cache version (hiện các WAV mẫu khớp v6) sau khi chốt thay đổi để tránh phát lại audio cũ.
- Tổng hợp lại đúng ca tái hiện; kiểm tra WAV PCM/header/sample rate, silence, clipping và thời lượng. Nghe cả WAV lưu trên đĩa lẫn playback trong LDPlayer.
- Chỉ sửa `pauseAndWait`/`AudioTrack.stop()` nếu WAV đúng nhưng playback vẫn hụt ở ranh giới đoạn. Giữ việc này thành nhánh riêng, không trộn với sửa luận âm.

**Cổng qua:** cache mới được sinh từ đúng frontend/model; WAV và playback cho kết quả tương ứng; không có khoảng hụt ngoài nội dung dự kiến.

### Giai đoạn 7 — Xác minh hồi quy và phát hành debug

- Kiểm tra tự động: hồi quy sáu thanh và các âm tiết tiếng Việt; so sánh phone/token ID với baseline eSpeak; ưu tiên thứ tự từ điển/LTS, bảo toàn span theo script, mapping phone, unknown-phone diagnostics và fingerprint cache.
- Kiểm tra tích hợp với model thật cho từng language route; kiểm tra nghe mù trước/sau trên cùng câu, cùng tốc độ và cùng thiết bị.
- Chạy hồi quy tiếng Việt trên cùng baseline, sau đó build/cài bản debug lên LDPlayer và lưu logcat + WAV mẫu mới.
- Nếu hồi quy tiếng Việt hoặc bất kỳ ca ngoại ngữ nào không đạt, tắt route/model tương ứng hoặc quay về fallback đã khai báo; không phát hành một thay đổi chỉ vì unit test G2P qua.

## 5. Tiêu chí hoàn thành

- Tiếng Việt không giảm chất lượng so với baseline; sáu thanh và các cặp đối chiếu tối thiểu còn được nghe phân biệt rõ, không mang chất giọng ngoại quốc do sai G2P.
- Không mất ký tự/span trong các script đã khai báo hỗ trợ; ký tự không hỗ trợ có diagnostic và fallback rõ.
- Với từng ngôn ngữ được gọi là “hỗ trợ”, audio được sinh bằng model phù hợp và được nghe xác minh; nếu chỉ dùng voice tiếng Việt thì ghi rõ phát âm xấp xỉ.
- Không còn ép tone/coda tiếng Việt lên từ ngoại ngữ ngoài mapping được chủ ý kiểm chứng.
- WAV cache đúng phiên bản, đúng voice/model; playback trên LDPlayer không bỏ âm giữa từ hoặc ở ranh giới đoạn.

## 6. Phạm vi triển khai trước mắt

Ưu tiên P0 là khôi phục đường Piper tiếng Việt trên LDPlayer và chứng minh parity với frontend eSpeak trước mọi mở rộng đa ngữ. Sau đó xử lý English routing/coda/unknown-phone. Nhật, Hàn, Trung và các engine Valtec/ZeroTTS chỉ được bật hỗ trợ sau khi hoàn tất bảo toàn script và xác minh model tương ứng; không mở rộng tuyên bố tương thích trước các cổng kiểm chứng của kế hoạch.

## 7. Nhật ký thực thi

- Đã chuyển `PiperOnnxTtsEngine` về `OfflineTts.generate(text)` và runtime eSpeak-ng, giữ nguyên voice/ngôn ngữ khai báo trong cấu hình Piper. G2P direct ONNX tùy biến không còn là đường tổng hợp mặc định của Piper; giữ mã nguồn để tiếp tục đối chiếu và hoàn thiện sau.
- Đã đổi namespace cache v6 → v7 để WAV tạo từ token G2P cũ không được phát lại sau hotfix.
- `:app:compileAppDebugKotlin` và `:app:assembleAppDebug` thành công. Đã cập nhật APK arm64 lên LDPlayer (`emulator-5554`) và mở `MainActivity` không thấy crash AndroidRuntime.
- Nút “Thử giọng” trước đó chỉ tổng hợp mẫu trong bộ nhớ, nên không được xem là xác minh nghe.
- Người dùng xác nhận tiếng Việt đã ổn. Phiên đọc Naruto sau hotfix sinh được WAV v7 cho các đoạn tiếng Việt có tên riêng Latin; log không báo lỗi tổng hợp và WAV không clipping. Chất lượng phát âm tự nhiên của từng tên ngoại ngữ vẫn phụ thuộc voice tiếng Việt và chưa được nghiệm thu riêng; không tuyên bố model này đọc ngoại ngữ như giọng bản ngữ.
- Điều tra lượt Naruto cho thấy `TtsWordProcessor` đã được dùng để ánh xạ tiến độ nhưng văn bản gửi tới `LocalTtsSynthesis` vẫn là văn bản gốc; vì vậy thay thế phát âm không tác động lên WAV. Đã nối xử lý này vào đầu vào synthesis và ánh xạ, thêm phiên âm có phạm vi `piper-vi` cho `Jiraiya` thành `Di rai da`; các voice/model khác không nhận phiên âm này.
- Đã chuyển namespace cache v7 → v8 để tránh phát lại WAV cũ của tên riêng. `:app:compileAppDebugKotlin` và `assembleAppDebug` thành công; APK arm64 được cài bằng `adb install -r` lên LDPlayer và `MainActivity` khởi chạy lại không thấy `FATAL EXCEPTION`.
- Chưa nghe xác nhận WAV sau khi áp dụng quy tắc. Cần tiếp tục đúng đoạn Naruto có tên Jiraiya để xác nhận cách đọc mới và bổ sung các tên riêng khác theo cùng cơ chế khi cần.
