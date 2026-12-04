<script setup lang="ts">
import { ref } from 'vue'
import LoginSheet from '@/components/lqg/LoginSheet.vue'
import { HOME_PAGE, finishTo } from '@/router/config'
import type { LoginIntent } from '@/router/guest'
import { loginIntent } from '@/router/guest'

// 兼容已保存的登录链接。业务页面直接在原页打开 LoginSheet。
definePage({ style: { navigationBarTitleText: '登录' } })

const intent = ref<LoginIntent>()

onLoad((options) => {
  intent.value = loginIntent(options?.intent) ?? 'home'
})

function browse() {
  uni.navigateBack({ fail: () => uni.reLaunch({ url: HOME_PAGE }) })
}
</script>

<template>
  <LoginSheet v-model="intent" @signed-in="finishTo" @dismiss="browse" />
</template>
