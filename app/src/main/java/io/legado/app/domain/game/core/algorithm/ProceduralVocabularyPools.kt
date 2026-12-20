package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.PleasureCompanionRank
import kotlin.random.Random

/**
 * Kho Từ Vựng Thủ Tục (Procedural Vocabulary Pools) & Thuật Toán Sinh Ngẫu Nhiên Hợp Thức
 * - Loại bỏ 100% hardcode chuỗi ký tự, tên gọi, danh hiệu và lời thoại NPC.
 * - Công thức định giá động phụ thuộc cấp bậc, mị lực và độ phồn vinh địa vực.
 */
object ProceduralVocabularyPools {

    // 1. POOL HỌ TIÊN HIỆP (SURNAMES)
    val SURNAMES = listOf(
        "Cố", "Lâm", "Tiêu", "Sở", "Mộ Dung", "Thẩm", "Liễu", "Nam Cung", "Diệp", "Khương",
        "Bạch", "Vũ", "Tần", "Cơ", "Lạc", "Vân", "Phong", "Hàn", "Quân", "Đường",
        "Tạ", "Ân", "Tống", "Đông Phương", "Lục", "Nhan", "Hạ Hầu", "Chung Ly", "Âu Dương", "Châu"
    )

    // 2. POOL TÊN NỮ PHONG NHÃ (FEMALE GIVEN NAMES)
    val FEMALE_NAMES = listOf(
        "Uyển Thanh", "Lạc Tuyết", "Như Yên", "Thi Vận", "Tử Huyên", "Nguyệt Thiền", "Thanh Trúc",
        "Linh Lung", "Mộng Dao", "Dạ Oanh", "Tuyết Nhu", "Sở Kiều", "Hà Y", "Hàm Hương", "Bích Hà",
        "Thải Vi", "Tố Tâm", "Chiêu Nghi", "Tĩnh Xu", "Lãnh Nguyệt", "Thư Nhã", "Uyển Nhi", "Băng Tâm",
        "Ngọc Thiềm", "Tử Quân", "Lan Khanh", "Họa Mi", "Cẩm Vân", "Trúc Nhi", "Ngâm Sương"
    )

    // 3. POOL TÊN NAM HIỆP KHÁCH (MALE GIVEN NAMES)
    val MALE_NAMES = listOf(
        "Trường Thanh", "Huyền Cơ", "Vô Nhai", "Vong Cơ", "Tiêu Dao", "Tử Lăng", "Nhất Tiếu",
        "Thiên Hành", "Cửu Châu", "Vân Phàm", "Dực Phong", "Bắc Đẩu", "Cảnh Hành", "Kiếm Thu",
        "Khai Thiên", "Thanh Tiêu", "Minh Triết", "Kình Lôi", "Tung Vân", "Hàn Tinh"
    )

    // 4. POOL DANH HIỆU & BIỆT DANH HOA NỮ (TITLES)
    val COMPANION_TITLES = listOf(
        "Nhã Cơ", "Diệu Âm", "Tiên Lạc", "Mị Hồ", "Thanh Liên", "U Lan", "Lãnh Diễm",
        "Thải Hà", "Cẩm Sơ", "Linh Lung Tiên Nữ", "Phù Dung Thần Nữ", "Lạc Hà Tiên Cơ"
    )

    // 5. POOL SỞ TRƯỜNG VĂN NGHỆ (SPECIALTIES)
    val SPECIALTIES_ORDINARY = listOf(
        "Cổ Cầm & Ngâm Vịnh", "Tỳ Bà Hành & Rót Rượu", "Trà Đạo Hồng Trần",
        "Thêu Thùa & Kể Chuyện Thế Tục", "Ngâm Thơ Trừ Mệt Mỏi", "Điệu Múa Nghinh Xuân"
    )

    val SPECIALTIES_TALENTED = listOf(
        "Bích Ngọc Tiêu Dẫn Khí", "Phượng Cầu Hoàng Gảy Đàn", "Vũ Khúc Nghê Thường Đạo Vận",
        "Họa Bút Sơn Hà Giải Ưu", "Trà Đạo Tụ Linh Trấn Tâm", "Song Tu Điều Hòa Âm Dương"
    )

    val SPECIALTIES_HUAKUI = listOf(
        "Huyền Âm Đạo Thể & Thiên Lạc Vũ", "Thiên Địa Phạn Âm Tẩy Tủy", "Hóa Cảnh Âm Ba Đốn Ngộ",
        "Cửu Chuyển Hồi Xuân Song Tu Pháp", "Huyền Nữ Tâm Kinh Cùng Tọa", "Thần Thức Giao Hòa Đại Đạo"
    )

    // 6. 5 NHÓM TÍNH CÁCH (PERSONALITIES) & LỜI THOẠI ĐỘNG
    enum class CompanionPersonality(val displayName: String) {
        GENTLE("Ôn Nhu Như Nước"),
        COLD("Lãnh Diễm Băng Tâm"),
        CHARMING("Mị Hoặc Chúng Sinh"),
        ELEGANT("Thanh Nhã Thoát Tục"),
        SCHOLARLY("Điển Nhã Thi Thư")
    }

