<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import WdPopup from 'wot-design-uni/components/wd-popup/wd-popup.vue'
import type { LoginIntent } from '@/router/guest'
import { loginDestination } from '@/router/guest'
import { ME_TARGET } from '@/pages/index/entries'
import { goPage } from '@/router/config'
import { LEGAL_OPERATOR } from '@/config/legal'
import { useUserStore } from '@/store/user'
// lqg-dev-login:start
import type { MockSeed } from '@/api/mock-seeds'
import { MOCK_PANEL, MOCK_SEEDS, mockCodes } from '@/api/mock-seeds'
// lqg-dev-login:end

const props = defineProps<{ modelValue?: LoginIntent }>()
const emit = defineEmits<{
  (e: 'update:modelValue', value: undefined): void
  (e: 'signed-in', destination: string): void
  (e: 'dismiss'): void
}>()

const store = useUserStore()
const agreed = ref(false)
const submitting = ref(false)
let active = true

watch(() => props.modelValue, () => { agreed.value = false })
onBeforeUnmount(() => { active = false })

function toast(title: string) {
  uni.showToast({ title, icon: 'none' })
}

function dismiss() {
  if (submitting.value) return
  emit('update:modelValue', undefined)
  emit('dismiss')
}

function currentPage() {
  const pages = getCurrentPages()
  return pages[pages.length - 1]
}

/** 真实路径：wx.login 拿 code */
function getWxCode(): Promise<string> {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success: res => resolve(res.code),
      fail: () => reject(new Error('暂时无法登录，请重试')),
    })
  })
}

async function doLogin(phoneCode: string, xcxCode?: string) {
  const intent = props.modelValue
  if (!intent || submitting.value) return
  const origin = currentPage()
  submitting.value = true
  try {
    const me = await store.login({ xcxCode: xcxCode ?? await getWxCode(), phoneCode })
    if (!active || props.modelValue !== intent) return
    emit('update:modelValue', undefined)
    if (currentPage() === origin) emit('signed-in', loginDestination(intent, me.identity))
  }
  catch (e) {
    if (active && currentPage() === origin) toast(e instanceof Error ? e.message : '登录失败，请重试')
  }
  finally {
    submitting.value = false
  }
}

function showAgreementTip() {
  toast('请先阅读并勾选《用户协议》与《隐私政策》')
}

function onGetPhoneNumber(e: { detail?: { code?: string } }) {
  if (!agreed.value) {
    showAgreementTip()
    return
  }
  const code = e.detail?.code
  if (!code) {
    toast('未授权手机号，可以关闭弹框继续浏览')
    return
  }
  void doLogin(code)
}

// lqg-dev-login:start
const mockPanel = MOCK_PANEL
const mockSeeds = MOCK_SEEDS

function onMockLogin(seed: MockSeed) {
  if (!agreed.value) {
    showAgreementTip()
    return
  }
  const codes = mockCodes(seed)
  if (!codes) {
    return
  }
  void doLogin(codes.phoneCode, codes.xcxCode)
}
// lqg-dev-login:end

function openAgreement() {
  if (!submitting.value) goPage(ME_TARGET.agreement)
}

function openPrivacy() {
  if (!submitting.value) goPage(ME_TARGET.privacy)
}
</script>

