import { describe, expect, it } from 'vitest'
import { toEmbedFormValue } from '@/api/embed'
import { embedDroppedOnInvalid, embedProblem, embedVerifyBody } from './rules'

describe.each(['valid', 'invalid'] as const)('石蜡种属核验（%s）', (action) => {
  const before = toEmbedFormValue({ paraffinBlockNo: 'E01', species: '人', sampleSpecies: '人', recordedSpecies: null })
  const reason = '信息有误'
  const body = action === 'valid' ? { action, paraffinBlockNo: 'E01' } : { action, reason }

  it('默认种属留在样本上，手填修改随 fill 提交', () => {
    expect(embedVerifyBody(action, before, before, reason)).toEqual(body)
    const now = { ...before, species: ' 猪 ' }
    expect(embedVerifyBody(action, before, now, reason)).toEqual({ ...body, fill: { species: '猪' } })
  })

  it('清空手填值发送 null，判无效时只提示放弃实验室字段', () => {
    const recorded = { ...before, species: '猪' }
    const now = { ...before, species: '  ', remark: '实验室备注' }
    const fill = action === 'valid' ? { species: null, remark: '实验室备注' } : { species: null }
    expect(embedVerifyBody(action, recorded, now, reason)).toEqual({ ...body, fill })
    expect(embedDroppedOnInvalid(recorded, now)).toEqual(['备注'])
  })

  it('种属可留空，去空白后按 Unicode 字符数限制为 50 字', () => {
    const species = '𠮷'.repeat(50)
    expect(embedProblem(action, before, true, reason)).toBe('')
    expect(embedProblem(action, { ...before, species: ` ${species} ` }, true, reason)).toBe('')
    expect(embedProblem(action, { ...before, species: `${species}猪` }, true, reason)).toBe('种属不能超过 50 字')
  })
})

describe('判石蜡包埋记录有效时的石蜡块编号', () => {
  it.each([null, 'E01'])('原编号为 %j 时，留空或清空后提交 null', (originalBlockNo) => {
    const before = toEmbedFormValue({ paraffinBlockNo: originalBlockNo })
    const now = { ...before, paraffinBlockNo: originalBlockNo === null ? '' : '  ' }
    expect(embedProblem('valid', now, true)).toBe('')
    expect(embedVerifyBody('valid', before, now)).toEqual({ action: 'valid', paraffinBlockNo: null })
  })

  it('去空白后允许 64 个 Unicode 字符，第 65 个字会被拦截', () => {
    const before = toEmbedFormValue({ paraffinBlockNo: null })
    const blockNo = '𠮷'.repeat(64)
    const now = { ...before, paraffinBlockNo: ` ${blockNo} ` }
    expect(embedProblem('valid', now, true)).toBe('')
    expect(embedVerifyBody('valid', before, now)).toEqual({ action: 'valid', paraffinBlockNo: blockNo })
    expect(embedProblem('valid', { ...now, paraffinBlockNo: ` ${blockNo}甲 ` }, true)).toBe('石蜡块编号不能超过 64 字')
  })
})
