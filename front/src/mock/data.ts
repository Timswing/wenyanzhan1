// Mock 数据定义（对应 OpenAPI Day2 三大模块的 schemas）
// 仅用于开发环境本地拦截，不发送真实网络请求

// ---------- 认证模块 ----------

export interface MockStudent {
  class_code: string
  student_name: string
  student_number: string
  password: string
  user_id: number
  class_id: number
}

export interface MockTeacher {
  account: string
  password: string
  name: string
  user_id: number
}

export const mockStudents: MockStudent[] = [
  { class_code: 'CLS001', student_name: '小明', student_number: 'student001', password: '123456', user_id: 201, class_id: 1 },
  { class_code: 'CLS001', student_name: '小红', student_number: 'student002', password: '123456', user_id: 202, class_id: 1 },
]

export const mockTeachers: MockTeacher[] = [
  { account: 'teacher001', password: '123456', name: '王老师', user_id: 101 },
]

// ---------- 班级模块 ----------

export const mockClasses = [
  { id: 1, name: '高三（1）班', class_code: 'CLS001', status: 'active' as const, student_count: 2, created_at: '2026-07-01T08:00:00Z' },
  { id: 2, name: '高三（2）班', class_code: 'CLS002', status: 'active' as const, student_count: 0, created_at: '2026-07-05T08:00:00Z' },
  { id: 3, name: '高三（3）班', class_code: 'CLS003', status: 'active' as const, student_count: 35, created_at: '2026-07-10T08:00:00Z' },
  { id: 4, name: '高三（4）班', class_code: 'CLS004', status: 'active' as const, student_count: 28, created_at: '2026-07-12T08:00:00Z' },
  { id: 5, name: '高二（1）班', class_code: 'CLS005', status: 'inactive' as const, student_count: 0, created_at: '2026-06-20T08:00:00Z' },
]

export const mockClassStudents = [
  { student_id: 201, name: '小明', student_number: 'student001', masked: true },
  { student_id: 202, name: '小红', student_number: 'student002', masked: true },
]

// ---------- 词汇模块 ----------

export const mockUnits = [
  { id: 1, name: '第一单元 · 先秦散文', word_count: 20, status: 'published' as const },
  { id: 2, name: '第二单元 · 唐宋诗词', word_count: 18, status: 'published' as const },
  { id: 3, name: '第三单元 · 明清小说', word_count: 15, status: 'draft' as const },
]

export const mockWords = [
  {
    id: 1,
    word: '安',
    part_of_speech: '形容词',
    meanings: [
      { id: 1, meaning: '安定、安全', example: '安得广厦千万间', example_translation: '如何能得到千万间宽敞的房屋', tags: ['核心'] },
      { id: 2, meaning: '怎么、哪里', example: '安能辨我是雄雌', example_translation: '怎么能分辨出我是雄是雌', tags: ['疑问副词'] },
    ],
    unit_id: 1,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 2,
    word: '兵',
    part_of_speech: '名词',
    meanings: [
      { id: 3, meaning: '兵器、武器', example: '收天下之兵', example_translation: '收缴天下的兵器', tags: ['核心'] },
      { id: 4, meaning: '士兵、军队', example: '兵强马壮', example_translation: '兵力强大战马健壮', tags: ['常用'] },
    ],
    unit_id: 1,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 3,
    word: '策',
    part_of_speech: '名词',
    meanings: [
      { id: 5, meaning: '竹简、书信', example: '策勋十二转', example_translation: '记功很多次', tags: ['古义'] },
      { id: 6, meaning: '计谋、策略', example: '束手无策', example_translation: '捆住手没有计谋', tags: ['常用'] },
    ],
    unit_id: 2,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 4,
    word: '走',
    part_of_speech: '动词',
    meanings: [
      { id: 7, meaning: '跑、奔跑', example: '夸父与日逐走', example_translation: '夸父追赶太阳奔跑', tags: ['古义'] },
      { id: 8, meaning: '逃跑', example: '老翁逾墙走', example_translation: '老翁翻墙逃跑', tags: ['常用'] },
    ],
    unit_id: 1,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 5,
    word: '亡',
    part_of_speech: '动词',
    meanings: [
      { id: 9, meaning: '丢失、失去', example: '亡羊补牢', example_translation: '丢了羊再去修补羊圈', tags: ['古义'] },
      { id: 10, meaning: '逃跑', example: '今亡亦死，举大计亦死', example_translation: '如今逃跑也是死，发动起义也是死', tags: ['常用'] },
    ],
    unit_id: 1,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 6,
    word: '汤',
    part_of_speech: '名词',
    meanings: [
      { id: 11, meaning: '热水、开水', example: '日初出沧沧凉凉，及其日中如探汤', example_translation: '太阳刚出来时清凉凉爽，到正午像把手伸进热水里', tags: ['古义'] },
    ],
    unit_id: 2,
    scene_image: '',
    status: 'published' as const,
  },
  {
    id: 7,
    word: '修',
    part_of_speech: '形容词',
    meanings: [
      { id: 12, meaning: '长、高', example: '邹忌修八尺有余', example_translation: '邹忌身高八尺多', tags: ['古义'] },
      { id: 13, meaning: '修饰、装饰', example: '不修边幅', example_translation: '不注重衣着仪容', tags: ['常用'] },
    ],
    unit_id: 2,
    scene_image: '',
    status: 'published' as const,
  },
]

// ---------- 闯关题库（含正确答案与解析，仅 Mock 内部判题使用，不返回给前端） ----------

export interface MockQuizQuestion {
  id: number
  question_type: 'meaning' | 'context' | 'function'
  stem: string
  options: { key: string; text: string }[]
  correct_answer: string
  explanation: string
  unit_id: number
}

export const mockQuizBank: MockQuizQuestion[] = [
  // ===== 第一单元（安 / 兵 / 走 / 亡）10 题 =====
  {
    id: 1,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"安"在"安得广厦千万间"中的含义是？',
    options: [
      { key: 'A', text: '安定、安全' },
      { key: 'B', text: '怎么、哪里' },
      { key: 'C', text: '安装、安放' },
      { key: 'D', text: '安静、宁静' },
    ],
    correct_answer: 'B',
    explanation: '"安"在此处意为"怎么"，表疑问，与"安定"无关。',
  },
  {
    id: 2,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"兵"在"收天下之兵"中的含义是？',
    options: [
      { key: 'A', text: '士兵' },
      { key: 'B', text: '兵器' },
      { key: 'C', text: '战争' },
      { key: 'D', text: '军事' },
    ],
    correct_answer: 'B',
    explanation: '"兵"在此处意为"兵器、武器"，非"士兵"。',
  },
  {
    id: 3,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"走"在"夸父与日逐走"中的含义是？',
    options: [
      { key: 'A', text: '行走' },
      { key: 'B', text: '跑、奔跑' },
      { key: 'C', text: '离开' },
      { key: 'D', text: '前往' },
    ],
    correct_answer: 'B',
    explanation: '"走"古义为"跑、奔跑"，今义为"行走"。',
  },
  {
    id: 4,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"亡"在"亡羊补牢"中的含义是？',
    options: [
      { key: 'A', text: '死亡' },
      { key: 'B', text: '灭亡' },
      { key: 'C', text: '丢失' },
      { key: 'D', text: '逃跑' },
    ],
    correct_answer: 'C',
    explanation: '"亡"在此处意为"丢失"，指丢了羊。',
  },
  {
    id: 5,
    question_type: 'context',
    unit_id: 1,
    stem: '"兵"在"兵强马壮"中的含义是？',
    options: [
      { key: 'A', text: '士兵' },
      { key: 'B', text: '兵器' },
      { key: 'C', text: '战争' },
      { key: 'D', text: '军事' },
    ],
    correct_answer: 'A',
    explanation: '"兵"在此处意为"士兵、军队"，与"收天下之兵"的"兵器"不同。',
  },
  {
    id: 6,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"安"在"安然无恙"中的含义是？',
    options: [
      { key: 'A', text: '安定、平安' },
      { key: 'B', text: '怎么、哪里' },
      { key: 'C', text: '安装' },
      { key: 'D', text: '安静' },
    ],
    correct_answer: 'A',
    explanation: '"安"在此处意为"安定、平安"，与"安得广厦"的疑问用法不同。',
  },
  {
    id: 7,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"走"在"老翁逾墙走"中的含义是？',
    options: [
      { key: 'A', text: '行走' },
      { key: 'B', text: '跑、奔跑' },
      { key: 'C', text: '逃跑' },
      { key: 'D', text: '前往' },
    ],
    correct_answer: 'C',
    explanation: '"走"在此处意为"逃跑"，老翁翻墙逃走。',
  },
  {
    id: 8,
    question_type: 'meaning',
    unit_id: 1,
    stem: '"亡"在"今亡亦死，举大计亦死"中的含义是？',
    options: [
      { key: 'A', text: '死亡' },
      { key: 'B', text: '灭亡' },
      { key: 'C', text: '丢失' },
      { key: 'D', text: '逃跑' },
    ],
    correct_answer: 'D',
    explanation: '"亡"在此处意为"逃跑"，与"亡羊补牢"的"丢失"不同。',
  },
  {
    id: 9,
    question_type: 'function',
    unit_id: 1,
    stem: '下列哪句中"兵"意为"兵器"？',
    options: [
      { key: 'A', text: '兵强马壮' },
      { key: 'B', text: '收天下之兵' },
      { key: 'C', text: '纸上谈兵' },
      { key: 'D', text: '兵荒马乱' },
    ],
    correct_answer: 'B',
    explanation: '"收天下之兵"中"兵"为"兵器"，其余均为"士兵、军队"之意。',
  },
  {
    id: 10,
    question_type: 'function',
    unit_id: 1,
    stem: '下列哪句中"走"意为"奔跑"？',
    options: [
      { key: 'A', text: '走马观花' },
      { key: 'B', text: '夸父与日逐走' },
      { key: 'C', text: '走投无路' },
      { key: 'D', text: '走南闯北' },
    ],
    correct_answer: 'B',
    explanation: '"夸父与日逐走"中"走"为"奔跑"之本义，其余为"行走"之意。',
  },
  // ===== 第二单元（策 / 汤 / 修）4 题 =====
  {
    id: 11,
    question_type: 'meaning',
    unit_id: 2,
    stem: '"策"在"策勋十二转"中的含义是？',
    options: [
      { key: 'A', text: '计谋' },
      { key: 'B', text: '竹简、记功' },
      { key: 'C', text: '鞭打' },
      { key: 'D', text: '策略' },
    ],
    correct_answer: 'B',
    explanation: '"策"古义为"竹简"，引申为"记功于简册"。',
  },
  {
    id: 12,
    question_type: 'meaning',
    unit_id: 2,
    stem: '"汤"在"及其日中如探汤"中的含义是？',
    options: [
      { key: 'A', text: '汤汁' },
      { key: 'B', text: '热水、开水' },
      { key: 'C', text: '汤药' },
      { key: 'D', text: '温泉' },
    ],
    correct_answer: 'B',
    explanation: '"汤"古义为"热水、开水"，今义多指"汤汁"。',
  },
  {
    id: 13,
    question_type: 'meaning',
    unit_id: 2,
    stem: '"修"在"邹忌修八尺有余"中的含义是？',
    options: [
      { key: 'A', text: '修理' },
      { key: 'B', text: '长、高' },
      { key: 'C', text: '修饰' },
      { key: 'D', text: '修养' },
    ],
    correct_answer: 'B',
    explanation: '"修"古义可指"长、高"，此处形容邹忌身高。',
  },
  {
    id: 14,
    question_type: 'meaning',
    unit_id: 2,
    stem: '"修"在"不修边幅"中的含义是？',
    options: [
      { key: 'A', text: '修理' },
      { key: 'B', text: '长、高' },
      { key: 'C', text: '修饰、装饰' },
      { key: 'D', text: '修养' },
    ],
    correct_answer: 'C',
    explanation: '"修"在此处意为"修饰、装饰"，与"邹忌修八尺"的"长、高"不同。',
  },
]

