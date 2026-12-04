// @vitest-environment happy-dom

import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import LoginSheet from './LoginSheet.vue'

const { login, showToast } = vi.hoisted(() => ({ login: vi.fn(), showToast: vi.fn() }))

vi.mock('@/store/user', () => ({ useUserStore: () => ({ login }) }))
vi.mock('wot-design-uni/components/wd-popup/wd-popup.vue', () => ({
  default: {
    props: ['modelValue'],
    template: '<div v-if="modelValue"><slot /></div>',
  },
}))

describe('底部登录弹框', () => {
  beforeEach(() => {
    login.mockReset()
    showToast.mockReset()
    const home = { route: 'pages/index/index' }
    vi.stubGlobal('getCurrentPages', () => [home])
    vi.stubGlobal('uni', {
      showToast,
      login: ({ success }: { success: (response: { code: string }) => void }) => success({ code: 'wx-session' }),
    })
  })

  afterEach(() => vi.unstubAllGlobals())

  it('同意协议后才能授权，成功时关闭弹框并发出所选表单路径', async () => {
    login.mockResolvedValue({ identity: 'external' })
    const sheet = mount(LoginSheet, { props: { modelValue: 'embed' } })
    expect(sheet.get('.login__btn').attributes('open-type')).toBeUndefined()
    await sheet.get('.login__agree').trigger('click')
    const button = sheet.get('.login__btn')
    expect(button.attributes('open-type')).toBe('getPhoneNumber')

    button.element.dispatchEvent(new CustomEvent('getphonenumber', { detail: { code: 'phone-code' } }))
    await flushPromises()

    expect(login).toHaveBeenCalledWith({ xcxCode: 'wx-session', phoneCode: 'phone-code' })
    expect(sheet.emitted('update:modelValue')).toEqual([[undefined]])
    expect(sheet.emitted('signed-in')).toEqual([['/pages/embed/form?mode=new']])
    sheet.unmount()
  })

  it('拒绝授权后仍能关闭弹框，保留原页，也不发起登录', async () => {
    const sheet = mount(LoginSheet, { props: { modelValue: 'history' } })
    await sheet.get('.login__agree').trigger('click')
    sheet.get('.login__btn').element.dispatchEvent(new CustomEvent('getphonenumber', { detail: {} }))
    await sheet.get('.login__browse').trigger('click')

    expect(showToast).toHaveBeenCalledWith(expect.objectContaining({ title: '未授权手机号，可以关闭弹框继续浏览' }))
    expect(login).not.toHaveBeenCalled()
    expect(sheet.emitted('update:modelValue')).toEqual([[undefined]])
    expect(sheet.emitted('signed-in')).toBeUndefined()
    sheet.unmount()
  })
})
