<script setup lang="ts">
import { ref } from 'vue'
import { fetchStaffGrantCandidate, grantInternalStaff } from '@/api/people'
import type { StaffGrantCandidate } from '@/api/people'

const emit = defineEmits<{ (e: 'granted'): void }>()
const expanded = ref(false)
const phone = ref('')
const candidate = ref<StaffGrantCandidate | null>(null)
const busy = ref(false)
const message = ref('')

function resetResult() {
  candidate.value = null
  message.value = ''
}

async function lookup() {
  if (busy.value) return
  resetResult()
  phone.value = String(phone.value).trim()
  if (!/^1[3-9][0-9]{9}$/.test(phone.value)) {
    message.value = '请填写正确的 11 位手机号'
    return
  }
  busy.value = true
  try {
    candidate.value = await fetchStaffGrantCandidate(phone.value)
  }
  catch (e) {
    message.value = e instanceof Error ? e.message : '查询失败，请重试'
  }
  finally {
    busy.value = false
  }
}

async function grant() {
  if (busy.value || !candidate.value) return
  const { userId, name } = candidate.value
  const targetPhone = phone.value
  busy.value = true
  message.value = ''
  try {
    const { confirm } = await uni.showModal({
      title: '确认设为内部人员',
      content: `${name || '未填写姓名'}（${targetPhone}）将获得内部人员的业务权限。请核对同事身份。`,
      confirmText: '确认授权',
    })
    if (!confirm) return
    await grantInternalStaff(userId, targetPhone)
    phone.value = ''
    resetResult()
    expanded.value = false
    uni.showToast({ title: '授权成功，请同事重新登录', icon: 'none' })
    emit('granted')
  }
  catch (e) {
    message.value = e instanceof Error ? e.message : '授权失败，请重试'
  }
  finally {
    busy.value = false
  }
}
</script>

<template>
  <view class="lqg-card grant">
    <button v-if="!expanded" class="grant__primary" @click="expanded = true">
      按手机号授权内部人员
    </button>
    <template v-else>
      <view class="grant__title">按手机号授权内部人员</view>
      <text class="grant__hint">请填写同事登录小程序时使用的手机号。</text>
      <input
        v-model="phone"
        class="grant__input"
        type="number"
        :maxlength="11"
        :disabled="busy"
        placeholder="请输入手机号"
        @input="resetResult"
      >
      <view v-if="candidate" class="grant__candidate">
        {{ candidate.name || '未填写姓名' }} · {{ phone }}
      </view>
      <text v-if="message" class="grant__error">{{ message }}</text>
      <view class="grant__actions">
        <button :disabled="busy" @click="expanded = false; resetResult()">取消</button>
        <button v-if="candidate" class="grant__primary" :disabled="busy" @click="grant">设为内部人员</button>
        <button v-else class="grant__primary" :disabled="busy" @click="lookup">查询账号</button>
      </view>
    </template>
  </view>
</template>

<style scoped lang="scss">
.grant { padding: 14px; margin-bottom: 14px; }
.grant__title { font-size: 16px; font-weight: 600; }
.grant__hint, .grant__candidate, .grant__error { display: block; margin-top: 10px; font-size: 14px; }
.grant__hint { color: var(--lqg-ink-3); }
.grant__error { color: var(--lqg-danger); }
.grant__input { margin-top: 10px; padding: 8px 12px; border: 1px solid var(--lqg-line); border-radius: 8px; }
.grant__actions { display: flex; gap: 12px; margin-top: 12px; }
.grant button { margin: 0; font-size: 14px; }
.grant__actions button { flex: 1; }
.grant__primary { color: var(--lqg-primary); background: var(--lqg-primary-soft); }
</style>
