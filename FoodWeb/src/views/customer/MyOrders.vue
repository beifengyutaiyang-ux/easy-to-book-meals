<template>
  <div class="min-h-screen bg-base-200">
    <!-- 顶部导航（通用组件） -->
    <AppHeader title="我的订单" show-back>
      <template #actions>
        <router-link to="/" class="btn btn-ghost btn-sm">继续点餐</router-link>
      </template>
    </AppHeader>

    <main class="container mx-auto px-4 py-5 max-w-3xl">
      <!-- 状态页签 -->
      <div class="flex gap-2 overflow-x-auto pb-4">
        <button
          v-for="tab in statusTabs"
          :key="String(tab.value)"
          :class="['btn btn-sm shrink-0', activeStatus === tab.value ? 'btn-primary' : 'btn-ghost bg-base-100 border border-base-200']"
          @click="switchTab(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div v-if="loading" class="flex justify-center py-24">
        <span class="loading loading-spinner loading-lg text-primary"></span>
      </div>

      <div v-else-if="orders.length === 0" class="card bg-base-100 shadow-sm">
        <div class="card-body items-center py-20 text-center">
          <div class="qg-empty-mark mb-3">单</div>
          <p class="text-base-content/50">暂无订单</p>
          <router-link to="/" class="btn btn-primary btn-sm mt-3">去点餐</router-link>
        </div>
      </div>

      <div v-else class="space-y-4">
        <div v-for="order in orders" :key="order.id" class="card bg-base-100 shadow-sm border border-base-200">
          <div class="card-body p-4 sm:p-5">
            <!-- 订单头 -->
            <div class="flex items-center justify-between">
              <div class="flex items-center gap-2 flex-wrap">
                <span class="font-mono text-sm text-base-content/70">{{ order.orderNo }}</span>
                <span :class="['badge badge-sm', orderTypeBadge(order.orderType)]">{{ orderTypeText(order.orderType) }}</span>
                <span v-if="order.tableNumber" class="badge badge-ghost badge-sm">{{ order.tableNumber }}号桌</span>
                <span v-if="order.contactPhone" class="badge badge-outline badge-sm font-mono">{{ order.contactPhone }}</span>
              </div>
              <span :class="['badge badge-sm shrink-0', customerStatusBadge(order.status)]">{{ customerStatusText(order.status) }}</span>
            </div>

            <!-- 菜品摘要 -->
            <div class="space-y-1 py-2">
              <div v-for="item in (order.items || [])" :key="item.id" class="flex items-center gap-3" :class="{ 'opacity-50': item.status === 1 }">
                <div class="avatar">
                  <div class="w-10 h-10 rounded-lg bg-base-200">
                    <img v-if="item.topImage" :src="item.topImage" :alt="item.dishName" class="w-full h-full object-cover rounded-lg" />
                  </div>
                </div>
                <div class="flex-1 min-w-0">
                  <div class="text-sm font-medium truncate flex items-center gap-1">
                    <span class="truncate">{{ item.dishName }}</span>
                    <span v-if="item.addedLater === 1" class="badge badge-warning badge-xs">加菜</span>
                    <span v-if="item.status === 1" class="badge badge-error badge-xs">已退菜</span>
                  </div>
                  <div class="text-xs text-base-content/50">{{ specNamesText(item.specNames) || '标准' }} · ¥{{ item.dealPrice }}</div>
                </div>
                <!-- 单品出餐状态（Q7，B1 P0-4 恢复）：只用 /order/my 返回的真实 OrderItem.served，不编造、不推断；已退菜不显示 -->
                <span v-if="item.status !== 1"
                      :class="['badge badge-xs sm:badge-sm shrink-0', item.served === 1 ? 'bg-emerald-100 text-emerald-800' : 'bg-stone-100 text-stone-500']">
                  {{ item.served === 1 ? '已出餐' : '未出餐' }}
                </span>
                <div class="text-sm text-base-content/60">×{{ item.quantity }}</div>
              </div>
            </div>

            <!-- 订单时间线（Q1，B1 P0-4）：只用真实时间戳与真实单品证据推导，见 timelines 计算逻辑 -->
            <div class="pt-3 mt-1 border-t border-base-200">
              <div class="qg-timeline">
                <div v-for="(node, i) in timelines.get(order.id)" :key="node.key" class="qg-tl-row">
                  <div class="qg-tl-rail">
                    <span :class="['qg-tl-dot', 'qg-tl-' + node.state]">{{ node.state === 'done' ? '✓' : (node.state === 'current' ? i + 1 : '') }}</span>
                    <span v-if="i < timelines.get(order.id).length - 1" class="qg-tl-line"></span>
                  </div>
                  <div class="qg-tl-body">
                    <span class="text-sm font-medium">{{ node.label }}</span>
                    <span v-if="node.state === 'done' && node.time" class="text-xs text-base-content/50">{{ formatTime(node.time) }}</span>
                    <span v-else-if="node.state === 'done'" class="text-xs text-base-content/50">已完成</span>
                    <span v-else-if="node.state === 'current'" class="text-xs text-base-content/50">{{ node.time ? formatTime(node.time) + ' · 进行中' : '进行中' }}</span>
                    <span v-else-if="node.state === 'skipped'" class="text-xs text-base-content/40">未记录</span>
                    <span v-else-if="node.state === 'cancelled'" class="text-xs text-base-content/50">{{ node.reason || '订单已取消' }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- 订单尾 -->
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pt-2 border-t border-base-200">
              <div class="text-xs text-base-content/50">{{ formatTime(order.createTime) }}</div>
              <div class="flex items-center gap-3">
                <div class="font-bold">合计：<span class="text-primary text-lg">¥{{ order.payAmount }}</span></div>
                <div class="flex gap-2">
                  <button
                    v-if="order.status < 4"
                    class="btn btn-info btn-sm"
                    :disabled="addItems.submitting"
                    @click="addItems.open(order)"
                  >加菜</button>
                  <button
                    v-if="order.status === 0"
                    class="btn btn-ghost btn-sm"
                    :disabled="acting"
                    @click="handleCancel(order)"
                  >取消订单</button>
                  <button
                    v-if="order.payStatus !== 1 && order.status !== 4 && order.status !== 5"
                    class="btn btn-primary btn-sm"
                    @click="openPay(order)"
                  >立即支付</button>
                  <span v-if="order.payStatus === 1" class="badge badge-success badge-sm self-center">已支付</span>
                  <button class="btn btn-ghost btn-sm" @click="toggleDetail(order)">
                    {{ expandedId === order.id ? '收起' : '详情' }}
                  </button>
                  <button
                    v-if="order.status === 4 && !reviewedMap[order.id]"
                    class="btn btn-primary btn-sm"
                    @click="openReview(order)"
                  >评价</button>
                  <span v-if="order.status === 4 && reviewedMap[order.id]" class="text-xs text-base-content/40 self-center">已评价</span>
                </div>
              </div>
            </div>

            <!-- 展开详情 -->
            <div v-if="expandedId === order.id" class="bg-base-200 rounded-xl p-4 text-sm space-y-1">
              <p><span class="text-base-content/50">原价合计：</span>¥{{ order.totalAmount }}</p>
              <p v-if="Number(order.discountAmount) > 0"><span class="text-base-content/50">优惠：</span><span class="text-success">-¥{{ order.discountAmount }}</span></p>
              <p v-if="order.deliveryAddress"><span class="text-base-content/50">收货地址：</span>{{ order.deliveryAddress }}</p>
              <p v-if="order.remark"><span class="text-base-content/50">备注：</span>{{ order.remark }}</p>
              <p v-if="order.cancelReason"><span class="text-base-content/50">取消原因：</span>{{ order.cancelReason }}</p>
              <p><span class="text-base-content/50">支付状态：</span>{{ order.payStatus === 1 ? '已支付' : '未支付' }}</p>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <Pagination v-model="page" :total-pages="totalPages" container-class="pt-2" @change="changePage" />
      </div>
    </main>

    <!-- 模拟支付弹窗（第四阶段新增） -->
    <dialog class="modal" :class="{ 'modal-open': payOrder }">
      <div class="modal-box max-w-md">
        <h3 class="font-bold text-lg mb-1">模拟支付</h3>
        <p class="text-sm text-base-content/50 mb-4">{{ payOrder?.orderNo }}</p>
        <p class="mb-1">应付金额：<span class="font-bold text-primary text-xl">¥{{ payOrder?.payAmount }}</span></p>
        <p class="text-xs text-base-content/50 mb-4">模拟支付不产生真实扣款。需商家完成结算后才能支付；若提示未结算，请等商家结算后重试。</p>
        <div class="flex justify-end gap-2">
          <button class="btn btn-ghost" :disabled="paySubmitting" @click="payOrder = null">取消</button>
          <button class="btn btn-primary" :disabled="paySubmitting" @click="submitPay">确认支付</button>
        </div>
      </div>
    </dialog>

    <!-- 评价弹窗 -->
    <dialog class="modal" :class="{ 'modal-open': reviewOrder }">
      <div class="modal-box max-w-md">
        <h3 class="font-bold text-lg mb-1">评价订单</h3>
        <p class="text-sm text-base-content/50 mb-4">{{ reviewOrder?.orderNo }}</p>

        <div class="form-control mb-3">
          <label class="label"><span class="label-text">评分</span></label>
          <div class="rating rating-lg">
            <input v-for="i in 5" :key="i" type="radio" name="review-rating" class="mask mask-star-2 bg-warning" :checked="reviewForm.rating === i" @change="reviewForm.rating = i" />
          </div>
        </div>

        <div class="form-control">
          <label class="label"><span class="label-text">评价内容</span></label>
          <textarea v-model="reviewForm.content" class="textarea textarea-bordered w-full" rows="4" maxlength="500" placeholder="菜品口味、服务体验如何？"></textarea>
        </div>

        <div class="modal-action">
          <button class="btn btn-ghost" @click="closeReview" :disabled="reviewSubmitting">取消</button>
          <button class="btn btn-primary" @click="submitReview" :disabled="reviewSubmitting || !reviewForm.content.trim()">
            <span v-if="reviewSubmitting" class="loading loading-spinner loading-sm"></span>
            {{ reviewSubmitting ? '提交中...' : '提交评价' }}
          </button>
        </div>
      </div>
      <div class="modal-backdrop" @click="closeReview"></div>
    </dialog>

    <!-- 加菜弹窗（菜品选择 + 规格选择，逻辑见 useAddItems） -->
    <AddItemsDialog :api="addItems" :show-order-no="false" empty-text="暂无菜品" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { httpGet, httpPost, isSuccess, parsePage } from '@/utils/fetch'
import toast from '@/utils/toast'
import AppHeader from '@/components/common/AppHeader.vue'
import Pagination from '@/components/common/Pagination.vue'
import AddItemsDialog from '@/components/order/AddItemsDialog.vue'
import { useAddItems } from '@/composables/useAddItems'
import { useConfirm } from '@/composables/useConfirm'
import { formatSpecNames as specNamesText } from '@/utils/format'
import { orderTypeText, orderTypeBadge } from '@/utils/order'

const { confirm } = useConfirm()

/**
 * 顾客端独立状态徽章映射（Q8，B1 P0-4）
 * 与 A2 低饱和状态色语言一致，顾客端自维护；绝不改 utils/order.js 共用映射。
 * 待接单 amber / 已接单 sky / 制作中 orange / 已出餐 emerald / 已完成 stone / 已取消 stone。
 */
const CUSTOMER_STATUS_TEXT = { 0: '待接单', 1: '已接单', 2: '制作中', 3: '已出餐', 4: '已完成', 5: '已取消' }
const CUSTOMER_STATUS_BADGE = {
  0: 'bg-amber-100 text-amber-800',
  1: 'bg-sky-100 text-sky-800',
  2: 'bg-orange-100 text-orange-800',
  3: 'bg-emerald-100 text-emerald-800',
  4: 'bg-stone-100 text-stone-700',
  5: 'bg-stone-200 text-stone-500'
}
const customerStatusText = (status) => CUSTOMER_STATUS_TEXT[status] ?? '未知'
const customerStatusBadge = (status) => CUSTOMER_STATUS_BADGE[status] ?? 'bg-base-200 text-base-content/60'

/**
 * 订单时间线推导（Q1，B1 P0-4）
 * 只用真实数据，绝不伪造时间、绝不用当前状态反推历史：
 * - 已下单：createTime 真实存在即已完成；
 * - 已接单：状态为 1 时为进行中（confirmTime 存在也显示时间）；状态已越过且 confirmTime
 *   真实存在即已完成（后端在自动推进出餐时也会补全 confirmTime，但前端不依赖这一点：
 *   状态已越过却无 confirmTime 时记为“未记录”）；
 * - 制作中：无订单级时间戳；只有单品 preparingTime（店员点“开始制作”时写）才是真实证据，
 *   有任一正常明细带 preparingTime 即已完成并显示最早时间；状态为 2 时为进行中；
 *   状态已越过且无证据时记为“未记录”，绝不标成已完成；
 * - 已出餐：无独立时间戳；状态 3 为进行中，状态 4（已完成只能从已出餐流转）为已完成；
 * - 已完成：completeTime 真实存在即已完成；
 * - 已取消：独立分支，只展示已下单（+有 confirmTime 时的已接单）和取消原因，不展示其余节点。
 * 节点 state：done（已完成）/ current（进行中）/ skipped（跳过或未记录）/ upcoming（未开始）/ cancelled（已取消）。
 */
const cookingEvidenceTime = (order) => {
  const times = (order.items || [])
    .filter(i => i.status !== 1 && i.preparingTime)
    .map(i => Number(i.preparingTime))
  return times.length ? Math.min(...times) : null
}
const timelineNodes = (order) => {
  const s = order.status
  if (s === 5) {
    const nodes = [{ key: 'created', label: '已下单', state: order.createTime ? 'done' : 'upcoming', time: order.createTime || null }]
    if (order.confirmTime) nodes.push({ key: 'confirmed', label: '已接单', state: 'done', time: order.confirmTime })
    nodes.push({ key: 'cancelled', label: '已取消', state: 'cancelled', time: null, reason: order.cancelReason || '' })
    return nodes
  }
  const cookTime = cookingEvidenceTime(order)
  return [
    { key: 'created', label: '已下单', state: order.createTime ? 'done' : 'upcoming', time: order.createTime || null },
    { key: 'confirmed', label: '已接单', state: s === 1 ? 'current' : (order.confirmTime ? 'done' : (s > 1 ? 'skipped' : 'upcoming')), time: order.confirmTime || null },
    { key: 'cooking', label: '制作中', state: s === 2 ? 'current' : (cookTime ? 'done' : (s > 2 ? 'skipped' : 'upcoming')), time: cookTime },
    { key: 'served', label: '已出餐', state: s === 4 ? 'done' : (s === 3 ? 'current' : 'upcoming'), time: null },
    { key: 'completed', label: '已完成', state: s === 4 ? 'done' : 'upcoming', time: order.completeTime || null }
  ]
}
/** 每单的时间线（随订单列表刷新重新计算） */
const timelines = computed(() => new Map(orders.value.map(o => [o.id, timelineNodes(o)])))

const loading = ref(false)
const acting = ref(false)
const orders = ref([])
const page = ref(1)
const size = 10
const totalPages = ref(1)
const activeStatus = ref(null)
const expandedId = ref(null)
const reviewedMap = ref({})

const reviewOrder = ref(null)
const reviewForm = ref({ rating: 5, content: '' })
const reviewSubmitting = ref(false)
const payOrder = ref(null)
const paySubmitting = ref(false)
const openPay = (order) => { payOrder.value = order }
const submitPay = async () => {
  if (!payOrder.value) return
  paySubmitting.value = true
  try {
    const requestId = (window.crypto && crypto.randomUUID)
      ? crypto.randomUUID()
      : 'pay-' + Date.now() + '-' + Math.floor(Math.random() * 1e6)
    const res = await httpPost(`/order/pay/${payOrder.value.id}`, {
      requestId,
      amount: payOrder.value.payAmount,
    })
    if (isSuccess(res)) {
      toast.success('支付成功')
      payOrder.value = null
      fetchOrders()
    } else {
      toast.error(res?.message || '支付失败')
    }
  } finally {
    paySubmitting.value = false
  }
}

/** 加菜功能（顾客端：公开菜单 + 自助加菜接口） */
const addItems = useAddItems({
  title: '订单加菜',
  loadDishes: async (order) => {
    const res = await httpGet(`/store/${order.storeId}/dishes`)
    return isSuccess(res) ? (res.data || []) : []
  },
  submitItems: (order, items) => httpPost(`/order/add-items/${order.id}`, { items }),
  onSuccess: () => fetchOrders()
})

const statusTabs = [
  { value: null, label: '全部' },
  { value: 0, label: '待接单' },
  { value: 1, label: '已接单' },
  { value: 2, label: '制作中' },
  { value: 3, label: '已出餐' },
  { value: 4, label: '已完成' },
  { value: 5, label: '已取消' },
]

onMounted(() => {
  fetchOrders()
})

/** 加载我的订单 */
const fetchOrders = async () => {
  loading.value = true
  try {
    let url = `/order/my?page=${page.value}&size=${size}`
    if (activeStatus.value !== null) {
      url += `&status=${activeStatus.value}`
    }
    const res = await httpGet(url)
    if (isSuccess(res) && res.data) {
      const p = parsePage(res.data)
      orders.value = p.content
      totalPages.value = p.totalPages
      // 已完成订单检查是否已评价
      checkReviewed()
    }
  } catch (e) {
    console.error('加载订单失败:', e)
    toast.error('加载订单失败')
  } finally {
    loading.value = false
  }
}

/** 批量检查已完成订单的评价状态 */
const checkReviewed = async () => {
  const completed = orders.value.filter(o => o.status === 4)
  for (const order of completed) {
    try {
      const res = await httpGet(`/review/order/${order.id}`)
      if (isSuccess(res) && res.data) {
        reviewedMap.value[order.id] = !!res.data.reviewed
      }
    } catch { /* 忽略 */ }
  }
}

const switchTab = (status) => {
  activeStatus.value = status
  page.value = 1
  fetchOrders()
}

const changePage = (p) => {
  if (p < 1 || p > totalPages.value) return
  page.value = p
  fetchOrders()
}

/** 展开/收起详情 */
const toggleDetail = (order) => {
  expandedId.value = expandedId.value === order.id ? null : order.id
}

/** 取消订单 */
const handleCancel = async (order) => {
  const ok = await confirm({
    title: '取消订单',
    message: '确定取消该订单吗？',
    confirmText: '确认取消',
    tone: 'warning'
  })
  if (!ok) return
  acting.value = true
  try {
    const res = await httpPost(`/order/cancel/${order.id}`)
    if (isSuccess(res)) {
      toast.success('订单已取消')
      fetchOrders()
    } else {
      toast.error(res?.message || '取消失败')
    }
  } catch (e) {
    if (e?.type === 'UNAUTHORIZED') return
    toast.error('取消失败')
  } finally {
    acting.value = false
  }
}

/** 打开评价弹窗 */
const openReview = (order) => {
  reviewOrder.value = order
  reviewForm.value = { rating: 5, content: '' }
}

const closeReview = () => {
  reviewOrder.value = null
}

/** 提交评价 */
const submitReview = async () => {
  if (!reviewForm.value.content.trim()) {
    toast.error('请填写评价内容')
    return
  }
  reviewSubmitting.value = true
  try {
    const res = await httpPost('/review/add', {
      orderId: reviewOrder.value.id,
      rating: reviewForm.value.rating,
      content: reviewForm.value.content.trim()
    })
    if (isSuccess(res)) {
      toast.success('感谢您的评价')
      reviewedMap.value[reviewOrder.value.id] = true
      closeReview()
    } else {
      toast.error(res?.message || '评价失败')
    }
  } catch (e) {
    toast.error('评价失败，请稍后重试')
  } finally {
    reviewSubmitting.value = false
  }
}

const formatTime = (ts) => {
  if (!ts) return '-'
  const d = new Date(Number(ts))
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style scoped>
/** 空状态标记：暖色渐变圆块 + 文字，不用 emoji 占位 */
.qg-empty-mark {
  width: 56px;
  height: 56px;
  border-radius: 9999px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 700;
  background: linear-gradient(135deg, #E8EDE4, #DCE4D4);
  color: #53664B;
}
/** 订单时间线（苔庭）：已完成品牌色圆点 + 勾选；进行中深色圆点 + 序号；未开始/未记录灰色圆点；已取消石色圆点 */
.qg-timeline {
  display: flex;
  flex-direction: column;
}
.qg-tl-row {
  display: flex;
  gap: 10px;
}
.qg-tl-row:last-child .qg-tl-body {
  padding-bottom: 0;
}
.qg-tl-rail {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 20px;
  flex-shrink: 0;
}
.qg-tl-dot {
  width: 20px;
  height: 20px;
  border-radius: 9999px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  flex-shrink: 0;
}
.qg-tl-done {
  background: #B69A70;
  color: #252723;
}
.qg-tl-current {
  background: #252723;
  color: #FCFBF8;
}
.qg-tl-upcoming,
.qg-tl-skipped {
  background: #E7E2D8;
  color: rgba(37, 39, 35, .55);
}
.qg-tl-cancelled {
  background: #E7E2D8;
  color: #78716C;
}
.qg-tl-line {
  width: 2px;
  flex: 1;
  min-height: 12px;
  background: #E7E2D8;
}
.qg-tl-body {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-wrap: wrap;
  padding-bottom: 12px;
  min-width: 0;
}
</style>
