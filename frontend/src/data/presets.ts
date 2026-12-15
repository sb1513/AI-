// 随机创作灵感：预设题材/时代配对，以及随机填充表单的辅助函数。

export interface ThemePreset {
  theme: string
  era: string
}

/** 题材 + 时代背景的合理配对（200 份） */
export const THEME_PRESETS: ThemePreset[] = [
  // ──── 民国（20 份）────
  { theme: '民国豪门恩怨', era: '民国' },
  { theme: '黑帮火并之后', era: '民国' },
  { theme: '租界名伶坠楼案', era: '民国' },
  { theme: '沪上银行抢劫迷局', era: '民国' },
  { theme: '戏班后台失踪事件', era: '民国' },
  { theme: '军统内鬼疑云', era: '民国' },
  { theme: '洋行大班密室被杀', era: '民国' },
  { theme: '码头工会会长之死', era: '民国' },
  { theme: '外交官晚宴毒杀案', era: '民国' },
  { theme: '电报局深夜密码疑云', era: '民国' },
  { theme: '老城厢巷陌血案', era: '民国' },
  { theme: '古玩店密室失窃疑案', era: '民国' },
  { theme: '百乐门舞厅枪声', era: '民国' },
  { theme: '报社主编离奇失踪', era: '民国' },
  { theme: '烟馆密道无名尸', era: '民国' },
  { theme: '洋学堂连环命案', era: '民国' },
  { theme: '火车包厢消失的乘客', era: '民国' },
  { theme: '青龙帮堂主暴毙', era: '民国' },
  { theme: '书局焚稿杀人事件', era: '民国' },
  { theme: '育婴堂弃婴身世之谜', era: '民国' },

  // ──── 古代（25 份）────
  { theme: '古风宫廷夺嫡之谜', era: '古代' },
  { theme: '王朝后宫疑云', era: '古代' },
  { theme: '御花园枯井沉尸', era: '古代' },
  { theme: '塞外和亲队伍遭劫', era: '古代' },
  { theme: '天牢重犯逃脱谜案', era: '古代' },
  { theme: '太医院毒药失窃案', era: '古代' },
  { theme: '贡院科场舞弊血案', era: '古代' },
  { theme: '边关将军离奇暴毙', era: '古代' },
  { theme: '御膳房投毒阴云', era: '古代' },
  { theme: '江湖门派盟主之死', era: '古代' },
  { theme: '秦淮花船浮尸案', era: '古代' },
  { theme: '藏经阁秘卷被盗', era: '古代' },
  { theme: '千秋节夜宴血溅', era: '古代' },
  { theme: '织造局丝绸里的匕首', era: '古代' },
  { theme: '运河漕帮连环沉尸', era: '古代' },
  { theme: '苗疆蛊术杀人事件', era: '古代' },
  { theme: '龙门客栈夜半惊魂', era: '古代' },
  { theme: '翰林院修书人自缢', era: '古代' },
  { theme: '镖局走镖失踪之谜', era: '古代' },
  { theme: '大理寺悬案追凶', era: '古代' },
  { theme: '楼兰古城诅咒', era: '古代' },
  { theme: '武当山闭关道长之死', era: '古代' },
  { theme: '江南织造府纵火案', era: '古代' },
  { theme: '茶马古道商队灭门', era: '古代' },
  { theme: '骊山皇陵工匠失踪', era: '古代' },

  // ──── 近代（15 份）────
  { theme: '山村怪谈与祠堂疑云', era: '近代' },
  { theme: '唐人街武馆血案', era: '近代' },
  { theme: '南洋橡胶园诅咒', era: '近代' },
  { theme: '东北老宅连环命案', era: '近代' },
  { theme: '岭南宗祠械斗疑云', era: '近代' },
  { theme: '地下党接头人失踪', era: '近代' },
  { theme: '纱厂女工连环失踪', era: '近代' },
  { theme: '长白山猎户灭门案', era: '近代' },
  { theme: '滇缅公路劫案', era: '近代' },
  { theme: '闽南厝宅凶宅之谜', era: '近代' },
  { theme: '石库门邻里血案', era: '近代' },
  { theme: '关中老腔戏班灭门', era: '近代' },
  { theme: '水乡船娘失踪案', era: '近代' },
  { theme: '滇西马帮劫杀', era: '近代' },
  { theme: '天津卫码头脚行之死', era: '近代' },

  // ──── 现代（60 份）────
  { theme: '暴雪山庄连环命案', era: '现代' },
  { theme: '校园离奇失踪案', era: '现代' },
  { theme: '荒岛求生者之死', era: '现代' },
  { theme: '深夜医院诡案', era: '现代' },
  { theme: '豪华游轮失踪谜案', era: '现代' },
  { theme: '都市职场阴谋', era: '现代' },
  { theme: '海上孤岛灯塔灭门', era: '现代' },
  { theme: '极地科考站谜案', era: '现代' },
  { theme: '五星酒店密室杀人', era: '现代' },
  { theme: '美术馆名画失窃杀人', era: '现代' },
  { theme: '高铁车厢无名尸', era: '现代' },
  { theme: '地下室囚禁之谜', era: '现代' },
  { theme: '网红直播坠楼事件', era: '现代' },
  { theme: '直播带货投毒风波', era: '现代' },
  { theme: '无人超市夜班血案', era: '现代' },
  { theme: 'AI 程序员离奇猝死', era: '现代' },
  { theme: '电竞战队训练营命案', era: '现代' },
  { theme: '主题乐园鬼屋真尸', era: '现代' },
  { theme: '密室逃脱店凶杀', era: '现代' },
  { theme: '剧本杀线下店凶案', era: '现代' },
  { theme: '宠物殡仪馆纵火疑案', era: '现代' },
  { theme: '城中村出租屋连环案', era: '现代' },
  { theme: '快递驿站排查凶杀', era: '现代' },
  { theme: '驾校教练离奇暴毙', era: '现代' },
  { theme: '矿洞勘探队失踪', era: '现代' },
  { theme: '滑雪度假村雪崩谜案', era: '现代' },
  { theme: '健身房私教被杀案', era: '现代' },
  { theme: '心理诊所病人自白', era: '现代' },
  { theme: '法庭当庭毒杀证人', era: '现代' },
  { theme: '考古发掘现场命案', era: '现代' },
  { theme: '影视基地替身之死', era: '现代' },
  { theme: '音乐节帐篷凶杀', era: '现代' },
  { theme: '养老院连环意外死亡', era: '现代' },
  { theme: '亲子鉴定中心爆炸', era: '现代' },
  { theme: '慈善晚宴珠宝失窃血案', era: '现代' },
  { theme: '海景别墅派对命案', era: '现代' },
  { theme: '汽车旅馆密室焚烧', era: '现代' },
  { theme: '监狱囚犯密室死亡', era: '现代' },
  { theme: '警局拘留室离奇死亡', era: '现代' },
  { theme: '消防站纵火内鬼', era: '现代' },
  { theme: '大学实验室毒气泄漏', era: '现代' },
  { theme: '高考考场舞弊牵连命案', era: '现代' },
  { theme: '婚庆车队连环车祸谋杀', era: '现代' },
  { theme: '月子中心投毒疑云', era: '现代' },
  { theme: '殡仪馆遗体调包案', era: '现代' },
  { theme: '温泉旅馆硫磺池浮尸', era: '现代' },
  { theme: '跨境电商仓库凶杀', era: '现代' },
  { theme: '无人机表演失控致死', era: '现代' },
  { theme: '游泳馆更衣室谋杀', era: '现代' },
  { theme: '地铁末班车命案', era: '现代' },
  { theme: '夜市摊主连环失踪', era: '现代' },
  { theme: '河滨公园晨跑者之死', era: '现代' },
  { theme: '高架桥坠车谜案', era: '现代' },
  { theme: '共享办公空间毒杀', era: '现代' },
  { theme: '深山民宿雪夜凶案', era: '现代' },
  { theme: '废楼探险直播死亡', era: '现代' },
  { theme: '海钓船失踪之谜', era: '现代' },
  { theme: '越野拉力赛车手遇害', era: '现代' },
  { theme: '天文台观测员坠亡', era: '现代' },
  { theme: '图书馆古籍室命案', era: '现代' },

  // ──── 未来（20 份）────
  { theme: '赛博朋克都市谜案', era: '未来赛博朋克' },
  { theme: '太空飞船密室谋杀', era: '未来星际' },
  { theme: '人工智能觉醒杀人', era: '未来AI时代' },
  { theme: '月球基地连环命案', era: '未来星际' },
  { theme: '基因编辑克隆人迷局', era: '未来生物科技' },
  { theme: '全息游戏现实死亡', era: '未来虚拟现实' },
  { theme: '火星殖民地叛变血案', era: '未来星际' },
  { theme: '时间旅行者离奇死亡', era: '未来' },
  { theme: '海底都市能源站凶杀', era: '未来' },
  { theme: '记忆移植后的身份疑云', era: '未来' },
  { theme: '人造人起义前夕暗杀', era: '未来赛博朋克' },
  { theme: '量子传输失踪谜案', era: '未来' },
  { theme: '太空电梯坠亡事件', era: '未来星际' },
  { theme: '纳米机器人集体失控', era: '未来' },
  { theme: '星际移民舰队哗变凶杀', era: '未来星际' },
  { theme: '虚拟偶像中之人被杀', era: '未来' },
  { theme: '永生者俱乐部连环死亡', era: '未来生物科技' },
  { theme: '意识云端备份失窃命案', era: '未来' },
  { theme: '维度折叠实验事故', era: '未来' },
  { theme: '虫洞空间站弃尸', era: '未来星际' },

  // ──── 中世纪欧洲（10 份）────
  { theme: '中世纪古堡血案', era: '中世纪欧洲' },
  { theme: '修道院圣物失窃谋杀', era: '中世纪欧洲' },
  { theme: '黑死病隔离村灭门', era: '中世纪欧洲' },
  { theme: '女巫审判前夕血案', era: '中世纪欧洲' },
  { theme: '圣殿骑士团叛徒之谜', era: '中世纪欧洲' },
  { theme: '炼金术师工坊爆炸疑案', era: '中世纪欧洲' },
  { theme: '贵族狩猎会意外之死', era: '中世纪欧洲' },
  { theme: '领主婚礼血溅教堂', era: '中世纪欧洲' },
  { theme: '绞刑架下的翻供', era: '中世纪欧洲' },
  { theme: '羊皮卷诅咒与僧侣之死', era: '中世纪欧洲' },

  // ──── 日本背景（10 份）────
  { theme: '江户町屋悬案', era: '日本江户时代' },
  { theme: '京都花街舞伎失踪', era: '日本江户时代' },
  { theme: '战国忍者村灭门', era: '日本战国时代' },
  { theme: '武士道场刀伤命案', era: '日本江户时代' },
  { theme: '浮世绘画师密室之死', era: '日本江户时代' },
  { theme: '镰仓禅寺僧人坠崖', era: '日本镰仓时代' },
  { theme: '大阪米市商人暴毙', era: '日本江户时代' },
  { theme: '能乐堂面具诅咒', era: '日本江户时代' },
  { theme: '浪人复仇连环斩', era: '日本江户时代' },
  { theme: '北海道渔村民俗凶案', era: '日本明治时代' },

  // ──── 西方背景（15 份）────
  { theme: '西部小镇决斗命案', era: '美国西部拓荒' },
  { theme: '百老汇后台明星之死', era: '美国1920年代' },
  { theme: '禁酒令时期私酿血案', era: '美国1920年代' },
  { theme: '拉斯维加斯赌场凶杀', era: '美国1960年代' },
  { theme: '好莱坞片场连环案', era: '美国1950年代' },
  { theme: '爵士乐酒吧管乐器投毒', era: '美国1920年代' },
  { theme: '淘金热小镇土地纠纷血案', era: '美国西部拓荒' },
  { theme: '常春藤秘密社团入会之死', era: '美国现代' },
  { theme: '黄石公园巡山员失踪', era: '美国现代' },
  { theme: '牛仔竞技场暗杀', era: '美国西部拓荒' },
  { theme: '佛罗里达沼泽弃尸', era: '美国现代' },
  { theme: '苏格兰高地古堡灵异死亡', era: '维多利亚时代' },
  { theme: '巴黎歌剧院地下湖浮尸', era: '法国19世纪' },
  { theme: '威尼斯面具狂欢节凶杀', era: '意大利文艺复兴' },
  { theme: '开罗考古挖掘法老诅咒', era: '1920年代埃及' },

  // ──── 蒸汽时代（10 份）────
  { theme: '蒸汽朋克飞艇谋杀', era: '蒸汽时代' },
  { theme: '齿轮工厂学徒失踪', era: '蒸汽时代' },
  { theme: '大博览会机械杀人', era: '蒸汽时代' },
  { theme: '钟楼匠人密室之死', era: '蒸汽时代' },
  { theme: '蒸汽火车头修理师暴毙', era: '蒸汽时代' },
  { theme: '差分机程序泄密凶杀', era: '蒸汽时代' },
  { theme: '热气球坠毁疑云', era: '蒸汽时代' },
  { theme: '电报线被剪断时的血案', era: '蒸汽时代' },
  { theme: '煤气灯下的开膛模仿犯', era: '蒸汽时代' },
  { theme: '潜艇试航失踪之谜', era: '蒸汽时代' },

  // ──── 其他风格（15 份）────
  { theme: '沙漠绿洲部族长老之死', era: '古代西域' },
  { theme: '雪山神庙喇嘛圆寂疑案', era: '古代西藏' },
  { theme: '热带雨林探险队失踪', era: '近代南美' },
  { theme: '北欧维京船葬礼谋杀', era: '维京时代' },
  { theme: '印度王公宫殿珠宝失窃杀人', era: '古代印度' },
  { theme: '奥斯曼后宫阉伶之死', era: '奥斯曼帝国' },
  { theme: '玛雅金字塔活祭疑云', era: '古代玛雅' },
  { theme: '非洲草原自然保护区枪声', era: '现代非洲' },
  { theme: '澳洲内陆牧场失踪案', era: '现代澳洲' },
  { theme: '南极破冰之旅凶杀', era: '现代南极' },
  { theme: '复活节岛石像诅咒', era: '现代太平洋' },
  { theme: '加勒比海盗宝藏血案', era: '大航海时代' },
  { theme: '丝绸之路商队失踪', era: '古代西域' },
  { theme: '朝鲜王朝世子毒杀案', era: '古代朝鲜' },
  { theme: '古罗马角斗场阴谋', era: '古罗马时代' }
]

