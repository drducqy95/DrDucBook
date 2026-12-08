package io.legado.app.domain.game.east.engine

import java.util.Random

/**
 * Quy tắc sinh tồn, kiếp nạn và đắc đạo khai mở linh trí cho Thảo Mộc / Cây Cỏ
 */
object PlantLifeCycleEngine {

    data class PlantSurvivalResult(
        val yearsPassed: Int,
        val isPerished: Boolean,
        val deathReason: String? = null,
        val damageTaken: Long = 0L,
        val narrativeLog: String,
        val qiGained: Long = 0L,
        val isAwakened: Boolean = false,
    )

    /**
     * Tính xác suất khai mở linh trí (Awakening Chance)
     * Dưới 1000 năm: 0%
     * Tại 1000 năm: 15%
     * Mỗi 100 năm tiếp theo: +10%
     * Từ 1850 năm trở lên: 100%
     */
    fun calculateAwakeningChance(age: Int): Float {
        if (age < 1000) return 0f
        val centuriesAfterThousand = (age - 1000) / 100
        val chance = 0.15f + (centuriesAfterThousand * 0.10f)
        return chance.coerceIn(0.15f, 1.0f)
    }

    /**
     * Vòng lặp thổ nạp quang hợp qua năm tháng của cây cỏ
     */
    fun processPlantCycle(
        currentAge: Int,
        currentHp: Long,
        isAlreadyAwakened: Boolean,
        random: Random = Random()
    ): PlantSurvivalResult {
        val yearsPassed = 10 + random.nextInt(25) // Mỗi lần thổ nạp trôi qua 10 - 35 năm
        val nextAge = currentAge + yearsPassed
        val qiGained = (yearsPassed * 15L) + random.nextInt(50)

        // Nếu đã đắc đạo khai mở linh trí rồi thì không xét kiếp nạn thụ động nữa
        if (isAlreadyAwakened) {
            return PlantSurvivalResult(
                yearsPassed = yearsPassed,
                isPerished = false,
                qiGained = qiGained,
                narrativeLog = "【Thụ Yêu Thổ Nạp】Trải qua $yearsPassed năm hấp thu nhật nguyệt tinh hoa, yêu lực mộc linh tăng tiến +$qiGained điểm.",
                isAwakened = true
            )
        }

        // 1. Giai đoạn dưới 1000 năm: Chịu kiếp nạn phàm tục
        if (nextAge < 1000) {
            val rollHazard = random.nextFloat()
            return when {
                // 4% Tiều phu đốn củi
                rollHazard < 0.04f -> {
                    val damage = 350L + random.nextInt(200)
                    val nextHp = currentHp - damage
                    if (nextHp <= 0) {
                        PlantSurvivalResult(
                            yearsPassed = yearsPassed,
                            isPerished = true,
                            deathReason = "Bị tiều phu lên núi vung rìu đốn ngã làm củi đốt",
                            damageTaken = damage,
                            narrativeLog = "【Kiếp Nạn Phàm Tục】Một tiều phu phàm nhân vung rìu sắt đốn hạ thân cây! Thân gỗ đổ rạp, sinh cơ tiêu tán!"
                        )
                    } else {
                        PlantSurvivalResult(
                            yearsPassed = yearsPassed,
                            isPerished = false,
                            damageTaken = damage,
                            qiGained = qiGained / 2,
                            narrativeLog = "【Chém Tổn Thân Cây】Tiều phu chặt trúng vỏ cây gây $damage sát thương, may mắn gốc rễ kiên cố giữ lại sinh mạng!"
                        )
                    }
                }
                // 3% Lâm hỏa / Thiên hỏa cháy rừng
                rollHazard < 0.07f -> {
                    val damage = 500L
                    val nextHp = currentHp - damage
                    if (nextHp <= 0) {
                        PlantSurvivalResult(
                            yearsPassed = yearsPassed,
                            isPerished = true,
                            deathReason = "Bị lâm hỏa phàm trần thiêu rụi thành tro tàn",
                            damageTaken = damage,
                            narrativeLog = "【Hỏa Kiếp Sơn Lâm】Cháy rừng dữ dội quét qua sơn cốc, thân cây chưa đúc thành linh mộc đã bị thiêu thành tro tàn!"
                        )
                    } else {
                        PlantSurvivalResult(
                            yearsPassed = yearsPassed,
                            isPerished = false,
                            damageTaken = damage,
                            qiGained = qiGained / 3,
                            narrativeLog = "【Hỏa Kiếp Sống Sót】Lửa rừng thiêu cháy nửa thân cây, nhờ mạch nước ngầm mà ngoan cường sinh tồn!"
                        )
                    }
                }
                // 5% Dược sư đào rễ hái thuốc
                rollHazard < 0.12f -> {
                    val damage = 250L
                    PlantSurvivalResult(
                        yearsPassed = yearsPassed,
                        isPerished = false,
                        damageTaken = damage,
                        qiGained = qiGained,
                        narrativeLog = "【Dược Sư Đào Rễ】Dược sư phàm nhân đào bới hái thuốc làm đứt một nhánh rễ, mất $damage sinh mệnh nhưng tích lũy được mộc linh dẻo dai."
                    )
                }
                // Bình yên sinh trưởng
                else -> {
                    PlantSurvivalResult(
                        yearsPassed = yearsPassed,
                        isPerished = false,
                        qiGained = qiGained,
                        narrativeLog = "【Bình Yên Sinh Trưởng】Trôi qua $yearsPassed năm tắm trong sương sớm, thân cây cao thêm ba trượng, rễ cắm sâu vào lòng đất."
                    )
                }
            }
        }

        // 2. Giai đoạn từ 1000 năm trở lên:
        // MIỄN NHIỄM hoàn toàn kiếp nạn phàm tục, nhưng đối mặt kiếp nạn SIÊU PHÀM
        val rollSuperHazard = random.nextFloat()
        if (rollSuperHazard < 0.03f) {
            // Tu sĩ cấp cao đại chiến kiếm khí lan tới
            val damage = 600L + random.nextInt(300)
            val nextHp = currentHp - damage
            if (nextHp <= 0) {
                return PlantSurvivalResult(
                    yearsPassed = yearsPassed,
                    isPerished = true,
                    deathReason = "Bị kiếm khí đại năng Tiên gia tranh đấu san bằng",
                    damageTaken = damage,
                    narrativeLog = "【Tiên Nhân Đại Chiến】Hai vị Nguyên Anh đại năng đấu pháp trên tầng mây, một đạo kiếm khí vạn trượng rơi xuống chém nát cổ thụ ngàn năm!"
                )
            } else {
                return PlantSurvivalResult(
                    yearsPassed = yearsPassed,
                    isPerished = false,
                    damageTaken = damage,
                    narrativeLog = "【Dư Ba Kiếm Khí】Kiếm khí tu sĩ tranh đấu xẹt qua chém gãy tán cây, linh mộc huyền thiết ngàn năm gượng sống!"
                )
            }
        } else if (rollSuperHazard < 0.06f) {
            // Tu sĩ tầm bảo thu hoạch lấy mộc tâm đúc pháp bảo
            return PlantSurvivalResult(
                yearsPassed = yearsPassed,
                isPerished = true,
                deathReason = "Bị Luyện Đan Tông Sư bứng gốc khai thác mộc tâm ngàn năm",
                damageTaken = currentHp,
                narrativeLog = "【Tu Sĩ Tầm Bảo】Cổ thụ ngàn năm tỏa linh quang ngút trời, bị đại năng luyện khí sư phát hiện bứng lấy mộc tâm đúc phi kiếm!"
            )
        }

        // 3. Kiểm tra xác suất đắc đạo khai mở linh trí
        val awakeningChance = calculateAwakeningChance(nextAge)
        val rollAwaken = random.nextFloat()
        val isAwakened = rollAwaken < awakeningChance

        if (isAwakened) {
            return PlantSurvivalResult(
                yearsPassed = yearsPassed,
                isPerished = false,
                qiGained = qiGained * 5,
                isAwakened = true,
                narrativeLog = "【ĐẮC ĐẠO THỨC TỈNH】Sống qua $nextAge năm gió sương (Tỷ lệ thức tỉnh ${(awakeningChance * 100).toInt()}%), Chân Linh bừng sáng khai mở linh trí! Thoát thai thành Thụ Yêu Tinh Linh, chính thức bước vào Yêu Tu!"
            )
        } else {
            return PlantSurvivalResult(
                yearsPassed = yearsPassed,
                isPerished = false,
                qiGained = qiGained,
                isAwakened = false,
                narrativeLog = "【Cổ Mộc Trường Tồn】Niên đại đạt $nextAge năm, miễn nhiễm kiếp nạn phàm tục. Xác suất thức tỉnh hiện tại: ${(awakeningChance * 100).toInt()}%. Chờ đợi thời cơ thăng hoa!"
            )
        }
    }
}
