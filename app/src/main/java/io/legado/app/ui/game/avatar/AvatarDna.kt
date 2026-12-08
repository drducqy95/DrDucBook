package io.legado.app.ui.game.avatar

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color

/**
 * Mã Gen Nhận Dạng Diện Mạo Nhân Vật (14 Layer Composite DNA)
 * Chuỗi nén siêu nhẹ: "M|SK1|F2|E5|B1|N2|M3|H4F|H2B|C6|HW1|A3|C_0xFF1A1A|C_0x1E3A8A"
 */
@Stable
data class AvatarDna(
    val isMale: Boolean = true,
    val skinToneId: String = "SK1",      // SK1: Bạch ngọc, SK2: Hoàng đạo, SK3: Bánh mật, SK4: U minh tái nhợt
    val faceShapeId: String = "F1",     // F1..F6
    val eyeShapeId: String = "E1",      // E1..E8 (Kiếm mục, Đào hoa nhãn, Ma nhãn...)
    val eyebrowId: String = "B1",       // B1..B6 (Kiếm mi, Liễu diệp mi...)
    val noseId: String = "N1",          // N1..N4
    val mouthBeardId: String = "M1",    // M1..M6 (Môi son, Nụ cười ngạo nghễ, Râu hiệp khách...)
    val facialMarkId: String = "FM0",   // FM0: Không, FM1..FM6 (Chu sa ấn, Cổ thần văn, Kiếm ngân...)
    val frontHairId: String = "H1F",    // H1F..H8F (Tóc mái, Tóc mai...)
    val backHairId: String = "H1B",     // H1B..H8B (Tóc dài sau gáy, Đuôi ngựa, Xõa vai...)
    val costumeId: String = "C1",       // C1..C10 (Đạo bào, Chiến giáp, Tiên y lụa...)
    val headwearId: String = "HW0",     // HW0: Không, HW1..HW6 (Đạo quan, Mũ miện, Trâm cài...)
    val floatingArtifactId: String = "A0", // A0: Không, A1..A6 (Phi kiếm bay quanh, Linh châu...)
    val auraBackHaloId: String = "H0",  // H0: Không, H1..H6 (Vòng hào quang, Kiếm trận bát quái...)
    val primaryColorHex: Long = 0xFFFFFFFFL, // Màu y phục / chi tiết
    val auraColorHex: Long = 0xFF38BDF8L     // Màu hào quang cảnh giới
) {
    /**
     * Nén mã DNA thành chuỗi ký tự pipe-delimited
     */
    fun serialize(): String {
        val genderStr = if (isMale) "M" else "F"
        return listOf(
            genderStr, skinToneId, faceShapeId, eyeShapeId, eyebrowId, noseId,
            mouthBeardId, facialMarkId, frontHairId, backHairId, costumeId,
            headwearId, floatingArtifactId, auraBackHaloId,
            "C_0x${primaryColorHex.toString(16)}",
            "A_0x${auraColorHex.toString(16)}"
        ).joinToString("|")
    }

    companion object {
        val DEFAULT_MALE = AvatarDna(isMale = true)
        val DEFAULT_FEMALE = AvatarDna(
            isMale = false,
            skinToneId = "SK1",
            faceShapeId = "F2",
            eyeShapeId = "E2",
            eyebrowId = "B2",
            mouthBeardId = "M2",
            frontHairId = "H2F",
            backHairId = "H2B",
            costumeId = "C2",
            headwearId = "HW2"
        )

        /**
         * Giải nén chuỗi ký tự thành đối tượng AvatarDna
         */
        fun deserialize(dnaString: String): AvatarDna {
            if (dnaString.isBlank()) return DEFAULT_MALE
            val parts = dnaString.split("|")
            if (parts.size < 14) return DEFAULT_MALE

            return try {
                val isMale = parts[0].equals("M", ignoreCase = true)
                val skinToneId = parts.getOrElse(1) { "SK1" }
                val faceShapeId = parts.getOrElse(2) { "F1" }
                val eyeShapeId = parts.getOrElse(3) { "E1" }
                val eyebrowId = parts.getOrElse(4) { "B1" }
                val noseId = parts.getOrElse(5) { "N1" }
                val mouthBeardId = parts.getOrElse(6) { "M1" }
                val facialMarkId = parts.getOrElse(7) { "FM0" }
                val frontHairId = parts.getOrElse(8) { "H1F" }
                val backHairId = parts.getOrElse(9) { "H1B" }
                val costumeId = parts.getOrElse(10) { "C1" }
                val headwearId = parts.getOrElse(11) { "HW0" }
                val floatingArtifactId = parts.getOrElse(12) { "A0" }
                val auraBackHaloId = parts.getOrElse(13) { "H0" }

                val primaryColorHex = parts.getOrNull(14)
                    ?.removePrefix("C_0x")
                    ?.toLongOrNull(16) ?: 0xFFFFFFFFL

                val auraColorHex = parts.getOrNull(15)
                    ?.removePrefix("A_0x")
                    ?.toLongOrNull(16) ?: 0xFF38BDF8L

                AvatarDna(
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
                    primaryColorHex = primaryColorHex,
                    auraColorHex = auraColorHex
                )
            } catch (e: Exception) {
                if (parts[0].equals("F", ignoreCase = true)) DEFAULT_FEMALE else DEFAULT_MALE
            }
        }
    }
}
