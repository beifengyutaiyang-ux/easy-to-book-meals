<template>
  <!-- B2 阶段二：菜品原料与饮食信息（编辑页 EditDishView 与新建卡片 CreateDishesCard 共用） -->
  <div class="card bg-base-100 shadow-sm border border-base-200" data-testid="dish-info-form">
    <div class="card-body">
      <button type="button" @click="expanded = !expanded"
        class="flex w-full items-center justify-between min-h-12 text-left" data-testid="dish-info-toggle">
        <h2 class="card-title text-lg">🥗 菜品原料与饮食信息</h2>
        <span class="flex items-center gap-2 text-sm text-base-content/60 shrink-0">
          <span v-if="!expanded">{{ summaryText }}</span>
          <span>{{ expanded ? '收起' : '展开' }}</span>
          <svg xmlns="http://www.w3.org/2000/svg" class="h-4 w-4 transition-transform" :class="{ 'rotate-180': expanded }"
            fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7" />
          </svg>
        </span>
      </button>
      <p class="text-sm text-base-content/60">
        填写后顾客可在菜品详情页看到；过敏原请如实填写，空着会显示“商家暂未提供过敏原信息”，不会写成“无过敏原”。
      </p>

      <div v-show="expanded" class="space-y-6 pt-2">
        <!-- 原料 -->
        <section>
          <div class="flex items-center justify-between mb-2">
            <label class="label p-0"><span class="label-text font-medium">原料</span></label>
            <span class="text-xs text-base-content/50">{{ ingredients.length }}/{{ LIMITS.MAX_ITEMS }} 条</span>
          </div>
          <div class="flex flex-wrap gap-2 mb-3">
            <span v-for="(item, idx) in ingredients" :key="idx"
              class="badge badge-lg badge-ghost bg-base-200/60 border-base-300 gap-1 py-3 pr-1 pl-3 min-h-9">
              {{ item }}
              <button type="button" @click="removeFromList('ingredients', idx)" :aria-label="`删除原料 ${item}`"
                class="btn btn-xs btn-circle btn-ghost min-h-7 min-w-7">✕</button>
            </span>
            <span v-if="ingredients.length === 0" class="text-sm text-base-content/40 italic">未填写</span>
          </div>
          <div class="flex gap-2">
            <input v-model="ingredientsDraft" type="text" placeholder="输入一种原料，回车或点添加"
              class="input input-bordered h-11 flex-1 min-w-0 focus:input-primary" data-testid="dish-info-ingredients-input"
              @keydown.enter.prevent="addToList('ingredients')" />
            <button type="button" class="btn btn-primary min-h-11 shrink-0" data-testid="dish-info-ingredients-add"
              @click="addToList('ingredients')">添加</button>
          </div>
          <p v-if="errors.ingredients" class="text-sm text-error mt-2" data-testid="dish-info-error-ingredients">
            {{ errors.ingredients }}</p>
        </section>

        <!-- 过敏原：10 项固定选项 + 自定义补充 -->
        <section>
          <div class="flex items-center justify-between mb-2">
            <label class="label p-0"><span class="label-text font-medium">过敏原</span></label>
            <span class="text-xs text-base-content/50">{{ allergens.length }}/{{ LIMITS.MAX_ITEMS }} 条</span>
          </div>
          <p class="text-xs text-base-content/50 mb-2">点选常见过敏原，也可手动补充；最终统一保存为过敏原列表。</p>
          <div class="flex flex-wrap gap-2 mb-3">
            <button v-for="opt in ALLERGEN_OPTIONS" :key="opt" type="button" @click="toggleAllergen(opt)"
              :data-testid="`dish-info-allergen-option-${opt}`" :class="[
                'badge badge-lg gap-1 py-3 px-4 min-h-11 cursor-pointer transition-all border',
                allergens.includes(opt)
                  ? 'badge-primary text-primary-content border-none shadow-md'
                  : 'badge-ghost bg-base-200/50 border-base-300 hover:border-primary/50'
              ]">
              <svg v-if="allergens.includes(opt)" xmlns="http://www.w3.org/2000/svg" class="h-3.5 w-3.5"
                viewBox="0 0 20 20" fill="currentColor">
                <path fill-rule="evenodd"
                  d="M16.707 5.293a1 1 0 010 1.414l-8 8a1 1 0 01-1.414 0l-4-4a1 1 0 011.414-1.414L8 12.586l7.293-7.293a1 1 0 011.414 0z"
                  clip-rule="evenodd" />
              </svg>
              {{ opt }}
            </button>
          </div>
          <div class="flex flex-wrap gap-2 mb-3">
            <span v-for="(item, idx) in allergens" :key="idx"
              class="badge badge-lg badge-ghost bg-base-200/60 border-base-300 gap-1 py-3 pr-1 pl-3 min-h-9">
              {{ item }}
              <button type="button" @click="removeFromList('allergens', idx)" :aria-label="`删除过敏原 ${item}`"
                class="btn btn-xs btn-circle btn-ghost min-h-7 min-w-7">✕</button>
            </span>
            <span v-if="allergens.length === 0" class="text-sm text-base-content/40 italic">未填写</span>
          </div>
          <div class="flex gap-2">
            <input v-model="allergenDraft" type="text" placeholder="手动补充其他过敏原，如：芹菜"
              class="input input-bordered h-11 flex-1 min-w-0 focus:input-primary"
              data-testid="dish-info-allergen-custom-input"
              @keydown.enter.prevent="addToList('allergens')" />
            <button type="button" class="btn btn-primary min-h-11 shrink-0" data-testid="dish-info-allergen-custom-add"
              @click="addToList('allergens')">添加</button>
          </div>
          <p v-if="errors.allergens" class="text-sm text-error mt-2" data-testid="dish-info-error-allergens">
            {{ errors.allergens }}</p>
        </section>

        <!-- 忌口提醒 -->
        <section>
          <div class="flex items-center justify-between mb-2">
            <label class="label p-0"><span class="label-text font-medium">忌口提醒</span></label>
            <span class="text-xs text-base-content/50">{{ dietaryWarnings.length }}/{{ LIMITS.MAX_ITEMS }} 条</span>
          </div>
          <div class="flex flex-wrap gap-2 mb-3">
            <span v-for="(item, idx) in dietaryWarnings" :key="idx"
              class="badge badge-lg badge-ghost bg-base-200/60 border-base-300 gap-1 py-3 pr-1 pl-3 min-h-9">
              {{ item }}
              <button type="button" @click="removeFromList('dietaryWarnings', idx)" :aria-label="`删除忌口提醒 ${item}`"
                class="btn btn-xs btn-circle btn-ghost min-h-7 min-w-7">✕</button>
            </span>
            <span v-if="dietaryWarnings.length === 0" class="text-sm text-base-content/40 italic">未填写</span>
          </div>
          <div class="flex gap-2">
            <input v-model="warningsDraft" type="text" placeholder="输入一条忌口提醒，如：含辣"
              class="input input-bordered h-11 flex-1 min-w-0 focus:input-primary" data-testid="dish-info-warnings-input"
              @keydown.enter.prevent="addToList('dietaryWarnings')" />
            <button type="button" class="btn btn-primary min-h-11 shrink-0" data-testid="dish-info-warnings-add"
              @click="addToList('dietaryWarnings')">添加</button>
          </div>
          <p v-if="errors.dietaryWarnings" class="text-sm text-error mt-2" data-testid="dish-info-error-warnings">
            {{ errors.dietaryWarnings }}</p>
        </section>

        <!-- 饮食备注 -->
        <section>
          <div class="flex items-center justify-between mb-2">
            <label class="label p-0"><span class="label-text font-medium">饮食备注</span></label>
            <span class="text-xs text-base-content/50">{{ dietaryNote.length }}/{{ LIMITS.MAX_NOTE_LENGTH }} 字</span>
          </div>
          <textarea v-model="dietaryNoteModel" placeholder="补充说明，如：本菜含辣，请酌情食用"
            class="textarea textarea-bordered w-full h-20 focus:textarea-primary" data-testid="dish-info-note"></textarea>
          <p v-if="errors.dietaryNote" class="text-sm text-error mt-2" data-testid="dish-info-error-note">
            {{ errors.dietaryNote }}</p>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import {
  ALLERGEN_OPTIONS,
  DISH_INFO_LIMITS as LIMITS,
  DISH_INFO_LABELS as LABELS,
  validateDishInfo,
  hasDishInfo,
} from '@/utils/dishInfo.js'

