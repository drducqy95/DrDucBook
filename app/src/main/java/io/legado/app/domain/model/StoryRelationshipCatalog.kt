package io.legado.app.domain.model

/**
 * Danh mục chuẩn hóa toàn bộ các mối quan hệ nhân vật và cặp xưng hô đối ứng (Appellations / Honorifics)
 * trong tiểu thuyết (đặc biệt là Tiên hiệp, Kiếm hiệp, Huyền huyễn, Cổ trang và Hiện đại).
 */
object StoryRelationshipCatalog {

    data class RelationshipDefinition(
        val code: String,
        val label: String,
        val defaultAppellation: String,
        val category: String, // "kinship", "social", "sect", "enemy", "romance"
        val rawKeywords: List<String>,
    )

    val ALL_DEFINITIONS = listOf(
        RelationshipDefinition(
            code = "teacher_student",
            label = "Thầy trò",
            defaultAppellation = "Sư tôn / Sư phụ ↔ Đồ nhi / Đồ đệ",
            category = "sect",
            rawKeywords = listOf("师徒", "师尊", "师父", "师傅", "弟子", "徒儿", "徒弟", "传人", "拜师", "为师", "收徒", "名师", "门生", "门徒", "thầy trò", "sư đồ"),
        ),
        RelationshipDefinition(
            code = "friend",
            label = "Bạn bè",
            defaultAppellation = "Đạo hữu / Huynh đệ ↔ Tại hạ / Huynh đệ",
            category = "social",
            rawKeywords = listOf("朋友", "好友", "知己", "结拜", "挚友", "道友", "bạn bè", "bằng hữu", "tri kỷ"),
        ),
        RelationshipDefinition(
            code = "brother",
            label = "Anh em",
            defaultAppellation = "Huynh (Đại ca) ↔ Đệ (Hiền đệ)",
            category = "kinship",
            rawKeywords = listOf("兄弟", "义兄弟", "大哥", "二弟", "三弟", "贤弟", "亲兄弟", "anh em", "huynh đệ"),
        ),
        RelationshipDefinition(
            code = "sister",
            label = "Chị em",
            defaultAppellation = "Tỷ tỷ (Đại tỷ) ↔ Muội muội (Hiền muội)",
            category = "kinship",
            rawKeywords = listOf("姐妹", "义姐妹", "大姐", "二妹", "小妹", "贤妹", "亲姐妹", "chị em", "tỷ muội"),
        ),
        RelationshipDefinition(
            code = "father_child",
            label = "Cha con",
            defaultAppellation = "Phụ thân ↔ Hài nhi (Nhi tử / Nữ nhi)",
            category = "kinship",
            rawKeywords = listOf("父子", "父女", "父亲", "父亲大人", "爹爹", "孩儿", "逆子", "小女", "cha con", "phụ tử"),
        ),
        RelationshipDefinition(
            code = "mother_child",
            label = "Mẹ con",
            defaultAppellation = "Mẫu thân ↔ Hài nhi (Nhi tử / Nữ nhi)",
            category = "kinship",
            rawKeywords = listOf("母子", "母女", "母亲", "母亲大人", "娘亲", "孩儿", "mẹ con", "mẫu tử"),
        ),
        RelationshipDefinition(
            code = "grandparent_grandchild",
            label = "Ông cháu",
            defaultAppellation = "Gia gia ↔ Tôn nhi",
            category = "kinship",
            rawKeywords = listOf("祖孙", "爷孙", "爷爷", "祖父", "外公", "孙儿", "孙女", "ông cháu", "tổ tôn"),
        ),
        RelationshipDefinition(
            code = "grandmother_grandchild",
            label = "Bà cháu",
            defaultAppellation = "Tổ mẫu / Bà ↔ Tôn nhi",
            category = "kinship",
            rawKeywords = listOf("祖母", "婆孙", "奶奶", "外婆", "外祖母", "bà cháu"),
        ),
        RelationshipDefinition(
            code = "senior_junior",
            label = "Tiền bối - Hậu bối",
            defaultAppellation = "Tiền bối / Lão tiền bối ↔ Vãn bối / Hậu bối",
            category = "social",
            rawKeywords = listOf("前辈晚辈", "前辈", "晚辈", "后辈", "后生", "tiền bối", "hậu bối", "vãn bối"),
        ),
        RelationshipDefinition(
            code = "enemy",
            label = "Kẻ thù",
            defaultAppellation = "Lão tặc / Cẩu tặc / Nghiệt súc ↔ Ngươi / Hắn",
            category = "enemy",
            rawKeywords = listOf("敌对", "仇敌", "宿敌", "死敌", "仇人", "死对头", "kẻ thù", "cừu địch", "tử địch"),
        ),
        RelationshipDefinition(
            code = "sect",
            label = "Tông môn",
            defaultAppellation = "Sư huynh / Sư tỷ ↔ Sư đệ / Sư muội (Chưởng môn ↔ Đệ tử)",
            category = "sect",
            rawKeywords = listOf("宗门", "同门", "师兄", "师姐", "师弟", "师妹", "门派", "掌门", "长老", "tông môn", "đồng môn"),
        ),
        RelationshipDefinition(
            code = "couple",
            label = "Đạo lữ",
            defaultAppellation = "Phu quân / Chàng ↔ Nương tử / Nàng",
            category = "romance",
            rawKeywords = listOf("伴侣", "道侣", "夫妻", "情侣", "娘子", "夫君", "相公", "爱妻", "đạo lữ", "phu thê", "vợ chồng"),
        ),
        RelationshipDefinition(
            code = "master_servant",
            label = "Chủ tớ",
            defaultAppellation = "Chủ nhân ↔ Thuộc hạ / Tiểu thú / Ma sủng",
            category = "social",
            rawKeywords = listOf("主仆", "主人", "仆人", "属下", "灵兽", "使魔", "魔宠", "契约", "chủ tớ", "chủ nhân", "ma sủng"),
        ),
        RelationshipDefinition(
            code = "ruler_minister",
            label = "Quân thần",
            defaultAppellation = "Bệ hạ / Thánh thượng ↔ Vi thần / Thảo dân",
            category = "imperial",
            rawKeywords = listOf("君臣", "陛下", "圣上", "吾皇", "微臣", "罪臣", "草民", "爱卿", "钦差", "hoàng đế", "bệ hạ", "thánh thượng", "vi thần"),
        ),
        RelationshipDefinition(
            code = "imperial_harem",
            label = "Hậu cung",
            defaultAppellation = "Nương nương / Bổn cung ↔ Thần thiếp / Tần thiếp / Nô tài",
            category = "imperial",
            rawKeywords = listOf("后宫", "娘娘", "本宫", "臣妾", "嫔妾", "贵妃", "答应", "常在", "皇后", "hậu cung", "nương nương", "bổn cung"),
        ),
        RelationshipDefinition(
            code = "superior_subordinate",
            label = "Cấp trên - Cấp dưới",
            defaultAppellation = "Sếp / Tổng tài / Chủ tịch ↔ Trợ lý / Thư ký / Nhân viên",
            category = "corporate",
            rawKeywords = listOf("上下级", "总裁", "董事长", "总经理", "老板", "助理", "秘书", "主管", "员工", "sếp", "tổng tài", "chủ tịch", "thư ký", "trợ lý"),
        ),
        RelationshipDefinition(
            code = "colleague",
            label = "Đồng nghiệp",
            defaultAppellation = "Đồng nghiệp ↔ Đồng nghiệp",
            category = "corporate",
            rawKeywords = listOf("同事", "组员", "部门", "đồng nghiệp"),
        ),
        RelationshipDefinition(
            code = "doctor_patient",
            label = "Bác sĩ - Bệnh nhân",
            defaultAppellation = "Chủ nhiệm / Bác sĩ ↔ Bệnh nhân / Thân nhân",
            category = "medical",
            rawKeywords = listOf("医患", "医生", "大夫", "主任", "主治", "患者", "病人", "bác sĩ", "bệnh nhân"),
        ),
        RelationshipDefinition(
            code = "academic_peer",
            label = "Học đường",
            defaultAppellation = "Học trưởng / Học tỷ ↔ Học đệ / Học muội",
            category = "academic",
            rawKeywords = listOf("学长", "学姐", "学弟", "学妹", "同学", "室友", "học trưởng", "học tỷ", "bạn học"),
        ),
        RelationshipDefinition(
            code = "monarch_vassal",
            label = "Lãnh chúa - Thị tùng",
            defaultAppellation = "Bệ hạ / Lãnh chúa các hạ ↔ Kỵ sĩ / Thị tùng / Phong thần",
            category = "western_nobility",
            rawKeywords = listOf("君主", "封臣", "公爵", "伯爵", "子爵", "男爵", "领主", "骑士", "侍从", "lãnh chúa", "thị tùng", "kỵ sĩ", "công tước", "bá tước"),
        ),
        RelationshipDefinition(
            code = "religious_western",
            label = "Giáo hội - Tín đồ",
            defaultAppellation = "Giáo hoàng / Thần phụ / Mục sư ↔ Tín đồ / Con chiên",
            category = "western_church",
            rawKeywords = listOf("教皇", "大主教", "主教", "神父", "牧师", "圣子", "圣女", "圣座", "信徒", "羔羊", "giáo hoàng", "mục sư", "thần phụ", "tín đồ"),
        ),
        RelationshipDefinition(
            code = "mentor_magic",
            label = "Đạo sư ma pháp",
            defaultAppellation = "Đạo sư / Đại pháp sư ↔ Ma pháp học đồ",
            category = "western_magic",
            rawKeywords = listOf("导师", "大法师", "魔法学徒", "学徒", "đạo sư", "học đồ"),
        ),
        RelationshipDefinition(
            code = "japanese_senior_junior",
            label = "Tiền bối - Hậu bối (Nhật)",
            defaultAppellation = "Tiền bối (Senpai) ↔ Hậu bối (Kouhai)",
            category = "japanese_social",
            rawKeywords = listOf("先辈", "后辈", "tiền bối", "hậu bối", "senpai", "kouhai"),
        ),
    )

