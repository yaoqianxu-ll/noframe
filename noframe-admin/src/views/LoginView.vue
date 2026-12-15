<template>
  <div class="login-wrap">
    <div class="login-ambient" aria-hidden="true">
      <span class="ambient-orb ambient-orb--acid" />
      <span class="ambient-orb ambient-orb--ember" />
      <span class="ambient-grid" />
      <span class="ambient-grain" />
    </div>
    <div class="login-theme">
      <ThemeToggle />
    </div>
    <div class="login-grid">
      <div class="login-brand-panel">
        <div class="brand-orbit brand-orbit--one" aria-hidden="true" />
        <div class="brand-orbit brand-orbit--two" aria-hidden="true" />
        <div class="brand-halftone" aria-hidden="true" />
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
          <template v-if="step === 1">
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
          </template>

          <template v-else>
            <h2>两步验证</h2>
            <p class="sub">请输入身份验证器中的 6 位动态码，或使用一次性恢复码</p>

            <n-form @submit.prevent="submit2fa">
              <n-form-item label="动态码 / 恢复码">
                <n-input
                  v-model:value="totpCode"
                  placeholder="000000 或恢复码"
                  size="large"
                  maxlength="32"
                  autofocus
                  @keydown.enter.prevent="submit2fa"
                />
              </n-form-item>
              <p v-if="error" class="error-text">{{ error }}</p>
              <n-button type="primary" block size="large" :loading="loading" attr-type="submit">
                验证并登录
              </n-button>
              <n-button quaternary block size="large" class="back-button" :disabled="loading" @click="backToPassword">
                返回账号密码
              </n-button>
            </n-form>
            <n-divider>或</n-divider>
            <n-button
              quaternary
              block
              size="large"
              :loading="sendingRecovery"
              :disabled="loading || recovering"
              @click="sendRecovery"
            >
              用绑定邮箱验证码重置两步验证
            </n-button>
            <div v-if="recoverySent" class="recovery-box">
              <p class="tip">验证码已发送至 {{ maskedEmail }}</p>
              <n-input
                v-model:value="emailCode"
                placeholder="邮箱验证码"
                maxlength="6"
                @keyup.enter="submitRecovery"
              />
              <n-button
                type="warning"
                block
                class="recovery-submit"
                :loading="recovering"
                :disabled="!emailCode.trim()"
                @click="submitRecovery"
              >
                重置两步验证并登录
              </n-button>
            </div>
            <p class="tip">动态码每 30 秒刷新；恢复码使用后立即失效。</p>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NDivider, NForm, NFormItem, NInput, useMessage, type FormInst, type FormRules } from 'naive-ui'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { sendTwoFactorRecoveryCode } from '@/api/auth'
import { useAdminAuthStore } from '@/stores/auth'

const auth = useAdminAuthStore()
const router = useRouter()
const route = useRoute()
const message = useMessage()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const error = ref('')
const step = ref<1 | 2>(1)
const challengeToken = ref('')
const totpCode = ref('')
const recoverySent = ref(false)
const maskedEmail = ref('')
const emailCode = ref('')
const sendingRecovery = ref(false)
const recovering = ref(false)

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
    const result = await auth.login(form.username, form.password)
    if (result.require2fa) {
      challengeToken.value = result.challengeToken || ''
      step.value = 2
      error.value = ''
      return
    }
    await finishLogin()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

async function submit2fa() {
  error.value = ''
  if (!totpCode.value.trim()) {
    error.value = '请输入动态码或恢复码'
    return
  }
  loading.value = true
  try {
    await auth.verify2fa(challengeToken.value, totpCode.value.trim())
    await finishLogin()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

async function sendRecovery() {
  error.value = ''
  sendingRecovery.value = true
  try {
    const result = await sendTwoFactorRecoveryCode(challengeToken.value)
    maskedEmail.value = result.maskedEmail
    recoverySent.value = true
    message.success('验证码已发送，请查收邮箱')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    sendingRecovery.value = false
  }
}

async function submitRecovery() {
  error.value = ''
  if (!emailCode.value.trim()) {
    error.value = '请输入邮箱验证码'
    return
  }
  recovering.value = true
  try {
    await auth.recover2fa(challengeToken.value, emailCode.value.trim())
    await finishLogin()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    recovering.value = false
  }
}

function backToPassword() {
  step.value = 1
  totpCode.value = ''
  emailCode.value = ''
  recoverySent.value = false
  maskedEmail.value = ''
  error.value = ''
}

async function finishLogin() {
  message.success('登录成功')
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
  await router.push(redirect)
}
</script>

<style scoped>
.login-wrap {
  position: relative;
  overflow: hidden;
  min-height: 100vh;
  background: var(--a-bg);
  display: grid;
  place-items: center;
  padding: 24px;
}
.login-ambient {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}
.ambient-orb {
  position: absolute;
  border-radius: 999px;
  filter: blur(90px);
  opacity: 0.6;
}
.ambient-orb--acid {
  width: 46vw;
  height: 46vw;
  left: -14vw;
  bottom: -20vw;
  background: rgb(var(--a-primary-rgb) / 0.24);
  animation: admin-orb-drift 16s ease-in-out infinite alternate;
}
.ambient-orb--ember {
  width: 34vw;
  height: 34vw;
  right: -10vw;
  top: -18vw;
  background: rgb(var(--a-ember-rgb) / 0.2);
  animation: admin-orb-drift 21s ease-in-out infinite alternate-reverse;
}
.ambient-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgb(var(--a-text-rgb) / 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--a-text-rgb) / 0.05) 1px, transparent 1px);
  background-size: 64px 64px;
  mask-image: radial-gradient(ellipse 82% 74% at 50% 42%, black 4%, transparent 78%);
  -webkit-mask-image: radial-gradient(ellipse 82% 74% at 50% 42%, black 4%, transparent 78%);
}
.ambient-grain {
  position: absolute;
  inset: 0;
  opacity: 0.045;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}
