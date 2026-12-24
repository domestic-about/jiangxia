import { describe, expect, it } from 'vitest'
import { emptyEmbedForm, externalEmbedPayload, internalEmbedPatch, internalEmbedPayload, toEmbedFormValue } from './embed'

describe('石蜡包埋手填种属', () => {
  it('新增表单种属留空，编辑仅回填本记录的手填值', () => {
    expect(emptyEmbedForm().species).toBe('')
    const form = toEmbedFormValue({ species: '猪', recordedSpecies: '猪', sampleSpecies: '人' })
    expect(form.species).toBe('猪')
  })

  it.each([undefined, null])('手填种属为 %j 时保留空表单值', (recordedSpecies) => {
    const detail = recordedSpecies === undefined
      ? { species: '人' }
      : { species: '人', sampleSpecies: '人', recordedSpecies }
    expect(toEmbedFormValue(detail).species).toBe('')
  })

  it('内部新增、编辑和外部新增、改提均提交去空白后的手填种属', () => {
    const form = { ...emptyEmbedForm(), sampleId: '17', species: ' 猪 ', sampleType: ' 组织 ', remark: '备注' }
    expect(internalEmbedPayload(form)).toMatchObject({ species: '猪', remark: '备注' })
    expect(internalEmbedPatch('9', form)).toMatchObject({ id: '9', species: '猪' })
    expect(externalEmbedPayload(form)).toEqual({
      sampleId: '17',
      sampleType: '组织',
      organoidSourceType: '',
      species: '猪',
    })
  })

  it.each(['', '  '])('种属改为 %j 时，提交 null 恢复样本默认', (species) => {
    const form = toEmbedFormValue({ sampleId: '17', species: '猪', recordedSpecies: '猪', sampleSpecies: '人' })
    form.species = species
    expect(internalEmbedPayload(form).species).toBeNull()
    expect(internalEmbedPatch('9', form).species).toBeNull()
    expect(externalEmbedPayload(form).species).toBeNull()
  })
})
