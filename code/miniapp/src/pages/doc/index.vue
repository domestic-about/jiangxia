<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { DocListRow } from '@/api/doc'
import { fetchExtDocList, fetchIntDocList } from '@/api/doc'
import DocGroupCard from '@/components/lqg/DocGroupCard.vue'
import { goPage } from '@/router/config'
import type { LoginIntent } from '@/router/guest'
import EmptyState from '@/components/lqg/EmptyState.vue'
import ErrorState from '@/components/lqg/ErrorState.vue'
import LoadingState from '@/components/lqg/LoadingState.vue'
import LoginSheet from '@/components/lqg/LoginSheet.vue'
import { DOC_SECTION_NAME, DOC_TAB_NAME } from '@/config/app'
import { groupDocs } from '@/pages/doc/group'
import { useUserStore } from '@/store/user'
import { normalizeIdentity } from '@/types/identity'
import type { SpeciesFilterOption } from '@/utils/species'
import { fetchSpeciesOptions, speciesFilterOptions } from '@/utils/species'

// 文档页签（UI:mp.doc.list / FLOW:F-DOC-02.step1 · 方案 A「按样本分组」）。
//
// 口径（票面 §0 最容易做反的四条）：
//   1. 组标题由**接口按身份给**（内部 = 内部编号 + 来源单位；外部 = 送检单号 + 掩码姓名）——
//      本页只渲染 `title` / `subtitle`，**不拼内部编号**（accept 2 的禁字 grep）。
//   2. 分组与排序全在 `groupDocs`（纯函数 + fixture 单测）：组内固定顺序、组间按组内最新完成时间倒序。
//   3. 「合并预览 / 合并下载」只在该组 ≥ 2 份时出现；每份一行右侧有「下载」——
//      本张按钮只上形态，点了提示「即将开放」（弹层与打开在 DOC-MP-002）。
//   4. 合作单位看到的同样是那几份，**前端不按身份再挑文档类型**；身份只决定打哪个清单接口
//      （内部 `/mp/int/doc/list`、外部 `/mp/ext/doc/list`）。
// ★ 页签名与板块名走配置（REQ-DOC-010 是 clarify，改名不发版）：页签在 pages.config.ts 里引
//   `DOC_TAB_NAME`（构建期），页面里用 `DOC_SECTION_NAME` 出板块标题，导航栏标题运行时也取配置。
definePage({
  style: {
    navigationBarTitleText: '质控文档',
  },
})

const store = useUserStore()
const login = ref<LoginIntent>()

const rows = ref<DocListRow[]>([])
const loading = ref(true)
const failed = ref(false)

watch(() => store.token, () => {
  rows.value = []
  loading.value = true
  failed.value = false
}, { flush: 'sync' })

/** 时间范围：全部 / 近一周 / 近一月 / 自定义（自定义给两个日期） */
type RangeKey = 'all' | 'week' | 'month' | 'custom'
const range = ref<RangeKey>('all')
const customBegin = ref('')
const customEnd = ref('')

/**
 * 文档类型：不限 / 三种已完成文档（merged 不是「一份文档」，不进筛选条）。
 *
 * ★ 筛选条上用**短名**（Kevin 2026-09-24 本机验收：「全部类型」那一行尽量别换行）——
 *   去掉「表」字，一眼仍能对上是哪份；卡片里、预览页顶上照旧是全称（`DOC_KIND_LABEL`）。
 *   ★ 评分表写全称「类器官质量评分」（飞书「小程序」第 14 行，2026-09-30）——这一行放不下时左右滑动。
 *   两组的第一项都叫「全部」，靠行首的「时间」「类型」小标签区分。
 */
