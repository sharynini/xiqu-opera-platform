/**
 * 剧目主题海报（按剧目名称定制 SVG）
 */
const CATEGORY_COLORS = {
  京剧: { from: '#C62D2D', to: '#1A0A0A', accent: '#D4AF37' },
  昆曲: { from: '#2E5A88', to: '#0F1F33', accent: '#E8C4D4' },
  越剧: { from: '#7CBAA5', to: '#1E3D35', accent: '#F5E6D3' },
  黄梅戏: { from: '#D4AF37', to: '#4A3A10', accent: '#FFF8E7' },
  豫剧: { from: '#8B4513', to: '#2A1508', accent: '#FFD700' },
  川剧: { from: '#6B0000', to: '#1A0000', accent: '#FF6B6B' },
  晋剧: { from: '#4A5568', to: '#1A202C', accent: '#CBD5E0' },
  秦腔: { from: '#1A1A1A', to: '#000000', accent: '#E53E3E' },
  粤剧: { from: '#E8453C', to: '#4A1510', accent: '#FFD700' },
  评剧: { from: '#B5651D', to: '#3B1F0A', accent: '#FFE4B5' }
}

const OPERA_THEMES = {
  霸王别姬: { symbol: '⚔', tagline: '项王末路 · 虞姬殉情', pattern: 'plum' },
  贵妃醉酒: { symbol: '🌙', tagline: '梅派经典 · 百花独酌', pattern: 'moon' },
  牡丹亭: { symbol: '🌸', tagline: '游园惊梦 · 生死不渝', pattern: 'peony' },
  长生殿: { symbol: '🏯', tagline: '马嵬遗恨 · 月宫重逢', pattern: 'palace' },
  桃花扇: { symbol: '🪭', tagline: '血染桃花 · 南明遗恨', pattern: 'fan' },
  天仙配: { symbol: '🕊', tagline: '鹊桥相会 · 夫妻双双', pattern: 'cloud' },
  女驸马: { symbol: '👑', tagline: '女扮男装 · 巧配姻缘', pattern: 'crown' },
  梁山伯与祝英台: { symbol: '🦋', tagline: '化蝶双飞 · 千古绝恋', pattern: 'butterfly' },
  西厢记: { symbol: '📜', tagline: '红娘牵线 · 有情人终成眷属', pattern: 'scroll' },
  红楼梦: { symbol: '🌺', tagline: '木石前盟 · 金陵遗梦', pattern: 'jade' },
  花木兰: { symbol: '🗡', tagline: '替父从军 · 巾帼英雄', pattern: 'spear' },
  穆桂英挂帅: { symbol: '🚩', tagline: '挂帅出征 · 大破天门', pattern: 'flag' },
  变脸: { symbol: '🎭', tagline: '变脸绝技 · 川剧瑰宝', pattern: 'mask' },
  白蛇传: { symbol: '🐍', tagline: '水漫金山 · 千年等一回', pattern: 'wave' },
  彩楼记: { symbol: '🏮', tagline: '彩楼招亲 · 糟糠之妻', pattern: 'lantern' },
  打金枝: { symbol: '👸', tagline: '驸马打金枝 · 代宗明理', pattern: 'crown' },
  四郎探母: { symbol: '🎖', tagline: '杨门忠烈 · 探母归宋', pattern: 'flag' },
  空城计: { symbol: '🎵', tagline: '城楼抚琴 · 智退司马', pattern: 'city' },
  三岔口: { symbol: '⚡', tagline: '暗夜武斗 · 经典短打', pattern: 'lightning' },
  七品芝麻官: { symbol: '⚖', tagline: '七品知县 · 为民做主', pattern: 'scale' },
  智取威虎山: { symbol: '🏔', tagline: '深入虎穴 · 智取威虎', pattern: 'mountain' },
  锁麟囊: { symbol: '👛', tagline: '春秋亭赠囊 · 善有善报', pattern: 'lantern' },
  定军山: { symbol: '🗡', tagline: '老将黄忠 · 刀劈夏侯', pattern: 'flag' },
  野猪林: { symbol: '❄', tagline: '风雪山神庙 · 逼上梁山', pattern: 'mountain' },
  将相和: { symbol: '🤝', tagline: '完璧归赵 · 负荆请罪', pattern: 'palace' },
  铡美案: { symbol: '⚖', tagline: '铁面包公 · 不畏权贵', pattern: 'scale' },
  赵氏孤儿: { symbol: '📜', tagline: '舍子救孤 · 十五年复仇', pattern: 'scroll' },
  拾玉镯: { symbol: '💍', tagline: '门前拾镯 · 一见钟情', pattern: 'peony' },
  借东风: { symbol: '🌬', tagline: '七星坛前 · 万事俱备', pattern: 'cloud' },
  甘露寺: { symbol: '🏯', tagline: '甘露相亲 · 赔了夫人又折兵', pattern: 'palace' },
  六月雪: { symbol: '❄', tagline: '窦娥含冤 · 六月飞雪', pattern: 'cloud' },
  挑滑车: { symbol: '🛡', tagline: '单骑冲阵 · 力挑铁车', pattern: 'flag' },
  穆柯寨: { symbol: '🏹', tagline: '阵前招亲 · 献木破阵', pattern: 'spear' },
  红灯记: { symbol: '🏮', tagline: '红灯高举 · 祖孙三代', pattern: 'lantern' },
  十五贯: { symbol: '🪙', tagline: '况钟断案 · 平反冤狱', pattern: 'scale' },
  玉簪记: { symbol: '🎐', tagline: '琴挑偷诗 · 秋江送别', pattern: 'wave' },
  琵琶记: { symbol: '🪕', tagline: '糟糠自厌 · 琵琶寻夫', pattern: 'scroll' },
  祥林嫂: { symbol: '🕯', tagline: '祝福之夜 · 旧时代的悲歌', pattern: 'default' },
  碧玉簪: { symbol: '📍', tagline: '一簪蒙冤 · 送凤冠', pattern: 'jade' },
  追鱼: { symbol: '🐟', tagline: '鲤鱼化人 · 拔鳞断仙', pattern: 'wave' },
  五女拜寿: { symbol: '🍑', tagline: '寿堂冷暖 · 世态人心', pattern: 'peony' },
  孔雀东南飞: { symbol: '🦚', tagline: '磐石蒲苇 · 生死相守', pattern: 'butterfly' },
  打猪草: { symbol: '🌿', tagline: '田间对花 · 乡土童趣', pattern: 'default' },
  夫妻观灯: { symbol: '🏮', tagline: '元宵观灯 · 小两口逗乐', pattern: 'lantern' },
  牛郎织女: { symbol: '🌌', tagline: '鹊桥相会 · 七夕之约', pattern: 'cloud' },
  朝阳沟: { symbol: '🌄', tagline: '扎根山乡 · 青春抉择', pattern: 'mountain' },
  秋江: { symbol: '🛶', tagline: '江上追舟 · 艄翁逗趣', pattern: 'wave' },
  三滴血: { symbol: '🩸', tagline: '滴血认亲 · 书呆误人', pattern: 'scale' },
  游西湖: { symbol: '🔥', tagline: '美哉少年 · 鬼魂复仇', pattern: 'lantern' },
  帝女花: { symbol: '🌸', tagline: '含樟树下 · 香夭殉国', pattern: 'peony' },
  紫钗记: { symbol: '🪮', tagline: '灯街拾钗 · 侠客圆缘', pattern: 'jade' },
  群英会: { symbol: '🍶', tagline: '蒋干盗书 · 草船借箭', pattern: 'wave' },
  玉堂春: { symbol: '📿', tagline: '苏三起解 · 三堂会审', pattern: 'plum' },
  秦琼卖马: { symbol: '🐎', tagline: '英雄落难 · 潞州卖马', pattern: 'mountain' },
  坐楼杀惜: { symbol: '🗡', tagline: '招文袋失 · 怒杀婆惜', pattern: 'lantern' },
  武家坡: { symbol: '🏚', tagline: '寒窑十八年 · 夫妻重逢', pattern: 'moon' },
  文昭关: { symbol: '🌕', tagline: '一夜白头 · 混出昭关', pattern: 'moon' },
  捉放曹: { symbol: '🔪', tagline: '中牟捉曹 · 宿店悔恨', pattern: 'default' },
  大闹天宫: { symbol: '🐒', tagline: '齐天大圣 · 搅乱蟠桃', pattern: 'cloud' },
  打渔杀家: { symbol: '🎣', tagline: '父女打渔 · 被逼杀家', pattern: 'wave' },
  击鼓骂曹: { symbol: '🥁', tagline: '渔阳三挝 · 当堂骂曹', pattern: 'default' },
  春闺梦: { symbol: '🌙', tagline: '闺中一梦 · 无定河边', pattern: 'moon' },
  长坂坡: { symbol: '🐉', tagline: '单骑救主 · 七进七出', pattern: 'flag' },
  二进宫: { symbol: '🔨', tagline: '忠臣保国 · 托孤杨波', pattern: 'palace' },
  浣纱记: { symbol: '🧺', tagline: '浣纱定情 · 泛舟五湖', pattern: 'wave' },
  千忠戮: { symbol: '👘', tagline: '一担山河 · 流亡天涯', pattern: 'mountain' },
  风筝误: { symbol: '🪁', tagline: '风筝题诗 · 将错就错', pattern: 'cloud' },
  墙头马上: { symbol: '🐴', tagline: '墙头一望 · 私奔七年', pattern: 'plum' },
  珍珠塔: { symbol: '🗼', tagline: '赠塔情深 · 道情讽姑', pattern: 'jade' },
  盘夫索夫: { symbol: '💡', tagline: '洞房盘夫 · 深明大义', pattern: 'lantern' },
  情探: { symbol: '👻', tagline: '海神庙誓 · 鬼魂情探', pattern: 'wave' },
  柳毅传书: { symbol: '🐲', tagline: '泾河牧羊 · 洞庭传书', pattern: 'wave' },
  孟丽君: { symbol: '🎓', tagline: '女扮男装 · 官拜丞相', pattern: 'scroll' },
  徽州女人: { symbol: '🏠', tagline: '一生守候 · 三十五年', pattern: 'default' },
  三哭殿: { symbol: '😢', tagline: '金殿三哭 · 太宗明断', pattern: 'palace' },
  寇准背靴: { symbol: '👢', tagline: '夜探天波府 · 背靴跟踪', pattern: 'lantern' },
  刘巧儿: { symbol: '💐', tagline: '婚姻自主 · 巧儿自己找婆家', pattern: 'peony' },
  花为媒: { symbol: '🌷', tagline: '报花名 · 洞房巧配', pattern: 'peony' },
  杨三姐告状: { symbol: '📯', tagline: '开棺验尸 · 为姐申冤', pattern: 'scale' },
  小二黑结婚: { symbol: '💞', tagline: '自由恋爱 · 新风破旧俗', pattern: 'butterfly' },
  蝴蝶杯: { symbol: '🦋', tagline: '龟山救难 · 蝴蝶为媒', pattern: 'butterfly' }
}

