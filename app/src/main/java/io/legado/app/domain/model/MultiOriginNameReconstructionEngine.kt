package io.legado.app.domain.model

data class ReconstructedNameResult(
    val reconstructedName: String,
    val origin: String, // "japanese", "korean", "western"
    val namingStyle: String, // "japanese_hepburn", "korean_revised", "western_latin"
    val confidence: Float,
)

object MultiOriginNameReconstructionEngine {

    // --- JAPANESE SURNAMES (150+ kanji surnames) ---
    private val JP_KANJI_SURNAMES = mapOf(
        "宇智波" to "Uchiha",
        "漩涡" to "Uzumaki",
        "旗木" to "Hatake",
        "春野" to "Haruno",
        "日向" to "Hyūga",
        "波风" to "Namikaze",
        "千手" to "Senju",
        "黑崎" to "Kurosaki",
        "五条" to "Gojō",
        "桐谷" to "Kirigaya",
        "结城" to "Yūki",
        "佐藤" to "Satō",
        "田中" to "Tanaka",
        "朽木" to "Kuchiki",
        "浦原" to "Urahara",
        "蓝染" to "Aizen",
        "市丸" to "Ichimaru",
        "石田" to "Ishida",
        "井上" to "Inoue",
        "茶渡" to "Sado",
        "阿散井" to "Abarai",
        "更木" to "Zaraki",
        "日番谷" to "Hitsugaya",
        "自来也" to "Jiraiya",
        "大蛇丸" to "Orochimaru",
        "纲手" to "Tsunade",
        "猿飞" to "Sarutobi",
        "志村" to "Shimura",
        "奈良" to "Nara",
        "秋道" to "Akimichi",
        "山中" to "Yamanaka",
        "犬冢" to "Inuzuka",
        "油女" to "Aburame",
        "鞍马" to "Kurama",
        "迈特" to "Might",
        "照美" to "Terumī",
        "鬼鲛" to "Kisame",
        "迪达拉" to "Deidara",
        "角都" to "Kakuzu",
        "飞段" to "Hidan",
        "小南" to "Konan",
        "长门" to "Nagato",
        "弥彦" to "Yahiko",
        "工藤" to "Kudō",
        "毛利" to "Mōri",
        "服部" to "Hattori",
        "黑羽" to "Kuroba",
        "铃木" to "Suzuki",
        "高桥" to "Takahashi",
        "渡边" to "Watanabe",
        "伊藤" to "Itō",
        "山本" to "Yamamoto",
        "中村" to "Nakamura",
        "小林" to "Kobayashi",
        "加藤" to "Katō",
        "吉田" to "Yoshida",
        "山田" to "Yamada",
        "佐佐木" to "Sasaki",
        "山口" to "Yamaguchi",
        "松本" to "Matsumoto",
        "木村" to "Kimura",
        "斋藤" to "Saitō",
        "清水" to "Shimizu",
        "山崎" to "Yamazaki",
        "森" to "Mori",
        "阿部" to "Abe",
        "池田" to "Ikeda",
        "桥本" to "Hashimoto",
        "山下" to "Yamashita",
        "石川" to "Ishikawa",
        "中岛" to "Nakajima",
        "前田" to "Maeda",
        "藤田" to "Fujita",
        "小川" to "Ogawa",
        "后藤" to "Gotō",
        "冈田" to "Okada",
        "长谷川" to "Hasegawa",
        "村上" to "Murakami",
        "近藤" to "Kondō",
        "石井" to "Ishii",
        "坂本" to "Sakamoto",
        "远藤" to "Endō",
        "青木" to "Aoki",
        "藤井" to "Fujii",
        "西村" to "Nishimura",
        "福田" to "Fukuda",
        "太田" to "Ōta",
        "三浦" to "Miura",
        "藤原" to "Fujiwara",
        "冈本" to "Okamoto",
        "松田" to "Matsuda",
        "中川" to "Nakagawa",
        "中野" to "Nakano",
        "原田" to "Harada",
        "小野" to "Ono",
        "竹内" to "Takeuchi",
        "田村" to "Tamura",
        "金子" to "Kaneko",
        "和田" to "Wada",
        "中山" to "Nakayama",
        "上田" to "Ueda",
        "森田" to "Morita",
        "柴田" to "Shibata",
        "酒井" to "Sakai",
        "横山" to "Yokoyama",
        "宫崎" to "Miyazaki",
        "宫本" to "Miyamoto",
        "内田" to "Uchida",
        "高木" to "Takagi",
        "安藤" to "Andō",
        "岛田" to "Shimada",
        "谷口" to "Taniguchi",
        "大野" to "Ōno",
        "高田" to "Takada",
        "丸山" to "Maruyama",
        "杉山" to "Sugiyama",
        "菅原" to "Sugawara",
        "樱井" to "Sakurai",
        "新井" to "Arai",
        "河野" to "Kōno",
        "望月" to "Mochizuki",
        "绫波" to "Ayanami",
        "明日香" to "Asuka",
        "碇" to "Ikari",
        "渚" to "Nagisa",
        "真嗣" to "Shinji",
        "蒙奇" to "Monkey",
        "罗罗诺亚" to "Roronoa",
        "波特卡斯" to "Portgas",
        "托尼托尼" to "Tony Tony",
        "妮可" to "Nico",
        "文斯莫克" to "Vinsmoke",
        "堂吉诃德" to "Donquixote",
        "特拉法尔加" to "Trafalgar",
        "夏洛特" to "Charlotte",
        "爱德华" to "Edward",
        "虎杖" to "Itadori",
        "伏黑" to "Fushiguro",
        "钉崎" to "Kugisaki",
        "乙骨" to "Okkotsu",
        "七海" to "Nanami",
        "夏油" to "Getō",
        "炭治郎" to "Tanjiro",
        "灶门" to "Kamado",
        "我妻" to "Agatsuma",
        "嘴平" to "Hashibira",
        "富冈" to "Tomioka",
        "蝴蝶" to "Kochō",
        "炼狱" to "Rengoku",
        "宇髓" to "Uzui",
        "时透" to "Tokitō",
        "甘露寺" to "Kanroji",
        "伊黑" to "Iguro",
        "不死川" to "Shinazugawa",
        "悲鸣屿" to "Himejima",
    )

