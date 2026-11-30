/**
 * 规格组“有效性”判断（B1 P0-2，顾客端与商家端共用同一份判断，避免入口与弹窗不一致）。
 *
 * 背景：真实数据里存在规格组 id 存在、但规格组名称与选项值名称均为空的
 * “空名规格组”（如演示库 102 店菜 252/253 的 SKU specs "[202]"/"[203]"）。
 * 旧逻辑只看 parseSpecs(s).length > 0，会把这类 SKU 当成有规格，
 * 弹窗里渲染出一个没有文字的金色圆点，要求顾客选择一个实际上不存在的规格。
 *
 * 规则（GPT 复核意见）：
 * - 规格组名称为空、选项值为空 → 视为无规格；
 * - 规格组名称或有效选项值存在 → 视为有规格。
 * 补充：选项值名称是顾客实际看到、实际点的胶囊文字；一个规格组即使组名非空，
 * 若其全部选项值均为空名，也渲染不出任何可选胶囊，同样按无规格处理，
 * 否则顾客仍会看到空圆点。
 */

/** 解析 SKU 的 specs（规格值 id 的 JSON 数组），失败按无规格处理 */
export const parseSpecs = (sku) => {
  try {
    const v = JSON.parse(sku?.specs || '[]')
    return Array.isArray(v) ? v : []
  } catch {
    return []
  }
}

const specValueName = (v) => String(v?.name ?? '').trim()

/** 规格值是否有效：名称非空（能渲染成可选择的胶囊） */
export const isEffectiveSpecValue = (v) => specValueName(v).length > 0

/**
 * 规格组是否有效：至少含一个有效规格值（名称非空的选项值）。
 * 组名与选项值均为空 → 无效；存在有效选项值 → 有效。
 * 组名非空、但全部选项值均为空名时同样无效：没有可渲染、可选择的胶囊，
 * 顾客仍会看到空圆点。
 */
export const isEffectiveSpecGroup = (g) => {
  if (!g) return false
  return (g.values || []).some(isEffectiveSpecValue)
}

/** SKU 引用到的有效规格值 id（名称非空、且属于其规格组） */
export const effectiveSpecIdsOf = (sku, groups) => {
  const ids = parseSpecs(sku)
  if (ids.length === 0) return []
  const byId = new Map()
  ;(groups || []).forEach((g) => (g.values || []).forEach((v) => byId.set(v.id, v)))
  return ids.filter((id) => isEffectiveSpecValue(byId.get(id)))
}

/** SKU 是否为有效规格 SKU（至少引用一个有效规格值） */
export const hasEffectiveSpecs = (sku, groups) => effectiveSpecIdsOf(sku, groups).length > 0

/**
 * 按「可售 SKU 集合」推导实际展示的规格组（D-01 规则 + 空名过滤）。
 * 没有可售有效规格 SKU 时返回空（按无规格售卖默认 SKU）；
 * 有可售有效规格 SKU 时，只保留真正出现在其 specs 中的有效规格组与规格值。
 * 注意调用方传入的 skuList 应已过滤为 status===1，LOCK 的 SKU 不参与。
 */
export const deriveDisplayGroups = (skuList, groups) => {
  const specSkus = (skuList || []).filter((s) => hasEffectiveSpecs(s, groups))
  if (specSkus.length === 0) return []
  const usedIds = new Set()
  specSkus.forEach((s) => effectiveSpecIdsOf(s, groups).forEach((id) => usedIds.add(id)))
  return (groups || [])
    .map((g) => ({ ...g, values: (g.values || []).filter((v) => usedIds.has(v.id) && isEffectiveSpecValue(v)) }))
    .filter((g) => g.values.length > 0)
}
