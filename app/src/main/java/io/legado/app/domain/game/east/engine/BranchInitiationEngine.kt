package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.core.model.CharacterUi
import io.legado.app.domain.game.core.model.CultivatedKungfuUi
import io.legado.app.domain.game.core.model.ItemGrade
import kotlinx.collections.immutable.persistentListOf

/**
 * Điều kiện Thẩm Định Nhập Môn 7 Đại Đạo Thống (Branch Initiation Engine).
 *
 * Ràng buộc:
 * 1. Phàm nhân khởi đầu (MORTAL_UNCOMMITTED) phải thỏa mãn điều kiện cơ duyên/căn cốt mới được nhập môn.
 * 2. Không được tùy tiện chọn nhánh bằng 1 nút bấm vô điều kiện.
 * 3. Mỗi Đạo thống có ngưỡng tài nguyên, căn cốt và tâm tính chuyên biệt:
 *    - TIÊN ĐẠO (IMMORTAL_QI): Căn cốt >= 14, Ngộ tính >= 14, có linh căn.
 *    - PHẬT ĐẠO (BUDDHIST_MERIT): Công đức >= 100, Đạo tâm >= 55, Tâm ma <= 15.
 *    - THẦN ĐẠO (DIVINE_FAITH): Tín ngưỡng >= 50, Thụ phong thần chức, lập miếu dâng hương.
 *    - THỂ TU (PRIMAL_BODY): Căn cốt >= 18, Thể lực tối đa >= 100, thối thể huyết khí.
 *    - MA ĐẠO (DEMONIC_BLOOD): Sát khí >= 40 hoặc Tâm ma >= 30, sát phạt cầu lực.
 *    - NHO ĐẠO (CONFUCIAN_RIGHTEOUS): Ngộ tính >= 18, Đạo tâm >= 50, Chính khí >= 40.
 *    - YÊU ĐẠO (MONSTER_BLOODLINE): Huyết mạch yêu tộc hoặc dung hợp Thái Cổ Yêu Đan.
 */
@Stable
data class BranchInitiationRequirement(
    val branch: EastBranch,
    val title: String,
    val description: String,
    val conditionSummary: String,
    val isMet: Boolean,
    val missingReasons: List<String>
)

@Stable
sealed interface InitiationResult {
    data class Success(
        val newBranch: EastBranch,
        val newRealm: EastRealm,
        val starterKungfu: CultivatedKungfuUi,
        val notificationMessage: String
    ) : InitiationResult

    data class Failed(
        val branch: EastBranch,
        val unmetReasons: List<String>
    ) : InitiationResult
}

object BranchInitiationEngine {

