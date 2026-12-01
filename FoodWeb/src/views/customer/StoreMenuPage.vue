<template>
  <div class="min-h-screen bg-base-200 pb-24">
    <!-- 苔庭植物背景：固定渐变 wash + 两侧植物线稿（2.2 原型），不遮挡内容 -->
    <div class="qg-bg" aria-hidden="true">
      <div class="qg-wash"></div>
      <div class="qg-rail qg-rail-left">
        <svg viewBox="0 0 180 900" fill="none" stroke="#829477" stroke-width="1.25">
          <path d="M8 900C52 760 24 650 82 520S125 270 42 8M40 800C86 720 111 690 157 635M68 590C22 540 16 485 34 440M89 490C134 448 152 396 143 344M65 690C21 665 7 620 16 578M54 280C12 245 10 194 28 155M54 280C96 244 113 205 107 160"/>
          <path d="M70 540C25 522 14 484 22 454C58 461 78 495 70 540ZM108 445C107 402 130 373 162 368C170 405 145 438 108 445ZM35 435C-2 414 -8 375 8 347C43 363 54 400 35 435ZM82 687C48 655 47 616 69 592C100 621 104 659 82 687ZM43 251C8 226 2 190 21 163C54 187 62 222 43 251ZM101 208C92 172 110 141 141 129C157 164 139 196 101 208Z"/>
          <path d="M12 840C56 823 87 831 111 858M22 862C65 845 93 853 125 881" stroke="#b5a98e"/>
          <circle cx="128" cy="750" r="3" fill="#b3bea8" stroke="none"/><circle cx="145" cy="765" r="2" fill="#b3bea8" stroke="none"/>
        </svg>
      </div>
      <div class="qg-rail qg-rail-right">
        <svg viewBox="0 0 180 900" fill="none" stroke="#829477" stroke-width="1.25">
          <path d="M8 900C52 760 24 650 82 520S125 270 42 8M40 800C86 720 111 690 157 635M68 590C22 540 16 485 34 440M89 490C134 448 152 396 143 344M65 690C21 665 7 620 16 578M54 280C12 245 10 194 28 155M54 280C96 244 113 205 107 160"/>
          <path d="M70 540C25 522 14 484 22 454C58 461 78 495 70 540ZM108 445C107 402 130 373 162 368C170 405 145 438 108 445ZM35 435C-2 414 -8 375 8 347C43 363 54 400 35 435ZM82 687C48 655 47 616 69 592C100 621 104 659 82 687ZM43 251C8 226 2 190 21 163C54 187 62 222 43 251ZM101 208C92 172 110 141 141 129C157 164 139 196 101 208Z"/>
        </svg>
      </div>
    </div>

    <!-- 顶部导航 -->
    <header class="navbar bg-base-100 shadow-sm sticky top-0 z-30 px-4">
      <div class="flex-1">
        <router-link to="/" class="btn btn-ghost btn-sm btn-square">
          <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" />
          </svg>
        </router-link>
      </div>
      <div class="flex-none gap-2">
        <router-link v-if="authStore.isLoggedIn" to="/my/orders" class="btn btn-ghost btn-sm">我的订单</router-link>
        <router-link v-else to="/login" class="btn btn-primary btn-sm">登录</router-link>
      </div>
    </header>

    <!-- 苔庭布局：左侧固定分类导航 + 右侧滚动菜单（左侧导航修正版原型） -->
    <div class="qg-layout">
      <aside class="qg-sidebar">
        <svg class="qg-leaf" viewBox="0 0 120 70" fill="none" stroke="#718568" stroke-width="1.2" aria-hidden="true">
          <path d="M5 65C35 43 67 22 112 3M34 46C18 39 15 26 22 15C39 20 44 33 34 46ZM64 27C57 12 67 3 81 1C92 14 82 24 64 27Z"/>
        </svg>
        <div class="qg-brand font-serif">{{ store?.storeName || '餐易订' }}</div>
        <div class="qg-brand-en">QUIET GARDEN</div>
        <div class="qg-nav-caption">菜单分类</div>
        <nav ref="navRef" class="qg-nav">
          <span ref="indicatorRef" class="qg-indicator"></span>
          <button
            v-for="(section, idx) in navSections"
            :key="section.cat.id"
            class="qg-nav-btn"
            :class="{ active: activeCategory === section.cat.id }"
            @click="scrollToCategory(section.cat)"
          >
            <span class="block">{{ section.cat.name }}</span>
            <span class="qg-nav-idx">0{{ idx + 1 }}</span>
          </button>
        </nav>
        <div class="qg-side-note">自然时令 · 用心烹制</div>
      </aside>

      <div class="qg-main">
        <!-- 门店信息头部 -->
        <div class="bg-base-100 shadow-sm rounded-b-2xl">
          <!-- 门店头图（Q9-A）：复用首道有图菜品的 topImage，无菜图时用门店 logo，无图回退暖色渐变 -->
          <div class="relative h-32 sm:h-40 overflow-hidden rounded-b-2xl">
            <img v-if="headerImage" :src="headerImage" :alt="store?.storeName" class="w-full h-full object-cover" />
            <div v-else class="w-full h-full bg-gradient-to-br from-base-300 via-base-200 to-base-300 flex items-center justify-center">
              <div class="px-4 text-center">
                <span class="text-lg font-bold text-base-content/40 leading-snug line-clamp-2">{{ store?.storeName || '餐易订' }}</span>
              </div>
            </div>
            <div class="absolute inset-0 bg-gradient-to-t from-base-100/50 to-transparent pointer-events-none"></div>
          </div>
          <div class="relative px-4 py-5">
            <svg class="qg-leaf-mark" viewBox="0 0 120 100" fill="none" stroke="#718568" stroke-width="1.2" aria-hidden="true">
              <path d="M8 90C35 65 66 36 111 8M40 63C19 57 13 40 19 26C40 31 49 47 40 63ZM67 41C57 21 67 7 84 2C98 19 88 35 67 41Z"/>
            </svg>
            <div class="flex items-center gap-4">
              <div class="avatar">
                <div class="w-16 h-16 rounded-xl bg-base-200">
                  <img v-if="store?.logoUrl" :src="store.logoUrl" :alt="store.storeName" class="w-full h-full object-cover rounded-xl" />
                  <div v-else class="w-full h-full flex items-center justify-center bg-gradient-to-br from-base-300 to-base-200 text-2xl font-bold text-secondary">{{ (store?.storeName || '餐')[0] }}</div>
                </div>
              </div>
              <div class="flex-1 min-w-0">
                <div class="text-[10px] tracking-[0.22em] font-bold text-secondary">苔庭 QUIET GARDEN · 当季菜单</div>
                <div class="flex items-center gap-2 flex-wrap mt-1">
                  <div class="min-w-0 flex-1 basis-full sm:basis-auto">
                    <h1 class="text-base sm:text-xl font-bold font-serif leading-snug line-clamp-2">{{ store?.storeName || '加载中...' }}</h1>
                  </div>
                  <span :class="['badge badge-sm', store?.status === 0 ? 'badge-success' : 'badge-info']">
                    {{ store?.status === 0 ? '营业中' : '休息中' }}
                  </span>
                </div>
                <p class="text-sm text-base-content/60 mt-1 truncate">
                  {{ store?.description || '暂无简介' }}
                </p>
                <div class="flex items-center gap-3 text-xs text-base-content/50 mt-1">
                  <span v-if="store?.businessHours">营业时间：{{ store.businessHours }}</span>
                  <span v-if="store?.address">{{ store.address }}</span>
                </div>
              </div>
            </div>
            <!-- 扫码餐桌提示 -->
            <div v-if="table" class="mt-3 rounded-lg border border-primary/30 bg-primary/10 py-2 px-3 text-sm">
              <span>扫码点餐 · {{ table.tableNumber }}号桌（{{ table.capacity }}人桌），下单后将自动绑定此餐桌</span>
            </div>
          </div>

          <!-- 本桌已下单菜品（扫码刷新后展示，支持继续加菜） -->
          <div v-if="currentTableOrder" class="px-4 pb-5">
            <div class="card bg-base-100 shadow-sm border border-base-300">
              <div class="card-body p-4">
                <div class="flex items-center justify-between gap-2 mb-2">
                  <div class="flex items-center gap-2 min-w-0 flex-1">
                    <span class="badge badge-primary badge-sm shrink-0">本桌订单</span>
                    <span class="font-mono text-xs text-base-content/60 truncate">{{ currentTableOrder.orderNo }}</span>
                  </div>
                  <span class="badge badge-sm badge-ghost shrink-0 whitespace-nowrap">{{ guestStatusText(currentTableOrder.status) }}</span>
                </div>
                <div class="space-y-2">
                  <div v-for="it in currentTableOrder.items" :key="it.id"
                       class="flex items-start gap-2 text-sm"
                       :class="{ 'opacity-50': it.status === 1 }">
                    <!-- 菜名最多两行（B1 P0-4）：360px 下本桌卡片仅约 200px 宽，单行 truncate 会把菜名压到 0 宽、一个字都看不见；规格降为次级截断文字 -->
                    <div class="min-w-0 flex-1">
                      <div class="qg-clamp-2 break-words leading-snug">{{ it.dishName }}</div>
                      <div v-if="specNamesText(it.specNames)" class="truncate text-xs text-base-content/40">{{ specNamesText(it.specNames) }}</div>
                    </div>

                    <!-- 右侧纵向收紧：出餐状态徽章 + 数量·小计一行，保证状态/数量/金额对齐且不横向溢出 -->
                    <div class="shrink-0 flex flex-col items-end gap-1">
                      <span v-if="it.status === 1"
                            class="badge badge-error badge-xs sm:badge-sm w-16 gap-1">
                        已退菜
                      </span>
                      <span v-else
                            :class="['badge badge-xs sm:badge-sm w-16 gap-1', it.served === 1 ? 'badge-success' : 'badge-ghost']">
                        {{ it.served === 1 ? '已出餐' : '未出餐' }}
                      </span>
                      <span class="text-xs text-base-content/60 whitespace-nowrap">×{{ it.quantity }} · ¥{{ (Number(it.dealPrice) * it.quantity).toFixed(2) }}</span>
                    </div>
                  </div>
                </div>
                <div class="flex items-center justify-between mt-3 pt-2 border-t border-base-200">
                  <span class="text-sm text-base-content/60">合计</span>
                  <span class="font-bold text-secondary">¥{{ currentTableOrder.payAmount }}</span>
                  <button v-if="currentTableOrder.payStatus !== 1 && currentTableOrder.status !== 5"
                          class="btn btn-primary h-11 min-h-11 ml-3" :disabled="guestPaying" @click="payGuestOrder">立即支付</button>
                  <span v-if="currentTableOrder.payStatus === 1" class="badge badge-success badge-sm ml-3">已支付</span>
                </div>
                <p class="text-xs text-base-content/40 mt-1">继续点菜加入购物车，提交将自动追加到本桌订单</p>
                <!-- 未关联手机号时给出指引：加菜结算弹窗中可填写，随加菜提交一并写入 -->
                <p v-if="needPhone" class="mt-2 text-xs text-base-content/40">
                  本桌订单尚未关联手机号；再次点菜提交时可填写手机号，结算后即可累积会员积分（也可由店家在结算时录入）
                </p>
                <p v-else class="mt-2 text-xs text-base-content/40">
                  已关联会员手机号 <span class="font-mono">{{ maskedOrderPhone }}</span>
                </p>
              </div>
            </div>
          </div>
        </div>

        <!-- 菜品列表：按分类分节，左侧导航滚动定位 -->
        <main class="py-5">
          <div v-if="loading" class="flex justify-center py-24">
            <span class="loading loading-spinner loading-lg text-primary"></span>
          </div>

          <div v-else-if="navSections.length === 0" class="card bg-base-100 shadow-sm">
            <div class="card-body items-center py-20 text-center">
              <div class="w-20 h-20 rounded-2xl bg-gradient-to-br from-base-300 to-base-200 flex items-center justify-center mb-3">
                <span class="text-xs font-medium text-base-content/50">暂无菜品</span>
              </div>
              <p class="text-base-content/50">该分类暂无菜品</p>
            </div>
          </div>

          <template v-else>
            <section
              v-for="(section, idx) in navSections"
              :key="section.cat.id"
              :id="'cat-' + section.cat.id"
              :data-cat-id="section.cat.id"
              data-cat-section
              class="qg-section"
            >
              <div class="flex items-end justify-between border-b border-base-300 pb-2.5 mb-3">
                <h2 class="font-serif text-[21px] text-moss-deep leading-none">{{ section.cat.name }}</h2>
                <span class="text-[9px] tracking-[0.12em] text-base-content/40">0{{ idx + 1 }} · 共 {{ section.dishes.length }} 道</span>
              </div>
              <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                <div
                  v-for="dish in section.dishes"
                  :key="dish.id"
                  class="card bg-base-100 shadow-sm border border-base-200 hover:shadow-md transition-shadow cursor-pointer flex flex-row md:block"
                  @click="openDishDetail(dish)"
                >
                  <figure class="w-[92px] h-[92px] shrink-0 rounded-xl overflow-hidden relative m-3 mr-0 md:m-0 md:mr-0 md:w-auto md:h-40 md:rounded-none bg-base-200">
                    <img v-if="dish.topImage" :src="dish.topImage" :alt="dish.name" class="w-full h-full object-cover" />
                    <div v-else class="w-full h-full flex items-center justify-center bg-gradient-to-br from-base-300 to-base-200">
                      <span class="text-[11px] font-medium text-base-content/50">暂无图片</span>
                    </div>
                    <span v-if="dish.stock !== -1 && dish.stock <= 0" class="absolute inset-0 bg-base-300/70 flex items-center justify-center text-sm font-bold text-base-content/70">已售罄</span>
                  </figure>
                  <div class="card-body p-3 md:p-4 flex-1 min-w-0">
                    <h2 class="card-title text-base font-serif">{{ dish.name }}</h2>
                    <p class="text-sm text-base-content/60 line-clamp-2 min-h-10">{{ dish.description || '暂无描述' }}</p>
                    <div class="flex items-center flex-wrap gap-x-2 gap-y-1">
                      <div class="min-w-0">
                        <span class="text-lg font-bold text-secondary">¥{{ dish.basePrice }}</span>
                        <span class="text-xs text-base-content/40 ml-1">起</span>
                        <span v-if="Number(dish.monthlySales) > 0" class="text-xs text-base-content/40 ml-2">月售{{ dish.monthlySales }}</span>
                      </div>
                      <!-- 卡片数量交互（苔庭）：初始只显示“+”，加入后变“− 数量 +”，减至 0 恢复“+” -->
                      <div class="ml-auto" @click.stop>
                        <button
                          v-if="!dishSoldOut(dish) && dishQty(dish) === 0"
                          class="btn btn-primary btn-circle h-11 w-11 min-h-11"
                          :disabled="addingDishId === dish.id"
                          @click.stop="handleAddClick(dish)"
                          aria-label="加入购物车"
                        >
                          <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4" />
                          </svg>
                        </button>
                        <div v-else-if="!dishSoldOut(dish)" class="flex items-center gap-1">
                          <button class="qg-step-btn" @click.stop="changeDishQty(dish, -1)" aria-label="减少" :title="dishItems(dish).length > 1 ? '减少最近新增：' + primarySpecText(dish) : ''">−</button>
                          <span class="w-5 text-center text-sm font-medium">{{ dishQty(dish) }}</span>
                          <button class="qg-step-btn" @click.stop="changeDishQty(dish, 1)" aria-label="增加" :disabled="primaryQty(dish) >= 99">+</button>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </section>
          </template>

          <!-- 门店评价 -->
          <div class="mt-8">
            <h2 class="text-lg font-bold mb-3 font-serif">门店评价</h2>
            <div v-if="reviews.length === 0" class="card bg-base-100 shadow-sm">
              <div class="card-body py-8 text-center text-base-content/40">暂无评价</div>
            </div>
            <div v-else class="space-y-3">
              <div v-for="review in reviews" :key="review.id" class="card bg-base-100 shadow-sm border border-base-200">
                <div class="card-body p-4">
                  <div class="flex items-center justify-between">
                    <div class="flex items-center gap-2">
                      <div class="avatar placeholder">
                        <div class="bg-neutral text-neutral-content rounded-full w-8">
                          <span class="text-xs">{{ (review.userNickname || '匿')[0] }}</span>
                        </div>
                      </div>
                      <span class="text-sm font-medium">{{ review.userNickname || '匿名用户' }}</span>
                    </div>
                    <div class="rating rating-sm pointer-events-none">
                      <input v-for="i in 5" :key="i" type="radio" class="mask mask-star-2 bg-warning" :checked="review.rating === i" />
                    </div>
                  </div>
                  <p class="text-sm text-base-content/80">{{ review.content }}</p>
                  <div v-if="review.merchantReply" class="bg-base-200 rounded-lg p-3 text-sm mt-1">
                    <span class="font-medium text-secondary">商家回复：</span>{{ review.merchantReply }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>

    <!-- 购物车底部栏（深色底栏 #252723 = neutral；左起位置与左侧导航对齐） -->
    <div v-if="cart.totalCount > 0" class="fixed bottom-0 inset-x-0 z-40 px-3 pb-[max(12px,env(safe-area-inset-bottom))]">
      <div class="mx-auto max-w-[980px] pl-[104px] md:pl-[190px]">
        <div class="navbar bg-neutral text-neutral-content rounded-2xl shadow-lg px-4 cursor-pointer" @click="openCartSheet">
          <div class="flex-1 flex items-center gap-3">
            <div class="indicator">
              <span class="indicator-item badge badge-primary">{{ cart.totalCount }}</span>
              <div class="btn btn-circle btn-primary pointer-events-none">
                <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 3h2l.4 2M7 13h10l4-8H5.4M7 13L5.4 5M7 13l-2.293 2.293c-.63.63-.184 1.707.707 1.707H17m0 0a2 2 0 100 4 2 2 0 000-4zm-8 2a2 2 0 11-4 0 2 2 0 014 0z" />
                </svg>
              </div>
            </div>
            <div>
              <div class="font-bold text-neutral-content">¥{{ cart.totalPrice.toFixed(2) }}</div>
              <div class="text-xs text-neutral-content/60">已选 {{ cart.totalCount }} 件 · 点击查看购物车</div>
            </div>
          </div>
          <button class="btn btn-primary" @click.stop="openCheckout">去结算</button>
        </div>
      </div>
    </div>

    <!-- 购物车面板：手机端底部 Sheet（200ms 上滑），桌面端居中弹窗 -->
    <div v-show="showCartDrawer" class="fixed inset-0 z-50">
      <div
        class="absolute inset-0 bg-black/40 transition-opacity duration-200"
        :class="sheetVisible ? 'opacity-100' : 'opacity-0'"
        @click="closeCartSheet"
      ></div>
      <div class="absolute inset-x-0 bottom-0 md:inset-0 md:flex md:items-center md:justify-center pointer-events-none">
        <div
          class="pointer-events-auto w-full md:w-[28rem] bg-base-100 rounded-t-[22px] md:rounded-2xl shadow-xl max-h-[75vh] md:max-h-[80vh] overflow-y-auto p-5 pb-[max(24px,env(safe-area-inset-bottom))] transition-all duration-200"
          :class="sheetVisible ? 'translate-y-0 opacity-100' : 'translate-y-full md:translate-y-4 md:opacity-0'"
          role="dialog"
          aria-label="购物车"
        >
          <div class="md:hidden w-[38px] h-1 rounded bg-base-300 mx-auto -mt-2 mb-4"></div>
          <div class="flex items-center justify-between mb-3">
            <h3 class="font-bold text-lg font-serif">你的点菜单</h3>
            <div class="flex items-center gap-1">
              <button v-if="cart.items.length > 0" class="btn btn-ghost btn-xs text-error" @click="cart.clear()">清空</button>
              <button class="btn btn-ghost btn-sm btn-circle" @click="closeCartSheet" aria-label="关闭">✕</button>
            </div>
          </div>
          <div v-if="cart.items.length === 0" class="py-12 text-center text-base-content/40">
            <div class="w-16 h-16 mx-auto rounded-2xl bg-gradient-to-br from-base-300 to-base-200 flex items-center justify-center mb-2 text-base-content/50">
              <svg xmlns="http://www.w3.org/2000/svg" class="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M3 3h2l.4 2M7 13h10l4-8H5.4M7 13L5.4 5M7 13l-2.293 2.293c-.63.63-.184 1.707.707 1.707H17m0 0a2 2 0 100 4 2 2 0 000-4zm-8 2a2 2 0 11-4 0 2 2 0 014 0z" />
              </svg>
            </div>
            购物车空空如也
          </div>
          <div v-else class="space-y-2">
            <div v-for="item in cart.items" :key="item.skuId" class="bg-base-200 rounded-xl p-3">
              <div class="flex items-start justify-between gap-2">
                <div class="min-w-0 flex-1">
                  <div class="text-sm font-medium truncate">{{ item.dishName }}</div>
                  <div class="text-xs text-base-content/50">{{ item.specNamesText || '标准' }}</div>
                </div>
                <div class="shrink-0 text-sm">
                  <span class="text-xs text-base-content/50">小计 </span>
                  <span class="font-bold text-secondary">¥{{ (Number(item.dealPrice ?? item.unitPrice) * item.quantity).toFixed(2) }}</span>
                </div>
              </div>
              <div class="flex items-center justify-between mt-2">
                <span class="text-xs text-base-content/50">单价 ¥{{ Number(item.dealPrice ?? item.unitPrice).toFixed(2) }}</span>
                <div class="flex items-center gap-1">
                  <button class="qg-step-btn" @click="cart.changeQuantity(item.skuId, -1)" aria-label="减少">−</button>
                  <span class="w-7 text-center text-sm font-medium">{{ item.quantity }}</span>
                  <button class="qg-step-btn" @click="cart.changeQuantity(item.skuId, 1)" aria-label="增加" :disabled="item.quantity >= 99">+</button>
                </div>
              </div>
            </div>
          </div>
          <div v-if="cart.items.length > 0" class="mt-3 flex items-center justify-between">
            <span class="text-sm text-base-content/60">合计 {{ cart.totalCount }} 件</span>
            <span class="text-xl font-bold text-secondary">¥{{ cart.totalPrice.toFixed(2) }}</span>
          </div>
          <div class="mt-4 flex gap-2">
            <button class="btn btn-ghost flex-1" @click="closeCartSheet">继续点餐</button>
            <button v-if="cart.items.length > 0" class="btn btn-primary flex-1" @click="closeCartSheet(); openCheckout()">去结算</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 菜品详情弹窗（苔庭：视差大图 + 简介/原料/过敏原/忌口 + 规格选择，只留一个“加入购物车”按钮） -->
    <SkuPickerModal
      :dish="detailDish"
      box-class="max-w-lg"
      variant="customer"
      confirm-text="加入购物车"
      @close="closeDishDetail"
      @confirm="handleSkuConfirm"
      @loaded="handleDishLoaded"
    >
      <template #header>
        <template v-if="detailDish">
          <!-- 视差主图（2.2 原型：图高 148%、顶部 -24%，位移 scrollTop × 0.42、最大 190px，只位移不拉伸） -->
          <figure class="qg-detail-hero">
            <div class="qg-detail-parallax">
              <img v-if="mainImage" :src="mainImage" :alt="detailDish.name" />
              <div v-else class="qg-detail-hero-fallback">{{ detailDish.name }} · 暂无图片</div>
            </div>
            <button class="qg-detail-close" @click="closeDishDetail" aria-label="关闭详情">×</button>
            <figcaption class="qg-detail-hero-copy">
              <span class="qg-detail-tag">FROM OUR KITCHEN</span>
              <h2>{{ detailDish.name }}</h2>
              <p>当季食材 · 用心烹制</p>
            </figcaption>
          </figure>
          <div v-if="dishGallery.length > 1" class="qg-detail-thumbs">
            <button
              v-for="(img, idx) in dishGallery"
              :key="idx"
              class="qg-detail-thumb"
              :class="mainImage === img ? 'qg-detail-thumb-active' : ''"
              @click="mainImage = img"
            >
              <img :src="img" :alt="`${detailDish.name} ${idx + 1}`" />
            </button>
          </div>
        </template>
      </template>
      <template #detail>
        <template v-if="detailDish">
          <!-- 简介：以后端 description 为准 -->
          <p class="qg-detail-intro">{{ detailDish.description || '店家暂未填写菜品简介' }}</p>
          <!-- 原料：为空时隐藏 -->
          <div v-if="detailIngredients.length" class="qg-detail-section">
            <h3>主要原料</h3>
            <div class="qg-ingredient-list">
              <span v-for="(ing, idx) in detailIngredients" :key="idx" class="qg-ingredient">{{ ing }}</span>
            </div>
          </div>
          <!-- 过敏原：常驻；有数据展示商家填的真实内容，空时保留“未提供”提示，绝不写“无过敏原” -->
          <div class="qg-detail-section">
            <h3>过敏原提示</h3>
            <div v-if="detailAllergens.length" class="qg-ingredient-list">
              <span v-for="(item, idx) in detailAllergens" :key="idx" class="qg-ingredient qg-allergen">{{ item }}</span>
            </div>
            <p v-else class="qg-detail-empty">商家暂未提供过敏原信息</p>
          </div>
          <!-- 忌口提醒：为空时隐藏 -->
          <div v-if="detailDietaryWarnings.length" class="qg-detail-section">
            <h3>忌口提醒</h3>
            <div class="qg-ingredient-list">
              <span v-for="(item, idx) in detailDietaryWarnings" :key="idx" class="qg-ingredient">{{ item }}</span>
            </div>
          </div>
          <!-- 饮食备注：为空时隐藏 -->
          <div v-if="detailDietaryNote" class="qg-detail-section">
            <h3>饮食备注</h3>
            <p class="qg-detail-note">{{ detailDietaryNote }}</p>
          </div>
          <p class="qg-detail-footnote">过敏原信息以门店确认为准。如有食物过敏，请在下单前向商家确认。</p>
        </template>
      </template>
    </SkuPickerModal>

    <!-- 结算弹窗 -->
    <dialog class="modal" :class="{ 'modal-open': showCheckout }">
      <div class="modal-box max-w-md">
        <h3 class="font-bold text-lg mb-4">确认订单</h3>
        <div class="space-y-3">
          <div class="bg-base-200 rounded-xl p-4 space-y-1">
            <div v-for="item in cart.items" :key="item.skuId" class="flex justify-between text-sm">
              <span class="truncate mr-2">{{ item.dishName }}（{{ item.specNamesText || '标准' }}）× {{ item.quantity }}</span>
              <span class="shrink-0">¥{{ (Number(item.dealPrice ?? item.unitPrice) * item.quantity).toFixed(2) }}</span>
            </div>
            <div class="divider my-1"></div>
            <div class="flex justify-between font-bold">
              <span>合计</span>
              <span class="text-secondary">¥{{ cart.totalPrice.toFixed(2) }}</span>
            </div>
          </div>
          <div v-if="table" class="text-sm text-base-content/60">
            就餐桌：<span class="badge badge-primary badge-sm">{{ table.tableNumber }}号桌</span>
            <span class="ml-1 text-base-content/40">（堂食扫码，免登录下单）</span>
          </div>
          <div v-else class="text-sm text-base-content/60">
            订单类型：<span class="badge badge-info badge-sm">线上订单</span>
          </div>
          <!-- 会员信息同步：所有订单类型均展示。
               登录用户自动从账号档案带出手机号并查询本店会员；
               扫码堂食免登录用户从本地缓存回填，可手填。
               已关联会员时展示昵称/积分/用餐次数，便于顾客确认。 -->
          <div class="form-control">
            <label class="label">
              <span class="label-text">手机号{{ membershipInfo ? '（已关联会员）' : '' }}</span>
              <span v-if="membershipInfo" class="label-text-alt text-success">本店会员</span>
            </label>
            <!-- 已关联会员或档案手机号已带出且不可改：只读展示 -->
            <div v-if="lockedPhoneDisplay" class="input input-bordered w-full flex items-center font-mono text-base-content/70">
              {{ lockedPhoneDisplay }}
            </div>
            <!-- 可编辑（扫码堂食首次填写 / 登录用户档案无手机号） -->
            <input
              v-else
              v-model.trim="guestPhone"
              type="tel"
              inputmode="numeric"
              maxlength="11"
              class="input input-bordered w-full font-mono"
              placeholder="选填，填写后结算可累积会员积分"
            />
            <!-- 会员信息卡片 -->
            <div v-if="membershipInfo" class="mt-2 bg-primary/5 border border-primary/20 rounded-lg p-2 text-xs">
              <div class="flex items-center justify-between">
                <span class="font-medium">{{ membershipInfo.nickname || '会员' }}</span>
                <span class="badge badge-primary badge-sm">{{ membershipInfo.num ?? 0 }} 积分</span>
              </div>
              <div class="text-base-content/50 mt-0.5">本店消费 {{ membershipInfo.count ?? 0 }} 次</div>
            </div>
            <label class="label">
              <span class="label-text-alt text-base-content/40">
                {{ membershipInfo ? '如需修改请联系店家' : '选填，仅用于本店会员积分，结算后生效' }}
              </span>
            </label>
          </div>

          <div class="form-control">
            <label class="label"><span class="label-text">备注（如：少辣、不要香菜）</span></label>
            <textarea v-model="remark" class="textarea textarea-bordered w-full" rows="2" maxlength="255"></textarea>
          </div>
          <p class="text-xs text-base-content/40">堂食点餐为到店支付，下单后请等待店家接单{{ table ? '，可在本页继续扫码加菜' : '' }}。</p>
        </div>
        <div class="modal-action">
          <button class="btn btn-ghost" @click="showCheckout = false" :disabled="submitting">取消</button>
          <button class="btn btn-primary" @click="submitOrder" :disabled="submitting">
            <span v-if="submitting" class="loading loading-spinner loading-sm"></span>
            {{ submitting ? '提交中...' : '提交订单' }}
          </button>
        </div>
      </div>
      <div class="modal-backdrop" @click="!submitting && (showCheckout = false)"></div>
    </dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { httpGet, httpPost, isSuccess, parsePage } from '@/utils/fetch'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import toast from '@/utils/toast'
import { orderStatusText as guestStatusText } from '@/utils/order'
import SkuPickerModal from '@/components/dish/SkuPickerModal.vue'
import { hasEffectiveSpecs } from '@/utils/specGroups'
import { normalizeDishInfo } from '@/utils/dishInfo'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const cart = useCartStore()

const storeId = Number(route.params.id)
/** 扫码点餐：?table=二维码标识 */
const tableQrKey = route.query.table || null

const store = ref(null)
const dishes = ref([])
const reviews = ref([])
const table = ref(null)
const loading = ref(true)
const activeCategory = ref(null)

/** 菜品详情弹窗当前菜品（SKU/规格状态由 SkuPickerModal 内部维护） */
const detailDish = ref(null)
const mainImage = ref('')

const dishGallery = computed(() => {
  const dish = detailDish.value
  if (!dish) return []
  const images = []
  if (dish.topImage) images.push(dish.topImage)
  if (dish.imageList) {
    try {
      const extra = typeof dish.imageList === 'string' ? JSON.parse(dish.imageList) : dish.imageList
      if (Array.isArray(extra)) images.push(...extra.filter(Boolean))
    } catch { /* ignore */ }
  }
  return images
})
/** 门店头图（Q9-A）：复用首道有图菜品的 topImage，无菜图时用门店 logo，无图回退暖色渐变 */
const headerImage = computed(() => {
  const withImage = dishes.value.find(d => d.topImage)
  if (withImage) return withImage.topImage
  return store.value?.logoUrl || ''
})

/**
 * 菜品详情数据（B2 阶段三）：后端 BaseFood 已有结构化字段
 * ingredients / allergens / dietaryWarnings（List<String>）+ dietaryNote（String）。
 * 简介取 description；原料、过敏原、忌口、备注均读商家填的真实内容，不编造。
 * 空态规则：原料/忌口/备注为空时隐藏对应区块；过敏原为空时保留
 * “商家暂未提供过敏原信息”提示，绝不能写成“无过敏原”。
 */
const detailIngredients = computed(() => {
  const raw = detailDish.value?.ingredients
  if (Array.isArray(raw)) return raw.map(String).map(s => s.trim()).filter(Boolean)
  if (typeof raw === 'string') return raw.split(/[、,，]/).map(s => s.trim()).filter(Boolean)
  return []
})
/** 四字段归一化（复用商家录入共用逻辑：数组/JSON 文本/null 均按空处理） */
const detailDishInfo = computed(() => normalizeDishInfo(detailDish.value ?? {}))
/** 过敏原：读 allergens 数组（B1 读单数字符串 allergen 的旧逻辑已废弃） */
const detailAllergens = computed(() => detailDishInfo.value.allergens)
/** 忌口提醒：读 dietaryWarnings 数组（B1 未接） */
const detailDietaryWarnings = computed(() => detailDishInfo.value.dietaryWarnings)
/** 饮食备注：读 dietaryNote 字符串，空时隐藏 */
const detailDietaryNote = computed(() => detailDishInfo.value.dietaryNote)
const showCheckout = ref(false)
const showCartDrawer = ref(false)
/** 购物车 Sheet 进场动画状态（与 showCartDrawer 分开，入场先挂载再滑入） */
const sheetVisible = ref(false)
let sheetTimer = null
/** 购物车 Sheet 入场 RAF 令牌（B1 P0-4）：打开时安排的双 RAF 若在关闭前才执行，旧回调会把 sheetVisible 重新设为 true、让面板在关闭后闪现；每次打开/关闭递增令牌使过期回调失效。 */
let sheetOpenToken = 0
const openCartSheet = () => {
  // P2-2（B1 P0-3）：先清除旧的关闭定时器。closeCartSheet() 用 200ms 延迟隐藏面板，
  // 若用户在关闭动画未结束时再次点击打开，残留定时器会把刚打开的面板又隐藏掉，
  // 表现为点击打开无效。面板已挂载（正在关闭）时直接恢复可见态即可。
  clearTimeout(sheetTimer)
  const token = ++sheetOpenToken
  if (showCartDrawer.value) {
    sheetVisible.value = true
    return
  }
  showCartDrawer.value = true
  requestAnimationFrame(() => requestAnimationFrame(() => {
    if (token === sheetOpenToken) sheetVisible.value = true
  }))
}
const closeCartSheet = () => {
  // P0-4：关闭即作废尚未执行的入场 RAF 回调，避免面板在关闭动画后又被旧回调点亮。
  sheetOpenToken++
  sheetVisible.value = false
  clearTimeout(sheetTimer)
  sheetTimer = setTimeout(() => { showCartDrawer.value = false }, 200)
}
const remark = ref('')
const submitting = ref(false)
/** 本桌当前未结算订单（扫码刷新后展示已下单菜品） */
const currentTableOrder = ref(null)
const guestPaying = ref(false)
/** 第四阶段：游客模拟支付（凭餐桌二维码），需商家先结算调价 */
const payGuestOrder = async () => {
  if (!currentTableOrder.value || !tableQrKey) return
  guestPaying.value = true
  try {
    const requestId = (window.crypto && crypto.randomUUID)
      ? crypto.randomUUID()
      : 'gpay-' + Date.now() + '-' + Math.floor(Math.random() * 1e6)
    const res = await httpPost(`/order/guest-pay/${currentTableOrder.value.id}`, {
      requestId,
      qrCodeKey: tableQrKey,
      amount: currentTableOrder.value.payAmount,
    })
    if (isSuccess(res)) {
      toast.success('支付成功')
      fetchGuestCurrentOrder()
    } else {
      toast.error(res?.message || '支付失败')
    }
  } finally {
    guestPaying.value = false
  }
}
/** 扫码点餐填写的手机号（选填，用于关联会员积分） */
const guestPhone = ref('')

/** 手机号本地缓存键：同店同设备下次点餐自动回填 */
const phoneStorageKey = `guest_phone_${storeId}`

/** 本桌当前订单已关联的手机号（加菜场景展示用） */
const orderPhone = computed(() => currentTableOrder.value?.contactPhone || '')

/** 是否需要填写手机号：首次下单，或已有订单但当时未填 */
const needPhone = computed(() => !orderPhone.value)

/** 已关联手机号的脱敏展示：138****8888 */
const maskedOrderPhone = computed(() => {
  const p = orderPhone.value
  return p.length === 11 ? `${p.slice(0, 3)}****${p.slice(7)}` : p
})

/**
 * 当前登录用户在本店的会员信息（顾客端自动同步）
 * <p>
 * - 登录用户打开结算弹窗时自动调用 /user/me/membership 查询
 * - 返回 { phone, maskedPhone, membership: { nickname, num, count } | null }
 * - membership 为 null 表示该手机号在本店尚无会员记录，下单结算后会自动建档
 */
const membershipInfo = ref(null)
/** 后端返回的脱敏手机号（登录用户档案手机号，已脱敏） */
const membershipMaskedPhone = ref('')
/** 会员信息查询中 */
const membershipLoading = ref(false)

/**
 * 结算弹窗中"手机号"字段的只读展示值：
 * - 已关联订单手机号（加菜场景）→ 用订单手机号脱敏
 * - 登录用户档案有手机号 → 用后端返回的脱敏手机号
 * - 否则返回空串，走可编辑 input 分支
 */
const lockedPhoneDisplay = computed(() => {
  if (orderPhone.value) return maskedOrderPhone.value
  if (membershipMaskedPhone.value) return membershipMaskedPhone.value
  return ''
})

/** 手机号格式校验（中国大陆 11 位） */
const isValidPhone = (phone) => /^1[3-9]\d{9}$/.test(phone)

/**
 * 查询当前登录用户在本店的会员信息（自动同步）
 * <p>
 * 仅登录用户调用；扫码堂食免登录用户跳过（走 localStorage 缓存回填）。
 * 查询失败（如未登录）静默处理，不阻塞结算流程。
 */
const fetchMyMembership = async () => {
  if (!authStore.isLoggedIn) {
    membershipInfo.value = null
    membershipMaskedPhone.value = ''
    return
  }
  membershipLoading.value = true
  try {
    const res = await httpGet(`/user/me/membership?storeId=${storeId}`)
    if (isSuccess(res) && res.data) {
      membershipInfo.value = res.data.membership || null
      membershipMaskedPhone.value = res.data.maskedPhone || ''
      // 登录用户档案手机号自动回填到 guestPhone，下单时直接带上
      if (res.data.phone && !guestPhone.value) {
        guestPhone.value = res.data.phone
      }
    }
  } catch (e) {
    // 查询失败不阻塞结算，按非会员处理
    if (e?.type === 'UNAUTHORIZED') return
    membershipInfo.value = null
    membershipMaskedPhone.value = ''
  } finally {
    membershipLoading.value = false
  }
}

/** 分类列表（全部 + 菜品实际出现的分类） */
const categories = computed(() => {
  const map = new Map()
  for (const dish of dishes.value) {
    for (const tag of (dish.categoryIds || [])) {
      if (tag && tag.id && !map.has(tag.id)) {
        map.set(tag.id, tag)
      }
    }
  }
  return [{ id: null, name: '全部' }, ...map.values()]
})

/** 指定分类下的菜品（'other' = 无分类菜品） */
const dishesByCategoryId = (catId) => {
  if (catId === 'other') {
    return dishes.value.filter(d => !(d.categoryIds || []).some(t => t && t.id))
  }
  return dishes.value.filter(d =>
    (d.categoryIds || []).some(t => t && t.id === catId)
  )
}

/**
 * 左侧导航分类（苔庭左侧导航修正版原型）：
 * 只含实际有菜品的分类，不含“全部”；无分类菜品归入“其他”。
 * 菜品按分类分节渲染，导航点击滚动定位、滚动时自动跟随。
 */
const navSections = computed(() => {
  const list = categories.value
    .filter(c => c.id !== null)
    .filter(c => dishesByCategoryId(c.id).length > 0)
    .map(c => ({ cat: c, dishes: dishesByCategoryId(c.id) }))
  const other = dishesByCategoryId('other')
  if (other.length > 0) list.push({ cat: { id: 'other', name: '其他' }, dishes: other })
  return list
})

/** 左侧导航 refs 与指示条 */
const navRef = ref(null)
const indicatorRef = ref(null)
let sectionObserver = null
let navClickLock = false
/** 点击导航锁定的目标分类 id（P1-1：滚动完成前保持目标分类激活，不用固定时长判定） */
let navClickTarget = null
let navClickTimer = null
let navClickRaf = null

/** 苔绿指示条跟随当前激活分类（位置相对导航容器，滚动时两者同移） */
const moveIndicator = () => {
  const nav = navRef.value
  const ind = indicatorRef.value
  if (!nav || !ind) return
  const btn = nav.querySelector('.qg-nav-btn.active')
  if (!btn) return
  const nr = nav.getBoundingClientRect()
  const r = btn.getBoundingClientRect()
  ind.style.height = r.height + 'px'
  ind.style.transform = `translateY(${r.top - nr.top}px)`
}

/** 滚动监听：当前可见分区自动激活对应分类（点击导航锁定期间不抢控制权） */
const setupScrollSpy = () => {
  if (sectionObserver) sectionObserver.disconnect()
  const sections = [...document.querySelectorAll('[data-cat-section]')]
  if (!sections.length) return
  sectionObserver = new IntersectionObserver((entries) => {
    if (navClickLock) return
    const vis = entries
      .filter(e => e.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)
    if (vis[0]) {
      const raw = vis[0].target.dataset.catId
      const id = raw === 'other' ? 'other' : Number(raw)
      if (id !== activeCategory.value) activeCategory.value = id
    } else {
      // 观测带内没有任何分区（如瞬时跳回页顶、视口变化后）：按观测带上沿重算，
      // 避免激活态滞留旧分类（与 resize 重算共用同一判定）
      syncActiveFromScroll()
    }
  }, { rootMargin: '-18% 0px -65% 0px', threshold: [0, 0.1, 0.25, 0.5] })
  sections.forEach(s => sectionObserver.observe(s))
}

/**
 * 解除点击导航锁定（P1-1）：清定时器、停滚动检测、撤手动滚动监听。
 * 锁只在点击滚动期间存在，解除后 IntersectionObserver 重新接管。
 */
const clearNavClickLock = () => {
  navClickLock = false
  navClickTarget = null
  if (navClickTimer) { clearTimeout(navClickTimer); navClickTimer = null }
  if (navClickRaf) { cancelAnimationFrame(navClickRaf); navClickRaf = null }
  window.removeEventListener('wheel', onUserScrollDuringLock, { passive: true })
  window.removeEventListener('touchmove', onUserScrollDuringLock, { passive: true })
  // 锁解除后观察器不会对已有交叉状态补发回调：按当前滚动位置重算一次，
  // 否则激活态会滞留在点击目标上（中途手动滚动后尤其明显）
  if (navRef.value) syncActiveFromScroll()
}

/** 用户在点击滚动中途手动滚动（滚轮/触摸）：先瞬时定格在当前位置，截断进行中的平滑滚动，再解除锁定，交给观察器接管 */
const onUserScrollDuringLock = () => {
  window.scrollTo({ top: window.scrollY, behavior: 'instant' })
  clearNavClickLock()
}

/**
 * 滚动完成检测（P1-1）：逐帧检查目标分区是否到达落点且滚动位置连续两帧稳定，
 * 满足才解除锁定。平滑滚动耗时不固定（远距离跳转可能超过 850ms），不用固定时长判定。
 * 落点：目标分区顶部到达视口顶部附近（scrollIntoView block:start，实测约 76px）；
 * “已到底”只在目标分区本身已到页面底部、页面滚到底也够不着落点时才算到达——
 * 否则在页面底部点第一个分类时 atBottom 一开始就是 true，会提前解锁、让观察器
 * 在页面还没滚到目标分类时重新接管（P0-1 代码复核 P1）。
 */
const watchScrollEnd = (targetEl) => {
  let stableFrames = 0
  let lastY = window.scrollY
  const tick = () => {
    const y = window.scrollY
    const top = targetEl.getBoundingClientRect().top
    const maxY = document.documentElement.scrollHeight - window.innerHeight
    // 目标分区顶部绝对位置；落点要求 scrollY ∈ [absTop-140, absTop+4]。
    // 页面最多只能滚到 maxY：若 maxY 够不着落点下限，说明目标分区已贴页面底部、
    // 无法继续向上对齐，此时滚到底即视为到达；否则 atBottom 不能单独算到达。
    const reachable = maxY >= top + y - 140 - 2
    const atBottom = !reachable && y >= maxY - 2
    const arrived = (top >= -4 && top <= 140) || atBottom
    if (arrived && Math.abs(y - lastY) < 1) {
      stableFrames++
      if (stableFrames >= 2) { clearNavClickLock(); return }
    } else {
      stableFrames = 0
    }
    lastY = y
    navClickRaf = requestAnimationFrame(tick)
  }
  navClickRaf = requestAnimationFrame(tick)
}

/**
 * 点击分类：记录目标分类并保持激活，平滑滚动到对应分区。
 * 滚动完成由 watchScrollEnd 按实际位置判定（不用 850ms 固定锁）；
 * 兜底 3s 强制解除，避免锁永久滞留；减弱动效时为瞬时滚动，120ms 后解除。
 */
const scrollToCategory = (cat) => {
  clearNavClickLock()
  activeCategory.value = cat.id
  navClickLock = true
  navClickTarget = cat.id
  const el = document.getElementById('cat-' + cat.id)
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (el) {
    el.scrollIntoView({
      behavior: reduceMotion ? 'auto' : 'smooth',
      block: 'start'
    })
  }
  window.addEventListener('wheel', onUserScrollDuringLock, { passive: true })
  window.addEventListener('touchmove', onUserScrollDuringLock, { passive: true })
  if (reduceMotion || !el) {
    navClickTimer = setTimeout(clearNavClickLock, 120)
  } else {
    watchScrollEnd(el)
    navClickTimer = setTimeout(clearNavClickLock, 3000)
  }
}

watch(activeCategory, () => nextTick(moveIndicator))

/**
 * 视口尺寸变化时按当前滚动位置重算激活分类。
 * IntersectionObserver 只在交叉状态变化时触发：滚动到底部后旋转/改变视口宽度，
 * 若没有分区落入观测带（视口高度 18%~35% 处），激活态会滞留旧分类；resize 时用同一
 * 观测带上沿（scrollY + 18% 视口高）重算一次，避免指示条与当前分区错位。
 */
const syncActiveFromScroll = () => {
  if (navClickLock) return
  const sections = [...document.querySelectorAll('[data-cat-section]')]
  if (!sections.length) return
  const line = window.scrollY + window.innerHeight * 0.18
  let current = sections[0]
  for (const s of sections) {
    if (s.getBoundingClientRect().top + window.scrollY <= line) current = s
  }
  const raw = current.dataset.catId
  const id = raw === 'other' ? 'other' : Number(raw)
  if (id !== activeCategory.value) activeCategory.value = id
}

const onResize = () => {
  syncActiveFromScroll()
  moveIndicator()
}

/* ---------- 菜品卡片数量交互（苔庭） ---------- */

/** 菜品是否售罄 */
const dishSoldOut = (dish) => dish.stock !== -1 && dish.stock <= 0

/** 该菜品在购物车中的条目（按 dishId 汇总，多规格分别计） */
const dishItems = (dish) => cart.items.filter(i => i.dishId === dish.id)

/** 该菜品在购物车中的总件数 */
const dishQty = (dish) => dishItems(dish).reduce((sum, i) => sum + i.quantity, 0)

/**
 * 卡片步进操作的目标 SKU：取该菜品最近新增的 SKU 条目（购物车数组末尾）。
 * 单规格菜品只有一个 SKU；多规格时按“后新增的先减”处理，不猜测用户意图。
 * 注意（B1 P0-4 文案准确化）：已有 SKU 再次加购只累加数量、不会移到数组末尾，
 * 所以目标不一定是用户最后一次点的规格，而是最近一次新增进来的 SKU 条目。
 * 行为定义（P2-1，B1 P0-3 明确）：卡片显示该菜品全部规格的总件数，
 * 减号只减少最近新增的那个 SKU；购物车 Sheet 里各规格始终独立成行、
 * 金额各自正确。减号按钮的 title 会注明当前减的是哪个规格。
 */
const primarySkuId = (dish) => {
  const items = dishItems(dish)
  return items.length ? items[items.length - 1].skuId : null
}

/** 卡片步进目标 SKU 的当前数量（用于 99 上限禁用加号） */
const primaryQty = (dish) => {
  const items = dishItems(dish)
  return items.length ? items[items.length - 1].quantity : 0
}

/** 卡片步进目标 SKU 的规格文案（多规格时减号按钮 title 用） */
const primarySpecText = (dish) => {
  const items = dishItems(dish)
  return items.length ? (items[items.length - 1].specNamesText || '标准') : ''
}

const changeDishQty = (dish, delta) => {
  const skuId = primarySkuId(dish)
  if (skuId == null) return
  cart.changeQuantity(skuId, delta)
}

/** 菜品详情缓存（卡片“+”判断有无规格时用，避免每次点都请求） */
const dishDetailCache = new Map()
/** 正在解析菜品规格的菜品 id（“+”加载中禁用，避免重复请求） */
const addingDishId = ref(null)

/**
 * 卡片“+”：无规格菜品直接加默认 SKU；有规格菜品打开详情弹窗选规格。
 * 与 SkuPickerModal 的 D-01 规则一致：只看 status===1 的可售 SKU，
 * 有可售有效规格 SKU 即为有规格，否则按无规格售卖默认 SKU。
 * 空名规格组（组名与选项值均为空，如 102 店菜 252/253 的 "[202]"/"[203]"）
 * 不算有效规格：入口与弹窗共用同一判断，不会再弹出无名金色圆点。
 */
const handleAddClick = async (dish) => {
  if (dishSoldOut(dish) || addingDishId.value) return
  let detail = dishDetailCache.get(dish.id)
  if (!detail) {
    addingDishId.value = dish.id
    try {
      const res = await httpGet(`/dishes/${dish.id}`)
      if (isSuccess(res)) {
        detail = res.data
        dishDetailCache.set(dish.id, detail)
      }
    } catch (e) {
      // 加载失败则回退到详情弹窗（弹窗内会再加载并提示）
    } finally {
      addingDishId.value = null
    }
  }
  if (!detail) {
    openDishDetail(dish)
    return
  }
  const skus = (detail.skuList || []).filter(s => s.status === 1)
  const groups = detail.specGroups || []
  const specSkus = skus.filter(s => hasEffectiveSpecs(s, groups))
  if (specSkus.length > 0) {
    openDishDetail(dish)
    return
  }
  const def = skus.find(s => !hasEffectiveSpecs(s, groups))
  if (!def) {
    openDishDetail(dish)
    return
  }
  cart.addItem({
    skuId: def.id,
    dishId: dish.id,
    dishName: dish.name,
    topImage: dish.topImage,
    specNamesText: '标准',
    unitPrice: Number(def.unitPrice),
    dealPrice: dealPriceOf(def),
    quantity: 1
  })
  toast.success('已加入购物车')
}

/** 购物车 Sheet 开关时锁定背景滚动；Esc 关闭 Sheet */
watch(showCartDrawer, (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
})
const onKeyDown = (e) => {
  if (e.key === 'Escape' && showCartDrawer.value) closeCartSheet()
}

onMounted(async () => {
  await Promise.all([fetchStore(), fetchMenu(), fetchReviews()])
  if (tableQrKey) {
    await fetchTable()
    await fetchGuestCurrentOrder()
  }
  // 绑定购物车门店
  if (store.value) {
    cart.bindStore(storeId, store.value.storeName, tableQrKey)
  }
  loading.value = false
  // 菜品渲染完成后：默认激活首个分类，并启动滚动监听与指示条
  await nextTick()
  if (navSections.value.length > 0) {
    activeCategory.value = navSections.value[0].cat.id
  }
  await nextTick()
  setupScrollSpy()
  moveIndicator()
  window.addEventListener('resize', onResize)
  window.addEventListener('keydown', onKeyDown)
})

onUnmounted(() => {
  if (sectionObserver) sectionObserver.disconnect()
  clearNavClickLock()
  window.removeEventListener('resize', onResize)
  window.removeEventListener('keydown', onKeyDown)
  document.body.style.overflow = ''
  clearTimeout(sheetTimer)
  sheetOpenToken++
})

/** 查询本桌当前未结算订单（扫码刷新后展示已下单菜品） */
const fetchGuestCurrentOrder = async () => {
  if (!tableQrKey) return
  try {
    const res = await httpGet(`/order/guest-current?qrCodeKey=${encodeURIComponent(tableQrKey)}`)
    if (isSuccess(res)) {
      currentTableOrder.value = res.data || null
    } else {
      currentTableOrder.value = null
    }
  } catch (e) {
    currentTableOrder.value = null
  }
}

/** 加载门店信息 */
const fetchStore = async () => {
  try {
    const res = await httpGet(`/store/${storeId}`)
    if (isSuccess(res)) {
      store.value = res.data
    }
  } catch (e) {
    console.error('加载门店失败:', e)
  }
}

/** 加载门店菜单 */
const fetchMenu = async () => {
  try {
    const res = await httpGet(`/store/${storeId}/dishes`)
    if (isSuccess(res)) {
      dishes.value = res.data || []
    }
  } catch (e) {
    console.error('加载菜单失败:', e)
  }
}

/** 加载门店评价 */
const fetchReviews = async () => {
  try {
    const res = await httpGet(`/review/store/${storeId}?page=1&size=5`)
    if (isSuccess(res) && res.data) {
      reviews.value = parsePage(res.data).content
    }
  } catch (e) {
    // 评价加载失败不阻断点餐
    console.error('加载评价失败:', e)
  }
}

/** 扫码餐桌解析 */
const fetchTable = async () => {
  try {
    const res = await httpGet(`/dining-table/qr/${tableQrKey}`)
    if (isSuccess(res)) {
      // 校验餐桌归属当前门店
      if (res.data && Number(res.data.storefrontId) === storeId) {
        table.value = res.data
      }
    }
  } catch (e) {
    console.error('餐桌解析失败:', e)
  }
}

/** 打开菜品详情（SKU 与规格由 SkuPickerModal 组件内部加载） */
const openDishDetail = (dish) => {
  detailDish.value = dish
  mainImage.value = dish.topImage || ''
}

const closeDishDetail = () => {
  detailDish.value = null
  mainImage.value = ''
}

/**
 * 菜品详情加载完成回调：合并完整菜品数据（含 imageList 详情图）
 * @param {object} data - /dishes/{id} 返回的原始数据
 */
const handleDishLoaded = (data) => {
  if (data?.food) {
    detailDish.value = { ...detailDish.value, ...data.food }
    mainImage.value = data.food.topImage || mainImage.value
  }
}

/** SKU 折后价 */
const dealPriceOf = (sku) => {
  const d = Number(sku.discount)
  if (d > 0 && d < 1) {
    return Number(sku.unitPrice) * d
  }
  return Number(sku.unitPrice)
}

/** 规格文本 */
const specNamesText = (specNames) => {
  if (!specNames) return ''
  try {
    const parsed = typeof specNames === 'string' ? JSON.parse(specNames) : specNames
    if (Array.isArray(parsed)) return parsed.join('/')
    if (parsed && typeof parsed === 'object') return Object.values(parsed).join('/')
  } catch { /* 忽略 */ }
  return String(specNames || '')
}

/**
 * 规格选择完成：加入购物车
 * @param {{sku: object, quantity: number, dealPrice: number, specNamesText: string}} payload
 */
const handleSkuConfirm = ({ sku, quantity = 1, dealPrice, specNamesText }) => {
  if (!detailDish.value) return
  cart.addItem({
    skuId: sku.id,
    dishId: detailDish.value.id,
    dishName: detailDish.value.name,
    topImage: detailDish.value.topImage,
    specNamesText: specNamesText || '标准',
    unitPrice: Number(sku.unitPrice),
    dealPrice: dealPrice ?? dealPriceOf(sku),
    quantity
  })
  toast.success('已加入购物车')
  closeDishDetail()
}

/** 打开结算（扫码堂食免登录，其它场景需登录） */
const openCheckout = async () => {
  if (cart.isDineInScan) {
    // 扫码点餐无需登录；首次下单回填本地缓存手机号，减少重复输入
    if (needPhone.value && !guestPhone.value) {
      guestPhone.value = localStorage.getItem(phoneStorageKey) || ''
    }
    showCheckout.value = true
    // 扫码场景若已登录也顺便查会员（可能账号档案有手机号）
    if (authStore.isLoggedIn) {
      fetchMyMembership()
    }
    return
  }
  if (!authStore.isLoggedIn) {
    toast.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  // 登录用户线上/外送下单：打开结算前自动同步会员信息
  // 后端会返回档案手机号（脱敏）+ 本店会员记录，自动回填到 guestPhone
  await fetchMyMembership()
  showCheckout.value = true
}

/** 提交订单（扫码堂食走免登录端点，其它走登录端点） */
const submitOrder = async () => {
  if (cart.items.length === 0) {
    toast.error('购物车为空')
    return
  }
  // 手机号选填，但填了必须合法（后端同样校验，此处提前拦截减少无效请求）
  const phone = guestPhone.value.trim()
  if (phone && !isValidPhone(phone)) {
    toast.warning('请填写正确的 11 位手机号')
    return
  }
  submitting.value = true
  try {
    const items = cart.toOrderItems()
    const isGuest = cart.isDineInScan
    // 手机号提交规则：
    // - 扫码堂食：仅首次下单（needPhone）且填了才提交，已关联的不覆盖
    // - 登录用户线上/外送：填了就带（后端 createOrder 会用手机号关联会员、识别回头客）
    const phone = guestPhone.value.trim()
    const phoneToSubmit = phone || null
    // 扫码堂食已关联手机号时不允许覆盖
    const guestPhoneToSubmit = isGuest && needPhone.value && phone ? phone : null

    // 扫码且本桌已有未结算订单 → 自动走加菜
    if (isGuest && currentTableOrder.value) {
      const url = `/order/guest-add-items/${currentTableOrder.value.id}?qrCodeKey=${encodeURIComponent(cart.tableQrCodeKey)}`
      const res = await httpPost(url, { items, contactPhone: guestPhoneToSubmit || undefined })
      if (isSuccess(res)) {
        showCheckout.value = false
        cart.clear()
        toast.success('加菜成功，等待店家处理')
        if (guestPhoneToSubmit) localStorage.setItem(phoneStorageKey, guestPhoneToSubmit)
        await fetchGuestCurrentOrder()
      } else {
        toast.error(res?.message || '加菜失败')
      }
      return
    }

    const payload = {
      storeId: cart.storeId,
      remark: remark.value || null,
      items
    }
    if (isGuest) {
      // 扫码堂食：提交二维码标识 + 手机号，走免登录端点
      payload.qrCodeKey = cart.tableQrCodeKey
      payload.orderType = 0 // 堂食
      if (guestPhoneToSubmit) payload.contactPhone = guestPhoneToSubmit
    } else if (phoneToSubmit) {
      // 登录用户线上/外送：带手机号关联会员积分
      payload.contactPhone = phoneToSubmit
    }
    const url = isGuest ? '/order/guest-create' : '/order/create'
    const res = await httpPost(url, payload)
    if (isSuccess(res)) {
      // 积分预估需在清空购物车前计算（1 元 = 1 积分）
      const pointsEstimate = Math.floor(cart.totalPrice)
      showCheckout.value = false
      cart.clear()
      const tip = membershipInfo.value && pointsEstimate > 0
        ? `下单成功，结算后可累积 ${pointsEstimate} 会员积分`
        : '下单成功，等待店家接单'
      toast.success(tip)
      if (isGuest && guestPhoneToSubmit) localStorage.setItem(phoneStorageKey, guestPhoneToSubmit)
      // 免登录顾客：加载本桌订单展示，便于继续加菜；登录用户跳订单列表
      if (isGuest) {
        await fetchGuestCurrentOrder()
      } else {
        router.push('/my/orders')
      }
    } else {
      toast.error(res?.message || '下单失败')
    }
  } catch (e) {
    if (e?.type === 'UNAUTHORIZED') return
    toast.error('下单失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ---------- 苔庭 Quiet Garden：店铺页布局 ---------- */

/* 植物背景：固定渐变 wash（2.2 原型 body:before），不拦截点击 */
.qg-bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}
.qg-wash {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at 0% 22%, #dce4d4 0 7%, transparent 25%),
    radial-gradient(ellipse at 100% 58%, #d9e1d1 0 8%, transparent 27%),
    radial-gradient(ellipse at 8% 92%, #e2e8dc 0 8%, transparent 24%),
    linear-gradient(90deg, #e8ede3 0%, transparent 18%, transparent 82%, #e7ece2 100%);
}
/* 两侧植物线稿（2.2 原型 botanical-rail）：手机端窄幅低透明度，桌面端全幅 */
.qg-rail {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 19vw;
  min-width: 70px;
  pointer-events: none;
  opacity: .46;
}
.qg-rail-left { left: 0; }
.qg-rail-right { right: 0; transform: scaleX(-1); opacity: .4; }
.qg-rail svg { width: 100%; height: 100%; display: block; }
@media (min-width: 1024px) {
  .qg-rail { width: 17vw; max-width: 230px; min-width: 105px; opacity: .72; }
  .qg-rail-right { opacity: .52; }
}

/* 左右分栏：左侧 104px（手机）/ 190px（≥700px 桌面）固定导航 + 右侧滚动菜单 */
.qg-layout {
  display: grid;
  grid-template-columns: 104px minmax(0, 1fr);
  max-width: 980px;
  margin: 0 auto;
  position: relative;
  z-index: 1;
}
@media (min-width: 700px) {
  .qg-layout { grid-template-columns: 190px minmax(0, 1fr); }
}

/* 左侧边栏：淡苔绿底，sticky 全高（顶栏 64px 以下） */
.qg-sidebar {
  position: sticky;
  top: 64px;
  height: calc(100dvh - 64px);
  background: rgba(232, 237, 228, .91);
  border-right: 1px solid #d9e0d3;
  padding: 18px 9px 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 4;
  overflow-y: auto;
}
@media (min-width: 700px) {
  .qg-sidebar { padding: 26px 16px; }
}
.qg-leaf { width: 66px; height: 42px; margin-bottom: 12px; opacity: .7; }
@media (min-width: 700px) {
  .qg-leaf { width: 110px; height: 70px; }
}
.qg-brand {
  font-size: 15px;
  line-height: 1.3;
  color: #53664b;
  letter-spacing: .08em;
  text-align: center;
  word-break: break-all;
}
@media (min-width: 700px) {
  .qg-brand { font-size: 24px; letter-spacing: .12em; }
}
.qg-brand-en {
  font-size: 7px;
  letter-spacing: .13em;
  color: #87927d;
  margin: 5px 0 18px;
}
@media (min-width: 700px) {
  .qg-brand-en { font-size: 9px; }
}
.qg-nav-caption {
  font-size: 8px;
  letter-spacing: .12em;
  color: #89917f;
  margin-bottom: 8px;
}
@media (min-width: 700px) {
  .qg-nav-caption { font-size: 9px; }
}
.qg-nav {
  position: relative;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
/* 苔绿指示条：3px 竖条，跟随激活分类平滑移动 */
.qg-indicator {
  position: absolute;
  left: 0;
  top: 0;
  width: 3px;
  height: 56px;
  border-radius: 8px;
  background: #718568;
  box-shadow: 0 0 12px rgba(113, 133, 104, .33);
  transform: translateY(0);
  transition: transform .22s cubic-bezier(.2, .75, .25, 1), height .22s;
  pointer-events: none;
}
.qg-nav-btn {
  width: 100%;
  min-height: 56px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: #73796e;
  font-size: 12px;
  line-height: 1.35;
  font-weight: 500;
  padding: 8px 3px 8px 8px;
  text-align: center;
  cursor: pointer;
  transition: color .2s, background .2s;
}
.qg-nav-btn.active {
  background: rgba(252, 251, 248, .79);
  color: #53664b;
  font-weight: 700;
}
.qg-nav-idx {
  display: block;
  font-size: 8px;
  letter-spacing: .06em;
  color: #9ba291;
  margin-top: 4px;
}
@media (min-width: 700px) {
  .qg-nav-btn { min-height: 48px; text-align: left; padding: 10px 10px 10px 18px; font-size: 13px; }
  .qg-nav-idx { font-size: 9px; }
  .qg-indicator { height: 48px; }
}
.qg-side-note {
  margin-top: auto;
  font-size: 9px;
  line-height: 1.7;
  color: #929989;
  text-align: center;
  writing-mode: vertical-rl;
  letter-spacing: .13em;
}
@media (min-width: 700px) {
  .qg-side-note { writing-mode: horizontal-tb; }
}

/* 右侧主栏 */
.qg-main {
  min-width: 0;
  padding: 0 12px 100px;
}
@media (min-width: 700px) {
  .qg-main { padding: 0 clamp(20px, 4vw, 40px) 110px; }
}
.qg-leaf-mark {
  position: absolute;
  right: 8px;
  top: 8px;
  width: 58px;
  opacity: .4;
  pointer-events: none;
}

/* 分类分区：滚动定位留出顶栏高度 */
.qg-section {
  padding: 14px 0 24px;
  scroll-margin-top: 76px;
}

/* 数量步进按钮（卡片与购物车 Sheet 共用）：44px 圆形，苔绿浅底，按压轻微缩放 */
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
.qg-step-btn:disabled:active { transform: none; }

/* ---------- 菜品详情：视差大图 + 简介/原料/过敏原/忌口（2.2 原型） ---------- */
/* 主图区：负边距顶满弹窗盒子（盒子 padding 1.5rem）；桌面圆角与盒子一致 */
.qg-detail-hero {
  position: relative;
  height: min(62vh, 480px);
  min-height: 330px;
  margin: -1.5rem -1.5rem 0;
  overflow: hidden;
  background: #dfe4d8;
}
@media (min-width: 700px) {
  .qg-detail-hero { border-radius: 20px 20px 0 0; }
}
.qg-detail-parallax {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background: #dfe4d8;
}
.qg-detail-parallax img {
  position: absolute;
  left: 0;
  top: -24%;
  display: block;
  width: 100%;
  height: 148%;
  object-fit: cover;
  object-position: center 52%;
  transform: translate3d(0, var(--qg-parallax-y, 0px), 0) scale(1.04);
  will-change: transform;
}
.qg-detail-parallax:after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, #17201508 35%, #17201522 100%);
}
.qg-detail-hero:after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, #1c241b08 45%, #1820169c 100%);
  pointer-events: none;
}
.qg-detail-hero-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e9deca, #b8aa8f);
  color: #252723;
  font-size: 14px;
  font-weight: 500;
}
.qg-detail-close {
  position: absolute;
  z-index: 3;
  top: 14px;
  right: 14px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid #E7E2D8;
  background: #fcfbf8e8;
  color: #252723;
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
}
/** 本桌订单长菜名最多两行（B1 P0-4，不依赖 Tailwind line-clamp 插件） */
.qg-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.qg-detail-hero-copy {
  position: absolute;
  z-index: 2;
  left: clamp(22px, 6vw, 72px);
  right: 22px;
  bottom: 34px;
  color: #fff;
}
.qg-detail-hero-copy .qg-detail-tag {
  display: inline-block;
  border: 1px solid #ffffff88;
  border-radius: 30px;
  padding: 7px 11px;
  font-size: 10px;
  letter-spacing: .12em;
  background: #26332444;
}
.qg-detail-hero-copy h2 {
  font: 500 clamp(32px, 7vw, 54px) "Songti SC", serif;
  margin: 14px 0 8px;
}
.qg-detail-hero-copy p { font-size: 12px; opacity: .86; margin: 0; }
/* 缩略图 */
.qg-detail-thumbs {
  display: flex;
  gap: 8px;
  margin: 12px 0 4px;
  overflow-x: auto;
  padding-bottom: 4px;
}
.qg-detail-thumb {
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  border-radius: 10px;
  overflow: hidden;
  border: 2px solid #E7E2D8;
  padding: 0;
  cursor: pointer;
  background: #F6F4EF;
  transition: border-color .2s;
}
.qg-detail-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.qg-detail-thumb-active { border-color: #B69A70; }
/* 简介：宋体，正文感 */
.qg-detail-intro {
  font: 500 18px/1.9 "Songti SC", serif;
  color: #45483e;
  margin: 26px 0;
}
.qg-detail-section { margin: 24px 0; }
.qg-detail-section h3 {
  font: 500 20px "Songti SC", serif;
  margin: 0 0 13px;
  display: flex;
  align-items: center;
  gap: 9px;
  color: #252723;
}
.qg-detail-section h3:before { content: ""; width: 18px; height: 1px; background: #718568; }
.qg-ingredient-list { display: flex; gap: 8px; flex-wrap: wrap; }
.qg-ingredient {
  background: #e9ede4;
  border: 1px solid #dce3d5;
  color: #596650;
  padding: 8px 12px;
  border-radius: 30px;
  font-size: 11px;
}
/** 过敏原 chip：暖褐底色，与原料 chip 区分，起提示作用 */
.qg-allergen {
  background: #f4eee5;
  border: 1px solid #e6d9c9;
  color: #805d3d;
}
/** 过敏原空态：只说“未提供”，绝不写成“无过敏原” */
.qg-detail-empty {
  font-size: 12px;
  line-height: 1.8;
  color: rgba(37, 39, 35, .55);
  margin: 0;
}
/** 饮食备注正文 */
.qg-detail-note {
  font-size: 13px;
  line-height: 1.8;
  color: #45483e;
  margin: 0;
}
.qg-detail-footnote { font-size: 10px; line-height: 1.7; color: #898477; margin-top: 18px; }

@media (prefers-reduced-motion: reduce) {
  .qg-indicator, .qg-step-btn { transition: none !important; }
  .qg-detail-parallax img { transform: scale(1.04) !important; }
}
</style>