[data-theme='light'] .ambient-orb {
  opacity: 0.8;
}
[data-theme='light'] .ambient-orb--acid {
  background: rgb(var(--a-primary-bright-rgb) / 0.2);
}
[data-theme='light'] .ambient-orb--ember {
  background: rgb(var(--a-ember-rgb) / 0.13);
}
[data-theme='light'] .ambient-grid {
  background-image:
    linear-gradient(rgb(var(--a-text-rgb) / 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--a-text-rgb) / 0.055) 1px, transparent 1px);
}
@keyframes admin-orb-drift {
  from {
    transform: translate3d(0, 0, 0) scale(1);
  }
  to {
    transform: translate3d(3vw, -2.4vw, 0) scale(1.08);
  }
}
.login-theme {
  position: absolute;
  top: 22px;
  right: 24px;
  z-index: 10;
}
.login-grid {
  position: relative;
  z-index: 1;
  width: min(1080px, 100%);
  min-height: clamp(540px, 80vh, 620px);
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  border: 1px solid var(--a-border);
  border-radius: 18px;
  overflow: hidden;
  background: var(--a-header);
}
[data-theme='light'] .login-grid {
  border-color: #e3dccd;
  box-shadow:
    0 40px 90px -52px rgb(52 43 24 / 0.5),
    0 1px 0 rgb(255 255 255 / 0.7) inset;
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
  overflow: hidden;
}
[data-theme='light'] .login-brand-panel {
  background:
    radial-gradient(circle at 14% 86%, rgb(var(--a-primary-bright-rgb) / 0.34), transparent 46%),
    radial-gradient(circle at 92% 6%, rgb(var(--a-ember-rgb) / 0.2), transparent 44%),
    linear-gradient(160deg, #fdfaf2, #f2ede1);
}
.brand-orbit {
  position: absolute;
  border-radius: 999px;
  pointer-events: none;
}
.brand-orbit--one {
  width: 74%;
  aspect-ratio: 1;
  right: -24%;
  top: 12%;
  border: 1px dashed rgb(var(--a-primary-bright-rgb) / 0.4);
  animation: admin-ring-spin 58s linear infinite;
}
.brand-orbit--one::after {
  content: '';
  position: absolute;
  top: -4px;
  left: 50%;
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: rgb(var(--a-primary-bright-rgb));
  box-shadow: 0 0 16px rgb(var(--a-primary-bright-rgb) / 0.85);
  transform: translateX(-50%);
}
.brand-orbit--two {
  width: 46%;
  aspect-ratio: 1;
  left: -16%;
  bottom: -10%;
  border: 1px solid rgb(var(--a-ember-rgb) / 0.22);
  animation: admin-ring-spin 76s linear infinite reverse;
}
.brand-halftone {
  position: absolute;
  left: -10%;
  bottom: -14%;
  width: 58%;
  aspect-ratio: 1;
  background-image: radial-gradient(rgb(var(--a-text-rgb) / 0.14) 1.1px, transparent 1.1px);
  background-size: 10px 10px;
  mask-image: radial-gradient(circle at 36% 64%, black 0%, rgb(0 0 0 / 0.45) 38%, transparent 68%);
  -webkit-mask-image: radial-gradient(circle at 36% 64%, black 0%, rgb(0 0 0 / 0.45) 38%, transparent 68%);
  opacity: 0.65;
  pointer-events: none;
}
@keyframes admin-ring-spin {
  to {
    transform: rotate(360deg);
  }
}
.login-brand-panel > *:not(.brand-orbit):not(.brand-halftone) {
  position: relative;
  z-index: 1;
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
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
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
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.3em;
  color: var(--a-muted-3);
}
.back-button {
  margin-top: 8px;
}
.recovery-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}
.recovery-submit {
  margin-top: 4px;
}
.login-form-panel {
  position: relative;
  display: grid;
  place-items: center;
  padding: 48px 40px;
}
[data-theme='light'] .login-form-panel {
  background:
    radial-gradient(circle at 88% 6%, rgb(var(--a-primary-rgb) / 0.07), transparent 44%),
    var(--a-header);
}
.form-box {
  width: min(360px, 100%);
}
[data-theme='light'] .form-box {
  padding: 30px;
  border: 1px solid var(--a-border-soft);
  border-radius: 14px;
  background: rgb(255 253 248 / 0.72);
  box-shadow: 0 24px 54px -42px rgb(52 43 24 / 0.45);
}
[data-theme='light'] .login-brand-panel h1 {
  text-shadow: 0.035em 0.045em 0 rgb(var(--a-primary-bright-rgb) / 0.22);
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
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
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
  .login-form-panel {
    padding: 32px 18px;
  }
  [data-theme='light'] .form-box {
    padding: 24px 18px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .ambient-orb,
  .brand-orbit {
    animation: none;
  }
}
</style>