/** 没有专属主题的剧目：按剧种给默认图标 */
const CATEGORY_SYMBOLS = {
  京剧: '🎭', 昆曲: '🌸', 越剧: '🪷', 黄梅戏: '🌼', 豫剧: '🥁',
  川剧: '🔥', 晋剧: '🏮', 秦腔: '🪘', 粤剧: '🌺', 评剧: '🎶'
}

/** 未定义的图案类型按剧名哈希挑一个，保证同一剧目每次生成的封面一致、不同剧目有所区分 */
const FALLBACK_PATTERNS = ['plum', 'moon', 'peony', 'butterfly', 'mask', 'wave', 'cloud', 'default']

function hashString(str) {
  let h = 0
  for (let i = 0; i < (str || '').length; i++) {
    h = (h * 31 + str.charCodeAt(i)) >>> 0
  }
  return h
}

function drawPattern(type, color, accent) {
  const patterns = {
    plum: `<circle cx="60" cy="80" r="28" fill="${accent}" opacity="0.15"/>
      <circle cx="340" cy="420" r="40" fill="${accent}" opacity="0.1"/>
      <path d="M50 120 Q80 100 110 120" stroke="${accent}" stroke-width="2" fill="none" opacity="0.4"/>`,
    moon: `<circle cx="320" cy="90" r="45" fill="${accent}" opacity="0.25"/>
      <circle cx="335" cy="85" r="40" fill="url(#g)" opacity="0.9"/>`,
    peony: `<circle cx="70" cy="430" r="35" fill="${accent}" opacity="0.2"/>
      <circle cx="55" cy="415" r="18" fill="${accent}" opacity="0.15"/>
      <circle cx="85" cy="415" r="18" fill="${accent}" opacity="0.15"/>`,
    butterfly: `<ellipse cx="100" cy="100" rx="30" ry="20" fill="${accent}" opacity="0.2" transform="rotate(-20 100 100)"/>
      <ellipse cx="130" cy="100" rx="30" ry="20" fill="${accent}" opacity="0.2" transform="rotate(20 130 100)"/>`,
    mask: `<circle cx="80" cy="90" r="35" fill="${accent}" opacity="0.15"/>
      <circle cx="320" cy="90" r="28" fill="${color}" opacity="0.3"/>
      <circle cx="320" cy="90" r="28" fill="none" stroke="${accent}" stroke-width="2" opacity="0.5"/>`,
    wave: `<path d="M0 450 Q100 420 200 450 T400 450 L400 500 L0 500Z" fill="${accent}" opacity="0.15"/>`,
    cloud: `<ellipse cx="300" cy="80" rx="50" ry="25" fill="${accent}" opacity="0.2"/>
      <ellipse cx="330" cy="75" rx="35" ry="20" fill="${accent}" opacity="0.15"/>`,
    default: `<circle cx="50" cy="450" r="60" fill="${accent}" opacity="0.08"/>
      <circle cx="350" cy="50" r="40" fill="${accent}" opacity="0.1"/>`
  }
  return patterns[type]
}

