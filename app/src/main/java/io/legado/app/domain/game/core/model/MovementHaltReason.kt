package io.legado.app.domain.game.core.model

/**
 * Lý do ngắt khẩn cấp hành trình di chuyển trên bản đồ đa vũ trụ
 */
enum class MovementHaltReason(
    val code: String,
    val title: String,
    val description: String,
    val isFatal: Boolean
) {
    OUT_OF_LIFESPAN(
        code = "OUT_OF_LIFESPAN",
        title = "Hết Thọ Nguyên",
        description = "Thọ nguyên cạn kiệt trên đường bôn ba, nhục thân tọa hóa tan biến vào trời đất.",
        isFatal = true
    ),
    EXHAUSTED(
        code = "EXHAUSTED",
        title = "Kiệt Quệ Khí Lực",
        description = "Thể lực và chân khí tiêu hao sạch sẽ, không thể tiếp tục cất bước, buộc phải dừng lại điều tức.",
        isFatal = false
    ),
    EN_ROUTE_EVENT(
        code = "EN_ROUTE_EVENT",
        title = "Gặp Biến Cố Bất Ngờ",
        description = "Chạm trán kỳ ngộ bí cảnh, yêu thú cản đường, hoặc bị kẻ thù Vendetta phục kích.",
        isFatal = false
    ),
    BLOCKED_PATH(
        code = "BLOCKED_PATH",
        title = "Tuyến Đường Bị Phong Tỏa",
        description = "Địa hình sụp đổ, trận pháp phong bế, hoặc cứ điểm phía trước đã bị quân địch chiếm đóng phong tỏa.",
        isFatal = false
    )
}