/**
 * 四个字段用 v-model 绑定到父级表单对象：
 * 编辑页绑定 formData.food.*，新建卡片绑定 formData.*。
 * 组件只改数组内容（push/splice）与备注字符串，不替换父级对象，
 * 因此“字段缺省保留原值 / 显式清空”的语义由父级提交的实际值决定。
 */
const ingredientsModel = defineModel('ingredients', { type: Array, default: () => [] })
const allergensModel = defineModel('allergens', { type: Array, default: () => [] })
const dietaryWarningsModel = defineModel('dietaryWarnings', { type: Array, default: () => [] })
const dietaryNoteModel = defineModel('dietaryNote', { type: String, default: '' })

const ingredients = computed(() => (Array.isArray(ingredientsModel.value) ? ingredientsModel.value : []))
const allergens = computed(() => (Array.isArray(allergensModel.value) ? allergensModel.value : []))
const dietaryWarnings = computed(() => (Array.isArray(dietaryWarningsModel.value) ? dietaryWarningsModel.value : []))
const dietaryNote = computed(() => (typeof dietaryNoteModel.value === 'string' ? dietaryNoteModel.value : ''))

// 有已填内容时默认展开，否则默认折叠
const expanded = ref(false)
const ingredientsDraft = ref('')
const allergenDraft = ref('')
const warningsDraft = ref('')
const errors = ref({})

