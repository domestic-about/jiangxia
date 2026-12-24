import { describe, expect, it } from 'vitest'
import {
  embedHistoryCode,
  embedLedgerFrozen,
  emptyEmbedForm,
  externalEmbedPayload,
  internalEmbedPatch,
  internalEmbedPayload,
  toEmbedFormValue,
} from './embed'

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

describe('石蜡块编号', () => {
  it.each([
    ['', null],
    ['  ', null],
    [' E01 ', 'E01'],
  ])('内部新增编号输入 %j 时，提交 %j', (paraffinBlockNo, expected) => {
    const form = { ...emptyEmbedForm(), sampleId: '17', paraffinBlockNo }
    expect(internalEmbedPayload(form)).toMatchObject({ paraffinBlockNo: expected })
  })

  it.each(['', '  '])('内部编辑将已有编号改为 %j 时，显式提交 null', (paraffinBlockNo) => {
    const form = toEmbedFormValue({ sampleId: '17', paraffinBlockNo: 'E01' })
    form.paraffinBlockNo = paraffinBlockNo
    expect(internalEmbedPatch('9', form)).toMatchObject({ id: '9', paraffinBlockNo: null })
  })

  it.each([
    [{ paraffinBlockNo: ' E01 ', internalNo: 'INT-17', submitNo: 'SUB-17' }, 'E01'],
    [{ paraffinBlockNo: null, internalNo: 'INT-17', submitNo: ' SUB-17 ' }, 'SUB-17'],
    [{ paraffinBlockNo: null, internalNo: ' INT-17 ' }, 'INT-17'],
    [{ paraffinBlockNo: null }, '—'],
  ] as const)('为有效记录 %j 提供台账和历史编号摘要', (fields, expected) => {
    const row = { id: '9', verifyStatus: 'valid', ...fields }
    expect(embedLedgerFrozen(row)).toBe(expected)
    expect(embedHistoryCode(row)).toBe(expected)
  })

  it.each([['pending', '待核验'], ['invalid', '无效']])('编号为空的 %s 记录仍在历史中显示状态', (verifyStatus, label) => {
    expect(embedHistoryCode({ paraffinBlockNo: null, submitNo: 'SUB-17', verifyStatus })).toBe(`SUB-17 · ${label}`)
  })
})