// ---------- 篇章阅读模块（Day3 篇章列表/阅读页） ----------

export interface MockArticleSummary {
  id: number
  title: string
  author: string
  dynasty: string
  summary: string
}

export interface MockArticleParagraph {
  id: number
  original: string
  translation: string
}

export interface MockAnnotation {
  id: number
  term: string
  explanation: string
}

export interface MockArticleDetail extends MockArticleSummary {
  paragraphs: MockArticleParagraph[]
  annotations: MockAnnotation[]
}

export const mockArticles: MockArticleSummary[] = [
  { id: 1, title: '岳阳楼记', author: '范仲淹', dynasty: '北宋', summary: '借洞庭之景抒忧乐之情，千古名篇。' },
  { id: 2, title: '桃花源记', author: '陶渊明', dynasty: '东晋', summary: '虚构世外桃源，寄托理想社会。' },
  { id: 3, title: '陋室铭', author: '刘禹锡', dynasty: '唐', summary: '以陋室自喻，言君子之德。' },
]

export const mockArticleDetails: Record<number, MockArticleDetail> = {
  1: {
    id: 1,
    title: '岳阳楼记',
    author: '范仲淹',
    dynasty: '北宋',
    summary: '借洞庭之景抒忧乐之情，千古名篇。',
    paragraphs: [
      {
        id: 1,
        original: '庆历四年春，滕子京谪守巴陵郡。越明年，政通人和，百废具兴。乃重修岳阳楼，增其旧制，刻唐贤今人诗赋于其上，属予作文以记之。予观夫巴陵胜状，在洞庭一湖。衔远山，吞长江，浩浩汤汤，横无际涯；朝晖夕阴，气象万千。此则岳阳楼之大观也，前人之述备矣。然则北通巫峡，南极潇湘，迁客骚人，多会于此，览物之情，得无异乎？',
        translation: '庆历四年的春天，滕子京被贬为巴陵郡太守。到了第二年，政事顺利，百姓和乐，各种荒废的事业都兴办起来。于是重新修建岳阳楼，扩大它原有的规模，把唐代名家和当代人的诗赋刻在上面，嘱托我写一篇文章来记述这件事。我看那巴陵郡的美景，全在洞庭一湖。它含着远处的山，吞纳长江的水，水势浩大，广阔无边；早晚阴晴变化，气象千变万化。这就是岳阳楼的壮丽景象，前人的描述已经很详尽了。那么向北通向巫峡，向南直达潇水湘水，被贬的官员和诗人大多在此聚会，他们观赏景物所触发的感情，能没有不同吗？',
      },
      {
        id: 2,
        original: '若夫淫雨霏霏，连月不开，阴风怒号，浊浪排空；日星隐曜，山岳潜形；商旅不行，樯倾楫摧；薄暮冥冥，虎啸猿啼。登斯楼也，则有去国怀乡，忧谗畏讥，满目萧然，感极而悲者矣。',
        translation: '像那阴雨连绵不断，整月不放晴，阴冷的大风怒吼，浑浊的波浪冲向天空；太阳星星隐去光辉，山岳隐没形迹；商旅无法通行，桅杆倒下船桨折断；傍晚天色昏暗，只听虎啸猿啼。这时登上此楼，就会产生离开京城、怀念家乡，担心被诽谤、害怕被讥讽的情感，满眼萧条冷落，感慨到极点而悲伤不已。',
      },
      {
        id: 3,
        original: '至若春和景明，波澜不惊，上下天光，一碧万顷；沙鸥翔集，锦鳞游泳；岸芷汀兰，郁郁青青。而或长烟一空，皓月千里，浮光跃金，静影沉璧，渔歌互答，此乐何极！登斯楼也，则有心旷神怡，宠辱偕忘，把酒临风，其喜洋洋者矣。',
        translation: '至于春风和煦，阳光明媚，湖面平静，天色湖光相连，一片碧绿广阔无边；沙鸥时而飞翔时而停歇，美丽的鱼儿游来游去；岸上的小草、沙洲上的兰花，香气浓郁颜色青翠。有时大片烟雾完全消散，皎洁月光一泻千里，波动的光闪着金色，静静的月影像沉入水中的玉璧，渔歌互相应和，这种快乐哪有穷尽！这时登上此楼，就会感到心胸开阔心情愉快，荣耀屈辱全都忘了，迎着清风举杯痛饮，那高兴极了。',
      },
      {
        id: 4,
        original: '嗟夫！予尝求古仁人之心，或异二者之为，何哉？不以物喜，不以己悲；居庙堂之高则忧其民；处江湖之远则忧其君。是进亦忧，退亦忧。然则何时而乐耶？其必曰："先天下之忧而忧，后天下之乐而乐"乎。噫！微斯人，吾谁与归？时六年九月十五日。',
        translation: '唉！我曾探求古代品德高尚的人的思想感情，或许不同于以上两种表现，为什么呢？他们不因外物好坏和自己得失而或喜或悲。在朝廷做官就为百姓担忧；不在朝廷就为君主担忧。这样进也担忧退也担忧。那么什么时候才快乐呢？他们一定会说"在天下人忧愁之前先忧愁，在天下人快乐之后才快乐"吧。唉！如果没有这种人，我同谁一道呢？写于庆历六年九月十五日。',
      },
    ],
    annotations: [
      { id: 1, term: '谪守', explanation: '谪：封建王朝官吏降职或远调。守：做州郡的长官。' },
      { id: 2, term: '越明年', explanation: '越：到，及。第二年。' },
      { id: 3, term: '胜状', explanation: '胜景，美好的景色。' },
      { id: 4, term: '衔远山', explanation: '衔：含着，指洞庭湖与远山相连。' },
      { id: 5, term: '迁客骚人', explanation: '迁客：被贬谪的官员。骚人：诗人（屈原作《离骚》，故称）。' },
      { id: 6, term: '淫雨', explanation: '连绵不断的雨。淫，过多、过甚。' },
      { id: 7, term: '春和景明', explanation: '景：日光，阳光。春风和煦，阳光明媚。' },
      { id: 8, term: '微斯人', explanation: '微：没有。斯人：这样的人（指古仁人）。' },
    ],
  },
  2: {
    id: 2,
    title: '桃花源记',
    author: '陶渊明',
    dynasty: '东晋',
    summary: '虚构世外桃源，寄托理想社会。',
    paragraphs: [
      {
        id: 1,
        original: '晋太元中，武陵人捕鱼为业。缘溪行，忘路之远近。忽逢桃花林，夹岸数百步，中无杂树，芳草鲜美，落英缤纷。渔人甚异之，复前行，欲穷其林。',
        translation: '东晋太元年间，武陵郡有个人以打鱼为生。他顺着溪水划船，忘记了路程的远近。忽然遇到一片桃花林，生长在溪水的两岸，长达几百步，中间没有别的树，花草鲜嫩美丽，落花纷纷散在地上。渔人对此感到十分诧异，又继续往前走，想走到林子的尽头。',
      },
      {
        id: 2,
        original: '林尽水源，便得一山，山有小口，仿佛若有光。便舍船，从口入。初极狭，才通人。复行数十步，豁然开朗。土地平旷，屋舍俨然，有良田美池桑竹之属。阡陌交通，鸡犬相闻。',
        translation: '桃花林在溪水发源的地方就没有了，在那里便出现一座山，山上有个小洞口，洞里隐隐约约好像有光亮。渔人便停下船，从洞口进去。起初洞口很窄，仅容一个人通过。又走了几十步，突然变得开阔敞亮了。只见土地平坦宽广，房屋整整齐齐，有肥沃的田地、美丽的池沼、桑树竹林之类。田间小路交错相通，鸡鸣狗叫到处可以听到。',
      },
      {
        id: 3,
        original: '见渔人，乃大惊，问所从来。具答之。便要还家，设酒杀鸡作食。村中闻有此人，咸来问讯。自云先世避秦时乱，率妻子邑人来此绝境，不复出焉，遂与外人间隔。',
        translation: '村里的人看到渔人，非常惊讶，问他是从哪里来的。渔人详细地回答了他们。村里人就邀请渔人到自己家里去，摆酒杀鸡做饭来款待他。村里的人听说来了这样一个人，都来打听消息。他们自己说他们的祖先为了躲避秦时的战乱，带领妻子儿女和乡邻来到这个与世隔绝的地方，不再出去，于是就同外界的人隔绝了。',
      },
    ],
    annotations: [
      { id: 1, term: '缘溪行', explanation: '缘：沿着，顺着。' },
      { id: 2, term: '落英缤纷', explanation: '落英：落花。缤纷：繁多交杂的样子。' },
      { id: 3, term: '豁然开朗', explanation: '形容由狭窄幽暗突然变得宽阔明亮。' },
      { id: 4, term: '俨然', explanation: '整齐的样子。' },
      { id: 5, term: '妻子', explanation: '古义：妻子和儿女。今义：男子的配偶。' },
    ],
  },
  3: {
    id: 3,
    title: '陋室铭',
    author: '刘禹锡',
    dynasty: '唐',
    summary: '以陋室自喻，言君子之德。',
    paragraphs: [
      {
        id: 1,
        original: '山不在高，有仙则名。水不在深，有龙则灵。斯是陋室，惟吾德馨。',
        translation: '山不在于高，有仙人居住就出名了。水不在于深，有蛟龙居住就显得灵异了。这是简陋的屋子，只因我的品德好而芳香远播。',
      },
      {
        id: 2,
        original: '苔痕上阶绿，草色入帘青。谈笑有鸿儒，往来无白丁。可以调素琴，阅金经。无丝竹之乱耳，无案牍之劳形。',
        translation: '苔痕碧绿长到阶上，草色青葱映入帘里。在一起谈笑的都是渊博的学者，来往的没有浅薄的人。可以弹奏朴素的古琴，阅读珍贵的佛经。没有嘈杂的音乐扰乱耳朵，没有官府的公文使身体劳累。',
      },
      {
        id: 3,
        original: '南阳诸葛庐，西蜀子云亭。孔子云：何陋之有？',
        translation: '南阳有诸葛亮的草庐，西蜀有扬子云的亭子。孔子说：有什么简陋的呢？',
      },
    ],
    annotations: [
      { id: 1, term: '名', explanation: '出名，有名。' },
      { id: 2, term: '灵', explanation: '神异。' },
      { id: 3, term: '斯是陋室', explanation: '斯：这。陋室：简陋的屋子。' },
      { id: 4, term: '鸿儒', explanation: '博学的人。鸿，大。儒，读书人。' },
      { id: 5, term: '白丁', explanation: '平民，这里指没有什么学问的人。' },
      { id: 6, term: '案牍', explanation: '官府的公文。' },
    ],
  },
}