const kind = ref('')
const KIND_FILTERS = [
  { value: '', label: '全部' },
  { value: 'sample_qc', label: '样本质控' },
  { value: 'organoid_qc', label: '类器官质控' },
  { value: 'organoid_score', label: '类器官质量评分' },
]
/**
 * 种属（CR-20261009-18 后续，甲方 2026-10-10：小程序里也要能按种属看质控文档）：**只给内部人员**这一行 ——
 * 中心要按种属归类看全部样本的文档；合作单位只看得到自己组的那几份，对外的文档清单也不带种属这个键。
 */
const species = ref('')
const speciesFilters = ref<SpeciesFilterOption[]>(speciesFilterOptions(null))
const RANGES: Array<{ value: RangeKey, label: string }> = [
  { value: 'all', label: '全部' },
  { value: 'week', label: '近一周' },
  { value: 'month', label: '近一月' },
  { value: 'custom', label: '自定义' },
]

const groups = computed(() => groupDocs(rows.value))

/** 已知身份决定使用哪条文档接口。 */
const identity = computed(() => normalizeIdentity(store.identity))

/** `yyyy-MM-dd`（拼给接口的完成时间范围；接口的止端按当天 23:59:59 收口） */
function dayText(offsetDays: number): string {
  const d = new Date()
  d.setDate(d.getDate() - offsetDays)
  const m = `${d.getMonth() + 1}`.padStart(2, '0')
  const day = `${d.getDate()}`.padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

/** 当前筛选 → 接口参数（全部 / 不限时不下发，别用空串把范围收没了） */
function rangeParams(): { publishedBegin?: string, publishedEnd?: string } {
  if (range.value === 'week') {
    return { publishedBegin: dayText(6) }
  }
  if (range.value === 'month') {
    return { publishedBegin: dayText(29) }
  }
  if (range.value === 'custom') {
    return {
      publishedBegin: customBegin.value || undefined,
      publishedEnd: customEnd.value || undefined,
    }
  }
  return {}
}

async function load() {
  const token = store.token
  if (!token || !identity.value) return
  loading.value = true
  failed.value = false
  try {
    const internal = identity.value === 'internal'
    const fetcher = internal ? fetchIntDocList : fetchExtDocList
    const res = await fetcher({
      docKind: kind.value || undefined,
      // 种属只发给内部清单（外部清单没有这个参数）
      species: internal ? (species.value || undefined) : undefined,
      pageSize: 100,
      ...rangeParams(),
    })
    if (store.token === token) rows.value = res.rows ?? []
  }
  catch {
    if (store.token === token) failed.value = true
  }
  finally {
    if (store.token === token) loading.value = false
  }
}

function pickRange(value: RangeKey) {
  range.value = value
  if (value === 'custom' && !customBegin.value) {
    customBegin.value = dayText(6)
    customEnd.value = dayText(0)
  }
  if (value === 'custom') {
    return // 自定义要等两个日期都选完再拉（不然会连着打两次请求）
  }
  load()
}

function pickSpecies(value: string) {
  if (species.value === value) {
    return
  }
  species.value = value
  load()
}

function pickKind(value: string) {
  if (kind.value === value) {
    return
  }
  kind.value = value
  load()
}

function pickCustom() {
  load()
}

async function refresh() {
  if (!store.token) {
    rows.value = []
    return
  }
  if (!store.me) {
    try {
      await store.loadMe()
    }
    catch {
      rows.value = []
      failed.value = true
      loading.value = false
      return
    }
  }
  if (!identity.value) {
    rows.value = []
    failed.value = true
    loading.value = false
    return
  }
  if (identity.value === 'internal') {
    fetchSpeciesOptions().then((list) => {
      speciesFilters.value = speciesFilterOptions(list)
    })
  }
  load()
}

onShow(() => {
  uni.setNavigationBarTitle({ title: DOC_TAB_NAME })
  refresh()
})

function onSignedIn(destination: string) {
  if (destination === '/pages/doc/index') refresh()
  else goPage(destination)
}
</script>

<template>
  <view class="doc">
    <view v-if="!store.token" class="lqg-card doc__guest">
      <text class="doc__guest-title">如何查看质控结果</text>
      <text>实验室完成质控后，结果将显示在对应样本下。登录后可查看获准访问的文档，并预览或下载。</text>
      <button class="doc__guest-button" @click="login = 'documents'">查看我的质控结果</button>
    </view>
    <template v-else>
      <!-- ★ 2026-09-30 甲方要求：小程序里也能编辑质控文档（只给内部人员）——入口在这里，
           下面每个样本卡片上也有「编辑」。外部人员看不到这张卡。 -->
      <view v-if="identity === 'internal'" class="lqg-card doc__edit" @click="goPage('/pages/qc/list')">
        <view class="doc__edit-main">
          <text class="doc__edit-t">填写 / 编辑质控文档</text>
          <text class="doc__edit-d">三份表都能填：文字、图片、附件、评分，保存后完成并同步</text>
        </view>
        <text class="doc__edit-arrow">›</text>
      </view>

      <!-- 顶部筛选（UI:mp.doc.list）：一张卡片两行 —— 行首小标签「时间」「类型」把两组分开；
           每一行都不换行，390 宽放不下就这一行自己横向滑动（Kevin 2026-09-24 本机验收） -->
      <view class="lqg-card doc__panel">
        <view class="doc__row">
          <text class="doc__label">时间</text>
          <scroll-view class="doc__scroll" scroll-x :show-scrollbar="false" enhanced>
            <view class="doc__chips">
              <text
                v-for="item in RANGES"
                :key="item.value"
                class="lqg-seg__item doc__chip"
                :class="{ 'lqg-seg__item--on': range === item.value }"
                @click="pickRange(item.value)"
              >{{ item.label }}</text>
            </view>
          </scroll-view>
        </view>

        <!-- 自定义：两个原生日期选择器（选完点「确定」才拉），挂在「时间」这一行下面 -->
        <view v-if="range === 'custom'" class="doc__custom">
          <picker mode="date" :value="customBegin" @change="(e: any) => { customBegin = e.detail.value }">
            <text class="doc__date">{{ customBegin || '开始日期' }}</text>
          </picker>
          <text class="doc__tilde">~</text>
          <picker mode="date" :value="customEnd" @change="(e: any) => { customEnd = e.detail.value }">
            <text class="doc__date">{{ customEnd || '结束日期' }}</text>
          </picker>
          <text class="doc__ok" @click="pickCustom">确定</text>
        </view>

        <view class="doc__row doc__row--line">
          <text class="doc__label">类型</text>
          <scroll-view class="doc__scroll" scroll-x :show-scrollbar="false" enhanced>
            <view class="doc__chips">
              <text
                v-for="item in KIND_FILTERS"
                :key="item.value || 'all'"
                class="lqg-seg__item doc__chip"
                :class="{ 'lqg-seg__item--on': kind === item.value }"
                @click="pickKind(item.value)"
              >{{ item.label }}</text>
            </view>
          </scroll-view>
        </view>

        <!-- 种属：只给内部人员（见 script 里的说明）；与上面两行同一个样子，放不下这一行自己左右滑 -->
        <view v-if="identity === 'internal'" class="doc__row doc__row--line">
          <text class="doc__label">种属</text>
          <scroll-view class="doc__scroll" scroll-x :show-scrollbar="false" enhanced>
            <view class="doc__chips">
              <text
                v-for="item in speciesFilters"
                :key="item.value || 'all'"
                class="lqg-seg__item doc__chip"
                :class="{ 'lqg-seg__item--on': species === item.value }"
                @click="pickSpecies(item.value)"
              >{{ item.value ? item.label : '全部' }}</text>
            </view>
          </scroll-view>
        </view>
      </view>

      <view class="lqg-gl">{{ DOC_SECTION_NAME }}</view>

      <LoadingState v-if="loading" />
      <ErrorState v-else-if="failed" text="没能加载文档清单" @retry="refresh" />
      <template v-else-if="groups.length">
        <DocGroupCard v-for="group in groups" :key="group.sampleId" :group="group" :editable="identity === 'internal'" />
      </template>
      <!-- 空状态：甲方口径逐字（UI:mp.doc.list / ticket §2） -->
      <EmptyState v-else state="empty" text="结果出具后会显示在这里" />
    </template>
    <LoginSheet v-model="login" @signed-in="onSignedIn" />
  </view>
</template>

<style lang="scss" scoped>
.doc__guest {
  margin: var(--lqg-sp-5) var(--lqg-gutter);
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-3);
  color: var(--lqg-ink-2);
  line-height: 1.6;
  font-size: var(--lqg-fs-body);
}