<template>
  <wd-popup
    :model-value="Boolean(modelValue)"
    position="bottom"
    :z-index="1000"
    :close-on-click-modal="!submitting"
    custom-style="border-radius: var(--lqg-radius-sheet) var(--lqg-radius-sheet) 0 0"
    @close="dismiss"
  >
    <view v-if="modelValue" class="lqg-sheet login">
      <view class="lqg-sheet__head">
        <text class="login__title">登录</text>
        <button class="login__close" :disabled="submitting" @click="dismiss">关闭</button>
      </view>
      <text class="login__lab">{{ LEGAL_OPERATOR }}</text>
      <text class="login__slogan">手机号用于识别送检人、关联送检单和核验查看记录的权限。</text>

      <view class="login__agree" @click="!submitting && (agreed = !agreed)">
        <view class="login__box" :class="{ 'login__box--on': agreed }">
          <text v-if="agreed" class="login__tick">✓</text>
        </view>
        <view class="login__terms">
          <text class="login__term">我已阅读并同意</text>
          <text class="login__link" @click.stop="openAgreement">《用户协议》</text>
          <text class="login__term">与</text>
          <text class="login__link" @click.stop="openPrivacy">《隐私政策》</text>
        </view>
      </view>

      <button
        v-if="agreed"
        class="login__btn"
        open-type="getPhoneNumber"
        :disabled="submitting"
        :loading="submitting"
        @getphonenumber="onGetPhoneNumber"
      >
        手机号快捷登录
      </button>

      <button v-else class="login__btn" @click="showAgreementTip">手机号快捷登录</button>
      <button class="login__browse" :disabled="submitting" @click="dismiss">继续浏览</button>

      <!-- lqg-dev-login:start -->
      <view v-if="mockPanel" class="lqg-card login__mock">
        <text class="login__mock-t">{{ mockPanel.title }}</text>
        <text class="login__mock-d">{{ mockPanel.desc }}</text>
        <button
          v-for="item in mockSeeds"
          :key="item.key"
          class="login__mock-btn"
          @click="onMockLogin(item)"
        >
          {{ item.label }}
        </button>
      </view>
      <!-- lqg-dev-login:end -->
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.login {
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-3);
  max-height: 75vh;
  overflow-y: auto;
}

.login__title {
  font-size: var(--lqg-fs-title);
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-ink);
}

.login__lab {
  font-size: var(--lqg-fs-base);
  color: var(--lqg-primary);
}

.login__slogan {
  font-size: var(--lqg-fs-body);
  line-height: 1.6;
  color: var(--lqg-ink-2);
}

.login__close {
  margin: 0;
  padding: 0 var(--lqg-sp-3);
  background: transparent;
  color: var(--lqg-ink-2);
  font-size: var(--lqg-fs-body);
  line-height: 40px;
}

.login__close::after {
  border: none;
}

.login__agree {
  margin: var(--lqg-sp-3) 0;
  display: flex;
  align-items: flex-start;
  gap: var(--lqg-sp-3);
}

.login__box {
  width: 18px;
  height: 18px;
  flex: none;
  margin-top: 1px;
  border: 1px solid var(--lqg-line);
  border-radius: var(--lqg-radius-badge);
  display: flex;
  align-items: center;
  justify-content: center;
}

.login__box--on {
  background: var(--lqg-primary);
  border-color: var(--lqg-primary);
}

.login__tick {
  font-size: var(--lqg-fs-xs);
  color: var(--lqg-on-primary);
}

.login__terms {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px;
}

.login__term {
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-ink-2);
}

.login__link {
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-primary);
}

.login__btn {
  width: 100%;
  height: var(--lqg-btn-h);
  line-height: var(--lqg-btn-h);
  font-size: var(--lqg-fs-lg);
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-on-primary);
  background: var(--lqg-primary);
  border-radius: var(--lqg-radius-ctl);
  box-shadow: var(--lqg-shadow-brand);
}

.login__btn::after {
  border: none;
}

.login__browse {
  background: transparent;
  color: var(--lqg-primary);
  font-size: var(--lqg-fs-body);
}

.login__browse::after {
  border: none;
}

/* lqg-dev-login:start */
.login__mock {
  margin-top: var(--lqg-sp-7);
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-3);
}

.login__mock-t {
  font-size: var(--lqg-fs-body);
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-ink);
}

.login__mock-d {
  font-size: var(--lqg-fs-sm);
  color: var(--lqg-ink-3);
}

.login__mock-btn {
  height: 40px;
  line-height: 40px;
  font-size: var(--lqg-fs-base);
  color: var(--lqg-primary);
  background: var(--lqg-primary-soft);
  border-radius: var(--lqg-radius-seg);
}

.login__mock-btn::after {
  border: none;
}
/* lqg-dev-login:end */
</style>