// ---------- 教师端扩展数据（Day4：薄弱分析 / 学生详情 / 数据导出） ----------

// ===== 薄弱分析 =====

export interface WeakWordItem {
  rank: number
  word: string
  unit_id: number
  unit_name: string
  error_count: number
  error_rate: number
  trend: 'up' | 'down' | 'flat'
  last_wrong_at: string
}

export const mockWeakWords: WeakWordItem[] = [
  { rank: 1, word: '走', unit_id: 1, unit_name: '第一单元 · 先秦散文', error_count: 42, error_rate: 68, trend: 'up', last_wrong_at: '2026-08-13' },
  { rank: 2, word: '兵', unit_id: 1, unit_name: '第一单元 · 先秦散文', error_count: 38, error_rate: 61, trend: 'up', last_wrong_at: '2026-08-12' },
  { rank: 3, word: '亡', unit_id: 1, unit_name: '第一单元 · 先秦散文', error_count: 35, error_rate: 57, trend: 'flat', last_wrong_at: '2026-08-05' },
  { rank: 4, word: '汤', unit_id: 2, unit_name: '第二单元 · 唐宋诗词', error_count: 31, error_rate: 52, trend: 'up', last_wrong_at: '2026-08-10' },
  { rank: 5, word: '策', unit_id: 2, unit_name: '第二单元 · 唐宋诗词', error_count: 28, error_rate: 49, trend: 'down', last_wrong_at: '2026-07-25' },
  { rank: 6, word: '修', unit_id: 2, unit_name: '第二单元 · 唐宋诗词', error_count: 24, error_rate: 44, trend: 'flat', last_wrong_at: '2026-07-20' },
  { rank: 7, word: '安', unit_id: 1, unit_name: '第一单元 · 先秦散文', error_count: 21, error_rate: 38, trend: 'down', last_wrong_at: '2026-06-30' },
  { rank: 8, word: '微', unit_id: 3, unit_name: '第三单元 · 明清小说', error_count: 18, error_rate: 33, trend: 'up', last_wrong_at: '2026-08-08' },
]

export interface ErrorSentenceItem {
  rank: number
  sentence: string
  source: string
  article_id: number
  error_count: number
  error_rate: number
  last_wrong_at: string
}

export const mockErrorSentences: ErrorSentenceItem[] = [
  { rank: 1, sentence: '不以物喜，不以己悲', source: '《岳阳楼记》', article_id: 1, error_count: 36, error_rate: 59, last_wrong_at: '2026-08-13' },
  { rank: 2, sentence: '微斯人，吾谁与归', source: '《岳阳楼记》', article_id: 1, error_count: 32, error_rate: 54, last_wrong_at: '2026-08-10' },
  { rank: 3, sentence: '先天下之忧而忧，后天下之乐而乐', source: '《岳阳楼记》', article_id: 1, error_count: 29, error_rate: 51, last_wrong_at: '2026-07-25' },
  { rank: 4, sentence: '芳草鲜美，落英缤纷', source: '《桃花源记》', article_id: 2, error_count: 27, error_rate: 47, last_wrong_at: '2026-08-12' },
  { rank: 5, sentence: '豁然开朗', source: '《桃花源记》', article_id: 2, error_count: 23, error_rate: 42, last_wrong_at: '2026-08-05' },
  { rank: 6, sentence: '阡陌交通，鸡犬相闻', source: '《桃花源记》', article_id: 2, error_count: 20, error_rate: 38, last_wrong_at: '2026-07-18' },
  { rank: 7, sentence: '斯是陋室，惟吾德馨', source: '《陋室铭》', article_id: 3, error_count: 17, error_rate: 34, last_wrong_at: '2026-08-11' },
  { rank: 8, sentence: '谈笑有鸿儒，往来无白丁', source: '《陋室铭》', article_id: 3, error_count: 15, error_rate: 30, last_wrong_at: '2026-07-20' },
  { rank: 9, sentence: '无丝竹之乱耳，无案牍之劳形', source: '《陋室铭》', article_id: 3, error_count: 12, error_rate: 26, last_wrong_at: '2026-06-28' },
]

export interface HighFreqWrongQuestion {
  rank: number
  stem: string
  unit_id: number
  unit_name: string
  wrong_count: number
  wrong_rate: number
  last_wrong_at: string
}

