<script setup lang="ts">
import { computed, ref } from 'vue'
import EntryGrid from '@/components/biz/EntryGrid.vue'
import LoginSheet from '@/components/lqg/LoginSheet.vue'
import { EXTERNAL_FIELDS as embedFields, fieldLabel as embedLabel } from '@/pages/embed/layout'
import type { EntryKey } from '@/pages/index/entries'
import { ENTRY_TITLE, entryTarget } from '@/pages/index/entries'
import { EXTERNAL_FIELDS as organoidFields, fieldLabel as organoidLabel } from '@/pages/organoid/layout'
import { SEND_FIELDS, fieldLabel as sampleLabel } from '@/pages/sample/layout'
import { goPage } from '@/router/config'
import type { LoginIntent, PublicForm } from '@/router/guest'
import { PUBLIC_FORM_PAGE, PUBLIC_FORMS, publicForm } from '@/router/guest'
import { useUserStore } from '@/store/user'

definePage({ style: { navigationBarTitleText: '送检表单预览' } })

const store = useUserStore()
const kind = ref<PublicForm>()
const login = ref<LoginIntent>()

const previews = {
  sample: {
    fields: SEND_FIELDS.map(sampleLabel),
    guidance: '请准备来源单位、种属、供体姓名和组织类型。住院号及病理情况按实际信息填写。',
  },
  organoid: {
    fields: organoidFields.map(organoidLabel),
    guidance: '请准备来源单位、种属和类器官类型。填写代数时可用 P3 这样的格式。',
  },
  embed: {
    fields: embedFields.map(embedLabel),
    guidance: '送样时需关联本人已提交的样本，再填写样本类型和类器官来源类型。',
  },
}

const preview = computed(() => kind.value ? previews[kind.value] : undefined)
const title = computed(() => kind.value ? ENTRY_TITLE[kind.value] : '送检表单预览')

onLoad((options) => {
  kind.value = publicForm(options?.kind)
  uni.setNavigationBarTitle({ title: title.value })
})

function choosePreview(key: EntryKey) {
  const form = publicForm(key)
  if (form) goPage(`${PUBLIC_FORM_PAGE}?kind=${form}`)
}

async function startSubmission() {
  if (!kind.value) return
  if (!store.token) {
    login.value = kind.value
    return
  }

  try {
    const me = store.me ?? await store.loadMe()
    const target = entryTarget(me.identity, kind.value)
    if (target) goPage(target)
  }
  catch {
    if (store.token) uni.showToast({ title: '没能确认身份，请重试', icon: 'none' })
  }
}
</script>

<template>
  <view class="form-preview">
    <template v-if="preview">
      <view class="lqg-card form-preview__intro">
        <text class="form-preview__title">{{ title }}</text>
        <text>{{ preview.guidance }}</text>
      </view>

      <view class="lqg-gl">送检信息 · 空白表单</view>
      <view class="lqg-card form-preview__fields">
        <view v-for="label in preview.fields" :key="label" class="form-preview__field">
          <text>{{ label }}</text>
          <text class="form-preview__empty">—</text>
        </view>
      </view>

      <button class="form-preview__action" @click="startSubmission">开始送检</button>
      <text v-if="!store.token" class="form-preview__help">提交送检单需要登录，以便找回记录和查看处理结果。</text>
    </template>
    <EntryGrid v-else :entries="PUBLIC_FORMS" preview @pick="choosePreview" />
    <LoginSheet v-model="login" @signed-in="goPage" />
  </view>
</template>

<style lang="scss" scoped>
.form-preview {
  padding: var(--lqg-sp-5) var(--lqg-gutter) var(--lqg-sp-8);
}

.form-preview__intro {
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-3);
  margin-bottom: var(--lqg-sp-5);
  color: var(--lqg-ink-2);
  font-size: var(--lqg-fs-body);
  line-height: 1.6;
}

.form-preview__title {
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-ink);
}

.form-preview__field {
  display: flex;
  justify-content: space-between;
  padding: var(--lqg-sp-3) 0;
  border-bottom: 1px solid var(--lqg-line);
}

.form-preview__field:last-child {
  border-bottom: 0;
}

.form-preview__empty,
.form-preview__help {
  color: var(--lqg-ink-3);
}

.form-preview__action {
  margin-top: var(--lqg-sp-5);
  background: var(--lqg-primary);
  color: var(--lqg-card);
}

.form-preview__help {
  display: block;
  margin-top: var(--lqg-sp-3);
  font-size: var(--lqg-fs-sm);
}
</style>
