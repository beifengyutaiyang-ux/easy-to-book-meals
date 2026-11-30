<template>
  <!--
    菜品规格（SKU）选择弹窗
    协助下单、订单加菜等场景共用：按规格分组单选 → 匹配 SKU → 选数量 → 确认
    组件只负责「选什么、选多少」，具体加到哪里由父组件在 confirm 事件中决定
  -->
  <dialog class="modal" :class="{ 'modal-open': dish }">
    <div class="modal-box" :class="boxClassResolved" ref="boxRef" @scroll="onBoxScroll">
      <template v-if="dish">
        <!-- 头部扩展区：顾客端可插入菜品图册 -->
        <slot name="header" />
        <!-- 菜品详情区：顾客端详情页（简介/原料/过敏原/忌口），商家端不提供则不渲染 -->
        <slot name="detail" />
        <h3 v-if="variant !== 'customer'" class="font-bold text-lg">{{ dish.name }}</h3>
        <p v-if="variant !== 'customer' && dish.description" class="text-sm text-base-content/60 mt-1 line-clamp-2">{{ dish.description }}</p>

        <div class="divider my-3 text-sm">选择规格</div>

        <div v-if="loading" class="flex justify-center py-6">
          <span class="loading loading-spinner text-primary"></span>
        </div>

        <div v-else-if="displayGroups.length === 0 && skus.length === 0" class="text-center py-6 text-base-content/40">
          该菜品暂无可选规格
        </div>

        <div v-else class="space-y-4">
          <!-- 分组单选规格 -->
          <div v-for="group in displayGroups" :key="group.id" class="space-y-2">
            <div class="text-sm font-medium text-base-content/70">{{ group.name }}</div>
            <div class="flex flex-wrap gap-2">
              <button
                v-for="val in (group.values || [])"
                :key="val.id"
                :class="specChipClass(group.id, val.id)"
                @click="selectSpec(group.id, val.id)"
              >{{ val.name }}</button>
            </div>
          </div>

          <!-- 无规格菜品：直接展示价格 -->
          <div v-if="displayGroups.length === 0 && matchedSku"
               :class="variant === 'customer' ? 'qg-price-box' : 'bg-base-200 rounded-xl px-4 py-3 flex items-center justify-between'">
            <div class="text-sm text-base-content/60">
              <span v-if="matchedSku.stock === -1">库存充足</span>
              <span v-else>剩余 {{ matchedSku.stock }}</span>
            </div>
            <div class="text-lg font-bold text-primary">¥{{ currentPrice != null ? currentPrice.toFixed(2) : '—' }}</div>
          </div>
        </div>

        <!-- 底部：价格 + 数量 + 确认 -->
        <div v-if="!loading && (displayGroups.length > 0 || skus.length > 0)" class="mt-4">
          <div v-if="matchedSku" :class="variant === 'customer' ? 'qg-price-box mb-3' : 'flex items-center justify-between bg-base-200 rounded-xl px-4 py-3 mb-3'">
            <div class="min-w-0">
              <div class="text-sm text-base-content/60">
                <span v-if="matchedSku.stock === -1">库存充足</span>
                <span v-else-if="matchedSku.stock <= 0" class="text-error">已售罄</span>
                <span v-else>剩余 {{ matchedSku.stock }}</span>
              </div>
              <div class="flex items-baseline gap-2">
                <span class="text-2xl font-bold text-primary">
                  ¥{{ currentPrice != null ? currentPrice.toFixed(2) : '—' }}
                </span>
                <span v-if="hasDiscount(matchedSku)" class="text-xs text-base-content/40 line-through">
                  ¥{{ Number(matchedSku.unitPrice).toFixed(2) }}
                </span>
              </div>
            </div>
            <div class="flex items-center gap-2">
              <button :class="variant === 'customer' ? 'qg-step-btn' : 'btn btn-sm btn-circle'" :disabled="quantity <= 1" @click="quantity--">−</button>
              <span :class="variant === 'customer' ? 'qg-qty-num' : 'w-6 text-center font-medium'">{{ quantity }}</span>
              <button :class="variant === 'customer' ? 'qg-step-btn' : 'btn btn-sm btn-circle'" :disabled="quantity >= 99" @click="quantity++">+</button>
            </div>
          </div>
          <div v-else-if="displayGroups.length > 0" class="text-center text-sm text-base-content/40 py-3 mb-3">
            请选择完整规格组合
          </div>

          <div class="modal-action">
            <button class="btn btn-ghost" @click="emit('close')">关闭</button>
            <button
              v-if="matchedSku"
              class="btn btn-primary"
              :disabled="matchedSku.stock !== -1 && matchedSku.stock <= 0"
              @click="handleConfirm"
            >{{ confirmText }}</button>
          </div>
        </div>
      </template>
    </div>
    <div class="modal-backdrop" @click="emit('close')"></div>
  </dialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { httpGet, isSuccess } from '@/utils/fetch'