export const mockHighFreqWrongQuestions: HighFreqWrongQuestion[] = [
  { rank: 1, stem: '"走"在"夸父与日逐走"中的含义是？', unit_id: 1, unit_name: '第一单元', wrong_count: 40, wrong_rate: 66, last_wrong_at: '2026-08-13' },
  { rank: 2, stem: '"兵"在"收天下之兵"中的含义是？', unit_id: 1, unit_name: '第一单元', wrong_count: 37, wrong_rate: 61, last_wrong_at: '2026-08-12' },
  { rank: 3, stem: '"汤"在"及其日中如探汤"中的含义是？', unit_id: 2, unit_name: '第二单元', wrong_count: 33, wrong_rate: 55, last_wrong_at: '2026-08-05' },
  { rank: 4, stem: '"亡"在"亡羊补牢"中的含义是？', unit_id: 1, unit_name: '第一单元', wrong_count: 30, wrong_rate: 52, last_wrong_at: '2026-08-10' },
  { rank: 5, stem: '"修"在"邹忌修八尺有余"中的含义是？', unit_id: 2, unit_name: '第二单元', wrong_count: 26, wrong_rate: 46, last_wrong_at: '2026-07-25' },
  { rank: 6, stem: '"策"在"策勋十二转"中的含义是？', unit_id: 2, unit_name: '第二单元', wrong_count: 22, wrong_rate: 41, last_wrong_at: '2026-07-18' },
  { rank: 7, stem: '下列哪句中"兵"意为"兵器"？', unit_id: 1, unit_name: '第一单元', wrong_count: 19, wrong_rate: 37, last_wrong_at: '2026-06-28' },
  { rank: 8, stem: '"安"在"安得广厦千万间"中的含义是？', unit_id: 1, unit_name: '第一单元', wrong_count: 16, wrong_rate: 32, last_wrong_at: '2026-08-08' },
]

// ===== 学生详情 =====

export interface StudentProgress {
  vocab_mastered: number
  vocab_total: number
  recite_completed: number
  recite_total: number
  accuracy: number
  wrong_count: number
  streak_days: number
}

export interface StudentTrajectory {
  id: number
  time: string
  action: string
  detail: string
}

export interface StudentWrongQuestion {
  id: number
  stem: string
  my_answer: string
  correct_answer: string
  wrong_count: number
  time: string
}

export interface MockStudentDetail {
  student_id: number
  name: string
  student_number: string
  class_name: string
  progress: StudentProgress
  trajectory: StudentTrajectory[]
  wrong_questions: StudentWrongQuestion[]
}

export const mockStudentDetails: Record<number, MockStudentDetail> = {
  1: {
    student_id: 1,
    name: '李文渊',
    student_number: 'STU2026001',
    class_name: '高三（1）班',
    progress: { vocab_mastered: 52, vocab_total: 73, recite_completed: 4, recite_total: 8, accuracy: 82, wrong_count: 11, streak_days: 8 },
    trajectory: [
      { id: 1, time: '2026-08-13 20:15', action: '单元闯关', detail: '第一单元 · 闯关通过，正确率 85%' },
      { id: 2, time: '2026-08-13 19:00', action: '词汇学习', detail: '学习 6 个词条：安、兵、走、亡、策、汤' },
      { id: 3, time: '2026-08-12 21:30', action: '篇章背诵', detail: '《岳阳楼记》填空练习完成' },
      { id: 4, time: '2026-08-12 20:10', action: '错题复习', detail: '复习 5 道错题，掌握 4 道' },
      { id: 5, time: '2026-08-11 19:45', action: '单元闯关', detail: '第二单元 · 未通过，正确率 67%' },
      { id: 6, time: '2026-08-10 20:20', action: '词汇学习', detail: '学习 4 个词条：修、微、安、兵' },
    ],
    wrong_questions: [
      { id: 1, stem: '"走"在"夸父与日逐走"中的含义是？', my_answer: '行走', correct_answer: '跑、奔跑', wrong_count: 3, time: '2026-08-13' },
      { id: 2, stem: '"兵"在"收天下之兵"中的含义是？', my_answer: '士兵', correct_answer: '兵器', wrong_count: 2, time: '2026-08-12' },
      { id: 3, stem: '"汤"在"及其日中如探汤"中的含义是？', my_answer: '汤汁', correct_answer: '热水、开水', wrong_count: 2, time: '2026-08-12' },
      { id: 4, stem: '"亡"在"亡羊补牢"中的含义是？', my_answer: '死亡', correct_answer: '丢失', wrong_count: 1, time: '2026-08-11' },
    ],
  },
  2: {
    student_id: 2,
    name: '陈思敏',
    student_number: 'STU2026002',
    class_name: '高三（1）班',
    progress: { vocab_mastered: 61, vocab_total: 73, recite_completed: 6, recite_total: 8, accuracy: 89, wrong_count: 7, streak_days: 15 },
    trajectory: [
      { id: 1, time: '2026-08-13 20:45', action: '单元闯关', detail: '第二单元 · 闯关通过，正确率 94%' },
      { id: 2, time: '2026-08-13 19:30', action: '篇章背诵', detail: '《桃花源记》填空练习完成' },
      { id: 3, time: '2026-08-12 21:15', action: '错题复习', detail: '复习 3 道错题，全部掌握' },
      { id: 4, time: '2026-08-11 20:00', action: '词汇学习', detail: '学习 5 个词条：策、汤、修、安、兵' },
      { id: 5, time: '2026-08-10 19:20', action: '单元闯关', detail: '第一单元 · 闯关通过，正确率 90%' },
    ],
    wrong_questions: [
      { id: 1, stem: '"修"在"邹忌修八尺有余"中的含义是？', my_answer: '修理', correct_answer: '长、高', wrong_count: 2, time: '2026-08-12' },
      { id: 2, stem: '"策"在"策勋十二转"中的含义是？', my_answer: '计谋', correct_answer: '竹简、记功', wrong_count: 1, time: '2026-08-11' },
      { id: 3, stem: '下列哪句中"走"意为"奔跑"？', my_answer: '走马观花', correct_answer: '夸父与日逐走', wrong_count: 1, time: '2026-08-10' },
    ],
  },
  3: {
    student_id: 3,
    name: '张子轩',
    student_number: 'STU2026003',
    class_name: '高三（3）班',
    progress: { vocab_mastered: 34, vocab_total: 73, recite_completed: 2, recite_total: 8, accuracy: 65, wrong_count: 19, streak_days: 3 },
    trajectory: [
      { id: 1, time: '2026-08-13 19:50', action: '单元闯关', detail: '第一单元 · 未通过，正确率 58%' },
      { id: 2, time: '2026-08-12 20:30', action: '词汇学习', detail: '学习 3 个词条：安、兵、走' },
      { id: 3, time: '2026-08-11 19:15', action: '错题复习', detail: '复习 4 道错题，掌握 1 道' },
      { id: 4, time: '2026-08-10 20:00', action: '篇章背诵', detail: '《岳阳楼记》填空练习未完成' },
    ],
    wrong_questions: [
      { id: 1, stem: '"走"在"夸父与日逐走"中的含义是？', my_answer: '前往', correct_answer: '跑、奔跑', wrong_count: 4, time: '2026-08-13' },
      { id: 2, stem: '"兵"在"收天下之兵"中的含义是？', my_answer: '士兵', correct_answer: '兵器', wrong_count: 3, time: '2026-08-13' },
      { id: 3, stem: '"亡"在"今亡亦死"中的含义是？', my_answer: '死亡', correct_answer: '逃跑', wrong_count: 3, time: '2026-08-12' },
      { id: 4, stem: '"汤"在"如探汤"中的含义是？', my_answer: '汤药', correct_answer: '热水、开水', wrong_count: 2, time: '2026-08-12' },
    ],
  },
  201: {
    student_id: 201,
    name: '小明',
    student_number: 'student001',
    class_name: '高三（1）班',
    progress: { vocab_mastered: 48, vocab_total: 73, recite_completed: 3, recite_total: 8, accuracy: 78, wrong_count: 14, streak_days: 6 },
    trajectory: [
      { id: 1, time: '2026-08-13 19:20', action: '单元闯关', detail: '第一单元 · 闯关通过，正确率 80%' },
      { id: 2, time: '2026-08-13 18:05', action: '词汇学习', detail: '学习 5 个词条：安、兵、走、亡、策' },
      { id: 3, time: '2026-08-12 20:10', action: '篇章背诵', detail: '《岳阳楼记》填空练习完成' },
      { id: 4, time: '2026-08-12 19:00', action: '错题复习', detail: '复习 6 道错题，掌握 4 道' },
      { id: 5, time: '2026-08-11 21:15', action: '单元闯关', detail: '第二单元 · 未通过，正确率 64%' },
      { id: 6, time: '2026-08-10 20:30', action: '词汇学习', detail: '学习 4 个词条：汤、修、微、兵' },
    ],
    wrong_questions: [
      { id: 1, stem: '"走"在"夸父与日逐走"中的含义是？', my_answer: '行走', correct_answer: '跑、奔跑', wrong_count: 3, time: '2026-08-13' },
      { id: 2, stem: '"兵"在"收天下之兵"中的含义是？', my_answer: '士兵', correct_answer: '兵器', wrong_count: 2, time: '2026-08-12' },
      { id: 3, stem: '"汤"在"及其日中如探汤"中的含义是？', my_answer: '汤汁', correct_answer: '热水、开水', wrong_count: 2, time: '2026-08-12' },
      { id: 4, stem: '"亡"在"亡羊补牢"中的含义是？', my_answer: '死亡', correct_answer: '丢失', wrong_count: 1, time: '2026-08-11' },
    ],
  },
  202: {
    student_id: 202,
    name: '小红',
    student_number: 'student002',
    class_name: '高三（1）班',
    progress: { vocab_mastered: 55, vocab_total: 73, recite_completed: 5, recite_total: 8, accuracy: 86, wrong_count: 9, streak_days: 12 },
    trajectory: [
      { id: 1, time: '2026-08-13 20:00', action: '单元闯关', detail: '第二单元 · 闯关通过，正确率 92%' },
      { id: 2, time: '2026-08-13 19:10', action: '篇章背诵', detail: '《桃花源记》填空练习完成' },
      { id: 3, time: '2026-08-12 21:00', action: '错题复习', detail: '复习 4 道错题，全部掌握' },
      { id: 4, time: '2026-08-11 20:15', action: '词汇学习', detail: '学习 6 个词条：策、汤、修、安、兵、走' },
      { id: 5, time: '2026-08-10 19:30', action: '单元闯关', detail: '第一单元 · 闯关通过，正确率 88%' },
    ],
    wrong_questions: [
      { id: 1, stem: '"修"在"邹忌修八尺有余"中的含义是？', my_answer: '修理', correct_answer: '长、高', wrong_count: 2, time: '2026-08-12' },
      { id: 2, stem: '"策"在"策勋十二转"中的含义是？', my_answer: '计谋', correct_answer: '竹简、记功', wrong_count: 1, time: '2026-08-11' },
      { id: 3, stem: '下列哪句中"走"意为"奔跑"？', my_answer: '走马观花', correct_answer: '夸父与日逐走', wrong_count: 1, time: '2026-08-10' },
    ],
  },
  203: {
    student_id: 203,
    name: '小刚',
    student_number: 'student003',
    class_name: '高三（3）班',
    progress: { vocab_mastered: 30, vocab_total: 73, recite_completed: 1, recite_total: 8, accuracy: 62, wrong_count: 22, streak_days: 2 },
    trajectory: [
      { id: 1, time: '2026-08-13 19:40', action: '单元闯关', detail: '第一单元 · 未通过，正确率 55%' },
      { id: 2, time: '2026-08-12 20:20', action: '词汇学习', detail: '学习 3 个词条：安、兵、走' },
      { id: 3, time: '2026-08-11 19:00', action: '错题复习', detail: '复习 5 道错题，掌握 2 道' },
    ],
    wrong_questions: [
      { id: 1, stem: '"走"在"夸父与日逐走"中的含义是？', my_answer: '前往', correct_answer: '跑、奔跑', wrong_count: 4, time: '2026-08-13' },
      { id: 2, stem: '"兵"在"收天下之兵"中的含义是？', my_answer: '士兵', correct_answer: '兵器', wrong_count: 3, time: '2026-08-13' },
      { id: 3, stem: '"亡"在"今亡亦死"中的含义是？', my_answer: '死亡', correct_answer: '逃跑', wrong_count: 3, time: '2026-08-12' },
      { id: 4, stem: '"汤"在"如探汤"中的含义是？', my_answer: '汤药', correct_answer: '热水、开水', wrong_count: 2, time: '2026-08-12' },
    ],
  },
  204: {
    student_id: 204,
    name: '小芳',
    student_number: 'student004',
    class_name: '高三（3）班',
    progress: { vocab_mastered: 60, vocab_total: 73, recite_completed: 6, recite_total: 8, accuracy: 91, wrong_count: 6, streak_days: 18 },
    trajectory: [
      { id: 1, time: '2026-08-13 20:30', action: '篇章背诵', detail: '《陋室铭》填空练习完成' },
      { id: 2, time: '2026-08-13 19:50', action: '单元闯关', detail: '第二单元 · 闯关通过，正确率 95%' },
      { id: 3, time: '2026-08-12 21:10', action: '词汇学习', detail: '复习 8 个词条' },
      { id: 4, time: '2026-08-11 20:00', action: '错题复习', detail: '复习 3 道错题，全部掌握' },
    ],
    wrong_questions: [
      { id: 1, stem: '"安"在"安得广厦千万间"中的含义是？', my_answer: '安定', correct_answer: '怎么、哪里', wrong_count: 1, time: '2026-08-12' },
      { id: 2, stem: '下列哪句中"兵"意为"兵器"？', my_answer: '兵强马壮', correct_answer: '收天下之兵', wrong_count: 1, time: '2026-08-11' },
    ],
  },
  205: {
    student_id: 205,
    name: '小杰',
    student_number: 'student005',
    class_name: '高三（4）班',
    progress: { vocab_mastered: 42, vocab_total: 73, recite_completed: 4, recite_total: 8, accuracy: 74, wrong_count: 16, streak_days: 4 },
    trajectory: [
      { id: 1, time: '2026-08-13 19:15', action: '词汇学习', detail: '学习 4 个词条：亡、汤、修、策' },
      { id: 2, time: '2026-08-12 20:40', action: '单元闯关', detail: '第一单元 · 闯关通过，正确率 82%' },
      { id: 3, time: '2026-08-11 21:30', action: '篇章背诵', detail: '《岳阳楼记》填空练习未完成' },
      { id: 4, time: '2026-08-10 19:45', action: '错题复习', detail: '复习 4 道错题，掌握 3 道' },
    ],
    wrong_questions: [
      { id: 1, stem: '"亡"在"亡羊补牢"中的含义是？', my_answer: '灭亡', correct_answer: '丢失', wrong_count: 2, time: '2026-08-13' },
      { id: 2, stem: '"走"在"老翁逾墙走"中的含义是？', my_answer: '行走', correct_answer: '逃跑', wrong_count: 2, time: '2026-08-12' },
      { id: 3, stem: '"修"在"不修边幅"中的含义是？', my_answer: '修理', correct_answer: '修饰、装饰', wrong_count: 1, time: '2026-08-11' },
    ],
  },
}

