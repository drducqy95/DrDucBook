package io.legado.app.domain.game.east.model

/**
 * Danh mục 50 Chủng Tộc Yêu Tu phổ biến với Thiên Phú Thần Thông bẩm sinh
 */
object MonsterRaceCatalog {

    val all50Races: List<MonsterRace> = listOf(
        // === 1. Mãnh Thú Sơn Lâm (10 tộc) ===
        MonsterRace(
            id = "RACE_XICH_VIEM_HO",
            name = "Xích Viêm Hổ",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_HO_KHIEU", "Hổ Khiếu Sơn Hà", "Gầm vang làm giảm 25% công kích của kẻ địch, đòn đánh kế tiếp thiêu đốt hỏa diễm.", combatDamageBonusPercent = 0.25f),
            defaultLifespan = 160,
            description = "Mãnh hổ toàn thân bốc cháy xích hỏa, chúa tể sơn lâm."
        ),
        MonsterRace(
            id = "RACE_U_MINH_LANG",
            name = "U Minh Lang",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_NGUYET_ANH", "Nguyệt Ảnh Quỷ Độn", "Ẩn mình trong bóng tối, tăng 35% né tránh và sát thương chí mạng.", speedBonusPercent = 0.35f),
            defaultLifespan = 130,
            description = "Sói bóng đêm ngao du dưới ánh trăng u tối."
        ),
        MonsterRace(
            id = "RACE_KIM_CANG_HUNG",
            name = "Kim Cang Bạo Hùng",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_BAT_HOAI_LUC", "Bất Hoại Thần Lực", "Giảm 30% sát thương gánh chịu, tăng 40% sức mạnh khi máu thấp.", defenseBonusPercent = 0.30f),
            defaultLifespan = 220,
            description = "Gấu khổng lồ mình đồng da sắt, sức mạnh bạt núi ngăn sông."
        ),
        MonsterRace(
            id = "RACE_CUU_MENH_MIEU",
            name = "Cửu Mệnh Linh Miêu",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_CUU_MENH", "Chân Linh Cửu Mệnh", "Có 1 cơ hội miễn tử và hồi sinh 50% sinh mệnh khi tử trận.", extraReviveLife = true),
            defaultLifespan = 180,
            description = "Linh miêu chín đuôi huyền bí, thần thông nghịch chuyển tử sinh."
        ),
        MonsterRace(
            id = "RACE_LUC_NHI_HAU",
            name = "Lục Nhĩ Linh Hầu",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_LANG_NGHE", "Lắng Nghe Vạn Vật", "Cảm ứng thiên địa vạn dặm, dễ dàng phát hiện bí cảnh và kỳ ngộ xa xôi."),
            defaultLifespan = 200,
            description = "Khỉ sáu tai nghe thấu âm dương thiện ác chư thiên."
        ),
        MonsterRace(
            id = "RACE_CUU_VI_HO",
            name = "Cửu Vĩ Yêu Hồ",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_MI_HOAC", "Huyễn Mộng Mị Hoặc", "Mị hoặc tinh thần khiến kẻ địch hỗn loạn, tự hao tổn chân nguyên.", combatDamageBonusPercent = 0.20f),
            defaultLifespan = 250,
            description = "Hồ ly chín đuôi mị lực khuynh đảo tam giới."
        ),
        MonsterRace(
            id = "RACE_BICH_NHAN_THU",
            name = "Bích Nhãn Kim Tình Thú",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_PHA_VONG_NHAN", "Phá Vọng Thần Đồng", "Mắt thần nhìn thấu ảo ảnh, bỏ qua 40% phòng ngự hộ thể đối phương."),
            defaultLifespan = 280,
            description = "Thần thú mắt ngọc tròng vàng cưỡi mây đạp gió."
        ),
        MonsterRace(
            id = "RACE_THAO_THIET_THU",
            name = "Thao Thiết Cự Thú",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_THON_THIEN", "Thôn Thiên Phệ Địa", "Hấp thu 20% sát thương gây ra chuyển hóa thành sinh mệnh và thể lực."),
            defaultLifespan = 350,
            description = "Dị thú tham ăn ngút trời, nuốt cả tinh hoa trời đất."
        ),
        MonsterRace(
            id = "RACE_THIET_BOI_LANG",
            name = "Thiết Bối Thương Lang",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_BAY_DAN", "Bầy Đàn Chiến Ý", "Càng chiến đấu lâu sát thương càng tăng vọt theo từng hiệp.", combatDamageBonusPercent = 0.15f),
            defaultLifespan = 120,
            description = "Sói xám lưng thép đàn kết săn đuổi con mồi."
        ),
        MonsterRace(
            id = "RACE_TAM_MAI_LOC",
            name = "Đạp Tuyết Tầm Mai Lộc",
            category = MonsterCategory.BEAST,
            talent = InnateTalent("TALENT_TUYET_BO", "Tuyết Bộ Vô Ngân", "Tốc độ lữ hành tăng 50%, giảm tiêu hao thể lực trên đường tuyết sương.", speedBonusPercent = 0.50f),
            defaultLifespan = 150,
            description = "Nai tuyết thanh nhã đạp hoa tuyết không vương dấu vết."
        ),

        // === 2. Phi Cầm Không Trung (10 tộc) ===
        MonsterRace(
            id = "RACE_KIM_SI_BANG",
            name = "Kim Sí Đại Bằng",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_CUU_VAN_DAM", "Bằng Trình Cửu Vạn Dặm", "Tốc độ bộc phát thần tốc, đòn đầu luôn đánh trước và né tránh 1 đòn.", speedBonusPercent = 0.60f),
            defaultLifespan = 400,
            description = "Đại bàng cánh vàng sải cánh che khuất mặt trời."
        ),
        MonsterRace(
            id = "RACE_HUYEN_HAC",
            name = "Cửu Thiên Huyền Hạc",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_THANH_PHONG", "Thanh Phong Tẩy Tủy", "Hạc tiên tự chữa lành tàn thương, thọ nguyên cơ sở tăng 50 năm.", lifespanYearsBonus = 50),
            defaultLifespan = 300,
            description = "Tiên hạc chín tầng mây mang điềm lành và trường thọ."
        ),
        MonsterRace(
            id = "RACE_HUYET_DIEU",
            name = "Huyết Nhãn Ma Điêu",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_TOA_DINH_NHAN", "Tỏa Định Nhãn Cương", "Khóa chặt mục tiêu từ trên cao, tăng 40% sát thương chí mạng.", combatDamageBonusPercent = 0.40f),
            defaultLifespan = 170,
            description = "Chim điêu mắt đỏ rực săn mồi tàn bạo trên không."
        ),
        MonsterRace(
            id = "RACE_BICH_KHONG_DIEU",
            name = "Bích Không Thanh Điểu",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_PHONG_TUC", "Phong Tức Tầm Đạo", "Cảm nhận luồng gió, tăng tỷ lệ gặp phong linh bảo thảo."),
            defaultLifespan = 140,
            description = "Thanh điểu sứ giả mang tin tức ngàn dặm."
        ),
        MonsterRace(
            id = "RACE_HAC_DIEM_QUA",
            name = "Hắc Diễm Quạ Đen",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_MINH_HOA_HO", "Minh Hỏa Hộ Thể", "Phản phệ 20% sát thương hắc hỏa thiêu đốt chân nguyên kẻ địch.", defenseBonusPercent = 0.20f),
            defaultLifespan = 190,
            description = "Quạ đen lửa ma quái bay quanh chốn chiến trường mộ địa."
        ),
        MonsterRace(
            id = "RACE_LOI_DINH_DIEU",
            name = "Lôi Đình Thần Điểu",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_THIEN_LOI", "Thiên Lôi Dẫn Thể", "Công kích mang theo sấm sét làm tê liệt đối thủ.", combatDamageBonusPercent = 0.35f),
            defaultLifespan = 260,
            description = "Thần điểu sinh ra từ lôi vân sấm chớp cuồn cuộn."
        ),
        MonsterRace(
            id = "RACE_U_HON_OANH",
            name = "U Hồn Dạ Oanh",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_NHIEP_PHACH_AM", "Nhiếp Phách Âm Ba", "Tiếng hót thê lương xuyên thấu thần thức đánh thẳng tâm hồn."),
            defaultLifespan = 130,
            description = "Dạ oanh cất tiếng hót trong đêm vắng câu hồn đoạt phách."
        ),
        MonsterRace(
            id = "RACE_BANG_TINH_TUOC",
            name = "Băng Tinh Khổng Tước",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_KHONG_TUOC_BINH", "Khổng Tước Khai Bình", "Xòe đuôi băng tinh đóng băng kẻ địch, giảm 40% tốc độ đối thủ."),
            defaultLifespan = 280,
            description = "Khổng tước lộng lẫy bằng băng tinh vạn năm ngưng tụ."
        ),
        MonsterRace(
            id = "RACE_THANH_LOAN",
            name = "Thanh Loan Cổ Điểu",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_CHAN_HOA_NIET", "Chân Hỏa Niết Bàn", "Mang huyết mạch Phượng Hoàng, tăng 30% sinh mệnh tối đa.", extraReviveLife = true),
            defaultLifespan = 500,
            description = "Linh điểu thần thánh hậu duệ của Phượng Hoàng bất tử."
        ),
        MonsterRace(
            id = "RACE_LIEP_PHONG_DIEU",
            name = "Liệp Phong Thứ Điểu",
            category = MonsterCategory.BIRD,
            talent = InnateTalent("TALENT_PHONG_NHAN", "Phong Nhận Xuyên Vân", "Bắn ra ngàn lông vũ bén như phi kiếm xuyên giáp.", combatDamageBonusPercent = 0.25f),
            defaultLifespan = 110,
            description = "Chim săn gió với bộ lông sắc bén như phi tiêu sắt."
        ),

        // === 3. Lân Giáp Thủy Tộc (10 tộc) ===
        MonsterRace(
            id = "RACE_THAI_CO_MANG",
            name = "Thái Cổ Mãng Xà",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_CU_MANG_TRIEN", "Cự Mãng Triền Thân", "Siết chặt nghiền nát kinh mạch đối phương, cấm đối thủ đào thoát."),
            defaultLifespan = 300,
            description = "Trăn khổng lồ từ thời thái cổ mình dài trăm trượng."
        ),
        MonsterRace(
            id = "RACE_BANG_PHACH_XA",
            name = "Băng Phách Độc Xà",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_HAN_BANG_DOC", "Hàn Băng Xuyên Tâm Độc", "Nọc độc đóng băng huyết mạch làm tê liệt kẻ địch."),
            defaultLifespan = 220,
            description = "Rắn độc ngâm mình dưới đầm lầy băng hàn vạn trượng."
        ),
        MonsterRace(
            id = "RACE_HUYEN_QUY",
            name = "Hắc Thủy Huyền Quy",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_QUY_GIAP", "Quy Giáp Huyền Thuẫn", "Phòng ngự cơ sở tăng 150%, miễn nhiễm hoàn toàn đòn bạo kích.", defenseBonusPercent = 1.50f),
            defaultLifespan = 1000,
            description = "Rùa đen mai đá cõng cả hòn đảo nhỏ trên lưng."
        ),
        MonsterRace(
            id = "RACE_BICH_LAN_GIAO",
            name = "Bích Lân Giao Long",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_CHAN_LONG_UY", "Chân Long Uy Áp", "Uy áp loài rồng làm giảm 20% toàn bộ chỉ số của yêu thú cấp thấp."),
            defaultLifespan = 600,
            description = "Giao long vảy xanh ngự trị đầm sâu chờ ngày hóa rồng."
        ),
        MonsterRace(
            id = "RACE_CU_NGAC",
            name = "Cự Ngạc Đầm Lầy",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_TU_VONG_XOAY", "Tử Vong Xoay Tròn", "Cắn xé gây hiệu ứng chảy máu liên tục qua nhiều hiệp."),
            defaultLifespan = 250,
            description = "Cá sấu khổng lồ ngụy trang khúc gỗ mục trong đầm lầy tử thần."
        ),
        MonsterRace(
            id = "RACE_THON_THIEN_THIEM",
            name = "Thôn Thiên Thiềm Thừ",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_THIEM_THO_BAO", "Kim Thiềm Thổ Bảo", "Tăng 50% số linh thạch và bảo vật thu được sau trận chiến."),
            defaultLifespan = 320,
            description = "Cóc vàng ba chân nhả ra linh thạch bảo khí thịnh vượng."
        ),
        MonsterRace(
            id = "RACE_U_MINH_KINH",
            name = "U Minh Cự Kình",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_HAI_KHIEU_KINH", "Hải Khiếu Kình Thôn", "Dung tích chân nguyên và đan điền gấp đôi các tộc khác."),
            defaultLifespan = 800,
            description = "Cá voi bóng đêm bơi lội dưới lòng biển sâu tăm tối."
        ),
        MonsterRace(
            id = "RACE_XICH_LAN_LY",
            name = "Xích Lân Hỏa Lý",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_VU_MON_HOA", "Vũ Môn Hóa Long", "Có 35% tỷ lệ đột biến huyết mạch hóa rồng khi đột phá cảnh giới."),
            defaultLifespan = 180,
            description = "Cá chép lửa vảy đỏ kiên trì vượt sóng thác tìm đạo."
        ),
        MonsterRace(
            id = "RACE_DA_XOA_NGU",
            name = "Thâm Hải Dạ Xoa Ngư",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_U_AM_LIET", "U Ám Liệt Hồn", "Tấn công bất ngờ từ vùng nước sâu tăng 60% uy lực đòn đầu tiên."),
            defaultLifespan = 160,
            description = "Cá dạ xoa biển sâu răng nhọn như kiếm cắn xé linh hồn."
        ),
        MonsterRace(
            id = "RACE_KIM_LAN_QUY",
            name = "Kim Lân Thần Quy",
            category = MonsterCategory.AQUATIC,
            talent = InnateTalent("TALENT_THO_DU_THIEN", "Thọ Dữ Thiên Tề", "Thọ nguyên cơ sở gấp 3 lần bình thường.", lifespanYearsBonus = 300),
            defaultLifespan = 1500,
            description = "Thần quy vảy vàng bơi lội từ thuở sơ khai thiên địa."
        ),

        // === 4. Côn Trùng Dị Chủng (10 tộc) ===
        MonsterRace(
            id = "RACE_NHAN_DIEN_CHU",
            name = "Nhân Diện Ma Chu",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_HU_THUC_VONG", "Hủ Thực Chu Võng", "Giăng tơ nhện độc mặt người làm giảm tốc độ và bào mòn hộ thể."),
            defaultLifespan = 140,
            description = "Nhện độc mang khuôn mặt người rợn gáy trong hốc đá."
        ),
        MonsterRace(
            id = "RACE_CUU_KHUC_HAT",
            name = "Cửu Khúc Độc Hạt",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_CAU_HON_HAT", "Thiên Hạt Câu Hồn", "Độc đuôi bò cạp đâm xuyên qua mọi tấm chắn bảo hộ."),
            defaultLifespan = 150,
            description = "Bò cạp sa mạc chín khúc mang độc tố tuyệt mạng."
        ),
        MonsterRace(
            id = "RACE_PHE_HON_NGHI",
            name = "Phệ Hồn Huyết Nghĩ",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_VAN_KIEN_PHE", "Vạn Kiến Phệ Cốt", "Tấn công liên hoàn nhiều đợt gặm nhấm sinh cơ địch."),
            defaultLifespan = 80,
            description = "Kiến lửa hút máu ăn sạch mọi thứ trên đường bò qua."
        ),
        MonsterRace(
            id = "RACE_KIM_TAM_CO",
            name = "Kim Tằm Độc Cổ",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_CO_THAN_BAT", "Cổ Thân Bất Diệt", "Thân tằm vàng óng trơn nhẵn, giảm 50% sát thương diện rộng.", defenseBonusPercent = 0.50f),
            defaultLifespan = 300,
            description = "Cổ trùng chí bảo thân vàng bất hoại vạn độc bất xâm."
        ),
        MonsterRace(
            id = "RACE_PHONG_VUONG",
            name = "Lục Dực Phong Vương",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_BAO_PHONG_CHAM", "Bạo Phong Châm", "Phóng châm độc bạo kích cực cao, chạy trốn thần tốc.", speedBonusPercent = 0.40f),
            defaultLifespan = 110,
            description = "Ong chúa sáu cánh thống lĩnh vạn đàn độc phong."
        ),
        MonsterRace(
            id = "RACE_BACH_TUC_NGO",
            name = "Bách Túc Cự Ngô",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_THIEN_TUC_HANH", "Thiên Túc Hành Không", "Trăm chân bò trên vách đá dựng đứng không tiêu hao thể lực."),
            defaultLifespan = 200,
            description = "Rết khổng lồ trăm chân lướt gió phun khí độc hại người."
        ),
        MonsterRace(
            id = "RACE_BANG_TAM",
            name = "Thiên Sơn Băng Tàm",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_BANG_TI_HO", "Băng Ti Hộ Mệnh", "Nhả tơ băng đóng băng tự bảo vệ bản thân khi hấp hối.", defenseBonusPercent = 0.40f),
            defaultLifespan = 250,
            description = "Tằm băng trên đỉnh núi tuyết nhả tơ cực hàn đắt hơn vàng."
        ),
        MonsterRace(
            id = "RACE_HUYEN_DIEP",
            name = "Huyễn Mộng Điệp",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_PHAN_DIEP_ME", "Phấn Điệp Mê Hồn", "Phấn bướm tạo ảo giác làm đối phương đánh trượt."),
            defaultLifespan = 90,
            description = "Bướm mộng sặc sỡ bay lượn đưa người vào giấc mộng say."
        ),
        MonsterRace(
            id = "RACE_THIET_GIAP_TRUNG",
            name = "Thiết Giáp Trùng",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_CUONG_GIAP_PHAN", "Cương Giáp Phản Chấn", "Vỏ cứng như giáp phản lại 25% sát thương cận chiến."),
            defaultLifespan = 160,
            description = "Bọ cánh cứng bọc thép lao đầu húc đổ đại thụ."
        ),
        MonsterRace(
            id = "RACE_TAM_BAO_THU",
            name = "Tầm Bảo Thử (Chuột Tầm Bảo)",
            category = MonsterCategory.INSECT,
            talent = InnateTalent("TALENT_KHUU_GIAC_LINH", "Khứu Giác Linh Vật", "Tự động phát hiện dược liệu và linh thạch ẩn giấu trong 2 cứ điểm."),
            defaultLifespan = 100,
            description = "Chuột tiên mũi thính đào bới kho báu thiên hạ."
        ),

        // === 5. Thảo Mộc Cổ Mộc (10 tộc) - Không trần thọ nguyên ===
        MonsterRace(
            id = "RACE_VAN_NIEN_TONG",
            name = "Vạn Niên Cổ Tùng",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_TONG_CHAM", "Tùng Châm Vạn Tiễn", "Phóng ngàn vạn kim tùng hộ thể đẩy lùi kẻ xâm phạm.", defenseBonusPercent = 0.60f),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cổ tùng ngàn năm cắm rễ vào vách đá cheo leo nghênh phong đón bão."
        ),
        MonsterRace(
            id = "RACE_U_HON_LIEU",
            name = "U Hồn Liễu Thụ",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_VAN_CHI_PHUOC", "Vạn Chi Phược Hồn", "Cành liễu rủ xuống trói chặt hồn phách kẻ xâm lăng."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cây liễu ma quái bên bờ vong xuyên rủ cành trắng như sương."
        ),
        MonsterRace(
            id = "RACE_HUYET_DANG",
            name = "Huyết Sắc Ma Đằng",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_HUYET_DANG_HAP", "Huyết Đằng Hấp Tinh", "Dây leo hút cạn máu thịt nuôi dưỡng gốc rễ khi có kẻ dẫm lên."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Dây gai máu đỏ quấn quanh cổ thụ chực chờ săn mồi."
        ),
        MonsterRace(
            id = "RACE_CUU_DIEP_KIEM_THAO",
            name = "Cửu Diệp Kiếm Thảo",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_NHAT_THAO_TRAM", "Nhất Thảo Trảm Tinh Thần", "Một ngọn cỏ chém rách nhật nguyệt, bẩm sinh mang theo Kiếm Ý tuyệt đỉnh!", combatDamageBonusPercent = 0.70f),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cỏ chín lá sinh ra từ kiếm khí thái cổ, trảm thiên trảm địa."
        ),
        MonsterRace(
            id = "RACE_BICH_NGOC_TRUC",
            name = "Bích Ngọc Trúc",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_TIET_THAO_BAT", "Tiết Thao Bất Khuất", "Kháng hoàn toàn khống chế tinh thần và tâm ma xâm nhập."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Trúc xanh ngọc đốt thẳng tắp kiêu hãnh giữa gió ngàn."
        ),
        MonsterRace(
            id = "RACE_THAT_THAI_LINH_CHI",
            name = "Thất Thải Huyết Linh Chi",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_KHOI_TU_SINH", "Khởi Tử Hồi Sinh", "Tiết ra linh dịch tự hồi 10% HP tối đa sau mỗi hiệp đấu pháp."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Linh chi bảy sắc mọc trên vách đá linh mạch hấp thu tinh hoa ngàn năm."
        ),
        MonsterRace(
            id = "RACE_NGO_DAO_TRA",
            name = "Ngộ Đạo Cổ Trà Thụ",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_THIEN_DIA_DON", "Thiên Địa Đốn Ngộ", "Tăng +30 điểm Ngộ Tính bẩm sinh, học thần thông nhanh gấp đôi."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cây trà cổ thụ uống sương sớm ngộ đạo lý đất trời."
        ),
        MonsterRace(
            id = "RACE_THUC_NHAN_HOA",
            name = "Thao Thiên Thực Nhân Hoa",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_CU_KHAU_HOA", "Cự Khẩu Hóa Cốt", "Nuốt chửng con mồi nhỏ hơn, hòa tan thành mộc linh dịch."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Đóa hoa khổng lồ sặc sỡ mở miệng nuốt cả dã thú phàm nhân."
        ),
        MonsterRace(
            id = "RACE_THAI_CO_BO_DE",
            name = "Thái Cổ Bồ Đề Thụ",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_BO_DE_QUANG", "Bồ Đề Phật Quang", "Tỏa ra phật quang thanh tẩy tà khí, tăng mạnh công đức chuyển sinh."),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cây bồ đề thái cổ nơi các vị cổ phật tọa thiền đắc đạo."
        ),
        MonsterRace(
            id = "RACE_HOA_HINH_TIEN_DAO",
            name = "Hóa Hình Tiên Đào",
            category = MonsterCategory.FLORA,
            talent = InnateTalent("TALENT_TIEN_DAO_DUYEN", "Tiên Đào Duyên Thọ", "Mỗi 100 năm ngưng tụ 1 quả đào tiên tăng thọ cho bản thân và đồng đạo.", lifespanYearsBonus = 200),
            isPlant = true,
            defaultLifespan = -1,
            description = "Cây đào tiên nở hoa kết quả ngàn năm trong vườn đào Tây Vương Mẫu."
        )
    )

    fun getPlantRaces(): List<MonsterRace> = all50Races.filter { it.isPlant }
    fun getBeastRaces(): List<MonsterRace> = all50Races.filter { !it.isPlant }
}
