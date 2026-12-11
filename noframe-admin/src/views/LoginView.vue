<template>
  <div class="login-wrap">
    <div class="login-theme">
      <ThemeToggle />
    </div>
    <div class="login-grid">
      <div class="login-brand-panel">
        <div class="brand-top">
          <img src="/brand-mark.svg" alt="NOFRAME" class="mark" />
          <span class="brand-name">NOFRAME<span>ADMIN</span></span>
        </div>
        <div>
          <p class="eyebrow">CONTROL THE DIGITAL LAB</p>
          <h1>管理你的<br /><span>数字世界</span></h1>
          <p class="desc">内容、用户、站点配置与数据洞察，一处掌控。</p>
        </div>
        <p class="foot">NOFRAME CONSOLE · V1.0</p>
      </div>

      <div class="login-form-panel">
        <div class="form-box">
          <h2>登录管理后台</h2>
          <p class="sub">使用管理员账号密码继续</p>

          <n-form ref="formRef" :model="form" :rules="rules" @submit.prevent="submit">
            <n-form-item path="username" label="账号">
              <n-input v-model:value="form.username" placeholder="admin" size="large" @keydown.enter.prevent="submit" />
            </n-form-item>
            <n-form-item path="password" label="密码">
              <n-input v-model:value="form.password" type="password" show-password-on="click" placeholder="请输入密码" size="large" @keydown.enter.prevent="submit" />
            </n-form-item>
            <p v-if="error" class="error-text">{{ error }}</p>
            <n-button type="primary" block size="large" :loading="loading" attr-type="submit">
              进入控制台
            </n-button>
          </n-form>

          <p v-if="isLocal" class="tip local-tip">本地默认账号：admin / admin123</p>
          <p v-else class="tip">普通用户账号无法登录管理后台</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NForm, NFormItem, NInput, useMessage, type FormInst, type FormRules } from 'naive-ui'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { useAdminAuthStore } from '@/stores/auth'

const auth = useAdminAuthStore()
const router = useRouter()
const route = useRoute()
const message = useMessage()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const error = ref('')

const isLocal = ['localhost', '127.0.0.1'].includes(window.location.hostname)
const form = reactive({
  username: isLocal ? 'admin' : '',
  password: isLocal ? 'admin123' : '',
})
const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: ['input', 'blur'] }],
  password: [{ required: true, message: '请输入密码', trigger: ['input', 'blur'] }],
}

async function submit() {
  error.value = ''
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    await auth.login(form.username, form.password)
    message.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.push(redirect)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  position: relative;
  min-height: 100vh;
  background: var(--a-bg);
  display: grid;
  place-items: center;
  padding: 24px;
}
.login-theme {
  position: absolute;
  top: 22px;
  right: 24px;
  z-index: 10;
}
.login-grid {
  width: min(1080px, 100%);
  min-height: 620px;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  border: 1px solid var(--a-border);
  border-radius: 18px;
  overflow: hidden;
  background: var(--a-header);
}
.login-brand-panel {
  position: relative;
  padding: 48px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background:
    radial-gradient(circle at 15% 85%, rgb(var(--a-primary-rgb) / 0.14), transparent 45%),
    radial-gradient(circle at 90% 10%, rgb(var(--a-ember-rgb) / 0.1), transparent 40%),
    var(--a-header);
  border-right: 1px solid var(--a-border);
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 14px;
}
.mark {
  width: 42px;
  height: 42px;
  display: block;
  flex: none;
  border-radius: 10px;
  box-shadow:
    0 0 0 1px var(--a-border),
    0 6px 18px rgb(0 0 0 / 0.22);
}
.brand-name {
  display: flex;
  flex-direction: column;
  font-weight: 700;
  letter-spacing: 0.2em;
  font-size: 14px;
}
.brand-name span {
  font-size: 9px;
  color: var(--a-muted);
  letter-spacing: 0.35em;
}
.eyebrow {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  letter-spacing: 0.3em;
  color: var(--a-muted);
  margin: 0 0 18px;
}
.login-brand-panel h1 {
  margin: 0;
  font-size: clamp(40px, 4.5vw, 62px);
  line-height: 0.98;
  letter-spacing: -0.05em;
  font-weight: 650;
  color: var(--a-text);
}
.login-brand-panel h1 span {
  color: var(--a-primary);
}
.desc {
  color: var(--a-muted);
  font-size: 14px;
  margin-top: 24px;
  max-width: 320px;
  line-height: 1.8;
}
.foot {
  margin: 0;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.3em;
  color: var(--a-muted-3);
}
.login-form-panel {
  display: grid;
  place-items: center;
  padding: 48px 40px;
}
.form-box {
  width: min(360px, 100%);
}
.form-box h2 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 650;
  letter-spacing: -0.02em;
}
.sub {
  color: var(--a-muted);
  font-size: 13px;
  margin: 0 0 28px;
}
.error-text {
  color: var(--a-error);
  font-size: 13px;
  margin: 0 0 14px;
  padding-left: 10px;
  border-left: 2px solid var(--a-error);
}
.tip {
  margin: 22px 0 0;
  color: var(--a-muted-2);
  font-size: 11px;
  text-align: center;
}
.local-tip {
  color: var(--a-primary);
  font-family: 'JetBrains Mono', monospace;
  letter-spacing: 0.06em;
}
@media (max-width: 860px) {
  .login-grid {
    grid-template-columns: 1fr;
    min-height: auto;
  }
  .login-brand-panel {
    display: none;
  }
}
</style>
