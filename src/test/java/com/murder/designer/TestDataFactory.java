package com.murder.designer;

import com.murder.designer.model.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 测试数据工厂：为单元测试提供"良好剧本"与"注入反例"两种数据。
 * <p>
 * 所有数据均程序化构造，不依赖大模型 API，可在 CI 中离线运行。
 * </p>
 */
public final class TestDataFactory {

    private TestDataFactory() {
    }

    // ═══════════════════════════════════════════════════════════════
    // 基础角色
    // ═══════════════════════════════════════════════════════════════

    /** 构建一个"良好"的五人角色列表（受害者、凶手、三位嫌疑人，均有关系连线） */
    public static List<GameCharacter> wellFormedCharacters() {
        return List.of(
            character("C1", "李明", 35, "男", "董事长", "西装革履", "精明强势", "白手起家的商业大亨",
                "隐藏财务造假证据",
                List.of(new Relation("王芳", "夫妻", "感情不睦"), new Relation("张伟", "雇佣", "得力助手")),
                RoleType.VICTIM),
            character("C2", "王芳", 32, "女", "全职太太", "贵妇打扮", "表面温柔", "婚后被冷落多年",
                "试图转移丈夫资产",
                List.of(new Relation("李明", "夫妻", "感情不睦"), new Relation("赵雪", "闺蜜", "密谋同伙")),
                RoleType.MURDERER),
            character("C3", "张伟", 38, "男", "总经理", "精明干练", "忠诚但有心计", "退伍军人转行商界",
                "发现了李明的财务问题",
                List.of(new Relation("李明", "雇佣", "上下级"), new Relation("刘洋", "同僚", "竞争关系")),
                RoleType.NORMAL),
            character("C4", "赵雪", 28, "女", "秘书", "年轻貌美", "心机深藏", "农村出身努力向上",
                "掌握了王芳的秘密",
                List.of(new Relation("王芳", "闺蜜", "各怀鬼胎"), new Relation("刘洋", "暧昧", "感情纠葛")),
                RoleType.NORMAL),
            character("C5", "刘洋", 30, "男", "财务总监", "书生气质", "正直但懦弱", "海归会计精英",
                "发现了公司账目异常",
                List.of(new Relation("张伟", "同僚", "竞争关系"), new Relation("赵雪", "暧昧", "感情纠葛")),
                RoleType.NORMAL)
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // 时间线
    // ═══════════════════════════════════════════════════════════════

    /** 良好排序的时间线（时间递增，无共现矛盾） */
    public static List<TimelineEvent> wellOrderedTimeline() {
        return List.of(
            timelineEvent("08:00", "李明到达办公室", List.of("李明", "张伟")),
            timelineEvent("09:30", "王芳外出购物", List.of("王芳")),
            timelineEvent("11:00", "赵雪整理文件", List.of("赵雪")),
            timelineEvent("12:00", "公司午间会议", List.of("李明", "张伟", "刘洋")),
            timelineEvent("14:30", "李明被发现死亡", List.of("王芳", "赵雪")),
            timelineEvent("15:00", "警察到达", List.of("张伟", "刘洋", "王芳", "赵雪"))
        );
    }

    /** 时间倒序的反例时间线（10:00 → 09:00 → 08:00） */
    public static List<TimelineEvent> reversedOrderTimeline() {
        return List.of(
            timelineEvent("10:00", "李明被发现死亡", List.of("王芳")),
            timelineEvent("09:00", "李明到达办公室", List.of("李明", "张伟")),
            timelineEvent("08:00", "王芳离家", List.of("王芳"))
        );
    }

    /** 同一时间同一角色出现在两个事件中（物理上不可能） */
    public static List<TimelineEvent> cooccurrenceConflictTimeline() {
        return List.of(
            timelineEvent("09:00", "李明在办公室开会", List.of("李明", "张伟")),
            timelineEvent("09:00", "李明在咖啡厅见客户", List.of("李明", "赵雪"))
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // 线索卡
    // ═══════════════════════════════════════════════════════════════

    /** 正常线索卡（多样且有关联角色） */
    public static List<ClueCard> distinctClues() {
        return List.of(
            clueCard("K1", 1, ClueType.PHYSICAL, "办公室", "带有氰化物的咖啡杯", true, "李明",
                "毒物检测报告显示杯中有氰化物残留"),
            clueCard("K2", 1, ClueType.PHYSICAL, "卧室", "撕碎的合影照片", false, "王芳",
                "照片背面写着'永不再见'"),
            clueCard("K3", 2, ClueType.WITNESS, "前台", "张伟声称案发前见过王芳", true, "张伟",
                "张伟语气紧张，言辞闪烁"),
            clueCard("K4", 2, ClueType.PHYSICAL, "财务室", "被撕毁的财务报表", false, "刘洋",
                "报表中有一笔巨额不明转账"),
            clueCard("K5", 3, ClueType.WITNESS, "咖啡厅", "服务员看到赵雪与王芳争吵", true, "赵雪",
                "争吵内容涉及一笔借款"),
            clueCard("K6", 3, ClueType.PHYSICAL, "停车场", "行车记录仪的录像", false, "王芳",
                "显示案发前王芳的车辆在写字楼附近徘徊")
        );
    }

    /** 高度相似（冗余）的线索对（K1 与 K2 几乎逐字相同，K3 无关） */
    public static List<ClueCard> redundantClues() {
        return List.of(
            clueCard("K1", 1, ClueType.PHYSICAL, "办公室", "咖啡杯中有氰化物毒药残留毒物检测显示中毒身亡", true, "李明",
                "毒杯残留检测"),
            clueCard("K2", 1, ClueType.PHYSICAL, "会议室", "咖啡杯中有氰化物毒药残留毒物检测显示中毒身亡", true, "李明",
                "毒杯检测残留"),
            clueCard("K3", 2, ClueType.PHYSICAL, "卧室", "撕碎的合影照片背面写着永不再见四个字", false, "王芳",
                "照片合影撕碎再见")
        );
    }

    /** 孤立线索（线索卡没有关联角色，且角色之间也没有边） */
    public static List<ClueCard> orphanClues() {
        return List.of(
            clueCard("K1", 1, ClueType.PHYSICAL, "办公室", "咖啡杯", true, null, "cyanide"),
            clueCard("K2", 1, ClueType.PHYSICAL, "花园", "一把刀", true, null, "knife")
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // 角色（用于动机检测）
    // ═══════════════════════════════════════════════════════════════

    /** 动机一致的角色：性格/背景/秘密与行为用词（中文 bigram）高度重叠 */
    public static List<GameCharacter> motivatedCharacters() {
        return List.of(
            character("C1", "李明", 35, "男", "董事长", "",
                "贪婪冷酷心狠手辣", "靠欺诈贿赂发家致富",
                "杀人灭口销毁贿赂证据",
                List.of(new Relation("王芳", "夫妻", "不和")),
                RoleType.VICTIM),
            character("C2", "王芳", 32, "女", "妻子", "",
                "阴鸷隐忍心怀怨恨", "被丈夫出轨背叛冷落多年",
                "下毒报复毒杀丈夫",
                List.of(new Relation("李明", "夫妻", "不和")),
                RoleType.MURDERER)
        );
    }

    /** 动机一致的时间线（中文 bigram 与角色动机重叠：欺诈/贿赂/灭口；出轨/背叛/下毒/毒杀） */
    public static List<TimelineEvent> motivatedTimeline() {
        return List.of(
            timelineEvent("08:00", "李明进行欺诈贿赂交易被人举报", List.of("李明")),
            timelineEvent("09:00", "王芳因丈夫出轨背叛在咖啡中下毒毒杀丈夫", List.of("王芳"))
        );
    }

    /** 动机一致的真相（中文 bigram 与角色动机重叠） */
    public static String motivatedTruth() {
        return "李明靠欺诈贿赂发家后因事情暴露被灭口，王芳因丈夫长期出轨背叛怀恨在心下毒毒杀丈夫报复";
    }

    /** 动机不一致的角色：性格用词与行为（中文 bigram）完全不同 */
    public static List<GameCharacter> unmotivatedCharacters() {
        return List.of(
            character("C1", "李明", 35, "男", "董事长", "",
                "慈祥正直宽容和善", "白手起家乐善好施助人",
                "筹备公司上市募股计划",
                List.of(new Relation("王芳", "夫妻", "和睦")),
                RoleType.VICTIM),
            character("C2", "王芳", 32, "女", "妻子", "",
                "温柔体贴热爱家庭", "全职太太贤惠淑德持家",
                "准备周年纪念惊喜礼物",
                List.of(new Relation("李明", "夫妻", "和睦")),
                RoleType.MURDERER)
        );
    }

    /** 动机不一致的时间线（中文 bigram 与角色性格用词无重叠） */
    public static List<TimelineEvent> unmotivatedTimeline() {
        return List.of(
            timelineEvent("08:00", "李明在办公室签署商业合同文件", List.of("李明")),
            timelineEvent("09:00", "王芳用氰化物毒杀丈夫清理现场", List.of("王芳"))
        );
    }

    /** 动机不一致的真相（中文 bigram 与角色动机用词无重叠） */
    public static String unmotivatedTruth() {
        return "王芳为谋取巨额财产用氰化物残忍毒杀丈夫李明并清理现场掩埋证据";
    }

    // ═══════════════════════════════════════════════════════════════
    // 角色（用于关系检测）
    // ═══════════════════════════════════════════════════════════════

    /** 含孤立角色（无任何关系）的角色列表 */
    public static List<GameCharacter> charactersWithIsolated() {
        return List.of(
            character("C1", "李明", 35, "男", "商人", "", "", "", "",
                List.of(new Relation("王芳", "夫妻", "")),
                RoleType.VICTIM),
            character("C2", "王芳", 32, "女", "妻子", "", "", "", "",
                List.of(new Relation("李明", "夫妻", "")),
                RoleType.MURDERER),
            character("C3", "张伟", 38, "男", "经理", "", "", "", "",
                List.of(new Relation("王芳", "雇佣", "")),
                RoleType.NORMAL),
            // 刘洋没有任何关系——孤立角色
            character("C4", "刘洋", 30, "男", "会计", "", "", "", "",
                List.of(),
                RoleType.NORMAL)
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // ScriptPackage
    // ═══════════════════════════════════════════════════════════════

    /** 构建一个"良好"的完整 ScriptPackage */
    public static ScriptPackage wellFormedPackage() {
        return buildPackage(wellFormedCharacters(), wellOrderedTimeline(), distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。", 4, 6, 3);
    }

    /** 构建一个"困难"的完整 ScriptPackage（大量角色、线索、事件） */
    public static ScriptPackage complexPackage() {
        List<GameCharacter> chars = List.of(
            character("C1", "赵老爷", 60, "男", "族长", "", "", "", "",
                List.of(new Relation("赵夫人", "夫妻", ""), new Relation("赵大", "父子", ""),
                    new Relation("赵二", "父子", ""), new Relation("周管家", "主仆", "")),
                RoleType.VICTIM),
            character("C2", "赵夫人", 55, "女", "主母", "", "", "", "",
                List.of(new Relation("赵老爷", "夫妻", ""), new Relation("赵二", "母子", ""),
                    new Relation("周管家", "暧昧", "")),
                RoleType.MURDERER),
            character("C3", "赵大", 35, "男", "大少爷", "", "", "", "",
                List.of(new Relation("赵老爷", "父子", ""), new Relation("赵二", "兄弟", ""),
                    new Relation("小翠", "主仆", ""), new Relation("钱掌柜", "生意伙伴", "")),
                RoleType.NORMAL),
            character("C4", "赵二", 30, "男", "二少爷", "", "", "", "",
                List.of(new Relation("赵老爷", "父子", ""), new Relation("赵夫人", "母子", ""),
                    new Relation("赵大", "兄弟", ""), new Relation("柳儿", "恋人", "")),
                RoleType.NORMAL),
            character("C5", "周管家", 50, "男", "管家", "", "", "", "",
                List.of(new Relation("赵老爷", "主仆", ""), new Relation("赵夫人", "暧昧", ""),
                    new Relation("钱掌柜", "勾结", "")),
                RoleType.NORMAL),
            character("C6", "小翠", 20, "女", "丫鬟", "", "", "", "",
                List.of(new Relation("赵大", "主仆", ""), new Relation("柳儿", "姐妹", "")),
                RoleType.NORMAL),
            character("C7", "柳儿", 22, "女", "丫鬟", "", "", "", "",
                List.of(new Relation("赵二", "恋人", ""), new Relation("小翠", "姐妹", "")),
                RoleType.NORMAL),
            character("C8", "钱掌柜", 45, "男", "商人", "", "", "", "",
                List.of(new Relation("赵大", "生意伙伴", ""), new Relation("周管家", "勾结", "")),
                RoleType.NORMAL)
        );

        List<TimelineEvent> tl = new ArrayList<>();
        for (int h = 7; h <= 22; h++) {
            String time = String.format("%02d:00", h);
            String[] names = switch (h % 4) {
                case 0 -> new String[]{"赵老爷", "赵夫人"};
                case 1 -> new String[]{"赵大", "小翠"};
                case 2 -> new String[]{"赵二", "柳儿"};
                default -> new String[]{"周管家", "钱掌柜"};
            };
            tl.add(timelineEvent(time, "事件发生在" + time, Arrays.asList(names)));
        }

        // 多样化的线索内容——每条线索使用不同模板避免误报冗余
        String[][] clueTemplates = {
            {"赵老爷书房", "赵老爷书桌上有一杯未喝完的茶，杯中残留有砒霜痕迹"},
            {"赵夫人卧室", "赵夫人梳妆台的抽屉底层藏着一封与周管家的密信"},
            {"赵大厢房", "赵大的账本显示钱庄最近有巨额亏空正在拆东墙补西墙"},
            {"赵二书房", "赵二桌上有一封匿名举报信揭发周管家挪用府中银两"},
            {"周管家住处", "周管家枕头下面压着一把匕首刀刃上还有干涸的血迹"},
            {"小翠住处", "小翠偷偷藏着一件赵老爷案发当天穿过的带血迹外衣"},
            {"柳儿住处", "柳儿枕头下发现一封遗书称自己受够了赵二的负心薄幸"},
            {"后院水井", "后院枯井中打捞出一个带血的麻袋里面装着碎瓷片残渣"},
            {"伙房灶台", "伙房灶台底部有焚烧过的账册残页上面写着公账亏空"},
            {"前厅茶几", "前厅茶几下面找到一块绣着鸳鸯的手帕散发着淡淡药味"},
            {"祠堂角落", "祠堂供桌下藏着一串钥匙其中一把是赵老爷保险柜的"},
            {"后花园", "后花园假山后面发现一滩凝固的血迹旁有一个碎花瓶"},
            {"马厩草料", "马厩草料堆里藏着一包砒霜用油纸包着还有剩余残粉"},
            {"仓库柜子", "仓库深处木柜中有本赵老爷的私人日记最后几页被撕"},
            {"佛堂蒲团", "佛堂蒲团下找到一根断掉的珠钗上面刻着赵夫人的名字"},
            {"柴房角落", "柴房角落发现一根沾血的绳子还有几缕赵老爷的头发"},
            {"账房柜子", "账房铁柜被撬开里面的银票和金条都被洗劫一空不见"},
            {"门房窗台", "门房窗台上放着一双沾满泥泞的布鞋尺码很大"},
        };

        List<ClueCard> clues = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            int round = i / 6 + 1;
            String location = clueTemplates[i][0];
            String content = clueTemplates[i][1];
            ClueType type = i % 3 == 0 ? ClueType.PHYSICAL
                : i % 3 == 1 ? ClueType.WITNESS : ClueType.PHYSICAL;
            clues.add(clueCard("K" + (i + 1), round, type, location, content, true,
                chars.get(i % chars.size()).name(), "线索K" + (i + 1) + "的分析提示"));
        }

        return buildPackage(chars, tl, clues,
            "赵夫人与周管家合谋毒杀了赵老爷以夺取家产。", 5, 8, 5);
    }

    // ═══════════════════════════════════════════════════════════════
    // 辅助构建方法
    // ═══════════════════════════════════════════════════════════════

    private static GameCharacter character(String id, String name, int age, String gender,
                                           String occupation, String appearance, String personality,
                                           String background, String secretMission,
                                           List<Relation> relations, RoleType roleType) {
        return new GameCharacter(id, name, age, gender, occupation, appearance,
            personality, background, secretMission, relations, roleType);
    }

    private static TimelineEvent timelineEvent(String time, String event, List<String> involved) {
        return new TimelineEvent(time, event, involved);
    }

    private static ClueCard clueCard(String id, int round, ClueType type, String location,
                                      String content, boolean isPublic, String relatedCharacter, String hint) {
        return new ClueCard(id, round, type, location, content, isPublic, relatedCharacter, hint);
    }

    private static ScriptPackage buildPackage(List<GameCharacter> chars, List<TimelineEvent> tl,
                                               List<ClueCard> clues, String truth,
                                               int horrorLevel, int playerCount, int durationHours) {
        GameCharacter victim = chars.stream()
            .filter(c -> c.roleType() == RoleType.VICTIM).findFirst().orElse(null);
        GameCharacter murderer = chars.stream()
            .filter(c -> c.roleType() == RoleType.MURDERER).findFirst().orElse(null);

        Meta meta = new Meta("test-id", "测试剧本", "民国豪门",
            "民国", playerCount, durationHours, horrorLevel,
            null, LocalDateTime.now(), GenerationMode.LLM_SMALL_COOP, 100.0, 1);

        return new ScriptPackage(meta, chars, victim, murderer, tl, truth, clues,
            Map.of(), null, List.of(), List.of());
    }
}