    // --- JAPANESE GIVEN NAMES / FAMOUS CHARACTERS ---
    private val JP_GIVEN_NAMES = mapOf(
        "鸣人" to "Naruto",
        "佐助" to "Sasuke",
        "卡卡西" to "Kakashi",
        "鼬" to "Itachi",
        "樱" to "Sakura",
        "雏田" to "Hinata",
        "水门" to "Minato",
        "柱间" to "Hashirama",
        "扉间" to "Tobirama",
        "斑" to "Madara",
        "带土" to "Obito",
        "止水" to "Shisui",
        "一护" to "Ichigo",
        "悟" to "Satoru",
        "路飞" to "Luffy",
        "索隆" to "Zoro",
        "山治" to "Sanji",
        "娜美" to "Nami",
        "乌索普" to "Usopp",
        "乔巴" to "Chopper",
        "罗宾" to "Robin",
        "弗兰奇" to "Franky",
        "布鲁克" to "Brooke",
        "甚平" to "Jinbe",
        "艾斯" to "Ace",
        "萨博" to "Sabo",
        "罗" to "Law",
        "基德" to "Kidd",
        "凯多" to "Kaido",
        "香克斯" to "Shanks",
        "巴基" to "Buggy",
        "汉库克" to "Hancock",
        "米霍克" to "Mihawk",
        "克洛克达尔" to "Crocodile",
        "多弗朗明哥" to "Doflamingo",
        "黑胡子" to "Kurohige",
        "白胡子" to "Shirohige",
        "红发" to "Akagami",
        "蒂奇" to "Teach",
        "纽盖特" to "Newgate",
        "库赞" to "Kuzan",
        "萨卡斯基" to "Sakazuki",
        "波鲁萨利诺" to "Borsalino",
        "一生" to "Issho",
        "荒牧" to "Aramaki",
        "龙" to "Dragon",
        "卡普" to "Garp",
        "雷利" to "Rayleigh",
        "奇犽" to "Killua",
        "小杰" to "Gon",
        "酷拉皮卡" to "Kurapika",
        "雷欧力" to "Leorio",
        "西索" to "Hisoka",
        "库洛洛" to "Chrollo",
        "炭治郎" to "Tanjiro",
        "祢豆子" to "Nezuko",
        "善逸" to "Zenitsu",
        "伊之助" to "Inosuke",
        "义勇" to "Giyū",
        "忍" to "Shinobu",
        "杏寿郎" to "Kyōjurō",
        "天元" to "Tengen",
        "无一郎" to "Muichirō",
        "蜜璃" to "Mitsuri",
        "小芭内" to "Obanai",
        "实弥" to "Sanemi",
        "行冥" to "Gyōmei",
        "无惨" to "Muzan",
        "猗窝座" to "Akaza",
        "童磨" to "Dōma",
        "黑死牟" to "Kokushibō",
        "宿傩" to "Sukuna",
        "悠仁" to "Yūji",
        "惠" to "Megumi",
        "野蔷薇" to "Nobara",
        "忧太" to "Yūta",
        "真希" to "Maki",
        "棘" to "Toge",
        "建人" to "Kento",
        "杰" to "Suguru",
        "真人" to "Mahito",
        "鹿丸" to "Shikamaru",
        "丁次" to "Chōji",
        "井野" to "Ino",
        "牙" to "Kiba",
        "志乃" to "Shino",
        "宁次" to "Neji",
        "天天" to "Tenten",
        "小李" to "Rock Lee",
        "勘九郎" to "Kankurō",
        "手鞠" to "Temari",
        "我爱罗" to "Gaara",
        "蝎" to "Sasori",
    )