import toast from '@/utils/toast'
import { formatSpecNames } from '@/utils/format'
import { hasEffectiveSpecs, deriveDisplayGroups, effectiveSpecIdsOf } from '@/utils/specGroups'

const props = defineProps({
  /** 当前选择的菜品（null 表示弹窗关闭），需包含 id / name / description */
  dish: { type: Object, default: null },
  /** 确认按钮文案（协助下单为「加入已选菜品」，加菜为「加入加菜清单」，顾客端为「加入购物车」） */
  confirmText: { type: String, default: '加入' },
  /** 弹窗宽度类（顾客端菜品详情更宽，可放图册） */
  boxClass: { type: String, default: 'max-w-md' },
  /**
   * 视觉变体：'default' 为商家端原样（协助下单/加菜共用）；
   * 'customer' 为顾客端苔庭详情（全屏详情 + 视差主图 + 44px 规格胶囊/步进）。
   * 只改外观与详情展示，不改规格匹配、库存、折扣、数量 1–99 的业务规则。
   */
  variant: { type: String, default: 'default' }
})

const emit = defineEmits(['close', 'confirm', 'loaded'])

const loading = ref(false)
const skus = ref([])
const specGroups = ref([])
/** { groupId: specValueId } */
const selectedSpec = ref({})
const quantity = ref(1)

/** 弹窗滚动容器（顾客端视差主图以它为滚动容器） */
const boxRef = ref(null)
let parallaxRaf = 0

/** 顾客端弹窗盒子：手机全屏详情、桌面居中卡片（苔庭） */
const boxClassResolved = computed(() => (props.variant === 'customer' ? 'qg-detail-box' : props.boxClass))

/** 规格胶囊样式：顾客端 44px 胶囊（选中品牌底 + 深色字 + 加粗），商家端保持原样 */
const specChipClass = (groupId, valueId) => {
  const selected = selectedSpec.value[groupId] === valueId
  if (props.variant === 'customer') {
    return ['qg-spec-chip', selected ? 'qg-spec-chip-active' : '']
  }
  return ['badge', 'badge-lg', 'cursor-pointer', 'transition-all', selected ? 'badge-primary' : 'badge-ghost border border-base-300']
}

/**
 * 顾客端视差：弹窗盒子滚动时，主图按 scrollTop × 0.42 位移（最大 190px，
 * 与 2.2 原型一致：图高 148%、顶部 -24%，只位移、不拉伸）。
 * 位移量经 CSS 变量 --qg-parallax-y 传给 header 插槽里的主图。
 */
const onBoxScroll = () => {
  if (props.variant !== 'customer' || !boxRef.value) return
  if (parallaxRaf) cancelAnimationFrame(parallaxRaf)
  parallaxRaf = requestAnimationFrame(() => {
    const y = boxRef.value ? boxRef.value.scrollTop : 0
    const shift = Math.max(0, Math.min(190, y * 0.42))
    boxRef.value?.style.setProperty('--qg-parallax-y', shift + 'px')
    parallaxRaf = 0
  })
}

/** 打开/切换菜品时回到顶部并复位视差 */
const resetParallax = () => {
  if (parallaxRaf) { cancelAnimationFrame(parallaxRaf); parallaxRaf = 0 }
  if (boxRef.value) {
    boxRef.value.scrollTop = 0
    boxRef.value.style.setProperty('--qg-parallax-y', '0px')
  }
}

/**
 * 监听「菜品ID」变化：打开时加载规格与 SKU，并重置选择
 * <p>
 * 注意：必须监听 id 而不是 dish 对象本身。
 * 顾客端会在 loaded 回调里把完整菜品数据合并回 dish（产生新的对象引用），
 * 若监听整个对象会形成「加载 → loaded → 替换引用 → 再加载」的死循环，
 * 表现为页面疯狂请求 /dishes/{id} 但规格始终不显示。
 */
watch(() => props.dish?.id, async (dishId) => {
  if (dishId == null) {
    return
  }
  skus.value = []
  specGroups.value = []
  selectedSpec.value = {}
  quantity.value = 1
  loading.value = true
  try {
    const res = await httpGet(`/dishes/${dishId}`)
    if (isSuccess(res)) {
      skus.value = (res.data?.skuList || []).filter(s => s.status === 1)
      specGroups.value = res.data?.specGroups || []
      // 单规格组自动选中第一项，方便直接加购（以实际展示的规格组为准）
      const shown = deriveDisplayGroups(skus.value, specGroups.value)
      if (shown.length === 1) {
        const firstValues = shown[0].values || []
        if (firstValues.length > 0) {
          selectedSpec.value[shown[0].id] = firstValues[0].id
        }
      }
      // 对外抛出原始响应，供调用方做额外处理（如顾客端取完整菜品图册）
      // 放在最后抛出：调用方此时已拿到完整 skus/specGroups，避免状态被中途重置
      emit('loaded', res.data)
    }
  } catch (e) {
    if (e?.type === 'UNAUTHORIZED') return
    toast.error('加载规格失败')
  } finally {
    loading.value = false
  }
  // 新菜品打开时回到顶部并复位视差（盒子挂载后执行）
  nextTick(resetParallax)
})