// ===== 数据导出 =====

export type ExportStatus = 'success' | 'processing' | 'failed'
export type ExportType = '班级成绩' | '错题汇总' | '学习时长' | '词汇掌握' | '导出审计日志'

export interface ExportTask {
  id: number
  type: ExportType
  scope: string
  status: ExportStatus
  created_at: string
  size: string
  rows: number
}

export const mockExportTasks: ExportTask[] = [
  { id: 1, type: '班级成绩', scope: '高三（1）班 · 全部', status: 'success', created_at: '2026-08-13 09:30', size: '48 KB', rows: 312 },
  { id: 2, type: '错题汇总', scope: '高三（3）班 · 第一单元', status: 'success', created_at: '2026-08-12 16:10', size: '36 KB', rows: 268 },
  { id: 3, type: '学习时长', scope: '全部班级 · 近 7 日', status: 'processing', created_at: '2026-08-14 08:00', size: '-', rows: 0 },
  { id: 4, type: '词汇掌握', scope: '高三（2）班 · 第二单元', status: 'success', created_at: '2026-08-11 14:20', size: '22 KB', rows: 156 },
  { id: 5, type: '班级成绩', scope: '高三（4）班 · 全部', status: 'failed', created_at: '2026-08-10 10:05', size: '-', rows: 0 },
  { id: 6, type: '错题汇总', scope: '高二（1）班 · 全部', status: 'success', created_at: '2026-08-09 17:45', size: '18 KB', rows: 124 },
]

// ---------- 篇章背诵挖空（Day4 学生端：篇章填空练习 + 模拟 TTS） ----------

export interface RecitationBlank {
  id: number
  answer: string
  hint: string
}

export interface RecitationPiece {
  text?: string
  blank?: RecitationBlank
}

export interface RecitationExercise {
  id: number
  source_paragraph: number
  pieces: RecitationPiece[]
}

export interface MockRecitation {
  article_id: number
  exercises: RecitationExercise[]
}

