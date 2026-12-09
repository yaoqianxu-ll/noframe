<template>
  <main class="relative flex min-h-screen items-center justify-center">
    <div class="absolute right-6 top-6">
      <ThemeToggle />
    </div>
    <div class="text-center">
      <p class="eyebrow mb-4">404 / NOT FOUND</p>
      <h1 class="display-title text-7xl">404</h1>
      <p class="mt-6 text-fog">这里什么都没有，去别处看看吧。</p>
      <RouterLink to="/" class="mt-8 inline-block border border-paper/20 px-6 py-3 font-mono text-xs uppercase tracking-widest hover:border-acid hover:text-acid">
        返回首页
      </RouterLink>
    </div>
  </main>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import ThemeToggle from '@/components/ThemeToggle.vue'
</script>