    // --- KOREAN SURNAMES (44+ Hanja surnames) ---
    private val KR_HANJA_SURNAMES = mapOf(
        "金" to "Kim",
        "朴" to "Park",
        "李" to "Lee",
        "崔" to "Choi",
        "郑" to "Jung",
        "姜" to "Kang",
        "赵" to "Cho",
        "尹" to "Yoon",
        "张" to "Jang",
        "林" to "Lim",
        "吴" to "Oh",
        "韩" to "Han",
        "申" to "Shin",
        "徐" to "Seo",
        "权" to "Kwon",
        "黄" to "Hwang",
        "安" to "Ahn",
        "宋" to "Song",
        "柳" to "Ryu",
        "洪" to "Hong",
        "全" to "Jeon",
        "高" to "Ko",
        "文" to "Moon",
        "孙" to "Sohn",
        "梁" to "Yang",
        "裴" to "Bae",
        "白" to "Baek",
        "许" to "Heo",
        "刘" to "Yoo",
        "南" to "Nam",
        "沈" to "Sim",
        "卢" to "Noh",
        "丁" to "Jeong",
        "河" to "Ha",
        "郭" to "Kwak",
        "成" to "Sung",
        "车" to "Cha",
        "具" to "Koo",
        "禹" to "Woo",
        "朱" to "Joo",
        "罗" to "Na",
        "任" to "Im",
        "严" to "Uhm",
    )

    // --- KOREAN GIVEN NAME HANJA SYLLABLES ---
    private val KR_GIVEN_NAME_HANJA = mapOf(
        "铉" to "Hyun", "贤" to "Hyun", "显" to "Hyun", "泫" to "Hyun", "炫" to "Hyun",
        "振" to "Jin", "真" to "Jin", "镇" to "Jin", "津" to "Jin", "珍" to "Jin",
        "宇" to "Woo", "佑" to "Woo", "羽" to "Woo", "优" to "Woo",
        "泰" to "Tae", "太" to "Tae",
        "亨" to "Hyung", "兄" to "Hyung",
        "俊" to "Jun", "准" to "Jun", "竣" to "Jun",
        "赫" to "Hyuk",
        "敏" to "Min", "旻" to "Min", "民" to "Min",
        "志" to "Ji", "智" to "Ji", "知" to "Ji",
        "勋" to "Hoon", "训" to "Hoon",
        "秀" to "Su",
        "洙" to "Soo", "修" to "Soo",
        "然" to "Yeon", "延" to "Yeon", "妍" to "Yeon",
        "浩" to "Ho", "镐" to "Ho",
        "锡" to "Seok", "硕" to "Seok",
        "荣" to "Young", "永" to "Young",
        "基" to "Ki",
        "范" to "Bum",
        "灿" to "Chan", "璨" to "Chan",
        "烈" to "Yeol",
        "伯" to "Baek",
        "钟" to "Jong", "宗" to "Jong",
        "仁" to "In",
        "东" to "Dong",
        "海" to "Hae",
        "源" to "Won", "元" to "Won",
        "圭" to "Kyu", "奎" to "Kyu",
        "道" to "Do", "度" to "Do",
        "在" to "Jae", "载" to "Jae", "宰" to "Jae",
        "成" to "Sung", "承" to "Seung", "胜" to "Seung",
        "廷" to "Jung", "定" to "Jung", "正" to "Jung", "政" to "Jung",
        "恩" to "Eun", "银" to "Eun",
        "熙" to "Hee", "喜" to "Hee", "希" to "Hee",
        "彬" to "Bin", "斌" to "Bin",
        "娜" to "Na",
        "珠" to "Joo", "周" to "Joo",
        "雅" to "Ah", "娥" to "Ah",
        "荷" to "Ha", "夏" to "Ha",
    )

