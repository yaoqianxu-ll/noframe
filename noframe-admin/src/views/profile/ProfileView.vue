<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">个人资料</h1>
        <p class="page-desc">查看当前管理员账号信息，维护昵称、简介与登录密码。</p>
      </div>
    </div>

    <n-spin :show="loading">
      <n-card v-if="auth.user">
        <div class="profile-hero">
          <n-avatar
            v-if="auth.user.avatar"
            round
            :size="72"
            :src="auth.user.avatar"
          />
          <n-avatar
            v-else
            round
            :size="72"
            color="var(--a-primary)"
            class="avatar-fallback"
          >
            {{ initial }}
          </n-avatar>

          <div class="identity">
            <h2>{{ auth.user.nickname || auth.user.username || '管理员' }}</h2>
            <p class="account">
              {{ auth.user.username ? `@${auth.user.username}` : '未设置用户名' }}
              <span>·</span>
              {{ auth.user.email }}
            </p>
            <div class="roles">
              <n-tag v-for="role in auth.user.roles" :key="role" size="small" type="success" :bordered="false">
                {{ role }}
              </n-tag>
              <n-tag size="small" :type="auth.user.status === 1 ? 'success' : 'error'" :bordered="false">
                {{ auth.user.status === 1 ? '账号正常' : '账号已禁用' }}
              </n-tag>
            </div>
            <p class="meta">
              最后登录 {{ formatTime(auth.user.lastLoginTime) }}
              <span>·</span>
              加入于 {{ formatTime(auth.user.createTime) }}
            </p>
          </div>
        </div>

        <n-divider />

        <n-grid :cols="2" :x-gap="24" :y-gap="24" responsive="screen" item-responsive>
          <n-grid-item span="2 m:1">
            <n-card embedded size="small" title="基本资料">
              <n-form label-placement="top">
                <n-form-item label="昵称">
                  <n-input
                    v-model:value="profileForm.nickname"
                    maxlength="32"
                    show-count
                    placeholder="请输入昵称"
                  />
                </n-form-item>
                <n-form-item label="个人简介">
                  <n-input
                    v-model:value="profileForm.bio"
                    type="textarea"
                    maxlength="500"
                    show-count
                    :autosize="{ minRows: 3, maxRows: 6 }"
                    placeholder="介绍一下自己"
                  />
                </n-form-item>
                <n-button type="primary" :loading="savingProfile" @click="saveProfile">
                  保存资料
                </n-button>
              </n-form>
            </n-card>
          </n-grid-item>

          <n-grid-item span="2 m:1">
            <n-card embedded size="small" title="修改密码">
              <n-form label-placement="top">
                <n-form-item label="原密码">
                  <n-input
                    v-model:value="passwordForm.oldPassword"
                    type="password"
                    show-password-on="click"
                    placeholder="请输入当前密码"
                  />
                </n-form-item>
                <n-form-item label="新密码">
                  <n-input
                    v-model:value="passwordForm.newPassword"
                    type="password"
                    show-password-on="click"
                    maxlength="32"
                    placeholder="8-32 位新密码"
                  />
                </n-form-item>
                <n-form-item label="确认新密码">
                  <n-input
                    v-model:value="passwordForm.confirmPassword"
                    type="password"
                    show-password-on="click"
                    maxlength="32"
                    placeholder="再次输入新密码"
                  />
                </n-form-item>
                <n-button type="primary" :loading="savingPassword" @click="savePassword">
                  更新密码
                </n-button>
              </n-form>
            </n-card>
          </n-grid-item>
        </n-grid>

        <n-card embedded size="small" title="绑定邮箱" class="email-card">
          <p class="email-current">
            当前邮箱：<strong>{{ auth.user?.email || '—' }}</strong>
          </p>
          <n-form label-placement="top" class="email-form">
            <n-form-item label="新邮箱">
              <n-input
                v-model:value="emailForm.newEmail"
                placeholder="you@example.com"
                autocomplete="email"
                @keyup.enter="saveEmail"
              />
            </n-form-item>
            <n-form-item label="邮箱验证码">
              <div class="code-row">
                <n-input
                  v-model:value="emailForm.code"
                  placeholder="6 位验证码"
                  maxlength="6"
                  inputmode="numeric"
                  @keyup.enter="saveEmail"
                />
                <n-button
                  :disabled="countdown > 0"
                  :loading="sendingEmailCode"
                  @click="sendEmailCodeAction"
                >
                  {{ countdown > 0 ? `${countdown}s 后重发` : '发送验证码' }}
                </n-button>
              </div>
            </n-form-item>
            <n-button
              type="primary"
              :loading="savingEmail"
              :disabled="!emailForm.newEmail.trim() || !emailForm.code.trim()"
              @click="saveEmail"
            >
              保存邮箱
            </n-button>
          </n-form>
          <p class="email-hint">
            验证码会发送到新邮箱；修改后登录、通知与两步验证找回都使用新邮箱。生产环境请先确认邮件服务已配置。
          </p>
        </n-card>

        <n-card embedded size="small" title="两步验证" class="twofa-card">
          <div class="twofa-row">
            <div class="twofa-info">
              <div class="twofa-status">
                <n-tag size="small" :type="twoFactor.enabled ? 'success' : 'default'" :bordered="false">
                  {{ twoFactor.enabled ? '已启用' : '未启用' }}
                </n-tag>
                <span v-if="twoFactor.enabled" class="twofa-meta">
                  剩余 {{ twoFactor.recoveryCodesRemaining }} 个恢复码
                </span>
                <span v-if="twoFactor.enabled && twoFactor.recoveryCodesRemaining === 0" class="twofa-warning">
                  恢复码已用完
                </span>
              </div>
              <p>启用后登录后台需要输入身份验证器中的 6 位动态码，密码泄露时仍能保护管理端。</p>
              <p>
                恢复码可随时重新生成。若身份验证器和恢复码都丢失，可在登录页用绑定邮箱验证码重置，
                或由服务器管理员执行 <code>deploy/backup/reset-2fa.sh</code>。
              </p>
            </div>
            <n-button v-if="!twoFactor.enabled" type="primary" :loading="twoFactorLoading" @click="openSetup">
              启用
            </n-button>
            <div v-else class="twofa-actions">
              <n-button type="warning" ghost @click="openRegenerate">重新生成恢复码</n-button>
              <n-button type="error" ghost @click="openDisable">关闭</n-button>
            </div>
          </div>
        </n-card>

        <n-alert type="info" :bordered="false" class="avatar-tip">
          头像和登录用户名的修改请前往前台个人中心完成，头像提交后需管理员审核。
        </n-alert>
      </n-card>
    </n-spin>

    <n-modal v-model:show="setupVisible" preset="card" title="启用两步验证" style="width: 560px">
      <div class="twofa-setup">
        <p class="twofa-step">1. 使用 Google Authenticator、1Password、微软身份验证器等扫描二维码</p>
        <div class="qr-wrap">
          <div class="qr-frame">
            <n-qr-code :value="setupData.otpauthUri" :size="180" :padding="0" />
          </div>
        </div>
        <p class="twofa-step">
          无法扫码时手动输入密钥：<code>{{ setupData.secret }}</code>
        </p>
        <p class="twofa-step">2. 输入验证器当前显示的 6 位动态码</p>
        <n-input
          v-model:value="setupCode"
          placeholder="6 位动态码"
          maxlength="6"
          @keyup.enter="confirmEnable"
        />
      </div>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="setupVisible = false">取消</n-button>
          <n-button
            type="primary"
            :loading="twoFactorLoading"
            :disabled="setupCode.trim().length < 6"
            @click="confirmEnable"
          >
            确认启用
          </n-button>
        </div>
      </template>
    </n-modal>

    <n-modal v-model:show="recoveryVisible" preset="card" title="保存恢复码" style="width: 560px" :mask-closable="false">
      <n-alert type="warning" :bordered="false">
        以下恢复码只会显示这一次。每个恢复码可使用一次，请在丢失身份验证器时用它登录。
      </n-alert>
      <div class="recovery-grid">
        <code v-for="item in recoveryCodes" :key="item">{{ item }}</code>
      </div>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="copyRecoveryCodes">复制全部</n-button>
          <n-button type="primary" @click="recoveryVisible = false">我已保存</n-button>
        </div>
      </template>
    </n-modal>

    <n-modal v-model:show="regenVisible" preset="card" title="重新生成恢复码" style="width: 480px">
      <n-alert type="warning" :bordered="false">
        生成后旧恢复码立即失效，请把新恢复码保存到离线位置。
      </n-alert>
      <n-form label-placement="top" class="twofa-disable-form">
        <n-form-item label="当前密码">
          <n-input
            v-model:value="regenForm.password"
            type="password"
            show-password-on="click"
            placeholder="请输入当前密码"
          />
        </n-form-item>
        <n-form-item label="动态码 / 恢复码">
          <n-input v-model:value="regenForm.code" placeholder="000000 或恢复码" maxlength="32" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="regenVisible = false">取消</n-button>
          <n-button
            type="warning"
            :loading="twoFactorLoading"
            :disabled="!regenForm.password || !regenForm.code"
            @click="confirmRegenerate"
          >
            生成新的恢复码
          </n-button>
        </div>
      </template>
    </n-modal>

    <n-modal v-model:show="disableVisible" preset="card" title="关闭两步验证" style="width: 480px">
      <n-alert type="warning" :bordered="false">
        关闭后登录后台将只校验密码，请确认你已妥善保存账号信息。
      </n-alert>
      <n-form label-placement="top" class="twofa-disable-form">
        <n-form-item label="当前密码">
          <n-input
            v-model:value="disableForm.password"
            type="password"
            show-password-on="click"
            placeholder="请输入当前密码"
          />
        </n-form-item>
        <n-form-item label="动态码 / 恢复码">
          <n-input v-model:value="disableForm.code" placeholder="000000 或恢复码" maxlength="32" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="disableVisible = false">取消</n-button>
          <n-button
            type="error"
            :loading="twoFactorLoading"
            :disabled="!disableForm.password || !disableForm.code"
            @click="confirmDisable"
          >
            确认关闭
          </n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NAlert,
  NAvatar,
  NButton,
  NCard,
  NDivider,
  NForm,
  NFormItem,
  NGrid,
  NGridItem,
  NInput,
  NModal,
  NQrCode,
  NSpin,
  NTag,
  useMessage,
} from 'naive-ui'
import {
  changeEmail,
  changePassword,
  disableTwoFactor,
  enableTwoFactor,
  getTwoFactorStatus,
  regenerateRecoveryCodes,
  sendEmailCode,
  setupTwoFactor,
  updateProfile,
} from '@/api/auth'
import { useAdminAuthStore } from '@/stores/auth'

