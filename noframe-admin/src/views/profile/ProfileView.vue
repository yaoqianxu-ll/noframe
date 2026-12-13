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

        <n-alert type="info" :bordered="false" class="avatar-tip">
          头像、邮箱和登录用户名的修改请前往前台个人中心完成，头像提交后需管理员审核。
        </n-alert>
      </n-card>
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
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
  NSpin,
  NTag,
  useMessage,
} from 'naive-ui'
import { changePassword, updateProfile } from '@/api/auth'
import { useAdminAuthStore } from '@/stores/auth'

const auth = useAdminAuthStore()
const router = useRouter()
const message = useMessage()

const loading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = reactive({ nickname: '', bio: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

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

onMounted(async () => {
  try {
    const user = await auth.fetchMe()
    if (!user) {
      message.error('登录状态已失效，请重新登录')
      await router.push('/login')
      return
    }
    fillProfileForm()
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
.avatar-tip {
  margin-top: 24px;
}
</style>
