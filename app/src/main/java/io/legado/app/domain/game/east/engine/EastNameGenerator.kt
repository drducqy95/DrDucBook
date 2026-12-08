package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.EastLocationType
import java.util.Random

/**
 * Bộ Từ Điển Danh Xưng & Địa Danh Hán-Việt Cổ Phong Đông Phương
 */
object EastNameGenerator {

    private val SURNAMES = listOf(
        "Hàn", "Sở", "Diệp", "Tiêu", "Lâm", "Tần", "Cơ", "Khương", "Doanh", "Vương",
        "Lý", "Triệu", "Cố", "Thẩm", "Giang", "Lục", "Mặc", "Liễu", "Phong", "Bạch",
        "Dạ", "Ân", "Ngu", "Tạ", "Trần", "Chung", "Phan", "Âu Dương", "Mộ Dung", "Gia Cát"
    )

    private val GIVEN_NAMES_MALE = listOf(
        "Lập", "Phàm", "Phong", "Vân", "Hiên", "Thiên", "Tiêu", "Trần", "Hạo", "Vũ",
        "Kiếm", "Nguyên", "Thanh", "Bạch", "Minh", "Huyền", "Viêm", "Triệt", "Thương", "Dực"
    )

    private val GIVEN_NAMES_FEMALE = listOf(
        "Tuyết", "Nhu", "Uyển", "Thanh", "Linh", "Sương", "Yên", "Mộng", "Dao", "Cơ",
        "Nguyệt", "Hoa", "Lạc", "Trúc", "Vy", "Hân", "Nhi", "Tâm", "Huyên", "Thiền"
    )

    private val DAOIST_PREFIXES = listOf(
        "Thanh Hư", "Cửu U", "Thiên Cơ", "Xích Tiêu", "Huyền Chân", "Thái Sơ", "Vô Cực",
        "Bích Lạc", "Lôi Ngục", "Đan Hà", "Bồng Lai", "Vạn Kiếm", "Trùng Dương", "Bất Chu"
    )

    private val DAOIST_SUFFIXES = listOf(
        "Chân Nhân", "Đạo Nhân", "Thượng Nhân", "Kiếm Tôn", "Lão Tổ", "Tiên Tử", "Thần Quân", "Ma Tôn"
    )

    private val LOCATION_PREFIXES_TOWN = listOf(
        "Thanh Vân", "Lạc Hà", "Huyền Thiên", "Bích Hải", "Kim Lăng", "Thái Bình", "Vạn An",
        "Tử Liễu", "Cổ Ngư", "Huyền Không", "Xích Thủy", "Đan Dương", "Lâm Hải", "Lạc Dương"
    )

    private val LOCATION_SUFFIXES_TOWN = listOf("Thành", "Trấn", "Phường Thị", "Phủ", "Đô", "Trại")

    private val LOCATION_PREFIXES_SECT = listOf(
        "Thiên Kiếm", "Thanh Vân", "Cửu U", "Đan Tiên", "Bích Lạc", "Lôi Ngục", "Huyền Vũ",
        "Côn Lôn", "Bồng Lai", "Vạn Kiếm", "Hạo Thiên", "Vô Cực", "Thái Nhất", "Ma Diễm"
    )

    private val LOCATION_SUFFIXES_SECT = listOf("Tông", "Môn", "Phái", "Sơn Môn", "Viện", "Cung")

    private val LOCATION_PREFIXES_WILD = listOf(
        "U Minh", "Hắc Phong", "Xích Hỏa", "Bách Thú", "Độc Long", "Bạch Cốt", "Lôi Lạc",
        "Vạn Xà", "Hàn Băng", "Huyết Ngục", "Hoang Mãng", "Thiên Táng"
    )

    private val LOCATION_SUFFIXES_WILD = listOf("Cốc", "Lâm", "Đầm Lầy", "Hẻm Núi", "Bãi Tha Ma", "Mỏ Linh Thạch", "Vực Sâu")

    private val LOCATION_PREFIXES_RUINS = listOf(
        "Thái Cổ", "Thần Ma", "Hỗn Độn", "Tiên Nhân", "Bất Chu", "Trùng Dương", "Cửu Trọng", "Vô Danh"
    )

    private val LOCATION_SUFFIXES_RUINS = listOf("Động Phủ", "Bí Cảnh", "Tàn Tích", "Di Chỉ", "Mộ Cổ", "Thần Điện")

    private val WATER_PORT_NAMES = listOf(
        "Long Môn Hải Cảng", "Vọng Hải Tiên Cảng", "Giang Tân Bến Đò", "Cổ Ngư Độ Khẩu",
        "Bích Ba Bến Thuyền", "Đông Hải Tiên Cảng", "Lạc Hà Độ Khẩu", "Bích Thủy Thuyền Môn",
        "Triều Tịch Hải Cảng", "Lâm Hải Ngư Thôn", "Hải Vân Độ Khẩu", "Kim Sa Hải Khẩu"
    )

    private val MOUNTAIN_SECT_NAMES = listOf(
        "Thiên Kiếm Tông", "Côn Lôn Kiếm Phái", "Thanh Vân Môn", "Thái Nhất Cung",
        "Vạn Kiếm Cung", "Đan Đỉnh Sơn Môn", "Bích Lạc Tiên Tông", "Thái Hành Đạo Quán",
        "Huyền Vũ Kiếm Tông", "Bắc Minh Kiếm Phái", "Tử Tiêu Thần Cung", "Xích Tiêu Kiếm Phái"
    )