.doc__guest-title {
  color: var(--lqg-ink);
  font-weight: var(--lqg-fw-semibold);
}

.doc__guest-button {
  width: 100%;
  margin-top: var(--lqg-sp-3);
  background: var(--lqg-primary);
  color: var(--lqg-card);
}

.doc__edit {
  margin: 0 var(--lqg-gutter) var(--lqg-sp-5);
  display: flex;
  align-items: center;
  gap: var(--lqg-sp-4);
  background: var(--lqg-primary-soft);
}

.doc__edit-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-1);
}

.doc__edit-t {
  font-size: var(--lqg-fs-title);
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-primary);
}

.doc__edit-d {
  font-size: var(--lqg-fs-xs);
  color: var(--lqg-ink-2);
}

.doc__edit-arrow {
  flex: none;
  font-size: var(--lqg-fs-lg);
  color: var(--lqg-primary);
}

.doc {
  padding: var(--lqg-sp-4) 0 calc(var(--lqg-sp-7) + env(safe-area-inset-bottom));
}

/* 筛选卡片：两行各一组，行间一条分隔线（落地规范 §5.1 卡片 + §5.5 按钮组的块样式） */
.doc__panel {
  margin: 0 var(--lqg-gutter);
  padding: 0 var(--lqg-sp-5);
}