const auth = useAdminAuthStore()
const router = useRouter()
const message = useMessage()

const loading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = reactive({ nickname: '', bio: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const emailForm = reactive({ newEmail: '', code: '' })
const sendingEmailCode = ref(false)
const savingEmail = ref(false)
const countdown = ref(0)
let emailTimer: ReturnType<typeof setInterval> | undefined
const twoFactor = reactive({ enabled: false, recoveryCodesRemaining: 0 })
const twoFactorLoading = ref(false)
const setupVisible = ref(false)
const setupData = reactive({ secret: '', otpauthUri: '', issuer: '', account: '' })
const setupCode = ref('')
const recoveryVisible = ref(false)
const recoveryCodes = ref<string[]>([])
const disableVisible = ref(false)
const disableForm = reactive({ password: '', code: '' })
const regenVisible = ref(false)
const regenForm = reactive({ password: '', code: '' })

const initial = computed(() => {
  const name = auth.user?.nickname || auth.user?.username || auth.user?.email || '管'
  return name.slice(0, 1).toUpperCase()
})

function formatTime(value?: string | null) {
  if (!value) return '—'
  const date = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

function fillProfileForm() {
  profileForm.nickname = auth.user?.nickname || ''
  profileForm.bio = auth.user?.bio || ''
}

async function saveProfile() {
  const nickname = profileForm.nickname.trim()
  if (!nickname) {
    message.warning('昵称不能为空')
    return
  }
  savingProfile.value = true
  try {
    await updateProfile({ nickname, bio: profileForm.bio.trim() })
    await auth.fetchMe()
    fillProfileForm()
    message.success('个人资料已更新')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (!passwordForm.oldPassword) {
    message.warning('请输入原密码')
    return
  }
  if (passwordForm.newPassword.length < 8 || passwordForm.newPassword.length > 32) {
    message.warning('新密码长度需在 8 到 32 位之间')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    message.warning('两次输入的新密码不一致')
    return
  }
  if (passwordForm.newPassword === passwordForm.oldPassword) {
    message.warning('新密码不能与原密码相同')
    return
  }
  savingPassword.value = true
  try {
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    message.success('密码已更新')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingPassword.value = false
  }
}

async function loadTwoFactorStatus() {
  try {
    const status = await getTwoFactorStatus()
    twoFactor.enabled = status.enabled
    twoFactor.recoveryCodesRemaining = status.recoveryCodesRemaining
  } catch {
    // 状态加载失败不阻塞资料页
  }
}

async function openSetup() {
  twoFactorLoading.value = true
  try {
    const data = await setupTwoFactor()
    Object.assign(setupData, data)
    setupCode.value = ''
    setupVisible.value = true
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    twoFactorLoading.value = false
  }
}

async function confirmEnable() {
  if (setupCode.value.trim().length < 6) {
    message.warning('请输入 6 位动态码')
    return
  }
  twoFactorLoading.value = true
  try {
    const result = await enableTwoFactor(setupCode.value.trim())
    recoveryCodes.value = result.recoveryCodes
    setupVisible.value = false
    recoveryVisible.value = true
    twoFactor.enabled = true
    twoFactor.recoveryCodesRemaining = result.recoveryCodes.length
    await auth.fetchMe()
    message.success('两步验证已启用')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    twoFactorLoading.value = false
  }
}

function openDisable() {
  disableForm.password = ''
  disableForm.code = ''
  disableVisible.value = true
}

function openRegenerate() {
  regenForm.password = ''
  regenForm.code = ''
  regenVisible.value = true
}

async function confirmRegenerate() {
  if (!regenForm.password || !regenForm.code) return
  twoFactorLoading.value = true
  try {
    const result = await regenerateRecoveryCodes({
      password: regenForm.password,
      code: regenForm.code.trim(),
    })
    recoveryCodes.value = result.recoveryCodes
    regenVisible.value = false
    recoveryVisible.value = true
    twoFactor.recoveryCodesRemaining = result.recoveryCodes.length
    regenForm.password = ''
    regenForm.code = ''
    message.success('恢复码已重新生成')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    twoFactorLoading.value = false
  }
}

async function confirmDisable() {
  if (!disableForm.password || !disableForm.code) return
  twoFactorLoading.value = true
  try {
    await disableTwoFactor({ password: disableForm.password, code: disableForm.code.trim() })
    disableVisible.value = false
    disableForm.password = ''
    disableForm.code = ''
    twoFactor.enabled = false
    twoFactor.recoveryCodesRemaining = 0
    await auth.fetchMe()
    message.success('两步验证已关闭')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    twoFactorLoading.value = false
  }
}

async function copyRecoveryCodes() {
  try {
    await navigator.clipboard.writeText(recoveryCodes.value.join('\n'))
    message.success('恢复码已复制')
  } catch {
    message.warning('复制失败，请手动记录')
  }
}

async function sendEmailCodeAction() {
  const email = emailForm.newEmail.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    message.warning('请输入正确的新邮箱')
    return
  }
  if (email.toLowerCase() === (auth.user?.email || '').toLowerCase()) {
    message.warning('新邮箱不能与当前邮箱相同')
    return
  }
  sendingEmailCode.value = true
  try {
    await sendEmailCode(email, 'CHANGE')
    message.success('验证码已发送到新邮箱')
    countdown.value = 60
    if (emailTimer) clearInterval(emailTimer)
    emailTimer = setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0 && emailTimer) {
        clearInterval(emailTimer)
        emailTimer = undefined
      }
    }, 1000)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    sendingEmailCode.value = false
  }
}