function buildThemedSvg(name, category, era) {
  const theme = OPERA_THEMES[name] || {}
  const colors = CATEGORY_COLORS[category] || CATEGORY_COLORS['京剧']
  const symbol = theme.symbol || CATEGORY_SYMBOLS[category] || '🎭'
  const tagline = theme.tagline || [category, era].filter(Boolean).join(' · ')
  const displayName = (name || category).slice(0, 6)
  const fallbackPattern = FALLBACK_PATTERNS[hashString(name) % FALLBACK_PATTERNS.length]
  const pattern = drawPattern(theme.pattern, colors.from, colors.accent)
    || drawPattern(fallbackPattern, colors.from, colors.accent)

  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="500" viewBox="0 0 400 500">
    <defs>
      <linearGradient id="g" x1="0" y1="0" x2="0.6" y2="1">
        <stop offset="0%" stop-color="${colors.from}"/>
        <stop offset="100%" stop-color="${colors.to}"/>
      </linearGradient>
      <linearGradient id="shine" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="${colors.accent}" stop-opacity="0.3"/>
        <stop offset="100%" stop-color="${colors.accent}" stop-opacity="0"/>
      </linearGradient>
    </defs>
    <rect width="400" height="500" fill="url(#g)"/>
    <rect width="400" height="500" fill="url(#shine)"/>
    ${pattern}
    <rect x="20" y="20" width="360" height="460" fill="none" stroke="${colors.accent}" stroke-width="1.5" opacity="0.35" rx="4"/>
    <line x1="40" y1="380" x2="360" y2="380" stroke="${colors.accent}" stroke-width="1" opacity="0.4"/>
    <text x="200" y="220" fill="${colors.accent}" font-size="72" text-anchor="middle" font-family="serif">${symbol}</text>
    <text x="200" y="310" fill="#F5F5F0" font-size="26" text-anchor="middle" font-family="KaiTi,STKaiti,serif" letter-spacing="4">${displayName}</text>
    <text x="200" y="350" fill="rgba(255,255,255,0.75)" font-size="14" text-anchor="middle" font-family="KaiTi,serif">${tagline}</text>
    <rect x="140" y="400" width="120" height="28" rx="14" fill="${colors.accent}" opacity="0.2"/>
    <text x="200" y="420" fill="${colors.accent}" font-size="13" text-anchor="middle" font-weight="600">${category || '戏曲'}</text>
  </svg>`

  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`
}

export function getOperaImage(opera) {
  const url = opera?.imageUrl
  if (url && !url.includes('unsplash.com') && !url.includes('placeholder')) {
    return url
  }
  return buildThemedSvg(opera?.name, opera?.category, opera?.era)
}

export const CATEGORY_NAV = [
  { name: '京剧', icon: '👑', color: '#C62D2D' },
  { name: '昆曲', icon: '🌸', color: '#2E5A88' },
  { name: '越剧', icon: '💃', color: '#7CBAA5' },
  { name: '黄梅戏', icon: '🌺', color: '#D4AF37' },
  { name: '豫剧', icon: '🎪', color: '#8B4513' },
  { name: '川剧', icon: '🔥', color: '#6B0000' },
  { name: '秦腔', icon: '🪘', color: '#1A1A1A' },
  { name: '粤剧', icon: '🌺', color: '#E8453C' },
  { name: '评剧', icon: '🎶', color: '#B5651D' }
]