    private val ISLAND_NAMES = listOf(
        "Bồng Lai Tiên Các", "Doanh Châu Động Phủ", "Phương Trượng Bí Cảnh",
        "Hư Linh Tiên Đảo", "Trùng Dương Đảo Cổ", "Kim Ngao Tiên Đảo", "Hải Tâm Bí Cảnh"
    )

    private val WILDERNESS_NAMES = listOf(
        "Hắc Phong Yêu Sào", "Vạn Độc Đầm Lầy", "Bách Thú Hiểm Cốc", "Thiên Táng Hẻm Núi",
        "Huyết Ma Vực Sâu", "Độc Long Đàm", "Cửu U Hắc Lâm", "Hoang Mãng Yêu Cốc"
    )

    private val TOWN_NAMES = listOf(
        "Thái Diễn Tiên Thành", "Vạn Bảo Phường Thị", "Lạc Dương Tiên Phủ",
        "Kim Lăng Đại Đô", "Huyền Không Tiên Thành", "Thanh Vân Tiên Trấn", "Đan Dương Phường Thị"
    )

    private val VALLEY_NAMES = listOf(
        "Bách Thảo Dược Viên", "Huyền Linh Động Phủ", "Tử Trúc Linh Lâm",
        "Ngọc Tuyền Đan Viện", "Thanh Hư Đạo Quán", "Vân Vụ Dược Cốc"
    )

    fun generateWaterLocationName(index: Int, isOcean: Boolean = false): String {
        return WATER_PORT_NAMES[index % WATER_PORT_NAMES.size]
    }

    fun generateMountainLocationName(index: Int): String {
        return MOUNTAIN_SECT_NAMES[index % MOUNTAIN_SECT_NAMES.size]
    }

    fun generateIslandLocationName(index: Int): String {
        return ISLAND_NAMES[index % ISLAND_NAMES.size]
    }

    fun generateWildernessLocationName(index: Int): String {
        return WILDERNESS_NAMES[index % WILDERNESS_NAMES.size]
    }

    fun generateTownLocationName(index: Int): String {
        return TOWN_NAMES[index % TOWN_NAMES.size]
    }

    fun generateValleyLocationName(index: Int): String {
        return VALLEY_NAMES[index % VALLEY_NAMES.size]
    }

    /**
     * Sinh tên người cổ phong
     */
    fun generateCharacterName(isMale: Boolean = true, random: Random = Random()): String {
        val surname = SURNAMES[random.nextInt(SURNAMES.size)]
        val given = if (isMale) {
            GIVEN_NAMES_MALE[random.nextInt(GIVEN_NAMES_MALE.size)]
        } else {
            GIVEN_NAMES_FEMALE[random.nextInt(GIVEN_NAMES_FEMALE.size)]
        }
        return "$surname $given"
    }

    /**
     * Sinh đạo hiệu đại năng tiên hiệp
     */
    fun generateDaoistTitle(tier: PowerTier, random: Random = Random()): String {
        val prefix = DAOIST_PREFIXES[random.nextInt(DAOIST_PREFIXES.size)]
        val suffix = if (tier.tierIndex >= PowerTier.TIER_5_APEX_MORTAL.tierIndex) {
            listOf("Lão Tổ", "Thần Quân", "Tiên Tôn", "Ma Hoàng")[random.nextInt(4)]
        } else if (tier.tierIndex >= PowerTier.TIER_3_GRANDMASTER.tierIndex) {
            listOf("Chân Nhân", "Thượng Nhân", "Kiếm Tôn")[random.nextInt(3)]
        } else {
            "Đạo Nhân"
        }
        return "$prefix $suffix"
    }

    /**
     * Sinh tên địa danh theo 4 loại hình tiên hiệp
     */
    fun generateLocationName(
        type: EastLocationType,
        index: Int,
        random: Random = Random()
    ): String {
        return when (type) {
            EastLocationType.TOWN_AND_MARKET -> {
                val p = LOCATION_PREFIXES_TOWN[index % LOCATION_PREFIXES_TOWN.size]
                val s = LOCATION_SUFFIXES_TOWN[(index / LOCATION_PREFIXES_TOWN.size) % LOCATION_SUFFIXES_TOWN.size]
                "$p $s"
            }
            EastLocationType.SECT_STRONGHOLD -> {
                val p = LOCATION_PREFIXES_SECT[index % LOCATION_PREFIXES_SECT.size]
                val s = LOCATION_SUFFIXES_SECT[(index / LOCATION_PREFIXES_SECT.size) % LOCATION_SUFFIXES_SECT.size]
                "$p $s"
            }
            EastLocationType.PERILOUS_WILDERNESS -> {
                val p = LOCATION_PREFIXES_WILD[index % LOCATION_PREFIXES_WILD.size]
                val s = LOCATION_SUFFIXES_WILD[(index / LOCATION_PREFIXES_WILD.size) % LOCATION_SUFFIXES_WILD.size]
                "$p $s"
            }
            EastLocationType.ANCIENT_RUINS -> {
                val p = LOCATION_PREFIXES_RUINS[index % LOCATION_PREFIXES_RUINS.size]
                val s = LOCATION_SUFFIXES_RUINS[(index / LOCATION_PREFIXES_RUINS.size) % LOCATION_SUFFIXES_RUINS.size]
                "$p $s"
            }
        }
    }
}