// 每篇选取名句挖空；TTS 朗读段落复用 mockArticleDetails[id].paragraphs 的 original
export const mockRecitations: Record<number, MockRecitation> = {
  // 岳阳楼记
  1: {
    article_id: 1,
    exercises: [
      {
        id: 1,
        source_paragraph: 1,
        pieces: [
          { blank: { id: 1, answer: '衔', hint: '含着，连接远山' } },
          { text: '远山，' },
          { blank: { id: 2, answer: '吞', hint: '吞纳' } },
          { text: '长江，浩浩汤汤，横无' },
          { blank: { id: 3, answer: '际涯', hint: '边际' } },
        ],
      },
      {
        id: 2,
        source_paragraph: 2,
        pieces: [
          { text: '日星' },
          { blank: { id: 4, answer: '隐', hint: '隐没' } },
          { text: '曜，山岳' },
          { blank: { id: 5, answer: '潜', hint: '潜伏' } },
          { text: '形' },
        ],
      },
      {
        id: 3,
        source_paragraph: 3,
        pieces: [
          { text: '上下天光，一' },
          { blank: { id: 6, answer: '碧', hint: '青绿色' } },
          { text: '万' },
          { blank: { id: 7, answer: '顷', hint: '百亩为顷，表广阔' } },
        ],
      },
      {
        id: 4,
        source_paragraph: 4,
        pieces: [
          { text: '不以' },
          { blank: { id: 8, answer: '物', hint: '外物（环境）' } },
          { text: '喜，不以' },
          { blank: { id: 9, answer: '己', hint: '自己' } },
          { text: '悲' },
        ],
      },
      {
        id: 5,
        source_paragraph: 4,
        pieces: [
          { text: '居' },
          { blank: { id: 10, answer: '庙堂', hint: '朝廷' } },
          { text: '之高则忧其民，处' },
          { blank: { id: 11, answer: '江湖', hint: '民间、偏远之地' } },
          { text: '之远则忧其君' },
        ],
      },
      {
        id: 6,
        source_paragraph: 4,
        pieces: [
          { text: '先天下之忧而' },
          { blank: { id: 12, answer: '忧', hint: '担忧' } },
          { text: '，后天下之乐而' },
          { blank: { id: 13, answer: '乐', hint: '快乐' } },
        ],
      },
      {
        id: 7,
        source_paragraph: 4,
        pieces: [
          { blank: { id: 14, answer: '微', hint: '没有' } },
          { text: '斯人，吾谁与' },
          { blank: { id: 15, answer: '归', hint: '归依、同道' } },
        ],
      },
    ],
  },
  // 桃花源记
  2: {
    article_id: 2,
    exercises: [
      {
        id: 1,
        source_paragraph: 1,
        pieces: [
          { text: '芳草' },
          { blank: { id: 16, answer: '鲜美', hint: '鲜嫩美丽' } },
          { text: '，落英' },
          { blank: { id: 17, answer: '缤纷', hint: '繁多散落的样子' } },
        ],
      },
      {
        id: 2,
        source_paragraph: 1,
        pieces: [
          { text: '忽' },
          { blank: { id: 18, answer: '逢', hint: '遇见' } },
          { text: '桃花林，' },
          { blank: { id: 19, answer: '夹岸', hint: '两岸' } },
          { text: '数百步' },
        ],
      },
      {
        id: 3,
        source_paragraph: 2,
        pieces: [
          { text: '初极' },
          { blank: { id: 20, answer: '狭', hint: '狭窄' } },
          { text: '，才通人。复行数十步，' },
          { blank: { id: 21, answer: '豁然', hint: '开阔明亮的样子' } },
          { text: '开朗' },
        ],
      },
      {
        id: 4,
        source_paragraph: 2,
        pieces: [
          { text: '土地平' },
          { blank: { id: 22, answer: '旷', hint: '宽广' } },
          { text: '，屋舍' },
          { blank: { id: 23, answer: '俨然', hint: '整齐的样子' } },
        ],
      },
      {
        id: 5,
        source_paragraph: 2,
        pieces: [
          { text: '阡陌' },
          { blank: { id: 24, answer: '交通', hint: '交错相通' } },
          { text: '，鸡犬' },
          { blank: { id: 25, answer: '相闻', hint: '互相听得见' } },
        ],
      },
      {
        id: 6,
        source_paragraph: 3,
        pieces: [
          { text: '黄发' },
          { blank: { id: 26, answer: '垂髫', hint: '小孩' } },
          { text: '，并' },
          { blank: { id: 27, answer: '怡然', hint: '快乐的样子' } },
          { text: '自乐' },
        ],
      },
    ],
  },
  // 陋室铭
  3: {
    article_id: 3,
    exercises: [
      {
        id: 1,
        source_paragraph: 1,
        pieces: [
          { text: '山不在高，有仙则' },
          { blank: { id: 28, answer: '名', hint: '出名、有名' } },
          { text: '。水不在深，有龙则' },
          { blank: { id: 29, answer: '灵', hint: '灵异' } },
        ],
      },
      {
        id: 2,
        source_paragraph: 1,
        pieces: [
          { blank: { id: 30, answer: '斯', hint: '这' } },
          { text: '是陋室，惟吾德' },
          { blank: { id: 31, answer: '馨', hint: '芳香，指品德高尚' } },
        ],
      },
      {
        id: 3,
        source_paragraph: 2,
        pieces: [
          { text: '谈笑有' },
          { blank: { id: 32, answer: '鸿儒', hint: '博学的人' } },
          { text: '，往来无' },
          { blank: { id: 33, answer: '白丁', hint: '没有什么学问的人' } },
        ],
      },
      {
        id: 4,
        source_paragraph: 2,
        pieces: [
          { text: '无' },
          { blank: { id: 34, answer: '丝竹', hint: '管弦乐器，指奏乐声' } },
          { text: '之乱耳，无' },
          { blank: { id: 35, answer: '案牍', hint: '官府公文' } },
          { text: '之劳形' },
        ],
      },
      {
        id: 5,
        source_paragraph: 3,
        pieces: [
          { text: '南阳诸葛' },
          { blank: { id: 36, answer: '庐', hint: '草庐' } },
          { text: '，西蜀子云' },
          { blank: { id: 37, answer: '亭', hint: '亭子' } },
        ],
      },
    ],
  },
}

// ---------- 独立刷题（Day4 学生端：顺序/随机/专项/错题 四模式） ----------

export type PracticeMode = '顺序' | '随机' | '专项' | '错题'

export type PracticeTopic = '一词多义' | '古今异义' | '词义辨析'

export interface PracticeQuestion {
  id: number
  unit_id: number
  unit_name: string
  topic: PracticeTopic
  stem: string
  options: { key: string; text: string }[]
  correct_answer: string
  explanation: string
  is_wrong: boolean // 是否来自错题本（错题模式只取此类题）
}

export const mockPracticeQuestions: PracticeQuestion[] = [
  {
    id: 1,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '一词多义',
    stem: '"走"在"夸父与日逐走"中的含义是？',
    options: [
      { key: 'A', text: '行走' },
      { key: 'B', text: '跑、奔跑' },
      { key: 'C', text: '离开' },
      { key: 'D', text: '前往' },
    ],
    correct_answer: 'B',
    explanation: '"走"古义为"跑、奔跑"，今义为"行走"。"逐走"即追赶着奔跑。',
    is_wrong: true,
  },
  {
    id: 2,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '一词多义',
    stem: '"走"在"老翁逾墙走"中的含义是？',
    options: [
      { key: 'A', text: '行走' },
      { key: 'B', text: '跑、奔跑' },
      { key: 'C', text: '逃跑' },
      { key: 'D', text: '前往' },
    ],
    correct_answer: 'C',
    explanation: '"走"在此处意为"逃跑"，老翁翻墙逃走，与"逐走"的"奔跑"不同。',
    is_wrong: false,
  },
  {
    id: 3,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '古今异义',
    stem: '"兵"在"收天下之兵"中的含义是？',
    options: [
      { key: 'A', text: '士兵' },
      { key: 'B', text: '兵器' },
      { key: 'C', text: '战争' },
      { key: 'D', text: '军事' },
    ],
    correct_answer: 'B',
    explanation: '"兵"在此处意为"兵器、武器"，非"士兵"。',
    is_wrong: true,
  },
  {
    id: 4,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '古今异义',
    stem: '"亡"在"亡羊补牢"中的含义是？',
    options: [
      { key: 'A', text: '死亡' },
      { key: 'B', text: '灭亡' },
      { key: 'C', text: '丢失' },
      { key: 'D', text: '逃跑' },
    ],
    correct_answer: 'C',
    explanation: '"亡"在此处意为"丢失"，指丢了羊再去修补羊圈。',
    is_wrong: false,
  },
  {
    id: 5,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '古今异义',
    stem: '"亡"在"今亡亦死，举大计亦死"中的含义是？',
    options: [
      { key: 'A', text: '死亡' },
      { key: 'B', text: '灭亡' },
      { key: 'C', text: '丢失' },
      { key: 'D', text: '逃跑' },
    ],
    correct_answer: 'D',
    explanation: '"亡"在此处意为"逃跑"，与"亡羊补牢"的"丢失"不同。',
    is_wrong: false,
  },
  {
    id: 6,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '词义辨析',
    stem: '下列哪句中"兵"意为"兵器"？',
    options: [
      { key: 'A', text: '兵强马壮' },
      { key: 'B', text: '收天下之兵' },
      { key: 'C', text: '纸上谈兵' },
      { key: 'D', text: '兵荒马乱' },
    ],
    correct_answer: 'B',
    explanation: '"收天下之兵"中"兵"为"兵器"，其余均为"士兵、军队"之意。',
    is_wrong: false,
  },
  {
    id: 7,
    unit_id: 2,
    unit_name: '第二单元 · 唐宋诗词',
    topic: '一词多义',
    stem: '"策"在"策勋十二转"中的含义是？',
    options: [
      { key: 'A', text: '计谋' },
      { key: 'B', text: '竹简、记功' },
      { key: 'C', text: '鞭打' },
      { key: 'D', text: '策略' },
    ],
    correct_answer: 'B',
    explanation: '"策"古义为"竹简"，引申为"记功于简册"。',
    is_wrong: true,
  },
  {
    id: 8,
    unit_id: 2,
    unit_name: '第二单元 · 唐宋诗词',
    topic: '古今异义',
    stem: '"汤"在"及其日中如探汤"中的含义是？',
    options: [
      { key: 'A', text: '汤汁' },
      { key: 'B', text: '热水、开水' },
      { key: 'C', text: '汤药' },
      { key: 'D', text: '温泉' },
    ],
    correct_answer: 'B',
    explanation: '"汤"古义为"热水、开水"，今义多指"汤汁"。',
    is_wrong: true,
  },
  {
    id: 9,
    unit_id: 2,
    unit_name: '第二单元 · 唐宋诗词',
    topic: '一词多义',
    stem: '"修"在"邹忌修八尺有余"中的含义是？',
    options: [
      { key: 'A', text: '修理' },
      { key: 'B', text: '长、高' },
      { key: 'C', text: '修饰' },
      { key: 'D', text: '修养' },
    ],
    correct_answer: 'B',
    explanation: '"修"古义可指"长、高"，此处形容邹忌身高。',
    is_wrong: false,
  },
  {
    id: 10,
    unit_id: 2,
    unit_name: '第二单元 · 唐宋诗词',
    topic: '一词多义',
    stem: '"修"在"不修边幅"中的含义是？',
    options: [
      { key: 'A', text: '修理' },
      { key: 'B', text: '长、高' },
      { key: 'C', text: '修饰、装饰' },
      { key: 'D', text: '修养' },
    ],
    correct_answer: 'C',
    explanation: '"修"在此处意为"修饰、装饰"，与"邹忌修八尺"的"长、高"不同。',
    is_wrong: false,
  },
  {
    id: 11,
    unit_id: 2,
    unit_name: '第二单元 · 唐宋诗词',
    topic: '词义辨析',
    stem: '下列哪句中"汤"意为"热水"？',
    options: [
      { key: 'A', text: '汤汁' },
      { key: 'B', text: '如探汤' },
      { key: 'C', text: '汤药' },
      { key: 'D', text: '汤池' },
    ],
    correct_answer: 'B',
    explanation: '"如探汤"中"汤"为"热水、开水"，其余为"汤汁""汤药""浴池"之意。',
    is_wrong: false,
  },
  {
    id: 12,
    unit_id: 1,
    unit_name: '第一单元 · 先秦散文',
    topic: '词义辨析',
    stem: '下列哪句中"走"意为"奔跑"？',
    options: [
      { key: 'A', text: '走马观花' },
      { key: 'B', text: '夸父与日逐走' },
      { key: 'C', text: '走投无路' },
      { key: 'D', text: '走南闯北' },
    ],
    correct_answer: 'B',
    explanation: '"夸父与日逐走"中"走"为"奔跑"之本义，其余为"行走"之意。',
    is_wrong: false,
  },
]

