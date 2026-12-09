<template>
  <button :class="classes" :disabled="disabled || loading" v-bind="$attrs">
    <span v-if="loading" class="mr-2 inline-block h-3.5 w-3.5 animate-spin rounded-full border-2 border-current border-t-transparent" />
    <slot />
  </button>
</template>

<script setup lang="ts">
import { computed, useAttrs } from 'vue'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '@/lib/utils'

defineOptions({ inheritAttrs: false })

const buttonVariants = cva(
  'inline-flex items-center justify-center whitespace-nowrap font-mono text-xs uppercase tracking-[0.18em] transition-all duration-300 disabled:pointer-events-none disabled:opacity-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-acid/60 focus-visible:ring-offset-2 focus-visible:ring-offset-ink',
  {
    variants: {
      variant: {
        acid: 'bg-acid text-ink hover:bg-paper',
        outline: 'border border-paper/25 text-paper hover:border-acid hover:text-acid',
        ghost: 'text-paper/70 hover:text-acid',
        ember: 'bg-ember text-paper hover:bg-paper hover:text-ink',
      },
      size: {
        sm: 'h-9 px-4',
        md: 'h-11 px-6',
        lg: 'h-14 px-8 text-sm',
      },
    },
    defaultVariants: {
      variant: 'acid',
      size: 'md',
    },
  },
)

const props = withDefaults(defineProps<{
  variant?: VariantProps<typeof buttonVariants>['variant']
  size?: VariantProps<typeof buttonVariants>['size']
  disabled?: boolean
  loading?: boolean
}>(), {
  variant: 'acid',
  size: 'md',
  disabled: false,
  loading: false,
})

const attrs = useAttrs()
const classes = computed(() => cn(buttonVariants({ variant: props.variant, size: props.size }), attrs.class as string))
</script>
