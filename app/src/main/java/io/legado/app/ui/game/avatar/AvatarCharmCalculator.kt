package io.legado.app.ui.game.avatar

import androidx.compose.runtime.Stable

/**
 * Động Cơ Tính Toán Điểm Mị Lực / Nhan Trị (Charm System)
 * Phân cấp 6 bậc nhan trị chuẩn Quỷ Cốc Bát Hoang
 */
object AvatarCharmCalculator {

    enum class CharmTier(val minScore: Int, val maxScore: Int, val title: String, val description: String) {
        UGLY(0, 199, "Xấu Xí Dị Thường", "Dung mạo quái dị, người gặp người sợ, giảm 30% hảo cảm khi giao tiếp."),
        ORDINARY(200, 399, "Dung Mạo Phổ Thông", "Gương mặt bình phàm trong vạn chúng sinh, không lưu lại ấn tượng sâu đậm."),
        ELEGANT(400, 599, "Thanh Tú Dễ Nhìn", "Khí chất thanh nhã, mắt sáng mày ngài, dễ gây thiện cảm ban đầu (+10% Hảo cảm)."),
        OUTSTANDING(600, 799, "Phong Tư Trác Tuyệt", "Phong độ phi phàm, tài mạo song toàn, người gặp người mến (+25% Hảo cảm)."),
        CELESTIAL(800, 999, "Tiên Tư Ngọc Sắc", "Đẹp tựa trích tiên hạ phàm, khí chất xuất trần, danh chấn bát hoang (+40% Hảo cảm)."),
        ALLURING_WORLD(1000, 9999, "Điên Đảo Chúng Sinh", "Dung mạo khuynh quốc khuynh thành, nhật nguyệt thất sắc, vạn người mê muội (+60% Hảo cảm).")
    }

    /**
     * Tính toán tổng điểm Mị Lực từ chuỗi mã gen AvatarDna
     */
    fun calculateCharm(dna: AvatarDna): Int {
        var score = 450 // Điểm cơ sở

        // 1. Nước Da (Skin Tone)
        score += when (dna.skinToneId) {
            "SK1" -> 80  // Bạch ngọc
            "SK2" -> 50  // Hoàng đạo
            "SK3" -> 30  // Bánh mật
            "SK4" -> if (dna.isMale) 20 else -10 // U minh tái nhợt
            else -> 40
        }

        // 2. Dáng Mặt (Face Shape)
        score += when (dna.faceShapeId) {
            "F1" -> 70 // Cằm V-line thanh tú
            "F2" -> 90 // Mặt trái xoan hoàn hảo
            "F3" -> if (dna.isMale) 80 else 30 // Cằm chữ điền góc cạnh
            "F4" -> 50 // Bầu bĩnh đáng yêu
            "F5" -> -40 // Gầy gò hốc hác
            "F6" -> -60 // Dị dạng dị thường
            else -> 50
        }

        // 3. Mắt & Đồng Tử (Eyes)
        score += when (dna.eyeShapeId) {
            "E1" -> 90  // Kiếm mục sắc lẹm
            "E2" -> 110 // Đào hoa nhãn đa tình
            "E3" -> 70  // Hạnh nhãn trong sáng
            "E4" -> 85  // Phượng nhãn uy nghiêm
            "E5" -> 40  // Mắt hổ cương nghị
            "E6" -> 20  // Mắt một mí
            "E7" -> -30 // Mắt tam bạch hung hiểm
            "E8" -> 100 // Đồng tử phát quang ma mị
            else -> 60
        }

        // 4. Lông Mày (Eyebrows)
        score += when (dna.eyebrowId) {
            "B1" -> 70 // Kiếm mi hiên ngang
            "B2" -> 80 // Liễu diệp mi cong vút
            "B3" -> 50 // Mày ngài thanh tú
            "B4" -> 60 // Mày kiếm xếch
            "B5" -> -20 // Mày thưa ngắn
            "B6" -> -40 // Mày rậm liền nhau
            else -> 50
        }

        // 5. Mũi (Nose)
        score += when (dna.noseId) {
            "N1" -> 60 // Sống mũi cao thanh thoát
            "N2" -> 50 // Mũi thon gọn
            "N3" -> 20 // Mũi hơi gồ
            "N4" -> -30 // Mũi tẹt
            else -> 40
        }

        // 6. Môi & Râu (Mouth / Beard)
        score += when (dna.mouthBeardId) {
            "M1" -> 60 // Nụ cười tự tin
            "M2" -> 80 // Môi son chúm chím
            "M3" -> 70 // Nụ cười ngạo nghễ hiệp khách
            "M4" -> if (dna.isMale) 60 else -50 // Ria mép nho nhã
            "M5" -> if (dna.isMale) 50 else -80 // Râu dài tiên phong
            "M6" -> -40 // Khóe miệng trễ gắt gỏng
            else -> 40
        }

        // 7. Tóc (Hair)
        score += when (dna.frontHairId) {
            "H1F" -> 70 // Tóc mái chẻ đôi tiêu sái
            "H2F" -> 80 // Tóc mái thưa dịu dàng
            "H3F" -> 90 // Hai lọn tóc mai buông lơi
            "H4F" -> 60 // Búi tóc gọn gàng
            "H5F" -> -30 // Tóc bù xù
            else -> 50
        }

        // 8. Đạo Bào / Y Phục (Costume)
        score += when (dna.costumeId) {
            "C1" -> 50  // Đạo bào vải thô
            "C2" -> 80  // Thanh y tiên môn
            "C3" -> 110 // Bạch ngọc trường bào thêu kim tuyến
            "C4" -> 95  // Khôi giáp vảy rồng
            "C5" -> 120 // Tiên y Nghê Thường lụa mỏng
            "C6" -> 85  // Hắc bào ma vân
            "C7" -> 90  // Nho bào thi thư
            "C8" -> 100 // Cà sa kim quang
            "C9" -> 130 // Đế miện hoàng bào
            "C10"-> -50 // Áo rách rưới ăn mày
            else -> 60
        }

        // 9. Dị Tượng, Mũ Miện & Pháp Bảo Huyền Phù
        if (dna.facialMarkId != "FM0") score += 30 // Chu sa ấn hoặc đạo văn
        if (dna.headwearId != "HW0") score += 40   // Đạo quan hoặc trâm cài
        if (dna.floatingArtifactId != "A0") score += 50 // Phi kiếm bay quanh
        if (dna.auraBackHaloId != "H0") score += 60     // Hào quang công đức / kiếm trận

        return score.coerceIn(50, 1500)
    }

    /**
     * Xác định bậc nhan trị tương ứng
     */
    fun getCharmTier(charmScore: Int): CharmTier {
        return CharmTier.entries.firstOrNull { charmScore in it.minScore..it.maxScore }
            ?: if (charmScore >= 1000) CharmTier.ALLURING_WORLD else CharmTier.UGLY
    }
}