    val GENTLE_GREETINGS = listOf(
        "Đạo huynh đường xa mệt nhọc, thiếp xin vì người gảy một khúc an thần gột rửa bụi trần.",
        "Mời công tử dùng chén thanh trà, nơi đây không có tranh đấu tu chân, chỉ có an yên thái bình.",
        "Thiếp nguyện cùng đạo huynh tâm tình đêm nay, xua tan phiền não tu vi bế tắc."
    )

    val COLD_GREETINGS = listOf(
        "Tu tiên lộ dài dằng dặc, đạo hữu tìm tới chốn này ắt hẳn tâm ma đã nhen nhóm?",
        "Thiếp không tiếp tục nhân phàm tục, chỉ luận đạo cùng người có ngộ tính phi phàm.",
        "Nếu tiếng đàn này không giúp đạo hữu đột phá bình cảnh, xin chớ quấy rầy sự thanh tĩnh."
    )

    val CHARMING_GREETINGS = listOf(
        "Đạo huynh nhìn thiếp đăm chiêu như vậy, chẳng lẽ muốn cùng thiếp tìm hiểu Huyền Âm đạo thể?",
        "Hồng trần cuồn cuộn, một khắc xuân tiêu đáng ngàn linh thạch, đạo huynh còn do dự điều gì?",
        "Tâm ma ư? Có thiếp ở đây, mọi ma niệm sẽ hóa thành hoan lạc cực lạc..."
    )

    val ELEGANT_GREETINGS = listOf(
        "Thanh lâu tuy là chốn hồng trần, nhưng một khúc đàn hay cũng có thể thông tỏ thiên địa đại thế.",
        "Gặp gỡ là duyên kiếp, thiếp xin mượn làn gió mát hòa cùng tiếng tiêu tương trợ đạo hữu.",
        "Đạo pháp tự nhiên, buông bỏ chấp niệm một khắc, ắt thấy bến bờ thông suốt."
    )

    val SCHOLARLY_GREETINGS = listOf(
        "Cổ nhân có câu 'Tú tài gặp mỹ nhân, ngâm vịnh thành kinh điển'. Đạo huynh có muốn cùng thiếp xướng họa?",
        "Thiếp vừa ngộ ra một khúc cổ nhạc thượng cổ, rất mong được đạo hữu phẩm bình.",
        "Văn dĩ tải đạo, thi dĩ ngôn chí, đêm nay chúng ta không bàn sinh tử, chỉ đàm đạo thi ca."
    )

    // 7. CÔNG THỨC ĐỊNH GIÁ ĐỘNG (DYNAMIC PRICING ENGINE)
    fun calculateServicePrice(
        basePrice: Long,
        rank: PleasureCompanionRank,
        townSeed: Long,
        salt: Int,
        prosperityMultiplier: Float = 1.0f
    ): Long {
        val rand = Random(townSeed xor (salt.toLong() * 0x3F1A29L))
        val rankFactor = when (rank) {
            PleasureCompanionRank.ORDINARY -> 1.0f
            PleasureCompanionRank.TALENTED -> 2.6f
            PleasureCompanionRank.HUA_KUI_HOA_KHOI -> 7.5f
        }
        val variationPercent = (rand.nextInt(31) - 15) / 100f // -15% đến +15%
        val rawPrice = (basePrice * rankFactor * prosperityMultiplier * (1.0f + variationPercent)).toLong()
        return rawPrice.coerceAtLeast(10L)
    }

    // 8. TẠO TÊN HOA CƠ NGẪU NHIÊN ĐỒNG BỘ THEO SEED
    fun generateCompanionName(rand: Random, rank: PleasureCompanionRank): String {
        val surname = SURNAMES[rand.nextInt(SURNAMES.size)]
        val givenName = FEMALE_NAMES[rand.nextInt(FEMALE_NAMES.size)]
        return when (rank) {
            PleasureCompanionRank.ORDINARY -> givenName
            PleasureCompanionRank.TALENTED -> "$surname $givenName"
            PleasureCompanionRank.HUA_KUI_HOA_KHOI -> {
                val title = COMPANION_TITLES[rand.nextInt(COMPANION_TITLES.size)]
                "$surname $givenName 【$title】"
            }
        }
    }

    // 9. LẤY MÔ TẢ & LỜI THOẠI THEO TÍNH CÁCH
    fun getPersonalityGreeting(personality: CompanionPersonality, rand: Random): String {
        val pool = when (personality) {
            CompanionPersonality.GENTLE -> GENTLE_GREETINGS
            CompanionPersonality.COLD -> COLD_GREETINGS
            CompanionPersonality.CHARMING -> CHARMING_GREETINGS
            CompanionPersonality.ELEGANT -> ELEGANT_GREETINGS
            CompanionPersonality.SCHOLARLY -> SCHOLARLY_GREETINGS
        }
        return pool[rand.nextInt(pool.size)]
    }

    fun getRandomPersonality(rand: Random): CompanionPersonality {
        val values = CompanionPersonality.entries
        return values[rand.nextInt(values.size)]
    }
}
