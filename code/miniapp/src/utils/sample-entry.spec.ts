import { afterEach, describe, expect, it, vi } from 'vitest'
import { switchIntakeKind } from './sample-entry'

describe('新增时切换样本类别', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('表单未编辑时直接打开另一类新增表单', () => {
    const redirectTo = vi.fn()
    const release = vi.fn()
    vi.stubGlobal('uni', { redirectTo })
    switchIntakeKind('/pages/organoid/form', { dirty: { value: false }, release })
    expect(release).toHaveBeenCalledOnce()
    expect(redirectTo).toHaveBeenCalledWith({ url: '/pages/organoid/form?mode=new' })
  })

  it('有未保存内容时可取消切换', () => {
    const redirectTo = vi.fn()
    const release = vi.fn()
    let respond: (result: { confirm: boolean }) => void = () => {}
    vi.stubGlobal('uni', { redirectTo, showModal: ({ success }: { success: typeof respond }) => { respond = success } })
    switchIntakeKind('/pages/sample/form', { dirty: { value: true }, release })
    respond({ confirm: false })
    expect(release).not.toHaveBeenCalled()
    expect(redirectTo).not.toHaveBeenCalled()
    respond({ confirm: true })
    expect(release).toHaveBeenCalledOnce()
    expect(redirectTo).toHaveBeenCalledWith({ url: '/pages/sample/form?mode=new' })
  })
})