// ---------- 错题本（Day4 学生端：错题列表 · 巩固交互 · 统计） ----------

export interface MockWrongItem {
  id: number
  question_id: number
  stem: string
  wrong_answer: string
  correct_answer: string
  wrong_time: string
  consolidated: boolean
  option_label: string // 用户选错选项文本
}

// ---------- 复习任务（Day4 学生端：今日复习 Mock） ----------

export interface MockReviewTask {
  id: number
  title: string
  source: '词汇' | '背诵' | '刷题' | '错题'
  unit: string
  deadline: string
  progress: number
  status: 'pending' | 'completed' | 'skipped'
}

export const mockReviewTasks: MockReviewTask[] = [
  {
    id: 1,
    title: '"走"字多义专项',
    source: '词汇',
    unit: '第一单元',
    deadline: '今日 18:00',
    progress: 40,
    status: 'pending',
  },
  {
    id: 2,
    title: '《岳阳楼记》全文背诵',
    source: '背诵',
    unit: '第二单元',
    deadline: '今日 20:00',
    progress: 0,
    status: 'pending',
  },
  {
    id: 3,
    title: '错题本：文言文虚词',
    source: '错题',
    unit: '综合复习',
    deadline: '今日 22:00',
    progress: 100,
    status: 'pending',
  },
  {
    id: 4,
    title: '随机刷题 20 题',
    source: '刷题',
    unit: '综合复习',
    deadline: '明日 08:00',
    progress: 0,
    status: 'pending',
  },
]

// ---------- 个人中心（Day4 学生端：用户信息 · 学习计划 · 偏好 · 报告） ----------

export interface MockProfile {
  name: string
  avatar: string
  class_name: string
  student_number: string
  streak_days: number
  total_vocab: number
  total_recite: number
  accuracy: number
}

export interface MockStudyPlan {
  daily_minutes: number
  daily_questions: number
  reminder_time: string
}

export interface MockPreference {
  font_size: '小' | '中' | '大'
  theme: '米白' | '墨绿' | '夜读'
}

export const mockProfile: MockProfile = {
  name: '李文渊',
  avatar: '渊',
  class_name: '高三（1）班',
  student_number: 'STU2026001',
  streak_days: 8,
  total_vocab: 52,
  total_recite: 4,
  accuracy: 82,
}

export const mockStudyPlan: MockStudyPlan = {
  daily_minutes: 30,
  daily_questions: 20,
  reminder_time: '19:00',
}

export const mockPreference: MockPreference = {
  font_size: '中',
  theme: '米白',
}

// ---------- 背诵报告（Day4 学生端：篇目统计 · 易错句 · 复习建议） ----------

export interface MockReportStats {
  completion: number
  blank_accuracy: number
  reading_minutes: number
  practice_count: number
}

export interface MockErrorSentence {
  id: number
  sentence: string
  error_blank: string
  correct_answer: string
  error_count: number
}

export interface MockReviewSuggestion {
  id: number
  type: '词汇' | '背诵' | '刷题'
  title: string
  reason: string
}

export interface MockRecitationReport {
  article_id: number
  title: string
  author: string
  dynasty: string
  total_chars: number
  stats: MockReportStats
  error_sentences: MockErrorSentence[]
  suggestions: MockReviewSuggestion[]
}

export const mockRecitationReport: MockRecitationReport = {
  article_id: 1,
  title: '岳阳楼记',
  author: '范仲淹',
  dynasty: '北宋',
  total_chars: 368,
  stats: {
    completion: 80,
    blank_accuracy: 90,
    reading_minutes: 24,
    practice_count: 3,
  },
  error_sentences: [
    {
      id: 1,
      sentence: '衔远山，吞长江，浩浩汤汤，横无际涯',
      error_blank: '极涯',
      correct_answer: '际涯',
      error_count: 3,
    },
    {
      id: 2,
      sentence: '日星隐曜，山岳潜形',
      error_blank: '隐跃',
      correct_answer: '隐曜',
      error_count: 2,
    },
    {
      id: 3,
      sentence: '上下天光，一碧万顷',
      error_blank: '壁',
      correct_answer: '碧',
      error_count: 2,
    },
    {
      id: 4,
      sentence: '长烟一空，皓月千里',
      error_blank: '浩',
      correct_answer: '皓',
      error_count: 1,
    },
  ],
  suggestions: [
    {
      id: 1,
      type: '背诵',
      title: '重背第三段「春和景明」',
      reason: '该段挖空正确率仅 60%，建议结合译文反复诵读',
    },
    {
      id: 2,
      type: '词汇',
      title: '复习「际涯」「皓月」等高频错词',
      reason: '这些词在多次练习中均出现错误，需强化记忆',
    },
    {
      id: 3,
      type: '刷题',
      title: '完成《岳阳楼记》专项选择题 10 题',
      reason: '通过选择题巩固词义理解，提升整体正确率',
    },
  ],
}

// ---------- 训练报告（Day4 学生端：总览 · 四维度对比 · CSS 模拟图表） ----------

export interface MockPracticeOverview {
  total_questions: number
  avg_accuracy: number
  total_minutes: number
  streak_days: number
}

export interface MockPracticeBar {
  label: string
  value: number // 百分比 0~100，用于条形图长度
  count: number // 练习题量
}

export interface MockPracticeReport {
  overview: MockPracticeOverview
  by_type: MockPracticeBar[]
  by_knowledge: MockPracticeBar[]
  by_article: MockPracticeBar[]
  by_time: MockPracticeBar[]
}

export const mockPracticeReport: MockPracticeReport = {
  overview: {
    total_questions: 248,
    avg_accuracy: 84,
    total_minutes: 312,
    streak_days: 8,
  },
  by_type: [
    { label: '单选题', value: 88, count: 120 },
    { label: '多选题', value: 72, count: 48 },
    { label: '填空题', value: 91, count: 56 },
    { label: '判断题', value: 95, count: 24 },
  ],
  by_knowledge: [
    { label: '一词多义', value: 79, count: 68 },
    { label: '古今异义', value: 86, count: 52 },
    { label: '词义辨析', value: 73, count: 44 },
    { label: '虚词用法', value: 92, count: 38 },
    { label: '特殊句式', value: 68, count: 46 },
  ],
  by_article: [
    { label: '岳阳楼记', value: 90, count: 62 },
    { label: '桃花源记', value: 82, count: 54 },
    { label: '陋室铭', value: 88, count: 38 },
    { label: '醉翁亭记', value: 71, count: 48 },
    { label: '爱莲说', value: 85, count: 46 },
  ],
  by_time: [
    { label: '本周', value: 87, count: 68 },
    { label: '上周', value: 81, count: 62 },
    { label: '两周前', value: 76, count: 54 },
    { label: '三周前', value: 84, count: 64 },
  ],
}

// ---------- 管理端 · 教师账号管理（A-27） ----------

export interface MockTeacherAccount {
  id: number
  name: string
  account: string
  class_names: string
  status: '正常' | '已禁用'
  created_at: string
}

