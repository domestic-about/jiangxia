import type { Ref } from 'vue'
import { ref } from 'vue'

export const TOKEN_KEY = 'lqg_mp_token'
let currentToken: Ref<string> | undefined

export function getToken(): string {
  try {
    return uni.getStorageSync(TOKEN_KEY) || ''
  }
  catch {
    return ''
  }
}

export function setToken(token: string): void {
  uni.setStorageSync(TOKEN_KEY, token)
  if (currentToken) currentToken.value = token
}

export function clearToken(): void {
  if (currentToken) currentToken.value = ''
  try {
    uni.removeStorageSync(TOKEN_KEY)
  }
  catch {
    // 存储不可用时静默：清 token 不是关键路径
  }
}

export function sessionToken(): Ref<string> {
  return currentToken ??= ref(getToken())
}

export function hasToken(): boolean {
  return !!getToken()
}
