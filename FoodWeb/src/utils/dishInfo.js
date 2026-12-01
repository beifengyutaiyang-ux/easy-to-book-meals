/**
 * 菜品结构化信息（B2）前端共用逻辑：过敏原统一选项、清洗与校验。
 *
 * 与后端规则对齐（B2 阶段一收官，DishInfoUtils.java / FoodService.validateDishInfo）：
 * - 清洗：trim、去空、去重（保留首次出现顺序）；校验在清洗后的值上做。
 * - 限值：每列表最多 20 条、单条最多 50 字、饮食备注最多 200 字；超限拒绝，不截断。
 * - 后端是最后一道防线：前端先拦住并给出明确提示，后端 400 仍会拒绝非法提交。
 *
 * 两入口（EditDishView 编辑页、CreateDishesCard 新建卡片）共用本文件，
 * 不得各自写一份选项或校验逻辑。
 */

/** 过敏原统一固定选项（GPT 裁定，录入辅助，非完整目录，不构成食品安全认证） */
export const ALLERGEN_OPTIONS = [
  '花生',
  '坚果',
  '牛奶',
  '鸡蛋',
  '大豆',
  '小麦',
  '鱼类',
  '甲壳类',
  '软体动物',
  '芝麻',
]

/** 与后端一致的限值（DishInfoUtils 常量） */
export const DISH_INFO_LIMITS = {
  /** 每列表最多条数 */
  MAX_ITEMS: 20,
  /** 列表单条最多字数 */
  MAX_ITEM_LENGTH: 50,
  /** 饮食备注最多字数 */
  MAX_NOTE_LENGTH: 200,
}

/** 字段中文名（与后端 400 提示文案保持一致） */
export const DISH_INFO_LABELS = {
  ingredients: '原料',
  allergens: '过敏原',
  dietaryWarnings: '忌口提醒',
  dietaryNote: '饮食备注',
}

/** 三个列表字段的键 */
export const DISH_INFO_LIST_KEYS = ['ingredients', 'allergens', 'dietaryWarnings']

/**
 * 清洗一个字符串列表：trim、去空、去重（保留首次出现顺序）。
 * 与后端 cleanStringList 同口径；只修格式，不做限值判断。
 */
export const cleanStringList = (list) => {
  if (!Array.isArray(list)) return []
  const seen = new Set()
  const out = []
  for (const item of list) {
    if (typeof item !== 'string') continue
    const v = item.trim()
    if (!v || seen.has(v)) continue
    seen.add(v)
    out.push(v)
  }
  return out
}

/** 清洗饮食备注：trim，空白按空字符串计 */
export const cleanNote = (note) => (typeof note === 'string' ? note.trim() : '')

/**
 * 校验四个字段（在清洗后的值上计限，与后端 validateDishInfo 同口径）。
 * @param {{ ingredients?: string[], allergens?: string[], dietaryWarnings?: string[], dietaryNote?: string }} info
 * @returns {string[]} 错误提示列表（空数组表示通过）；提示文案与后端 400 message 一致
 */
export const validateDishInfo = (info = {}) => {
  const errors = []
  for (const key of DISH_INFO_LIST_KEYS) {
    const label = DISH_INFO_LABELS[key]
    const cleaned = cleanStringList(info[key])
    if (cleaned.length > DISH_INFO_LIMITS.MAX_ITEMS) {
      errors.push(`${label}最多填写 ${DISH_INFO_LIMITS.MAX_ITEMS} 条`)
      continue
    }
    const over = cleaned.findIndex((v) => v.length > DISH_INFO_LIMITS.MAX_ITEM_LENGTH)
    if (over > -1) {
      errors.push(`${label}第 ${over + 1} 条超过 ${DISH_INFO_LIMITS.MAX_ITEM_LENGTH} 字`)
    }
  }
  const note = cleanNote(info.dietaryNote)
  if (note.length > DISH_INFO_LIMITS.MAX_NOTE_LENGTH) {
    errors.push(`饮食备注最多 ${DISH_INFO_LIMITS.MAX_NOTE_LENGTH} 字`)
  }
  return errors
}

/**
 * 把后端返回的菜品对象里的 4 个字段归一化为前端表单形态。
 * 后端 GET 返回真实数组；老数据为 null 时归一化为空数组/空字符串。
 * 兼容 JSON 文本形态（GET 原样回传等场景），解析失败按空处理。
 */
export const normalizeDishInfo = (food = {}) => {
  const toList = (v) => {
    if (Array.isArray(v)) return cleanStringList(v)
    if (typeof v === 'string' && v.trim()) {
      try {
        const parsed = JSON.parse(v)
        return Array.isArray(parsed) ? cleanStringList(parsed) : []
      } catch {
        return []
      }
    }
    return []
  }
  return {
    ingredients: toList(food.ingredients),
    allergens: toList(food.allergens),
    dietaryWarnings: toList(food.dietaryWarnings),
    dietaryNote: cleanNote(food.dietaryNote),
  }
}

/** 四个字段是否已有任意内容（用于折叠区默认展开与摘要） */
export const hasDishInfo = (info = {}) => {
  const norm = normalizeDishInfo(info)
  return (
    norm.ingredients.length > 0 ||
    norm.allergens.length > 0 ||
    norm.dietaryWarnings.length > 0 ||
    norm.dietaryNote.length > 0
  )
}
