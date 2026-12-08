package io.legado.app.domain.game.east.model

/**
 * 4 Slot Kỹ Năng Đấu Pháp Tiên Hiệp Đông Phương
 */
enum class CombatSkillSlot(val slotIndex: Int, val title: String, val role: String) {
    SLOT_1_BASIC(1, "Khí Kỹ", "Tấn công cơ bản, tích lũy chân nguyên hoặc khí huyết"),
    SLOT_2_MOVEMENT(2, "Thân Pháp", "Né tránh đòn tấn công, gia tăng tốc độ xuất chiêu"),
    SLOT_3_DIVINE(3, "Thần Thông", "Tuyệt kỹ uy lực cực đại, sát thương diện rộng hoặc bộc phá"),
    SLOT_4_OCCULT(4, "Bí Thuật Cấm Kỵ", "Cấm thuật nghịch thiên bảo mệnh, tiêu hao thọ nguyên hoặc kinh mạch")
}

/**
 * Loại Ám Thương Vĩnh Viễn sau các đòn chí mạng
 */
enum class PermanentTrauma(
    val id: String,
    val title: String,
    val penaltyDescription: String,
    val maxHpPenalty: Float = 0f,
    val maxSpiritualPenalty: Float = 0f,
    val speedPenalty: Float = 0f,
    val dodgePenalty: Float = 0f
) {
    SEVERED_MERIDIAN(
        id = "SEVERED_MERIDIAN",
        title = "Đứt Đoạn Kinh Mạch",
        penaltyDescription = "Giảm 20% chân nguyên tối đa, vận chuyển linh lực trì trệ.",
        maxSpiritualPenalty = 0.20f
    ),
    FRACTURED_BONE(
        id = "FRACTURED_BONE",
        title = "Gãy Cốt Thể Phách",
        penaltyDescription = "Giảm 30% né tránh và 20% tốc độ di chuyển.",
        dodgePenalty = 0.30f,
        speedPenalty = 0.20f
    ),
    BLINDED_EYE(
        id = "BLINDED_EYE",
        title = "Thương Tổn Thần Mục",
        penaltyDescription = "Tầm nhìn giảm sút, giảm 25% độ chính xác xuất chiêu.",
        dodgePenalty = 0.15f
    ),
    SOUL_CORROSION(
        id = "SOUL_CORROSION",
        title = "Hồn Phách Nhiễm Ma",
        penaltyDescription = "Giảm 15% HP tối đa, tâm ma gia tăng mỗi khi đả tọa.",
        maxHpPenalty = 0.15f
    )
}

/**
 * Chiêu thức trong bộ 4-Slot Kỹ Năng
 */
data class CombatSkill(
    val skillId: String,
    val name: String,
    val slot: CombatSkillSlot,
    val baseDamageMultiplier: Double,
    val spiritualCost: Long = 0L,
    val staminaCost: Float = 0f,
    val lifespanYearsCost: Int = 0, // Cấm thuật hao thọ nguyên
    val dodgeBonus: Float = 0f,
    val traumaInflictChance: Float = 0f, // Tỷ lệ gây ám thương cho đối thủ
    val description: String
)

/**
 * Bộ 4-Slot Trang Bị Kỹ Năng của Tu Sĩ
 */
data class EastCombatLoadout(
    val slot1Basic: CombatSkill = CombatSkill("qi_strike", "Phi Kiếm Phá Không", CombatSkillSlot.SLOT_1_BASIC, 1.0, 10L, 2f, 0, 0f, 0.05f, "Phóng xuất phi kiếm cơ bản xuyên thủng hộ thể."),
    val slot2Movement: CombatSkill = CombatSkill("mist_step", "Huyền Không Độn Thuật", CombatSkillSlot.SLOT_2_MOVEMENT, 0.2, 20L, 5f, 0, 0.40f, 0f, "Hóa thân thành tàn ảnh né đòn tấn công."),
    val slot3Divine: CombatSkill = CombatSkill("nine_thunder", "Cửu Thiên Thần Lôi", CombatSkillSlot.SLOT_3_DIVINE, 2.8, 80L, 10f, 0, 0f, 0.25f, "Triệu hoán lôi đình giáng thế hủy diệt kẻ thù."),
    val slot4Occult: CombatSkill = CombatSkill("blood_escape", "Huyết Độn Bảo Mệnh Thuật", CombatSkillSlot.SLOT_4_OCCULT, 0.5, 50L, 20f, 5, 0.85f, 0f, "Hao tổn 5 năm thọ nguyên thi triển huyết thuẫn thoát hiểm tức thì.")
)

/**
 * Kết quả của một hiệp đấu (Turn Round)
 */
data class CombatTurnRound(
    val roundNumber: Int,
    val attackerActionLog: String,
    val defenderActionLog: String,
    val damageDealtToDefender: Long,
    val damageDealtToAttacker: Long,
    val traumaInflictedOnDefender: PermanentTrauma? = null,
    val isCombatEnded: Boolean = false,
    val winnerName: String? = null
)