    /**
     * Thẩm định điều kiện nhập môn cho 1 nhánh tu luyện cụ thể
     */
    fun checkInitiationRequirement(character: CharacterUi, targetBranch: EastBranch): BranchInitiationRequirement {
        val canonical = targetBranch.canonical()
        val missing = mutableListOf<String>()

        when (canonical) {
            EastBranch.IMMORTAL_QI -> {
                if (character.rootBone < 14) missing.add("Căn cốt chưa đủ (Cần >= 14, hiện có ${character.rootBone})")
                if (character.comprehension < 14) missing.add("Ngộ tính chưa đủ để lĩnh hội linh khí (Cần >= 14, hiện có ${character.comprehension})")
            }
            EastBranch.BUDDHIST_MERIT -> {
                if (character.meritPoints < 100L) missing.add("Công đức chưa đủ để quy y Tam Bảo (Cần >= 100 Điểm Công Đức, hiện có ${character.meritPoints})")
                if (character.daoHeart < 55) missing.add("Đạo tâm từ bi chưa vững vàng (Cần >= 55 Đạo Tâm, hiện có ${character.daoHeart})")
                if (character.innerDemon > 15f) missing.add("Tâm ma còn vướng bận hồng trần (Cần Tâm Ma <= 15, hiện có ${character.innerDemon.toInt()})")
            }
            EastBranch.DIVINE_FAITH -> {
                if (character.faithPoints < 50L) missing.add("Điểm tín ngưỡng hương hỏa chưa đủ lập miếu (Cần >= 50 Điểm Tín Ngưỡng, hiện có ${character.faithPoints})")
            }
            EastBranch.PRIMAL_BODY -> {
                if (character.rootBone < 18) missing.add("Căn cốt thể phách chưa đủ vững (Cần Căn Cốt >= 18, hiện có ${character.rootBone})")
                if (character.maxStamina < 100f) missing.add("Thể lực tối đa chưa đạt ngưỡng chịu tải thối thể (Cần Max Thể Lực >= 100)")
            }
            EastBranch.DEMONIC_BLOOD -> {
                val hasEnoughSlaughter = character.slaughterQi >= 40L
                val hasHighInnerDemon = character.innerDemon >= 30f
                if (!hasEnoughSlaughter && !hasHighInnerDemon) {
                    missing.add("Chưa đủ sát khí hoặc tâm ma để nhập ma đạo (Cần Sát Khí >= 40 hoặc Tâm Ma >= 30)")
                }
            }
            EastBranch.CONFUCIAN_RIGHTEOUS -> {
                if (character.comprehension < 18) missing.add("Ngộ tính chưa đủ để đọc vạn quyển kinh sử (Cần Ngộ Tính >= 18, hiện có ${character.comprehension})")
                if (character.daoHeart < 50) missing.add("Đạo tâm hạo nhiên chưa đủ thuần chính (Cần Đạo Tâm >= 50, hiện có ${character.daoHeart})")
                if (character.righteousQi < 40L) missing.add("Chính khí chưa ngưng tụ (Cần Hạo Nhiên Chính Khí >= 40, hiện có ${character.righteousQi})")
            }
            EastBranch.MONSTER_BLOODLINE -> {
                val isMonsterOrTransformed = character.monsterRaceName != null || character.avatarUrl.contains("monster")
                if (!isMonsterOrTransformed) {
                    missing.add("Chưa thức tỉnh huyết mạch Yêu tộc hoặc dung hợp Yêu Đan thượng cổ.")
                }
            }
            EastBranch.MORTAL_UNCOMMITTED -> {
                // Luôn hợp thức (trở về phàm trần)
            }
            else -> {}
        }

        val (title, desc, condSummary) = when (canonical) {
            EastBranch.IMMORTAL_QI -> Triple(
                "Tiên Đạo (Khí Tu)",
                "Thu nạp thiên địa linh khí, luyện đan ngự kiếm, thần thông diện rộng, truy cầu trường sinh.",
                "Yêu cầu: Căn Cốt >= 14, Ngộ Tính >= 14, Thấu triệt linh căn ngũ hành."
            )
            EastBranch.BUDDHIST_MERIT -> Triple(
                "Phật Đạo (Công Đức Tu)",
                "Quy y Tam Bảo, phổ độ chúng sinh, tích lũy vô lượng công đức, chứng đắc quả vị Phật Đà.",
                "Yêu cầu: Công Đức >= 100, Đạo Tâm >= 55, Tâm Ma <= 15."
            )
            EastBranch.DIVINE_FAITH -> Triple(
                "Thần Đạo (Hương Hỏa Thần Vị)",
                "Thụ phong Thần chức trấn thủ sơn hà, thu thập tín ngưỡng nguyện lực của lê dân bách tính.",
                "Yêu cầu: Tín Ngưỡng >= 50, Dựng Miếu / Hiển Linh, có tín chúng phụng thờ."
            )
            EastBranch.PRIMAL_BODY -> Triple(
                "Thể Tu (Nhục Thân Thành Thánh)",
                "Rèn đúc cân cốt huyết khí, nuốt thú huyết địa hỏa, phá toái hư không mà không cần dựa vào linh khí.",
                "Yêu cầu: Căn Cốt >= 18, Thể Lực >= 100, chịu đựng thống khổ tôi thể."
            )
            EastBranch.DEMONIC_BLOOD -> Triple(
                "Ma Đạo (Huyết Sát Ma Công)",
                "Nghịch chuyển âm dương, lấy sát phạt làm đạo, ngưng tụ huyết ma chi lực tung hoành thiên hạ.",
                "Yêu cầu: Sát Khí >= 40 hoặc Tâm Ma >= 30."
            )
            EastBranch.CONFUCIAN_RIGHTEOUS -> Triple(
                "Nho Đạo (Hạo Nhiên Văn Khí)",
                "Đọc vạn quyển sách, ngưng tụ Hạo Nhiên Chính Khí, miệng ngâm thơ trảm yêu diệt quái.",
                "Yêu cầu: Ngộ Tính >= 18, Đạo Tâm >= 50, Hạo Nhiên Chính Khí >= 40."
            )
            EastBranch.MONSTER_BLOODLINE -> Triple(
                "Yêu Đạo (Huyết Mạch Thao Thiết)",
                "Thức tỉnh huyết mạch viễn cổ hồng hoang, lột xác hoán cốt, nắm giữ tạo hóa thần thông.",
                "Yêu cầu: Thức tỉnh Huyết Mạch Yêu Thú hoặc dung hợp Yêu Đan."
            )
            else -> Triple(
                "Phàm Trần Tự Do",
                "Chưa nhập đạo môn, giữ vẹn phàm thai tự do du ngoạn hồng trần.",
                "Không yêu cầu điều kiện đặc biệt."
            )
        }

        return BranchInitiationRequirement(
            branch = canonical,
            title = title,
            description = desc,
            conditionSummary = condSummary,
            isMet = missing.isEmpty(),
            missingReasons = missing
        )
    }