    /**
     * Phân giải một quan hệ thô (tiếng Trung hoặc tiếng Việt) thành cặp:
     * Pair(Canonical Label, Default Appellation)
     */
    fun resolveRelationAndAppellation(rawRelation: String): Pair<String, String> {
        val trimmed = rawRelation.trim()
        if (trimmed.isBlank()) return Pair("Quan hệ", "")

        for (def in ALL_DEFINITIONS) {
            if (def.label.equals(trimmed, ignoreCase = true) || def.code.equals(trimmed, ignoreCase = true)) {
                return Pair(def.label, def.defaultAppellation)
            }
            if (def.rawKeywords.any { kw -> trimmed.contains(kw, ignoreCase = true) }) {
                return Pair(def.label, def.defaultAppellation)
            }
        }

        // Tự suy diễn theo xưng hô đối ứng nếu có chứa ký tự đặc thù
        val customAppellation = when {
            trimmed.contains("huynh", true) || trimmed.contains("đệ", true) -> "Huynh ↔ Đệ"
            trimmed.contains("tỷ", true) || trimmed.contains("muội", true) -> "Tỷ ↔ Muội"
            trimmed.contains("sư", true) || trimmed.contains("đồ", true) -> "Sư phụ ↔ Đồ đệ"
            trimmed.contains("phụ", true) || trimmed.contains("cha", true) -> "Phụ thân ↔ Hài nhi"
            trimmed.contains("mẫu", true) || trimmed.contains("mẹ", true) -> "Mẫu thân ↔ Hài nhi"
            trimmed.contains("ông", true) || trimmed.contains("gia", true) -> "Gia gia ↔ Tôn nhi"
            trimmed.contains("địch", true) || trimmed.contains("thù", true) -> "Ngươi ↔ Hắn"
            else -> ""
        }

        return Pair(trimmed, customAppellation)
    }

    fun resolveAppellation(relationship: String): String =
        resolveRelationAndAppellation(relationship).second
}