async function saveEmail() {
  const newEmail = emailForm.newEmail.trim()
  const code = emailForm.code.trim()
  if (!newEmail || !code) return
  if (newEmail.toLowerCase() === (auth.user?.email || '').toLowerCase()) {
    message.warning('新邮箱不能与当前邮箱相同')
    return
  }
  savingEmail.value = true
  try {
    await changeEmail({ newEmail, code })
    await auth.fetchMe()
    emailForm.newEmail = ''
    emailForm.code = ''
    countdown.value = 0
    if (emailTimer) {
      clearInterval(emailTimer)
      emailTimer = undefined
    }
    message.success('绑定邮箱已更新')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingEmail.value = false
  }
}

onBeforeUnmount(() => {
  if (emailTimer) clearInterval(emailTimer)
})

onMounted(async () => {
  try {
    const user = await auth.fetchMe()
    if (!user) {
      message.error('登录状态已失效，请重新登录')
      await router.push('/login')
      return
    }
    fillProfileForm()
    await loadTwoFactorStatus()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.profile-hero {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 4px 0 8px;
}
.avatar-fallback {
  color: var(--a-bg);
  font-size: 24px;
  font-weight: 700;
}
.identity h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.account {
  margin: 6px 0 0;
  color: var(--a-muted);
  font-size: 13px;
}
.account span,
.meta span {
  margin: 0 6px;
  color: var(--a-muted-3);
}
.roles {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}
.meta {
  margin: 10px 0 0;
  color: var(--a-muted);
  font-size: 12px;
}
.email-card {
  margin-top: 24px;
}
.email-current {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--a-muted);
}
.email-current strong {
  color: var(--a-text);
}
.email-form {
  max-width: 420px;
}
.code-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
.code-row :deep(.n-input) {
  flex: 1;
}
.email-hint {
  margin: 12px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--a-muted-2);
}
.twofa-card {
  margin-top: 24px;
}
.twofa-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.twofa-status {
  display: flex;
  align-items: center;
  gap: 10px;
}
.twofa-meta {
  font-size: 12px;
  color: var(--a-muted-2);
}
.twofa-info p {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--a-muted);
}
.twofa-setup {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.twofa-step {
  margin: 0;
  font-size: 13px;
  color: var(--a-muted);
}
.twofa-step code {
  color: var(--a-text);
  word-break: break-all;
}
.qr-wrap {
  display: flex;
  justify-content: center;
  padding: 8px 0;
}
.qr-frame {
  display: inline-flex;
  padding: 12px;
  border-radius: 10px;
  background: #fff;
  line-height: 0;
}
.qr-frame :deep(.n-qr-code) {
  display: block;
}
.twofa-actions {
  display: flex;
  gap: 8px;
  flex: none;
}
.twofa-warning {
  font-size: 12px;
  color: var(--a-ember);
}
.twofa-info code {
  font-size: 11px;
  color: var(--a-text);
}
.recovery-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-top: 16px;
}
.recovery-grid code {
  padding: 8px 10px;
  border: 1px solid var(--a-border-soft);
  border-radius: 8px;
  background: var(--a-panel-2);
  font-size: 13px;
  letter-spacing: 0.08em;
  text-align: center;
}
.twofa-disable-form {
  margin-top: 16px;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.avatar-tip {
  margin-top: 24px;
}
</style>
