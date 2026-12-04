import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useUserStore } from '@/store/user'
import { setToken } from '@/utils/auth'
import { request } from '@/utils/request'
import { finishTo } from './config'
import { isPublicPage, loginDestination, loginIntent, publicForm } from './guest'

describe('访客路由', () => {
  it('允许浏览公开页，业务深链和内部表单不属于访客页面', () => {
    for (const path of ['/', 'pages/index/index', '/pages/doc/index', '/pages/me/index', '/pages/guide/form?kind=embed', '/pages/legal/privacy']) {
      expect(isPublicPage(path)).toBe(true)
    }
    for (const path of ['/pages/sample/form?mode=new', '/pages/doc/preview', '/pages/history/index', '/pages/cryo/form']) {
      expect(isPublicPage(path)).toBe(false)
    }
  })

  it('只接受已登记的公开表单和登录意图，并根据登录身份恢复目标', () => {
    expect(publicForm('cryo')).toBeUndefined()
    expect(loginIntent('/pages/me/people')).toBeUndefined()
    expect(loginDestination(loginIntent('embed'), 'external')).toBe('/pages/embed/form?mode=new')
    expect(loginDestination(loginIntent('history'), 'internal')).toBe('/pages/history/index')
    expect(loginDestination(loginIntent('documents'), 'external')).toBe('/pages/doc/index')
    expect(loginDestination(loginIntent('home'), 'external')).toBe('/pages/index/index')
    expect(loginDestination(loginIntent('sample'), null)).toBe('/pages/index/index')
  })
})

describe('访客和过期会话的请求', () => {
  const network = vi.fn()
  const reLaunch = vi.fn()
  const redirectTo = vi.fn()
  let storedToken = ''

  beforeEach(() => {
    network.mockReset()
    reLaunch.mockReset()
    redirectTo.mockReset()
    storedToken = ''
    vi.stubGlobal('uni', {
      getStorageSync: () => storedToken,
      setStorageSync: (_: string, value: string) => { storedToken = value },
      removeStorageSync: () => { storedToken = '' },
      request: network,
      reLaunch,
      redirectTo,
    })
    vi.stubGlobal('getCurrentPages', () => [{ route: 'pages/index/index' }])
    setActivePinia(createPinia())
  })

  afterEach(() => {
    useUserStore().clear()
    vi.unstubAllGlobals()
  })

  it('访客请求业务接口时不联网，也不替用户打开登录页', async () => {
    await expect(request({ url: '/mp/me' })).rejects.toThrow('请先登录')
    expect(network).not.toHaveBeenCalled()
    expect(reLaunch).not.toHaveBeenCalled()
  })

  it('访客可主动登录，取回身份并续接原送检表单', async () => {
    network
      .mockImplementationOnce((options) => {
        options.success({ statusCode: 200, data: { code: 200, data: { access_token: 'active-session' } } })
      })
      .mockImplementationOnce((options) => {
        options.success({ statusCode: 200, data: { code: 200, data: { identity: 'external' } } })
      })

    const me = await useUserStore().login({ xcxCode: 'login-code', phoneCode: 'phone-code' })
    finishTo(loginDestination(loginIntent('embed'), me.identity))

    expect(network.mock.calls[0][0].url).toMatch(/\/auth\/mp\/login$/)
    expect(network.mock.calls[0][0].header.Authorization).toBeUndefined()
    expect(network.mock.calls[1][0].url).toMatch(/\/mp\/me$/)
    expect(network.mock.calls[1][0].header.Authorization).toBe('Bearer active-session')
    expect(redirectTo).toHaveBeenCalledWith({ url: '/pages/embed/form?mode=new' })
  })

  it('首页遇到过期会话时清除账号身份并保留公开页', async () => {
    const store = useUserStore()
    setToken('old-session')
    network.mockImplementationOnce((options) => {
      options.success({ statusCode: 200, data: { code: 200, data: { identity: 'internal' } } })
    })
    await store.loadMe()
    expect(store.identity).toBe('internal')

    network.mockImplementationOnce((options) => {
      options.success({ statusCode: 200, data: { code: 401 } })
    })
    await expect(store.loadMe()).rejects.toThrow()
    expect(store.token).toBe('')
    expect(store.me).toBeNull()
    expect(reLaunch).not.toHaveBeenCalled()
  })

  it('私有页会话失效时回游客首页，旧请求不会清掉重新登录的会话', async () => {
    vi.stubGlobal('getCurrentPages', () => [{ route: 'pages/history/index' }])
    setToken('old-session')
    const first = request({ url: '/mp/me' })
    setToken('new-session')
    network.mock.calls[0][0].success({ statusCode: 401 })
    await expect(first).rejects.toThrow()
    expect(reLaunch).not.toHaveBeenCalled()
    expect(storedToken).toBe('new-session')

    const current = request({ url: '/mp/me' })
    network.mock.calls[1][0].success({ statusCode: 401 })
    await expect(current).rejects.toThrow()
    expect(reLaunch).toHaveBeenCalledWith({ url: '/pages/index/index' })
  })
})