/** 实际展示的规格组（决定弹窗是规格模式还是无规格模式；空名规格组已过滤，见 @/utils/specGroups） */
const displayGroups = computed(() => deriveDisplayGroups(skus.value, specGroups.value))

/** 可售的默认 SKU：无有效规格的 SKU（specs 为空，或只含空名规格组）；仅在无规格售卖形态下存在 */
const defaultSku = computed(() => skus.value.find(s => !hasEffectiveSpecs(s, specGroups.value)) || null)

/** 当前选中的规格组合匹配到的 SKU（无规格菜品取默认 SKU） */
const matchedSku = computed(() => {
  if (displayGroups.value.length === 0) {
    return defaultSku.value
  }
  for (const g of displayGroups.value) {
    if (selectedSpec.value[g.id] == null) return null
  }
  const selectedIds = Object.values(selectedSpec.value).sort((a, b) => a - b)
  return skus.value.find(sku => {
    // P1（B1 P0-3，P0-2 复核）：SKU 匹配也要用有效规格 ID 集合。
    // deriveDisplayGroups() 只展示有效规格值（空名值已过滤），用户只能选到有效值；
    // 若仍用原始 parseSpecs()，含空名值的混合 SKU（如 specs [202, 15]）永远比对不上。
    const ids = effectiveSpecIdsOf(sku, specGroups.value).slice().sort((a, b) => a - b)
    return ids.length === selectedIds.length && ids.every((v, i) => v === selectedIds[i])
  }) || null
})

/** 成交价（含 SKU 折扣） */
const currentPrice = computed(() => {
  const sku = matchedSku.value
  return sku ? dealPriceOf(sku) : null
})

const selectSpec = (groupId, valueId) => {
  selectedSpec.value = { ...selectedSpec.value, [groupId]: valueId }
}

const hasDiscount = (sku) => {
  const d = Number(sku?.discount)
  return d > 0 && d < 1
}

const dealPriceOf = (sku) => {
  return hasDiscount(sku) ? Number(sku.unitPrice) * Number(sku.discount) : Number(sku.unitPrice)
}

const handleConfirm = () => {
  const sku = matchedSku.value
  if (!sku) return
  emit('confirm', {
    sku,
    quantity: quantity.value,
    dealPrice: dealPriceOf(sku),
    specNamesText: formatSpecNames(sku.specNames) || '标准'
  })
}
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ---------- 顾客端苔庭详情变体（variant="customer"；商家端不受影响） ---------- */
/* 详情弹窗盒子：手机全屏、桌面居中卡片；本身就是滚动容器（视差以它为准） */
.qg-detail-box {
  width: 100%;
  max-width: 100%;
  height: 100dvh;
  max-height: 100dvh;
  margin: 0;
  padding: 1.5rem;
  border-radius: 0;
  background: #FCFBF8;
  border: 1px solid #E7E2D8;
  overflow-y: auto;
  overscroll-behavior: contain;
}
@media (min-width: 700px) {
  .qg-detail-box {
    width: min(680px, calc(100vw - 32px));
    max-width: 680px;
    height: auto;
    max-height: min(92dvh, 920px);
    border-radius: 20px;
  }
}
/* 规格胶囊：至少 44px 高；选中态品牌底 + 深色字 + 加粗 */
.qg-spec-chip {
  min-height: 44px;
  padding: 10px 16px;
  border-radius: 9999px;
  border: 1px solid #E7E2D8;
  background: #FCFBF8;
  color: #252723;
  font-size: 13px;
  cursor: pointer;
  transition: background .2s, color .2s, border-color .2s;
}
.qg-spec-chip-active {
  background: #B69A70;
  border-color: #B69A70;
  color: #252723;
  font-weight: 700;
}
/* 数量步进：44px 圆形，苔绿浅底，按压轻微缩放 */
.qg-step-btn {
  width: 44px;
  height: 44px;
  min-width: 44px;
  border: 1px solid #dce2d6;
  border-radius: 9999px;
  background: #eef1e9;
  color: #252723;
  font-size: 20px;
  line-height: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform .16s, background .2s;
}
.qg-step-btn:active { transform: scale(.88); }
.qg-step-btn:disabled { opacity: .4; cursor: not-allowed; }
/* 数量数字区：最小宽 28px */
.qg-qty-num {
  min-width: 28px;
  text-align: center;
  font-size: 15px;
  font-weight: 500;
  color: #252723;
}
/* 价格区：暖白底、品牌价格色、折扣原价删除线（由模板内 text-primary / line-through 承接颜色） */
.qg-price-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #F6F4EF;
  border: 1px solid #E7E2D8;
  border-radius: 12px;
  padding: 12px 16px;
}
@media (prefers-reduced-motion: reduce) {
  .qg-step-btn, .qg-spec-chip { transition: none !important; }
}
</style>