/** 随机附加要求池（30 条） */
export const EXTRA_IDEAS: string[] = [
  '加入密室元素',
  '凶手是女性',
  '有双重反转',
  '存在时间诡计',
  '有不在场证明诡计',
  '含情感纠葛线',
  '关键线索藏在字画里',
  '有共犯结构',
  '结局开放可讨论',
  '加入家族恩怨',
  '包含身份互换',
  '证人全在说谎',
  '凶手是死者最亲近的人',
  '有假死情节',
  '存在叙述性诡计',
  '案发现场被精心伪造',
  '动机隐藏极深',
  '双重人格设定',
  '遗嘱引发的血案',
  '密码暗号藏在线索中',
  '存在跨国阴谋',
  '历史悬案新解',
  '超自然现象为障眼法',
  '案件与多年前旧案关联',
  '所有人都有杀害动机',
  '设定在封闭空间中',
  '关键证人被灭口',
  '存在误导性指纹',
  '动物留下了关键线索',
  '案件在暴风雨之夜发生'
]

function randInt(min: number, max: number): number {
  return Math.floor(Math.random() * (max - min + 1)) + min
}

function pick<T>(arr: T[]): T {
  return arr[Math.floor(Math.random() * arr.length)]
}

export interface RandomInspiration {
  theme: string
  era: string
  playerCount: number
  durationHours: number
  horrorLevel: number
  extraRequirements: string
}

/**
 * 生成一组随机创作灵感，用于一键填充表单。
 * 人数取 4~8（保证受害者/凶手/嫌疑人结构合理），时长 2~4 小时，恐怖程度 0~5。
 */
export function randomInspiration(): RandomInspiration {
  const preset = pick(THEME_PRESETS)
  const extraRequirements = Math.random() < 0.4 ? pick(EXTRA_IDEAS) : ''
  return {
    theme: preset.theme,
    era: preset.era,
    playerCount: randInt(4, 8),
    durationHours: randInt(2, 4),
    horrorLevel: randInt(0, 5),
    extraRequirements
  }
}