<template>
  <textarea
    :value="modelValue"
    :class="cn(
      'min-h-[120px] w-full resize-y border border-paper/15 bg-paper/[0.03] px-4 py-3 font-sans text-sm leading-relaxed text-paper placeholder:text-paper/30 outline-none transition-colors focus:border-acid focus:bg-paper/[0.05]',
      attrs.class as string,
    )"
    v-bind="{ ...attrs, class: undefined }"
    @input="$emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
  />
</template>

<script setup lang="ts">
import { useAttrs } from 'vue'
import { cn } from '@/lib/utils'

defineOptions({ inheritAttrs: false })
defineProps<{ modelValue?: string }>()
defineEmits<{ (e: 'update:modelValue', value: string): void }>()
const attrs = useAttrs()
</script>
