package io.legado.app.domain.model

object ChineseStopWords {

    val BOUNDARY_PARTICLES: Set<Char> = setOf(
        '的', '了', '着', '过', '得', '地', '在', '于', '自', '从', '向', '往', '朝', '跟',
        '同', '与', '和', '及', '或', '把', '被', '让', '叫', '使', '令', '由', '到', '给',
        '对', '为', '因', '以', '按', '照', '据', '本', '并', '而', '且', '则', '又', '也',
        '还', '就', '便', '才', '都', '总', '倒', '却', '很', '甚', '极', '太', '更', '越',
        '最', '稍', '略', '已', '曾', '将', '正', '刚', '恰', '只', '仅', '光', '单', '但',
        '那', '这', '某', '每', '各', '诸', '余', '么', '呢', '吧', '啊', '吗', '呀', '哪',
        '其', '此', '彼', '虽', '即', '若', '如', '傥', '倘', '纵'
    )

    val CHINESE_STOP_WORDS: Set<String> = setOf(
        // Pronouns
        "我们", "你们", "他们", "她们", "它们", "自己", "自身", "本人", "大家", "众人",
        "在下", "老夫", "本座", "本王", "贫道", "在下", "鄙人", "何人", "什么", "怎么",
        "怎样", "如何", "为何", "哪里", "何处", "何时", "谁人", "哪个", "几个", "多少",
        "有些", "所有", "一切", "全部", "整个", "一个", "两个", "三个", "四个", "五个",
        "第一", "第二", "第三", "这般", "那般", "如此", "这等", "那等", "这个", "那个",

        // Dialogue and psychological verbs
        "说道", "笑道", "怒道", "冷笑", "沉声", "摇头", "点头", "叹道", "问道", "喝道",
        "暗道", "心想", "只见", "突然", "猛然", "不知", "原来", "听闻", "听说", "知道",
        "明白", "清楚", "觉得", "以为", "认为", "感觉", "发现", "看到", "望去", "看去",
        "看清", "回道", "答道", "叫道", "喊道", "喃喃", "自语", "低语", "沉吟",

        // Conjunctions & transitions
        "虽然", "但是", "如果", "不过", "因为", "所以", "而且", "甚至", "哪怕", "尽管",
        "不仅", "然后", "接着", "随后", "顿时", "刹那", "片片", "转眼", "眨眼", "瞬息",
        "不久", "这时", "那时", "此时", "彼时", "当下", "随即", "旋即", "立刻", "马上",
        "赶紧", "连忙", "急忙", "慌忙", "纷纷", "各自", "彼此", "互相", "反倒", "反而",
        "未曾", "不曾", "没有", "并未", "未免", "莫非", "莫不是", "岂不是", "难道",
        "莫要", "不要", "不可", "不能", "无法", "难以", "未可知", "不得而知", "可以说是",
        "不仅如此", "与此同时", "总而言之", "一时间", "下一刻", "这一刻",

        // Descriptive / Adverbs
        "宛如", "如同", "犹如", "仿佛", "好似", "一般", "一样", "似乎", "隐隐", "隐约",
        "缓缓", "渐渐", "慢慢", "悄悄", "静静", "默默", "暗暗", "微微", "轻轻", "深深",
        "狠狠", "重重", "紧紧", "死死", "牢牢", "硬生生", "生生", "硬是", "偏偏", "恰恰",
        "正好", "刚好", "正巧", "果然", "果真", "竟然", "居然"
    )

    val COMMON_CHINESE_SURNAMES: Set<String> = setOf(
        "李", "王", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
        "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗",
        "梁", "宋", "郑", "谢", "韩", "唐", "冯", "于", "董", "萧",
        "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭", "吕",
        "苏", "卢", "蒋", "蔡", "贾", "丁", "魏", "薛", "叶", "阎",
        "余", "潘", "杜", "戴", "夏", "钟", "汪", "田", "任", "姜",
        "范", "方", "石", "姚", "谭", "廖", "邹", "熊", "金", "陆",
        "郝", "孔", "白", "崔", "康", "毛", "邱", "秦", "江", "史",
        "顾", "侯", "邵", "孟", "龙", "万", "段", "雷", "钱", "汤",
        "尹", "黎", "易", "常", "武", "乔", "贺", "赖", "龚", "文",
        "欧阳", "司马", "诸葛", "东方", "上官", "独孤", "南宫", "慕容", "令狐", "皇甫"
    )

    val COMMON_CHARACTER_TITLE_SUFFIXES: Set<String> = setOf(
        "老祖", "老怪", "老魔", "真人", "道人", "道长", "仙尊", "仙子", "神君", "圣主",
        "魔尊", "尊者", "大帝", "神帝", "魔皇", "天尊", "邪尊", "剑尊", "剑圣", "剑仙",
        "仙王", "神王", "圣皇", "仙皇", "宗师", "大师"
    )

    fun isStopWord(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 2) return true
        return CHINESE_STOP_WORDS.contains(trimmed)
    }

    fun hasBoundaryParticle(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        val startsWithSurname = COMMON_CHINESE_SURNAMES.any { trimmed.startsWith(it) }
        if (!startsWithSurname && BOUNDARY_PARTICLES.contains(trimmed.first())) return true
        if (BOUNDARY_PARTICLES.contains(trimmed.last())) return true
        return false
    }

    fun isValidEntityCandidate(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 2 || trimmed.length > 8) return false
        if (isStopWord(trimmed)) return false
        if (hasBoundaryParticle(trimmed)) return false
        return true
    }

    fun isLikelyChinesePersonName(text: String): Boolean {
        val trimmed = text.trim()
        if (!isValidEntityCandidate(trimmed)) return false
        if (trimmed.length in 2..6 && COMMON_CHARACTER_TITLE_SUFFIXES.any { trimmed.endsWith(it) }) return true
        if (trimmed.length in 2..4 && COMMON_CHINESE_SURNAMES.any { surname -> trimmed.startsWith(surname) }) return true
        return false
    }
}