export const mockTeacherAccounts: MockTeacherAccount[] = [
  { id: 1, name: '王夫子', account: 'teacher_wang', class_names: '高三（1）班、高三（2）班', status: '正常', created_at: '2026-07-01' },
  { id: 2, name: '李先生', account: 'teacher_li', class_names: '高二（3）班', status: '正常', created_at: '2026-07-03' },
  { id: 3, name: '赵西席', account: 'teacher_zhao', class_names: '高一（1）班、高一（4）班', status: '已禁用', created_at: '2026-06-20' },
  { id: 4, name: '陈西宾', account: 'teacher_chen', class_names: '高三（3）班', status: '正常', created_at: '2026-07-10' },
  { id: 5, name: '周讲郎', account: 'teacher_zhou', class_names: '高二（1）班、高二（2）班', status: '正常', created_at: '2026-07-12' },
]

// ---------- 管理端 · 全局内容管理（A-28） ----------

export type ContentType = '篇目' | '词条' | '题库'
export type ContentStatus = '已发布' | '已下架' | '草稿'

export interface MockContentItem {
  id: number
  title: string
  type: ContentType
  status: ContentStatus
  updated_at: string
  author: string
}

export const mockContentList: MockContentItem[] = [
  { id: 1, title: '岳阳楼记', type: '篇目', status: '已发布', updated_at: '2026-08-10 14:32', author: '王夫子' },
  { id: 2, title: '桃花源记', type: '篇目', status: '已发布', updated_at: '2026-08-09 09:18', author: '李先生' },
  { id: 3, title: '陋室铭', type: '篇目', status: '已下架', updated_at: '2026-08-05 20:02', author: '王夫子' },
  { id: 4, title: '「会当凌绝顶」一词多义', type: '词条', status: '已发布', updated_at: '2026-08-12 11:47', author: '陈西宾' },
  { id: 5, title: '「去」古今异义辨析', type: '词条', status: '草稿', updated_at: '2026-08-13 16:01', author: '李先生' },
  { id: 6, title: '「妻子」家庭称谓演变', type: '词条', status: '已发布', updated_at: '2026-08-07 10:25', author: '赵西席' },
  { id: 7, title: '高三文言专项：实词辨析卷', type: '题库', status: '已发布', updated_at: '2026-08-11 15:33', author: '陈西宾' },
  { id: 8, title: '高二期末冲刺：虚词综合卷', type: '题库', status: '已下架', updated_at: '2026-08-01 08:10', author: '周讲郎' },
  { id: 9, title: '高一入学摸底卷', type: '题库', status: '草稿', updated_at: '2026-08-13 21:44', author: '王夫子' },
  { id: 10, title: '醉翁亭记', type: '篇目', status: '已发布', updated_at: '2026-08-08 13:20', author: '周讲郎' },
  { id: 11, title: '「然则」逻辑连接词详解', type: '词条', status: '已发布', updated_at: '2026-08-06 17:08', author: '陈西宾' },
  { id: 12, title: '高三月考·名篇默写套卷', type: '题库', status: '已发布', updated_at: '2026-08-12 22:56', author: '李先生' },
]

// ---------- 管理端 · 系统参数配置（A-29） ----------

export interface MockSystemConfig {
  pass_threshold: number       // 通关正确率阈值（%）
  review_interval_1: number    // 第一次复习间隔（天）
  review_interval_2: number    // 第二次复习间隔（天）
  review_interval_3: number    // 第三次复习间隔（天）
  daily_question_limit: number // 每日刷题上限
  daily_time_limit: number     // 每日学习时长上限（分钟）
  tts_speed: number            // TTS 默认语速（倍）
  blank_ratio: number          // 挖空比例（%）
}

export const mockSystemConfig: MockSystemConfig = {
  pass_threshold: 80,
  review_interval_1: 1,
  review_interval_2: 3,
  review_interval_3: 7,
  daily_question_limit: 80,
  daily_time_limit: 90,
  tts_speed: 1.0,
  blank_ratio: 30,
}

// ---------- 管理端 · 审计日志（A-30） ----------

export type AuditAction = '登录' | '登出' | '密码重置' | '内容发布' | '内容下架' | '账号创建' | '账号禁用' | '参数修改'

export interface MockAuditLog {
  id: number
  time: string
  operator: string
  action: AuditAction
  detail: string
  ip: string
}

export const mockAuditLogs: MockAuditLog[] = [
  { id: 1,  time: '2026-08-14 22:31:08', operator: 'admin',          action: '登录',       detail: '管理端登录', ip: '192.168.1.10' },
  { id: 2,  time: '2026-08-14 22:18:45', operator: '王夫子',          action: '内容发布',   detail: '发布篇目《岳阳楼记》', ip: '192.168.1.21' },
  { id: 3,  time: '2026-08-14 21:55:12', operator: 'admin',          action: '密码重置',   detail: '重置教师账号 teacher_zhao', ip: '192.168.1.10' },
  { id: 4,  time: '2026-08-14 21:30:03', operator: '陈西宾',          action: '内容发布',   detail: '发布题库《高三文言专项：实词辨析卷》', ip: '192.168.1.33' },
  { id: 5,  time: '2026-08-14 20:44:27', operator: '李先生',          action: '内容下架',   detail: '下架篇目《陋室铭》', ip: '192.168.1.22' },
  { id: 6,  time: '2026-08-14 18:12:55', operator: 'admin',          action: '账号创建',   detail: '创建教师账号 teacher_chen', ip: '192.168.1.10' },
  { id: 7,  time: '2026-08-14 17:08:33', operator: '王夫子',          action: '登出',       detail: '教师端登出', ip: '192.168.1.21' },
  { id: 8,  time: '2026-08-14 16:50:19', operator: 'admin',          action: '参数修改',   detail: '修改通关正确率阈值 75% → 80%', ip: '192.168.1.10' },
  { id: 9,  time: '2026-08-14 15:22:41', operator: '周讲郎',          action: '登录',       detail: '教师端登录', ip: '192.168.1.35' },
  { id: 10, time: '2026-08-14 14:03:07', operator: 'admin',          action: '账号禁用',   detail: '禁用教师账号 teacher_zhao', ip: '192.168.1.10' },
  { id: 11, time: '2026-08-14 11:45:30', operator: '陈西宾',          action: '内容发布',   detail: '发布词条《「然则」逻辑连接词详解》', ip: '192.168.1.33' },
  { id: 12, time: '2026-08-14 10:18:52', operator: '李先生',          action: '登录',       detail: '教师端登录', ip: '192.168.1.22' },
  { id: 13, time: '2026-08-13 22:01:14', operator: 'admin',          action: '参数修改',   detail: '修改复习间隔天数 5 → 7', ip: '192.168.1.10' },
  { id: 14, time: '2026-08-13 19:33:28', operator: '王夫子',          action: '内容发布',   detail: '发布篇目《醉翁亭记》', ip: '192.168.1.21' },
  { id: 15, time: '2026-08-13 16:47:55', operator: '赵西席',          action: '登出',       detail: '教师端登出', ip: '192.168.1.28' },
]


export const mockWrongList: MockWrongItem[] = [
  {
    id: 1,
    question_id: 1,
    stem: '"走"在"夸父与日逐走"中的含义是？',
    wrong_answer: 'A',
    correct_answer: 'B',
    wrong_time: '2026-08-10 14:23',
    consolidated: true,
    option_label: '行走',
  },
  {
    id: 2,
    question_id: 3,
    stem: '"兵"在"收天下之兵"中的含义是？',
    wrong_answer: 'A',
    correct_answer: 'B',
    wrong_time: '2026-08-10 15:07',
    consolidated: false,
    option_label: '士兵',
  },
  {
    id: 3,
    question_id: 7,
    stem: '"策"在"策勋十二转"中的含义是？',
    wrong_answer: 'A',
    correct_answer: 'B',
    wrong_time: '2026-08-11 09:41',
    consolidated: true,
    option_label: '计谋',
  },
  {
    id: 4,
    question_id: 8,
    stem: '"汤"在"及其日中如探汤"中的含义是？',
    wrong_answer: 'A',
    correct_answer: 'B',
    wrong_time: '2026-08-11 10:18',
    consolidated: false,
    option_label: '汤汁',
  },
  {
    id: 5,
    question_id: 5,
    stem: '"亡"在"今亡亦死，举大计亦死"中的含义是？',
    wrong_answer: 'C',
    correct_answer: 'D',
    wrong_time: '2026-08-12 16:02',
    consolidated: false,
    option_label: '丢失',
  },
  {
    id: 6,
    question_id: 6,
    stem: '下列哪句中"兵"意为"兵器"？',
    wrong_answer: 'C',
    correct_answer: 'B',
    wrong_time: '2026-08-12 17:30',
    consolidated: true,
    option_label: '纸上谈兵',
  },
  {
    id: 7,
    question_id: 9,
    stem: '"修"在"邹忌修八尺有余"中的含义是？',
    wrong_answer: 'A',
    correct_answer: 'B',
    wrong_time: '2026-08-13 08:55',
    consolidated: false,
    option_label: '修理',
  },
  {
    id: 8,
    question_id: 11,
    stem: '下列哪句中"汤"意为"热水"？',
    wrong_answer: 'C',
    correct_answer: 'B',
    wrong_time: '2026-08-13 11:44',
    consolidated: false,
    option_label: '汤药',
  },
]
