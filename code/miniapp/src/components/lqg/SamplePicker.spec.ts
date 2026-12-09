// @vitest-environment happy-dom

import { flushPromises, mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import { emptyEmbedForm, externalEmbedPayload, internalEmbedPatch, toEmbedFormValue } from '@/api/embed'
import SamplePicker from './SamplePicker.vue'

vi.mock('@/api/embed', async importOriginal => ({
  ...(await importOriginal<typeof import('@/api/embed')>()),
  fetchIntValidSamples: vi.fn().mockResolvedValue({ rows: [], total: 0 }),
}))
vi.mock('wot-design-uni/components/wd-popup/wd-popup.vue', () => ({
  default: { props: ['modelValue'], template: '<div v-if="modelValue"><slot /></div>' },
}))
vi.mock('wot-design-uni/components/wd-input/wd-input.vue', () => ({
  default: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">',
  },
}))

describe('手填包埋样本编号', () => {
  it('查不到有效样本时可以确认输入，外部和冻存的选择方式仍不提供手填', async () => {
    const picker = mount(SamplePicker, {
      props: { allowManual: true },
      global: { stubs: { 'scroll-view': true } },
    })
    picker.vm.open()
    await flushPromises()
    await picker.get('input').setValue(' hli37 ')
    await picker.get('.sp__manual').trigger('click')
    expect(picker.emitted('manual')).toEqual([['hli37']])
    expect(picker.emitted('pick')).toBeUndefined()

    await picker.setProps({ allowManual: false })
    picker.vm.open('hli37')
    await flushPromises()
    expect(picker.find('.sp__manual').exists()).toBe(false)
    picker.unmount()
  })

  it('回显手填编号并提交独立字段，外部提交体只带关联 ID', () => {
    const form = toEmbedFormValue({ sampleId: null, manualSampleNo: 'hli37' })
    expect(form.sampleLabel).toBe('hli37')
    expect(internalEmbedPatch('9', form)).toMatchObject({ id: '9', sampleId: null, manualSampleNo: 'hli37' })
    const linked = { ...emptyEmbedForm(), sampleId: '37' }
    expect(internalEmbedPatch('9', linked)).toMatchObject({ sampleId: '37', manualSampleNo: null })
    expect(externalEmbedPayload(linked)).not.toHaveProperty('manualSampleNo')
  })
})
