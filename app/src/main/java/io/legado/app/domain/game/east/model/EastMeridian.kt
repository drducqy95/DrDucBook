package io.legado.app.domain.game.east.model

/**
 * Loại Kinh Mạch Đông Phương (12 Chính Kinh & Kỳ Kinh Bát Mạch)
 */
enum class MeridianType(val displayName: String, val isExtraordinary: Boolean) {
    // 12 Chính Kinh
    THU_THAI_AM_PHE("Thủ Thái Âm Phế Kinh", false),
    THU_DUONG_MINH_DAI_TRUONG("Thủ Dương Minh Đại Trường Kinh", false),
    TUC_DUONG_MINH_VI("Túc Dương Minh Vị Kinh", false),
    TUC_THAI_AM_TY("Túc Thái Âm Tỳ Kinh", false),
    THU_THIEU_AM_TAM("Thủ Thiếu Âm Tâm Kinh", false),
    THU_THAI_DUONG_TIEU_TRUONG("Thủ Thái Dương Tiểu Trường Kinh", false),
    TUC_THAI_DUONG_BANG_QUANG("Túc Thái Dương Bàng Quang Kinh", false),
    TUC_THIEU_AM_THAN("Túc Thiếu Âm Thận Kinh", false),
    THU_QUYET_AM_TAM_BAO("Thủ Quyết Âm Tâm Bào Kinh", false),
    THU_THIEU_DUONG_TAM_TIEU("Thủ Thiếu Dương Tam Tiêu Kinh", false),
    TUC_THIEU_DUONG_DOM("Túc Thiếu Dương Đởm Kinh", false),
    TUC_QUYET_AM_CAN("Túc Quyết Âm Can Kinh", false),

    // Kỳ Kinh Bát Mạch
    NHAM_MACH("Nhâm Mạch (Âm Mạch Chi Hải)", true),
    DOC_MACH("Đốc Mạch (Dương Mạch Chi Hải)", true),
    XUNG_MACH("Xung Mạch (Thập Nhị Kinh Chi Hải)", true),
    DOI_MACH("Đới Mạch (Ước Thúc Chư Mạch)", true),
    AM_KIEU_MACH("Âm Kiểu Mạch", true),
    DUONG_KIEU_MACH("Dương Kiểu Mạch", true),
    AM_DUY_MACH("Âm Duy Mạch", true),
    DUONG_DUY_MACH("Dương Duy Mạch", true)
}

/**
 * Trạng thái của một Huyệt Vị trên Ma Trận Bát Quái
 */
enum class AcupointState(val displayName: String) {
    LOCKED("Chưa Khai Mở"),
    IMPURITY_CLOGGED("Tạp Chất Tắc Nghẽn (Cần Vận Khí Đả Thông)"),
    UNLOCKED("Đã Đả Thông (Thông Suốt)")
}

/**
 * Huyệt vị trên cơ thể
 */
data class AcupointNode(
    val id: String,
    val name: String,
    val meridian: MeridianType,
    val baguaTrigram: String, // Càn, Khảm, Cấn, Chấn, Tốn, Ly, Khôn, Đoài
    val state: AcupointState = AcupointState.LOCKED,
    val spiritualCapacityBonus: Int = 10,
    val qiAbsorptionRateBonus: Float = 0.05f
)

/**
 * Ma trận Bàn Cờ Kinh Mạch của Tu Sĩ
 */
data class MeridianMatrix(
    val acupoints: Map<String, AcupointNode> = defaultAcupoints(),
    val totalUnlockedAcupoints: Int = 0,
    val cleansedImpurityPercentage: Float = 0f
) {
    companion object {
        fun defaultAcupoints(): Map<String, AcupointNode> {
            val list = listOf(
                AcupointNode("DAN_DIEN", "Đan Điền", MeridianType.NHAM_MACH, "Khôn", AcupointState.UNLOCKED, 50, 0.15f),
                AcupointNode("KHI_HAI", "Khí Hải", MeridianType.NHAM_MACH, "Khảm", AcupointState.IMPURITY_CLOGGED, 30, 0.10f),
                AcupointNode("QUAN_NGUYEN", "Quan Nguyên", MeridianType.NHAM_MACH, "Cấn", AcupointState.LOCKED, 25, 0.08f),
                AcupointNode("BACH_HOI", "Bách Hội", MeridianType.DOC_MACH, "Càn", AcupointState.LOCKED, 40, 0.12f),
                AcupointNode("MENH_MON", "Mệnh Môn", MeridianType.DOC_MACH, "Ly", AcupointState.IMPURITY_CLOGGED, 35, 0.10f),
                AcupointNode("DUNG_TUYEN", "Dũng Tuyền", MeridianType.TUC_THIEU_AM_THAN, "Đoài", AcupointState.LOCKED, 20, 0.06f),
                AcupointNode("THIEU_THUONG", "Thiếu Thương", MeridianType.THU_THAI_AM_PHE, "Tốn", AcupointState.LOCKED, 15, 0.05f),
                AcupointNode("HOP_COC", "Hợp Cốc", MeridianType.THU_DUONG_MINH_DAI_TRUONG, "Chấn", AcupointState.LOCKED, 20, 0.06f)
            )
            return list.associateBy { it.id }
        }
    }
}