    /**
     * Thực thi nhập môn vào 1 nhánh đại đạo
     */
    fun executeInitiation(character: CharacterUi, targetBranch: EastBranch): InitiationResult {
        val check = checkInitiationRequirement(character, targetBranch)
        if (!check.isMet) {
            return InitiationResult.Failed(targetBranch.canonical(), check.missingReasons)
        }

        val canonical = targetBranch.canonical()
        val (startingRealm, starterKungfu, msg) = when (canonical) {
            EastBranch.IMMORTAL_QI -> Triple(
                EastRealm.QI_LUYEN_KHI,
                CultivatedKungfuUi(
                    id = "kf_starter_qi",
                    name = "Thanh Hư Khí Quyết",
                    grade = ItemGrade.YELLOW,
                    typeName = "Tâm Pháp Chủ Tu (Hoàng Phẩm)",
                    description = "Công pháp dẫn khí nhập đan điền sơ khởi của Tiên gia, mở rộng khí hải."
                ),
                "Chúc mừng Đạo hữu đã cảm ứng thiên địa linh khí, chính thức nhập môn Tiên Đạo (Luyện Khí Sơ Kỳ)!"
            )
            EastBranch.BUDDHIST_MERIT -> Triple(
                EastRealm.BUDDHIST_SA_DI,
                CultivatedKungfuUi(
                    id = "kf_starter_buddhist",
                    name = "Bát Nhã Tâm Kinh",
                    grade = ItemGrade.YELLOW,
                    typeName = "Thiền Tông Tâm Pháp (Hoàng Phẩm)",
                    description = "Kinh văn khai mở từ bi trí tuệ, thanh lọc tâm ma, ngưng tụ công đức kim quang."
                ),
                "Thiện tai thiện tai! Đạo hữu đã thọ giới Sa Di, chính thức bước chân vào Phật Đạo Bồ Đề!"
            )
            EastBranch.DIVINE_FAITH -> Triple(
                EastRealm.GOD_THO_DIA,
                CultivatedKungfuUi(
                    id = "kf_starter_divine",
                    name = "Hương Hỏa Nguyện Lực Lục",
                    grade = ItemGrade.YELLOW,
                    typeName = "Thần Chức Bảo Điển (Hoàng Phẩm)",
                    description = "Bảo điển câu thông hương hỏa tín ngưỡng, hiển linh ban phước bảo hộ sinh linh."
                ),
                "Thiên đạo sắc phong! Đạo hữu thụ phong Thần vị Thổ Địa Chân Thần, hưởng hương hỏa bá tánh!"
            )
            EastBranch.PRIMAL_BODY -> Triple(
                EastRealm.BODY_HAU_THIEN,
                CultivatedKungfuUi(
                    id = "kf_starter_body",
                    name = "Cửu Chuyển Hoán Cốt Quyết",
                    grade = ItemGrade.YELLOW,
                    typeName = "Luyện Thể Bí Pháp (Hoàng Phẩm)",
                    description = "Nung nấu thể phách như gang thép, đúc tủy cường cốt, phá toái hồng trần."
                ),
                "Khí huyết ngút trời! Đạo hữu đã tôi luyện nhục thân thành công, dấn thân vào Võ Đạo Hậu Thiên!"
            )
            EastBranch.DEMONIC_BLOOD -> Triple(
                EastRealm.DEMON_MA_DO,
                CultivatedKungfuUi(
                    id = "kf_starter_demon",
                    name = "Thôn Thiên Huyết Sát Công",
                    grade = ItemGrade.YELLOW,
                    typeName = "Ma Đạo Bí Điển (Hoàng Phẩm)",
                    description = "Lấy sát phạt ngưng tụ huyết đan, đoạt sinh cơ nhật nguyệt bồi bổ ma thân."
                ),
                "Huyết vụ dâng trào! Đạo hữu nghịch chuyển kinh mạch, nhập ma đắc lực, trở thành Ma Đồ!"
            )
            EastBranch.CONFUCIAN_RIGHTEOUS -> Triple(
                EastRealm.CONFUCIAN_TU_TAI,
                CultivatedKungfuUi(
                    id = "kf_starter_confucian",
                    name = "Chính Khí Ca",
                    grade = ItemGrade.YELLOW,
                    typeName = "Văn Viện Thi Điển (Hoàng Phẩm)",
                    description = "Ngâm tụ hạo nhiên chính khí trong lồng ngực, trừ tà phá ảo, mở mang trí huệ."
                ),
                "Văn chương quán triệt nhật nguyệt! Đạo hữu đã thi đỗ Tú Tài, ngưng tụ Hạo Nhiên Chính Khí!"
            )
            EastBranch.MONSTER_BLOODLINE -> Triple(
                EastRealm.MONSTER_KHAI_TRI,
                CultivatedKungfuUi(
                    id = "kf_starter_monster",
                    name = "Thao Thiết Thôn Linh Điển",
                    grade = ItemGrade.YELLOW,
                    typeName = "Yêu Tộc Bí Pháp (Hoàng Phẩm)",
                    description = "Kích hoạt huyết mạch viễn cổ, thôn phệ nhật nguyệt tinh hoa khai mở linh trí."
                ),
                "Linh quang khai khiếu! Đạo hữu thức tỉnh huyết mạch yêu tộc, bước vào cảnh giới Khai Trí!"
            )
            else -> Triple(
                EastRealm.MORTAL,
                CultivatedKungfuUi(
                    id = "kf_mortal",
                    name = "Dưỡng Sinh Quyền Pháp",
                    grade = ItemGrade.MORTAL,
                    typeName = "Phàm Trần Võ Kỹ",
                    description = "Quyền pháp dưỡng sinh rèn luyện thể lực của phàm nhân trần thế."
                ),
                "Đạo hữu giữ vẹn bản tâm phàm trần."
            )
        }

        return InitiationResult.Success(
            newBranch = canonical,
            newRealm = startingRealm,
            starterKungfu = starterKungfu,
            notificationMessage = msg
        )
    }
}