    // --- REVERSE XINHUA KNOWN WESTERN / FANTASY NAMES ---
    private val WESTERN_EXACT_NAMES = mapOf(
        "克莱恩" to "Klein",
        "莫雷蒂" to "Moretti",
        "梅杰夫" to "Medvedev",
        "瓦尔斯特拉" to "Valstra",
        "夏洛克" to "Sherlock",
        "福尔摩斯" to "Holmes",
        "华生" to "Watson",
        "亚当" to "Adam",
        "斯密" to "Smith",
        "奥黛丽" to "Audrey",
        "霍尔" to "Hall",
        "阿尔杰" to "Alger",
        "威尔逊" to "Wilson",
        "戴里克" to "Derrick",
        "伯格" to "Berg",
        "嘉德丽雅" to "Cattelya",
        "伦纳德" to "Leonard",
        "米切尔" to "Mitchell",
        "埃姆林" to "Emlyn",
        "怀特" to "White",
        "佛尔思" to "Fors",
        "沃尔" to "Wall",
        "休" to "Xio",
        "迪尔查" to "Derecha",
        "罗塞尔" to "Roselle",
        "古斯塔夫" to "Gustav",
        "安德烈" to "Andrei",
        "理查德" to "Richard",
        "爱德华" to "Edward",
        "威廉" to "William",
        "亚历山大" to "Alexander",
        "菲利普" to "Philip",
        "戴维" to "David",
        "乔治" to "George",
        "托马斯" to "Thomas",
        "查尔斯" to "Charles",
        "彼得" to "Peter",
        "亨利" to "Henry",
        "杰克" to "Jack",
        "玛丽" to "Mary",
        "伊丽莎白" to "Elizabeth",
        "维多利亚" to "Victoria",
        "凯瑟琳" to "Catherine",
        "奥古斯都" to "Augustus",
        "兰斯" to "Lance",
        "洛克" to "Locke",
        "诺亚" to "Noah",
        "罗杰斯" to "Rogers",
        "布鲁斯" to "Bruce",
        "卡尔" to "Karl",
        "韦恩" to "Wayne",
        "托尼" to "Tony",
        "斯塔克" to "Stark",
        "彼得·帕克" to "Peter Parker",
    )

    // Transliteration Syllables for General Western Reverse-Xinhua
    private val XINHUA_PHONEMES = mapOf(
        "克" to "K",
        "莱" to "lei",
        "恩" to "n",
        "莫" to "Mo",
        "雷" to "re",
        "蒂" to "ti",
        "特" to "t",
        "斯" to "s",
        "尔" to "r",
        "德" to "d",
        "亚" to "A",
        "当" to "dam",
        "密" to "mith",
        "瓦" to "Val",
        "拉" to "ra",
        "梅" to "Me",
        "杰" to "dve",
        "夫" to "dev",
        "罗" to "Ro",
        "格" to "g",
        "布" to "B",
        "鲁" to "lu",
        "安" to "An",
        "烈" to "lei",
        "卡" to "Ka",
        "理" to "Ri",
        "查" to "char",
        "爱" to "E",
        "华" to "ward",
        "威" to "Wi",
        "廉" to "lliam",
        "历" to "lex",
        "山" to "an",
        "大" to "der",
        "菲" to "Phi",
        "利" to "li",
        "普" to "p",
        "戴" to "Da",
        "维" to "vid",
        "乔" to "Geo",
        "治" to "rge",
        "托" to "Tho",
        "马" to "mas",
        "彼" to "Pe",
        "亨" to "Hen",
        "玛" to "Ma",
        "丽" to "ry",
        "伊" to "E",
        "莎" to "za",
        "白" to "beth",
        "多" to "to",
        "凯" to "Ca",
        "瑟" to "the",
        "琳" to "rine",
        "奥" to "Au",
        "古" to "gus",
        "兰" to "Lan",
        "洛" to "Lo",
        "休" to "Hu",
        "诺" to "No",
    )

