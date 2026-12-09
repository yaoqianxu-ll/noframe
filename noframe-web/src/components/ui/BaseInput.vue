<template>
  <input
    :value="modelValue"
    :class="cn(
      'h-12 w-full border border-paper/15 bg-paper/[0.03] px-4 font-sans text-sm text-paper placeholder:text-paper/30 outline-none transition-colors focus:border-acid focus:bg-paper/[0.05]',
      attrs.class as string,
    )"
    v-bind="{ ...attrs, class: undefined }"
    @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)"
  />
</template>

<script setup lang="ts">
import { useAttrs } from 'vue'
import { cn } from '@/lib/utils'

defineOptions({ inheritAttrs: false })
defineProps<{ modelValue?: string | number }>()
defineEmits<{ (e: 'update:modelValue', value: string): void }>()
const attrs = useAttrs()
</script>
