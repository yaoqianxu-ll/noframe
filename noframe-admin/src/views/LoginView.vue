<template>
  <div class="login-wrap">
    <div class="login-panel">
      <div class="login-brand">
        <span class="mark">N</span>
        <div>
          <h1>NOFRAME</h1>
          <p>ADMIN CONSOLE</p>
        </div>
      </div>
      <n-card class="login-card">
        <h2>管理后台</h2>
        <p class="hint">登录功能将在认证阶段接入。</p>
        <div class="placeholder-line" />
      </n-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { NCard } from 'naive-ui'
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at 20% 20%, rgba(200, 255, 46, 0.08), transparent 45%),
    radial-gradient(circle at 80% 80%, rgba(255, 92, 40, 0.06), transparent 45%),
    #0b0b0c;
}
.login-panel {
  width: 400px;
}
.login-brand {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 28px;
}
.mark {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  background: #c8ff2e;
  color: #0b0b0c;
  font-weight: 800;
  font-size: 22px;
  border-radius: 10px;
}
.login-brand h1 {
  margin: 0;
  font-size: 18px;
  letter-spacing: 0.18em;
}
.login-brand p {
  margin: 2px 0 0;
  font-size: 9px;
  letter-spacing: 0.3em;
  color: #8d8d93;
}
.login-card h2 {
  margin: 0 0 6px;
  font-size: 20px;
}
.hint {
  color: #8d8d93;
  font-size: 13px;
  margin: 0 0 20px;
}
.placeholder-line {
  height: 1px;
  background: linear-gradient(90deg, #c8ff2e, transparent);
}
</style>