    fun tryReconstruct(raw: String): ReconstructedNameResult? {
        val clean = raw.trim()
        if (clean.length < 2) return null

        // 1. Check dot-separated Western name (e.g. "克莱恩·莫雷蒂")
        if (clean.contains("·")) {
            val parts = clean.split("·").map(String::trim).filter(String::isNotBlank)
            if (parts.size in 2..4) {
                val reconstructedParts = parts.map { part ->
                    WESTERN_EXACT_NAMES[part] ?: reconstructWesternPhonemes(part) ?: part
                }
                val reconstructed = reconstructedParts.joinToString(" ")
                return ReconstructedNameResult(
                    reconstructedName = reconstructed,
                    origin = "western",
                    namingStyle = "western_latin",
                    confidence = 0.95f,
                )
            }
        }

        // 2. Check Exact Western names
        WESTERN_EXACT_NAMES[clean]?.let { name ->
            return ReconstructedNameResult(
                reconstructedName = name,
                origin = "western",
                namingStyle = "western_latin",
                confidence = 0.95f,
            )
        }

        // 3. Check Japanese Names:
        // Case A: Full match in given names (e.g. "鸣人", "卡卡西", "佐助")
        JP_GIVEN_NAMES[clean]?.let { given ->
            return ReconstructedNameResult(
                reconstructedName = given,
                origin = "japanese",
                namingStyle = "japanese_hepburn",
                confidence = 0.95f,
            )
        }

        // Case B: Japanese Surname + Given Name (e.g. "宇智波佐助", "漩涡鸣人", "旗木卡卡西")
        for ((surnameKanji, surnameRomaji) in JP_KANJI_SURNAMES) {
            if (clean.startsWith(surnameKanji) && clean.length > surnameKanji.length) {
                val remainder = clean.substring(surnameKanji.length)
                // Check if remainder is a known given name
                val givenRomaji = JP_GIVEN_NAMES[remainder]
                if (givenRomaji != null) {
                    return ReconstructedNameResult(
                        reconstructedName = "$surnameRomaji $givenRomaji",
                        origin = "japanese",
                        namingStyle = "japanese_hepburn",
                        confidence = 0.98f,
                    )
                }
                // Check if remainder is another kanji given name or suffix
                if (remainder.length in 1..3) {
                    val fallbackGiven = JP_GIVEN_NAMES[remainder]
                    if (fallbackGiven != null) {
                        return ReconstructedNameResult(
                            reconstructedName = "$surnameRomaji $fallbackGiven",
                            origin = "japanese",
                            namingStyle = "japanese_hepburn",
                            confidence = 0.95f,
                        )
                    }
                }
            }
        }

        // 4. Check Korean Names:
        // Korean names typically consist of 1 Hanja Surname + 1 Hanja Given (2 chars, e.g. "金铉")
        // or 1 Hanja Surname + 2 Hanja Given (3 chars, e.g. "成振宇", "金泰亨")
        if (clean.length == 2) {
            val surname = clean.substring(0, 1)
            val given = clean.substring(1, 2)
            val surnameRomaji = KR_HANJA_SURNAMES[surname]
            val givenRomaji = KR_GIVEN_NAME_HANJA[given]
            if (surnameRomaji != null && givenRomaji != null) {
                return ReconstructedNameResult(
                    reconstructedName = "$surnameRomaji $givenRomaji",
                    origin = "korean",
                    namingStyle = "korean_revised",
                    confidence = 0.92f,
                )
            }
        } else if (clean.length == 3) {
            val surname = clean.substring(0, 1)
            val given1 = clean.substring(1, 2)
            val given2 = clean.substring(2, 3)
            val surnameRomaji = KR_HANJA_SURNAMES[surname]
            val given1Romaji = KR_GIVEN_NAME_HANJA[given1]
            val given2Romaji = KR_GIVEN_NAME_HANJA[given2]
            if (surnameRomaji != null && given1Romaji != null && given2Romaji != null) {
                return ReconstructedNameResult(
                    reconstructedName = "$surnameRomaji $given1Romaji-$given2Romaji",
                    origin = "korean",
                    namingStyle = "korean_revised",
                    confidence = 0.94f,
                )
            }
        }

        // 5. Check general Western phonemes (3+ matching Xinhua characters, e.g. "瓦尔斯特拉" -> Valstra)
        if (clean.length in 3..7) {
            val western = reconstructWesternPhonemes(clean)
            if (western != null) {
                return ReconstructedNameResult(
                    reconstructedName = western,
                    origin = "western",
                    namingStyle = "western_latin",
                    confidence = 0.85f,
                )
            }
        }

        return null
    }

    private fun reconstructWesternPhonemes(raw: String): String? {
        val syllables = mutableListOf<String>()
        var matchedCount = 0
        for (i in raw.indices) {
            val ch = raw.substring(i, i + 1)
            val phoneme = XINHUA_PHONEMES[ch]
            if (phoneme != null) {
                syllables.add(phoneme)
                matchedCount++
            } else {
                return null
            }
        }
        if (matchedCount < 3 || matchedCount != raw.length) return null

        val combined = syllables.joinToString("")
        return combined.replaceFirstChar { it.uppercase() }
    }
}