.doc__row {
  display: flex;
  align-items: center;
  gap: var(--lqg-sp-4);
  min-height: 50px;
}

.doc__row--line {
  border-top: 1px solid var(--lqg-line);
}

/* 行首小标签：弱一档的字，固定宽度，两行的按钮左边对齐 */
.doc__label {
  flex: none;
  width: 26px;
  font-size: var(--lqg-fs-sm);
  font-weight: var(--lqg-fw-medium);
  color: var(--lqg-ink-3);
}

/* 这一行放不下时自己横向滑动：scroll-view 自带 width: 100%，在 flex 行里交给 flex 分配宽度 */
.doc__scroll {
  flex: 1;
  width: auto;
  min-width: 0;
  white-space: nowrap;
}

.doc__chips {
  display: inline-flex;
  gap: var(--lqg-sp-2);
  padding: var(--lqg-sp-3) 0;
}

/* 块本身用 `.lqg-seg__item`（未选中浅底、选中青绿描边）；这里只压一档字号、不许折字 */
.doc__chip {
  flex: none;
  padding: 0 var(--lqg-sp-4);
  white-space: nowrap;
  font-size: var(--lqg-fs-body);
}

.doc__custom {
  display: flex;
  align-items: center;
  gap: var(--lqg-sp-4);
  margin: 0 0 var(--lqg-sp-4) 36px;
  padding: var(--lqg-sp-3) var(--lqg-sp-5);
  background: var(--lqg-inset);
  border-radius: var(--lqg-radius-field);
}

.doc__date {
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-ink);
}

.doc__tilde {
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-ink-3);
}

.doc__ok {
  margin-left: auto;
  padding: 2px var(--lqg-sp-5);
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-primary);
  background: var(--lqg-primary-soft);
  border-radius: var(--lqg-radius-seg);
}
</style>