const summaryText = computed(() => {
  const parts = []
  if (ingredients.value.length > 0) parts.push(`原料 ${ingredients.value.length} 项`)
  if (allergens.value.length > 0) parts.push(`过敏原 ${allergens.value.length} 项`)
  if (dietaryWarnings.value.length > 0) parts.push(`忌口 ${dietaryWarnings.value.length} 项`)
  if (dietaryNote.value.length > 0) parts.push('有备注')
  return parts.length > 0 ? `已填写：${parts.join('、')}` : '未填写'
})

const ensureModels = () => {
  if (!Array.isArray(ingredientsModel.value)) ingredientsModel.value = []
  if (!Array.isArray(allergensModel.value)) allergensModel.value = []
  if (!Array.isArray(dietaryWarningsModel.value)) dietaryWarningsModel.value = []
  if (typeof dietaryNoteModel.value !== 'string') dietaryNoteModel.value = ''
}

/** 重新计算各字段的校验错误（与后端同口径，见 utils/dishInfo.js） */
const recheck = () => {
  const list = validateDishInfo({
    ingredients: ingredients.value,
    allergens: allergens.value,
    dietaryWarnings: dietaryWarnings.value,
    dietaryNote: dietaryNote.value,
  })
  const next = {}
  for (const msg of list) {
    if (msg.startsWith('原料')) next.ingredients = msg
    else if (msg.startsWith('过敏原')) next.allergens = msg
    else if (msg.startsWith('忌口提醒')) next.dietaryWarnings = msg
    else if (msg.startsWith('饮食备注')) next.dietaryNote = msg
  }
  errors.value = next
  return list
}

watch([ingredients, allergens, dietaryWarnings, dietaryNote], recheck)

const draftRefOf = (key) => {
  if (key === 'ingredients') return ingredientsDraft
  if (key === 'allergens') return allergenDraft
  return warningsDraft
}

const modelOf = (key) => {
  if (key === 'ingredients') return ingredientsModel
  if (key === 'allergens') return allergensModel
  return dietaryWarningsModel
}

const addToList = (key) => {
  ensureModels()
  const model = modelOf(key)
  const label = LABELS[key]
  const draftRef = draftRefOf(key)
  const value = (draftRef.value || '').trim()
  if (!value) {
    draftRef.value = ''
    return
  }
  if (value.length > LIMITS.MAX_ITEM_LENGTH) {
    // 与后端 validateDishInfo 的提示文案一致：该条草稿若加入即为第 N 条（B2 阶段三顺手统一，阶段二遗留非阻塞项）
    errors.value = { ...errors.value, [key]: `${label}第 ${model.value.length + 1} 条超过 ${LIMITS.MAX_ITEM_LENGTH} 字` }
    return
  }
  const list = model.value
  if (list.includes(value)) {
    // 已在列表中（固定选项点选与手动输入去重后一致），不重复添加
    draftRef.value = ''
    return
  }
  if (list.length >= LIMITS.MAX_ITEMS) {
    errors.value = { ...errors.value, [key]: `${label}最多填写 ${LIMITS.MAX_ITEMS} 条` }
    return
  }
  list.push(value)
  draftRef.value = ''
  recheck()
}

const removeFromList = (key, idx) => {
  ensureModels()
  modelOf(key).value.splice(idx, 1)
  recheck()
}

const toggleAllergen = (opt) => {
  ensureModels()
  const list = allergensModel.value
  const idx = list.indexOf(opt)
  if (idx > -1) list.splice(idx, 1)
  else {
    if (list.length >= LIMITS.MAX_ITEMS) {
      errors.value = { ...errors.value, allergens: `过敏原最多填写 ${LIMITS.MAX_ITEMS} 条` }
      return
    }
    list.push(opt)
  }
  recheck()
}

/**
 * 供父级提交前调用：校验四个字段。
 * @returns {{ valid: boolean, errors: string[] }} valid 为 false 时父级应中止提交并提示首条错误
 */
const validate = () => {
  const list = recheck()
  return { valid: list.length === 0, errors: list }
}

defineExpose({ validate })

onMounted(() => {
  ensureModels()
  expanded.value = hasDishInfo({
    ingredients: ingredients.value,
    allergens: allergens.value,
    dietaryWarnings: dietaryWarnings.value,
    dietaryNote: dietaryNote.value,
  })
})
</script>
