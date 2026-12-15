export const intakeKinds = [
  { value: 'tissue', label: '组织样本' },
  { value: 'organoid', label: '类器官' },
]

export function switchIntakeKind(path: string, leave: { dirty: { value: boolean }, release: () => void }) {
  const redirect = () => {
    leave.release()
    uni.redirectTo({ url: path + '?mode=new' })
  }
  if (leave.dirty.value) {
    uni.showModal({
      title: '切换样本类别',
      content: '切换后会打开另一类表单，当前未保存的内容将清除。',
      success: ({ confirm }) => {
        if (confirm)
          redirect()
      },
    })
    return
  }
  redirect()
}
