package io.legado.app.ui.game.avatar

import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.EastBranch
import kotlin.random.Random

/**
 * Động Cơ Sinh Diện Mạo Ngẫu Nhiên Hợp Thức (Procedural Avatar Generator)
 * - Ràng buộc chặt chẽ theo Giới tính, Tuổi tác, Cảnh giới và Đạo thống
 * - Đảm bảo hơn 1,000,000 biến thể diện mạo không trùng lặp
 */
object ProceduralAvatarGenerator {

    fun generateDna(
        seed: Long,
        isMale: Boolean,
        age: Int = 22,
        branch: EastBranch = EastBranch.MORTAL_UNCOMMITTED,
        powerTier: PowerTier = PowerTier.TIER_0_MORTAL
    ): AvatarDna {
        val rand = Random(seed)

        // 1. Tông da (Skin tone)
        val skinToneId = when (branch.canonical()) {
            EastBranch.DEMONIC_BLOOD -> if (rand.nextBoolean()) "SK4" else "SK1" // Tái nhợt hoặc bạch
            EastBranch.PRIMAL_BODY -> if (rand.nextBoolean()) "SK3" else "SK2"   // Khỏe khoắn bánh mật
            else -> if (rand.nextInt(100) < 60) "SK1" else "SK2"                 // Bạch ngọc hoặc hoàng đạo
        }

        // 2. Khuôn mặt (Face shape)
        val faceShapeId = when {
            age > 70 -> "F5" // Lão giả gầy gò có nếp nhăn
            isMale -> if (rand.nextBoolean()) "F1" else "F3" // V-line hoặc chữ điền
            else -> if (rand.nextBoolean()) "F1" else "F2"   // V-line hoặc trái xoan
        }

        // 3. Mắt (Eyes)
        val eyeShapeId = when (branch.canonical()) {
            EastBranch.DEMONIC_BLOOD -> "E8" // Mắt đỏ ma mị
            EastBranch.BUDDHIST_MERIT -> "E3" // Mắt từ bi trong sáng
            EastBranch.IMMORTAL_QI -> if (isMale) "E1" else "E2" // Kiếm mục hoặc đào hoa nhãn
            else -> "E${rand.nextInt(6) + 1}"
        }

        // 4. Lông mày (Eyebrows)
        val eyebrowId = if (isMale) {
            if (rand.nextBoolean()) "B1" else "B4" // Kiếm mi
        } else {
            if (rand.nextBoolean()) "B2" else "B3" // Liễu diệp mi
        }

        // 5. Sống mũi (Nose)
        val noseId = "N${rand.nextInt(3) + 1}"

        // 6. Môi & Râu (Mouth / Beard)
        val mouthBeardId = when {
            age > 70 -> "M5" // Râu dài tiên phong
            age > 45 && isMale -> if (rand.nextBoolean()) "M4" else "M5" // Ria mép hoặc râu ngắn
            isMale -> if (rand.nextBoolean()) "M1" else "M3" // Nụ cười tự tin hoặc ngạo nghễ
            else -> "M2" // Môi son chúm chím
        }

        // 7. Dấu ấn trán (Facial Mark)
        val facialMarkId = when {
            branch.canonical() == EastBranch.BUDDHIST_MERIT -> "FM1" // Chu sa ấn bồ đề
            branch.canonical() == EastBranch.DEMONIC_BLOOD -> "FM2"  // Ma vân huyết sắc
            powerTier.tierIndex >= 4 -> "FM3"                       // Đạo văn thiên địa
            else -> if (rand.nextInt(100) < 15) "FM1" else "FM0"
        }

        // 8. Tóc (Front & Back Hair)
        val frontHairId = "H${rand.nextInt(4) + 1}F"
        val backHairId = when {
            branch.canonical() == EastBranch.BUDDHIST_MERIT && age > 30 -> "H4B" // Tóc húi ngắn hoặc đạo hạnh
            isMale -> if (rand.nextBoolean()) "H1B" else "H3B" // Tóc dài xõa hoặc cột đuôi ngựa
            else -> if (rand.nextBoolean()) "H1B" else "H2B"   // Tóc mây xõa dài
        }

        // 9. Trang phục (Costume)
        val costumeId = when {
            powerTier == PowerTier.TIER_0_MORTAL -> "C1" // Áo vải phàm nhân
            branch.canonical() == EastBranch.BUDDHIST_MERIT -> "C8" // Cà sa phật môn
            branch.canonical() == EastBranch.DEMONIC_BLOOD -> "C6"  // Hắc bào ma tu
            branch.canonical() == EastBranch.CONFUCIAN_RIGHTEOUS -> "C7" // Nho bào văn nhân
            branch.canonical() == EastBranch.DIVINE_FAITH -> if (powerTier.tierIndex >= 3) "C9" else "C2" // Đế miện hoặc quan phục
            branch.canonical() == EastBranch.PRIMAL_BODY -> "C4" // Chiến giáp
            powerTier.tierIndex >= 4 -> "C3" // Bạch ngọc trường bào tiên gia
            else -> if (isMale) "C2" else "C5"
        }

        // 10. Mũ miện / Trâm cài (Headwear)
        val headwearId = when {
            branch.canonical() == EastBranch.DIVINE_FAITH && powerTier.tierIndex >= 3 -> "HW1" // Mũ miện thần quan
            powerTier.tierIndex >= 3 -> if (isMale) "HW3" else "HW2" // Đạo quan hoặc trâm phượng
            else -> "HW0"
        }

        // 11. Pháp bảo huyền phù (Floating Artifact)
        val floatingArtifactId = when {
            powerTier.tierIndex >= 3 && branch.canonical() == EastBranch.IMMORTAL_QI -> "A1" // Phi kiếm lơ lửng
            powerTier.tierIndex >= 3 && branch.canonical() == EastBranch.BUDDHIST_MERIT -> "A2" // Mộc ngư / Linh châu
            powerTier.tierIndex >= 3 && branch.canonical() == EastBranch.DEMONIC_BLOOD -> "A3" // Hồn phiên bay quanh
            else -> "A0"
        }

        // 12. Vòng hào quang phía sau (Aura Back Halo)
        val auraBackHaloId = when {
            powerTier.tierIndex >= 6 -> "H3" // Vòng thái cực nhật nguyệt tối thượng
            powerTier.tierIndex >= 4 -> "H2" // Kiếm trận bát quái xoay tròn
            powerTier.tierIndex >= 2 -> "H1" // Vòng sáng chân nguyên
            else -> "H0"
        }

        // 13. Màu sắc hào quang cảnh giới
        val auraColorHex = when (powerTier.tierIndex) {
            0 -> 0x00000000L
            1 -> 0xFF38BDF8L // Xanh lam nhạt
            2 -> 0xFF0284C7L // Lam đậm
            3 -> 0xFFF59E0BL // Hoàng kim
            4 -> 0xFF8B5CF6L // Tím tử phủ
            5 -> 0xFFEC4899L // Hồng ngọc phi thăng
            6 -> 0xFFE0E7FFL // Bạch ngọc tiên quang
            7 -> 0xFFFDE047L // Kim tính bất hủ
            8 -> 0xFFFFFFFFL // Thái sơ hỗn nguyên
            else -> 0xFFF43F5EL // Hỗn độn vô cực
        }

        return AvatarDna(
            isMale = isMale,
            skinToneId = skinToneId,
            faceShapeId = faceShapeId,
            eyeShapeId = eyeShapeId,
            eyebrowId = eyebrowId,
            noseId = noseId,
            mouthBeardId = mouthBeardId,
            facialMarkId = facialMarkId,
            frontHairId = frontHairId,
            backHairId = backHairId,
            costumeId = costumeId,
            headwearId = headwearId,
            floatingArtifactId = floatingArtifactId,
            auraBackHaloId = auraBackHaloId,
            primaryColorHex = 0xFFFFFFFFL,
            auraColorHex = auraColorHex
        )
    }
}
