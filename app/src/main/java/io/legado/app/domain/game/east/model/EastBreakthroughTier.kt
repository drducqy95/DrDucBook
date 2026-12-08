package io.legado.app.domain.game.east.model

/**
 * 3 Phẩm Cấp Đột Phá Đông Phương (Thiên Đạo, Địa Đạo, Nhân Đạo)
 */
enum class EastBreakthroughGrade(
    val id: String,
    val displayName: String,
    val requiredMaterialsDescription: String,
    val successRate: Float,
    val statMultiplier: Double,
    val lifespanBonusYears: Int,
    val failureLifespanLoss: Int,
    val failureInjuryLevel: Int,
    val unlockedTalent: String?
) {
    HEAVEN_DAO(
        id = "HEAVEN_DAO",
        displayName = "Thiên Đạo Đột Phá (Viên Mãn Tột Cùng)",
        requiredMaterialsDescription = "Thu thập đủ Lục Cực Thiên Linh Khí (Lôi, Phong, Hỏa, Thủy, Thổ, Mộc).",
        successRate = 1.00f, // 100% thành công!
        statMultiplier = 2.50,
        lifespanBonusYears = 50,
        failureLifespanLoss = 0,
        failureInjuryLevel = 0,
        unlockedTalent = "Thiên Đạo Thần Thông: Càn Khôn Nghịch Chuyển & Đạo Vận Hộ Thể"
    ),
    EARTH_DAO(
        id = "EARTH_DAO",
        displayName = "Địa Đạo Đột Phá (Trung Quy Trung Củ)",
        requiredMaterialsDescription = "Hấp thụ Địa Mạch Ngũ Hành Chân Khí ngàn năm dưới lòng đất.",
        successRate = 0.80f, // 80% thành công
        statMultiplier = 1.60,
        lifespanBonusYears = 25,
        failureLifespanLoss = 5,
        failureInjuryLevel = 10,
        unlockedTalent = "Địa Mạch Chân Khí: Hồi Phục Huyết Khí & Gia Cố Kinh Mạch"
    ),
    MORTAL_DAO(
        id = "MORTAL_DAO",
        displayName = "Nhân Đạo Đột Phá (Mạo Hiểm Phàm Phẩm)",
        requiredMaterialsDescription = "Sử dụng Trúc Cơ Đan / Hóa Anh Đan phàm phẩm chế tác thông thường.",
        successRate = 0.45f, // 45% thành công
        statMultiplier = 1.20,
        lifespanBonusYears = 10,
        failureLifespanLoss = 20, // Tổn hao 20 năm thọ nguyên nếu thất bại!
        failureInjuryLevel = 35, // Rạn nứt kinh mạch nặng nề
        unlockedTalent = null
    );
}

/**
 * Kết quả tính toán Đột Phá theo Phẩm Cấp Đông Phương
 */
data class EastBreakthroughResult(
    val grade: EastBreakthroughGrade,
    val isSuccess: Boolean,
    val statMultiplier: Double,
    val lifespanDeltaYears: Int,
    val injuryDelta: Int,
    val unlockedTalent: String?,
    val narrativeLog: String
)
