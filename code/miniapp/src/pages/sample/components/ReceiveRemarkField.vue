<script setup lang="ts">
import WdTextarea from 'wot-design-uni/components/wd-textarea/wd-textarea.vue'
import FieldRow from '@/components/lqg/FieldRow.vue'

defineOptions({
  options: {
    virtualHost: true,
  },
})

defineProps<{
  label: string
  modelValue: string
  readonly?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()
</script>

<template>
  <FieldRow v-if="readonly" :label="label" :model-value="modelValue" control="textarea" readonly />
  <!-- 由提交校验对去首尾空白后的文本按码点计数，避免原生 maxlength 提前截断。 -->
  <view v-else class="fr">
    <WdTextarea
      :label="label"
      label-width="75px"
      custom-textarea-class="lqg-fr-ta"
      disable-default-padding
      :model-value="modelValue"
      placeholder="请填写"
      :maxlength="-1"
      auto-height
      no-border
      @update:model-value="(value: string) => emit('update:modelValue', value)"
    />
  </view>
</template>

<style lang="scss" scoped>
.fr {
  border-bottom-width: 1px;
  border-bottom-style: solid;
  border-bottom-color: #dfe6e7;
}

.fr:last-child {
  border-bottom-width: 0;
}
</style>
