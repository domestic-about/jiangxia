<script setup lang="ts">
import { ref } from 'vue'
import { HOME_PAGE, finishTo } from '@/router/config'
import type { LoginIntent } from '@/router/guest'
import { loginDestination, loginIntent } from '@/router/guest'
import { APP_NAME } from '@/config/app'
import { LEGAL_OPERATOR } from '@/config/legal'
import { useUserStore } from '@/store/user'
// lqg-dev-login:start
import type { MockSeed } from '@/api/mock-seeds'
import { MOCK_PANEL, MOCK_SEEDS, mockCodes } from '@/api/mock-seeds'
// lqg-dev-login:end

definePage({
  style: {
    navigationBarTitleText: '登录',
  },
})

const store = useUserStore()
/** 实验室名称（UI:mp.login「实验室名称与一句话说明」，G23）= 协议里的运营方，同一个配置 */
const labName = LEGAL_OPERATOR
const agreed = ref(false)
const submitting = ref(false)

const intent = ref<LoginIntent>()
let active = true

onLoad((options) => {
  intent.value = loginIntent(options?.intent)
})
onUnload(() => { active = false })

function toast(title: string) {
  uni.showToast({ title, icon: 'none' })
}

function browse() {
  uni.navigateBack({ fail: () => uni.reLaunch({ url: HOME_PAGE }) })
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
  if (submitting.value) return
  submitting.value = true
  try {
    const me = await store.login({ xcxCode: xcxCode ?? await getWxCode(), phoneCode })
    if (active) finishTo(loginDestination(intent.value, me.identity))
  }
  catch (e) {
    if (active) toast(e instanceof Error ? e.message : '登录失败，请重试')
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
    toast('未授权手机号，可以返回继续浏览')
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
  uni.navigateTo({ url: '/pages/legal/agreement' })
}

function openPrivacy() {
  uni.navigateTo({ url: '/pages/legal/privacy' })
}
</script>

<template>
  <view class="login">
    <view class="login__hero">
      <view class="login__mark">类器官</view>
      <view class="login__head">
        <text class="login__title">{{ APP_NAME }}</text>
        <text class="login__lab">{{ labName }}</text>
      </view>
      <text class="login__slogan">手机号用于识别送检人、关联送检单和核验查看记录的权限。</text>
    </view>

    <view class="lqg-card login__card">
      <view class="login__agree" @click="agreed = !agreed">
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
        @getphonenumber="onGetPhoneNumber"
      >
        手机号快捷登录
      </button>

      <button v-else class="login__btn" @click="showAgreementTip">手机号快捷登录</button>
      <button class="login__browse" :disabled="submitting" @click="browse">返回浏览</button>
    </view>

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
</template>

<style lang="scss" scoped>
.login {
  min-height: 100vh;
  padding: var(--lqg-sp-8) var(--lqg-gutter) calc(var(--lqg-sp-8) + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
}

.login__hero {
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-4);
  padding: 24px 0 var(--lqg-sp-7);
}

.login__mark {
  width: 76px;
  height: 54px;
  border-radius: 16px;
  background: var(--lqg-primary-soft);
  color: var(--lqg-primary);
  font-size: 20px;
  font-weight: var(--lqg-fw-semibold);
  display: flex;
  align-items: center;
  justify-content: center;
}

.login__head {
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-2);
}

.login__title {
  font-size: 27px;
  font-weight: var(--lqg-fw-semibold);
  color: var(--lqg-ink);
}

.login__lab {
  font-size: var(--lqg-fs-base);
  font-weight: var(--lqg-fw-medium);
  color: var(--lqg-primary);
}

.login__slogan {
  font-size: var(--lqg-fs-body);
  line-height: 1.6;
  color: var(--lqg-ink-2);
}

.login__card {
  display: flex;
  flex-direction: column;
  gap: var(--lqg-sp-6);
}

.login__agree {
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
  margin-top: var(--lqg-sp-3);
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
