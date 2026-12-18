<template>
  <RouterView />
  <ToastHost />
  <CommandPalette />
</template>

<script setup lang="ts">
import { RouterView } from 'vue-router'
import ToastHost from '@/components/ui/ToastHost.vue'
import CommandPalette from '@/components/CommandPalette.vue'
</script>
