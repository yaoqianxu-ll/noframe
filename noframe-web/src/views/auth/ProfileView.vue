<template>
  <div class="min-h-screen bg-ink pb-24">
    <header class="border-b border-paper/10">
      <div class="container-nf flex items-center justify-between py-5">
        <RouterLink to="/" class="flex items-center gap-3">
          <img v-if="site.siteLogo" :src="site.siteLogo" alt="logo" class="profile-logo" />
          <img v-else src="/brand-mark.svg" alt="NOFRAME" class="profile-logo" />
          <span class="logo-text">
            <strong>{{ site.siteName || 'NOFRAME' }}</strong>
            <small>{{ site.siteSubtitle || 'PERSONAL DIGITAL LAB' }}</small>
          </span>
        </RouterLink>
        <div class="flex items-center gap-4">
          <ThemeToggle />
          <RouterLink to="/" class="font-mono text-[10px] uppercase tracking-[0.22em] text-paper/50 hover:text-acid">返回首页 ↗</RouterLink>
        </div>
      </div>
    </header>

    <main v-if="auth.user" class="container-nf pt-16">
      <p class="eyebrow mb-4">PROFILE / 个人中心</p>
      <div class="flex flex-col justify-between gap-8 border-b border-paper/10 pb-10 md:flex-row md:items-end">
        <div class="flex items-center gap-6">
          <div class="avatar-wrap">
            <button
              type="button"
              class="avatar-upload"
              :disabled="uploadingAvatar"
              title="点击更换头像（需管理员审核）"
              @click="pickAvatar"
            >
              <img v-if="auth.user.avatar" :src="auth.user.avatar" :alt="auth.user.nickname" />
              <span v-else>{{ auth.displayName.slice(0, 1).toUpperCase() }}</span>
              <span class="avatar-overlay">
                <Camera :size="18" />
                {{ uploadingAvatar ? '上传中…' : '更换头像' }}
              </span>
            </button>
            <input ref="avatarInput" type="file" accept="image/*" class="avatar-input" @change="onAvatarChange" />
          </div>
          <div>
            <h1 class="display-title text-5xl">{{ auth.user.nickname }}</h1>
            <p class="mt-2 text-sm text-fog">{{ auth.user.email }}</p>
            <p v-if="auth.user.username" class="mt-1 font-mono text-[11px] tracking-[0.14em] text-paper/40">@{{ auth.user.username }}</p>
            <p v-else class="mt-1 font-mono text-[11px] tracking-[0.14em] text-paper/40">未设置登录用户名</p>
            <div class="mt-3 flex gap-2">
              <span v-for="role in auth.user.roles" :key="role" class="border border-acid/30 px-2 py-1 font-mono text-[10px] uppercase tracking-widest text-acid">
                {{ role }}
              </span>
            </div>
            <p v-if="auth.user.avatarReviewStatus === 1" class="avatar-status pending">新头像审核中，通过后自动展示</p>
            <p v-else-if="auth.user.avatarReviewStatus === 2" class="avatar-status rejected">上次头像未通过审核，请重新上传</p>
            <p v-if="needsEmailBind" class="avatar-status pending">
              当前账号通过 QQ 登录创建，尚未绑定真实邮箱；请先在下方「修改邮箱」绑定常用邮箱，之后再设置登录密码。
            </p>
            <p v-if="avatarMessage && (avatarError || auth.user.avatarReviewStatus !== 1)" class="avatar-status" :class="avatarError ? 'rejected' : 'pending'">{{ avatarMessage }}</p>
          </div>
        </div>
        <div class="flex flex-wrap gap-3">
          <BaseButton variant="ghost" @click="favoritesOpen = true">我的收藏（{{ favorites.length }}）</BaseButton>
          <BaseButton variant="ghost" :loading="loggingOut === 'all'" :disabled="!!loggingOut" @click="handleLogoutAll">退出所有设备</BaseButton>
          <BaseButton variant="outline" :loading="loggingOut === 'one'" :disabled="!!loggingOut" @click="handleLogout">退出登录</BaseButton>
        </div>
      </div>

      <div class="mt-12 grid gap-10 lg:grid-cols-[1.1fr_0.9fr]">
        <section>
          <h2 class="mb-6 font-display text-2xl font-semibold">个人资料</h2>
          <form class="space-y-5" @submit.prevent="saveProfile">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">昵称</label>
              <BaseInput v-model="profileForm.nickname" maxlength="32" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">个人简介</label>
              <BaseTextarea v-model="profileForm.bio" maxlength="500" />
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" :loading="savingProfile">保存资料</BaseButton>
              <span v-if="profileMessage" class="text-xs" :class="profileError ? 'text-ember' : 'text-acid'">{{ profileMessage }}</span>
            </div>
          </form>

          <h2 class="mb-6 mt-14 font-display text-2xl font-semibold">修改用户名</h2>
          <form class="space-y-5" @submit.prevent="saveUsername">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新用户名</label>
              <BaseInput v-model="usernameForm.username" placeholder="用于登录，如 noframe_lab" maxlength="20" autocomplete="username" />
              <p class="mt-2 text-[11px] text-paper/35">4-20 位，字母开头，仅支持字母、数字和下划线</p>
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">邮箱验证码</label>
              <div class="flex gap-3">
                <BaseInput v-model="usernameForm.code" inputmode="numeric" maxlength="6" placeholder="6 位验证码" />
                <button
                  type="button"
                  class="h-12 shrink-0 whitespace-nowrap border border-paper/15 px-4 font-mono text-[10px] uppercase tracking-[0.16em] transition-colors hover:border-acid hover:text-acid disabled:opacity-40"
                  :disabled="usernameCountdown > 0"
                  @click="sendUsernameCode"
                >
                  {{ usernameCountdown > 0 ? `${usernameCountdown}s` : '获取验证码' }}
                </button>
              </div>
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingUsername">更新用户名</BaseButton>
              <span v-if="usernameMessage" class="text-xs" :class="usernameError ? 'text-ember' : 'text-acid'">{{ usernameMessage }}</span>
            </div>
          </form>

          <h2 class="mb-4 mt-14 font-display text-2xl font-semibold">
            {{ !hasPassword || passwordMode === 'code' ? '设置登录密码' : '修改密码' }}
          </h2>
          <p v-if="!hasPassword && !needsEmailBind" class="mb-5 max-w-xl text-xs leading-relaxed text-fog">
            当前账号通过第三方登录创建，尚未设置登录密码。验证绑定邮箱后即可设置密码，设置完成后可以使用邮箱 / 用户名 + 密码登录。
          </p>
          <p v-if="!hasPassword && needsEmailBind" class="mb-5 max-w-xl text-xs leading-relaxed text-fog">
            当前账号尚未绑定真实邮箱，请先在「修改邮箱」中绑定常用邮箱，之后再设置登录密码。
          </p>

          <form v-if="!needsEmailBind && (!hasPassword || passwordMode === 'code')" class="space-y-5" @submit.prevent="savePasswordByCode">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">邮箱验证码</label>
              <div class="flex gap-3">
                <BaseInput v-model="passwordCodeForm.code" inputmode="numeric" maxlength="6" placeholder="6 位验证码" />
                <button
                  type="button"
                  class="h-12 shrink-0 whitespace-nowrap border border-paper/15 px-4 font-mono text-[10px] uppercase tracking-[0.16em] transition-colors hover:border-acid hover:text-acid disabled:opacity-40"
                  :disabled="passwordCountdown > 0"
                  @click="sendPasswordCode"
                >
                  {{ passwordCountdown > 0 ? `${passwordCountdown}s` : '获取验证码' }}
                </button>
              </div>
              <p v-if="auth.user?.email" class="mt-2 text-[11px] text-paper/35">验证码将发送至绑定邮箱 {{ auth.user.email }}</p>
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新密码</label>
              <BaseInput v-model="passwordCodeForm.newPassword" type="password" placeholder="至少 8 位" autocomplete="new-password" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">确认新密码</label>
              <BaseInput v-model="passwordCodeForm.confirmPassword" type="password" autocomplete="new-password" />
            </div>
            <div class="flex flex-wrap items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingPassword">
                {{ hasPassword ? '更新密码' : '设置密码' }}
              </BaseButton>
              <button
                v-if="hasPassword"
                type="button"
                class="link-underline text-xs text-paper/45 hover:text-acid"
                @click="passwordMode = 'old'; passwordMessage = ''; passwordError = false"
              >
                使用原密码修改
              </button>
              <span v-if="passwordMessage" class="text-xs" :class="passwordError ? 'text-ember' : 'text-acid'">{{ passwordMessage }}</span>
            </div>
          </form>

          <form v-else-if="!needsEmailBind" class="space-y-5" @submit.prevent="savePassword">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">原密码</label>
              <BaseInput v-model="passwordForm.oldPassword" type="password" autocomplete="current-password" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新密码</label>
              <BaseInput v-model="passwordForm.newPassword" type="password" placeholder="至少 8 位" autocomplete="new-password" />
            </div>
            <div class="flex flex-wrap items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingPassword">更新密码</BaseButton>
              <button
                type="button"
                class="link-underline text-xs text-paper/45 hover:text-acid"
                @click="passwordMode = 'code'; passwordMessage = ''; passwordError = false"
              >
                没有原密码？用邮箱验证码设置
              </button>
              <span v-if="passwordMessage" class="text-xs" :class="passwordError ? 'text-ember' : 'text-acid'">{{ passwordMessage }}</span>
            </div>
          </form>

          <h2 class="mb-6 mt-14 font-display text-2xl font-semibold">修改邮箱</h2>
          <form class="space-y-5" @submit.prevent="saveEmail">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新邮箱</label>
              <BaseInput v-model="emailForm.newEmail" type="email" placeholder="new@example.com" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">验证码</label>
              <div class="flex gap-3">
                <BaseInput v-model="emailForm.code" inputmode="numeric" maxlength="6" placeholder="6 位验证码" />
                <button
                  type="button"
                  class="h-12 shrink-0 whitespace-nowrap border border-paper/15 px-4 font-mono text-[10px] uppercase tracking-[0.16em] transition-colors hover:border-acid hover:text-acid disabled:opacity-40"
                  :disabled="emailCountdown > 0"
                  @click="sendChangeEmailCode"
                >
                  {{ emailCountdown > 0 ? `${emailCountdown}s` : '获取验证码' }}
                </button>
              </div>
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingEmail">更新邮箱</BaseButton>
              <span v-if="emailMessage" class="text-xs" :class="emailError ? 'text-ember' : 'text-acid'">{{ emailMessage }}</span>
            </div>
          </form>
        </section>

        <section>
          <div class="mb-6 flex items-end justify-between gap-4">
            <h2 class="font-display text-2xl font-semibold">登录设备</h2>
            <span class="font-mono text-[10px] uppercase tracking-[0.2em] text-fog">{{ devices.length }} DEVICES</span>
          </div>
          <div v-if="devicesLoading" class="border border-paper/10 p-6 text-sm text-fog">加载中…</div>
          <div v-else-if="devices.length === 0" class="border border-paper/10 p-6 text-sm text-fog">暂无登录设备记录</div>
          <div v-else class="space-y-3">
            <div v-for="item in devices" :key="item.id" class="device-card" :class="{ current: item.current }">
              <div class="flex items-start justify-between gap-4">
                <div class="flex items-center gap-4">
                  <span class="device-icon">
                    <Smartphone v-if="isMobileDevice(item)" :size="20" />
                    <Monitor v-else :size="20" />
                  </span>
                  <div>
                    <p class="flex flex-wrap items-center gap-2 font-display text-base font-semibold">
                      {{ deviceLabel(item) }}
                      <span v-if="item.current" class="current-badge">当前设备</span>
                      <span v-else-if="!item.online" class="offline-badge">已退出</span>
                    </p>
                    <p class="mt-1 text-xs text-fog">
                      {{ deviceOsName(item) }} {{ deviceOsVersion(item) }}
                      <template v-if="item.browserName"> · {{ item.browserName }}</template>
                    </p>
                  </div>
                </div>
                <div class="shrink-0 text-right">
                  <p class="font-mono text-[10px] uppercase tracking-[0.14em]" :class="item.online ? 'text-acid' : 'text-paper/35'">
                    {{ remainingLabel(item) }}
                  </p>
                  <p class="mt-1 font-mono text-[9px] uppercase tracking-[0.14em] text-paper/30">{{ item.online ? 'ONLINE' : 'OFFLINE' }}</p>
                </div>
              </div>
              <div class="mt-4 flex flex-wrap gap-x-6 gap-y-2 border-t border-paper/10 pt-4 font-mono text-[11px] text-paper/40">
                <span>IP {{ item.ip || '—' }}</span>
                <span>登录于 {{ formatDate(item.loginTime) }}</span>
                <span v-if="!item.online && item.logoutTime">退出于 {{ formatDate(item.logoutTime) }}</span>
              </div>
            </div>
          </div>
          <p class="mt-4 text-[11px] text-paper/30">会话过期时间会随操作自动续期；已退出或已过期的设备保留在列表中供核对。</p>
        </section>

        <section class="mt-12">
          <h2 class="mb-6 font-display text-2xl font-semibold">订阅与推送</h2>
          <SubscriptionPanel />
        </section>
      </div>

      <section class="mt-16 border-t border-paper/10 pt-12">
        <div class="flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <h2 class="font-display text-2xl font-semibold">文章推送</h2>
            <p class="mt-2 max-w-2xl text-sm leading-relaxed text-fog">
              配置飞书或钉钉群机器人 Webhook。
            </p>
          </div>
          <span
            class="font-mono text-[10px] uppercase tracking-[0.2em]"
            :class="webhook?.enabled ? 'text-acid' : 'text-paper/35'"
          >
            {{ webhook?.enabled ? 'PUSH ON' : 'PUSH OFF' }}
          </span>
        </div>

        <form class="mt-8 max-w-3xl space-y-5" @submit.prevent="saveWebhook">
          <div class="grid gap-5 md:grid-cols-[200px_1fr]">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">机器人类型</label>
              <select v-model="webhookForm.type" class="webhook-select">
                <option value="FEISHU">飞书</option>
                <option value="DINGTALK">钉钉</option>
              </select>
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">Webhook 地址</label>
              <BaseInput
                v-model="webhookForm.url"
                type="url"
                maxlength="1000"
                placeholder="https://open.feishu.cn/open-apis/bot/v2/hook/..."
              />
            </div>
          </div>
          <div>
            <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">签名密钥（可选）</label>
            <BaseInput
              v-model="webhookForm.secret"
              type="password"
              autocomplete="new-password"
              maxlength="255"
              :placeholder="webhook?.secretSet ? '已设置，留空保持不变' : '机器人开启加签时填写'"
            />
            <p class="mt-2 text-[11px] leading-relaxed text-paper/35">
              飞书：群设置 → 群机器人 → 添加自定义机器人；钉钉：群设置 → 机器人 → 自定义。
              若启用了签名校验，请填写对应密钥；若使用关键词校验，建议将关键词设为 NOFRAME。
            </p>
          </div>
          <label class="flex cursor-pointer items-center gap-3 text-sm text-fog">
            <input v-model="webhookForm.enabled" type="checkbox" class="h-4 w-4 accent-acid" />
            启用新文章推送
          </label>
          <div class="flex flex-wrap items-center gap-4">
            <BaseButton type="submit" :loading="savingWebhook">保存配置</BaseButton>
            <BaseButton
              type="button"
              variant="outline"
              :loading="testingWebhook"
              :disabled="!webhook || !webhook.enabled"
              @click="testWebhook"
            >
              发送测试
            </BaseButton>
            <BaseButton v-if="webhook" type="button" variant="ghost" @click="removeWebhook">删除配置</BaseButton>
            <span v-if="webhookMessage" class="text-xs" :class="webhookError ? 'text-ember' : 'text-acid'">
              {{ webhookMessage }}
            </span>
          </div>
          <p v-if="webhook" class="font-mono text-[10px] uppercase tracking-[0.14em] text-paper/30">
            {{ webhook.enabled ? '已启用' : '已停用' }}
            <template v-if="webhook.lastPushTime"> · 最近推送 {{ formatDate(webhook.lastPushTime) }}</template>
            <template v-if="webhook.lastPushStatus != null">
              · {{ webhook.lastPushStatus === 1 ? '成功' : '失败' }}
            </template>
          </p>
        </form>
      </section>
    </main>

    <Teleport to="body">
      <Transition name="drawer">
        <div v-if="favoritesOpen" class="drawer-mask" @click.self="favoritesOpen = false">
          <aside class="drawer-panel text-paper" role="dialog" aria-label="我的收藏">
            <header class="drawer-head">
              <div>
                <p class="eyebrow">MY FAVORITES</p>
                <h2 class="mt-2 font-display text-3xl font-semibold">我的收藏</h2>
                <p class="mt-2 font-mono text-[10px] uppercase tracking-[0.18em] text-fog">{{ favorites.length }} ARTICLES</p>
              </div>
              <button type="button" class="drawer-close" aria-label="关闭收藏" @click="favoritesOpen = false">
                <X :size="18" />
              </button>
            </header>
            <div class="drawer-body">
              <div v-if="favoritesLoading" class="drawer-empty">加载中…</div>
              <div v-else-if="favorites.length === 0" class="drawer-empty">
                还没有收藏文章。阅读时点击「收藏」即可保存到这里。
              </div>
              <template v-else>
                <RouterLink
                  v-for="item in favorites"
                  :key="item.id"
                  :to="`/journal/${item.slug}`"
                  class="favorite-item group"
                  @click="favoritesOpen = false"
                >
                  <div>
                    <p class="font-mono text-[9px] uppercase tracking-[0.18em] text-fog">
                      {{ item.categoryName || 'JOURNAL' }} · {{ formatDate(item.publishTime || item.createTime) }}
                    </p>
                    <h3 class="mt-2 font-display text-lg font-semibold transition-colors group-hover:text-acid">{{ item.title }}</h3>
                  </div>
                  <ArrowUpRight :size="18" class="shrink-0 text-paper/30 transition-colors group-hover:text-acid" />
                </RouterLink>
              </template>
            </div>
          </aside>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.profile-logo {
  width: 36px;
  height: 36px;
  flex: none;
  border-radius: 10px;
  object-fit: contain;
  box-shadow:
    0 0 0 1px rgb(var(--paper-rgb) / 0.12),
    0 6px 18px rgb(0 0 0 / 0.28);
}
.logo-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  line-height: 1.1;
}
.logo-text strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.22em;
}
.logo-text small {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.avatar-wrap {
  flex: none;
}
.avatar-upload {
  position: relative;
  display: grid;
  place-items: center;
  width: 96px;
  height: 96px;
  overflow: hidden;
  border-radius: 999px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.1);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 36px;
  font-weight: 700;
  cursor: pointer;
}
.avatar-upload img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: rgb(var(--scrim-rgb) / 0.72);
  color: rgb(var(--scrim-text-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  opacity: 0;
  transition: opacity 0.2s;
}
.avatar-upload:hover .avatar-overlay,
.avatar-upload:disabled .avatar-overlay {
  opacity: 1;
}
.avatar-input {
  display: none;
}
.avatar-status {
  margin-top: 10px;
  font-size: 11px;
}
.avatar-status.pending {
  color: rgb(var(--acid-rgb));
}
.avatar-status.rejected {
  color: rgb(var(--ember-rgb));
}
.webhook-select {
  height: 48px;
  width: 100%;
  appearance: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  background: rgb(var(--ink-rgb));
  padding: 0 16px;
  color: rgb(var(--paper-rgb));
  font-family: 'Inter', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}
.webhook-select:focus {
  border-color: rgb(var(--acid-rgb));
}
.webhook-select option {
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
}
.device-icon {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  flex: none;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.08);
  color: rgb(var(--acid-rgb));
}
.device-card {
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding: 18px 20px;
}
.device-card.current {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.04);
}
.current-badge,
.offline-badge {
  padding: 2px 6px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  font-weight: 400;
  letter-spacing: 0.12em;
}
.offline-badge {
  border-color: rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb) / 0.4);
}
.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 90;
  background: rgb(var(--scrim-rgb) / 0.6);
  backdrop-filter: blur(4px);
}
.drawer-panel {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  display: flex;
  width: min(440px, 100vw);
  flex-direction: column;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--ink-rgb));
}
.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 32px 28px 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.drawer-close {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb) / 0.55);
  transition: border-color 0.2s, color 0.2s;
}
.drawer-close:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px 28px 32px;
}
.drawer-empty {
  padding: 32px 0;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.favorite-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  padding: 18px 0;
}
.drawer-enter-active,
.drawer-leave-active {
  transition: opacity 0.24s ease;
}
.drawer-enter-active .drawer-panel,
.drawer-leave-active .drawer-panel {
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.drawer-enter-from,
.drawer-leave-to {
  opacity: 0;
}
.drawer-enter-from .drawer-panel,
.drawer-leave-to .drawer-panel {
  transform: translateX(100%);
}
</style>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowUpRight, Camera, Monitor, Smartphone, X } from 'lucide-vue-next'
import ThemeToggle from '@/components/ThemeToggle.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseTextarea from '@/components/ui/BaseTextarea.vue'
import SubscriptionPanel from '@/components/SubscriptionPanel.vue'
import { changeEmail, changePassword, changeUsername, getMyDevices, sendEmailCode, setPassword, updateProfile, type LoginDeviceVO } from '@/api/auth'
import { uploadAvatar } from '@/api/avatar'
import { getMyFavorites } from '@/api/interaction'
import {
  deleteMyWebhook,
  getMyWebhook,
  saveMyWebhook,
  testMyWebhook,
  type UserWebhookVO,
  type WebhookType,
} from '@/api/webhook'
import type { ArticleVO } from '@/api/content'
import { useAuthStore } from '@/stores/auth'
import { useSiteStore } from '@/stores/site'
import { formatDate } from '@/lib/utils'

const auth = useAuthStore()
const site = useSiteStore()
const router = useRouter()

const profileForm = reactive({ nickname: auth.user?.nickname || '', bio: auth.user?.bio || '' })
const avatarInput = ref<HTMLInputElement | null>(null)
const uploadingAvatar = ref(false)
const avatarMessage = ref('')
const avatarError = ref(false)
const passwordForm = reactive({ oldPassword: '', newPassword: '' })
const passwordCodeForm = reactive({ code: '', newPassword: '', confirmPassword: '' })
const passwordMode = ref<'old' | 'code'>('old')
const passwordCountdown = ref(0)
let passwordTimer: ReturnType<typeof setInterval> | undefined
const hasPassword = computed(() => auth.user?.passwordSet !== false)
const needsEmailBind = computed(() => (auth.user?.email || '').endsWith('@qq-oauth.local'))
watch(() => auth.user?.passwordSet, (value) => {
  passwordMode.value = value === false ? 'code' : 'old'
}, { immediate: true })
const usernameForm = reactive({ username: auth.user?.username || '', code: '' })
const savingUsername = ref(false)
const usernameMessage = ref('')
const usernameError = ref(false)
const usernameCountdown = ref(0)
let usernameTimer: ReturnType<typeof setInterval> | undefined
const device = ref({ name: '当前设备', os: '识别中…', version: '—', isMobile: false })
type LoginDeviceItem = LoginDeviceVO & { expiresAt: number }
const devices = ref<LoginDeviceItem[]>([])
const devicesLoading = ref(true)
const deviceNow = ref(Date.now())
let devicesTimer: ReturnType<typeof setInterval> | undefined
const emailForm = reactive({ newEmail: '', code: '' })
const savingEmail = ref(false)
const emailMessage = ref('')
const emailError = ref(false)
const emailCountdown = ref(0)
let emailTimer: ReturnType<typeof setInterval> | undefined
const favorites = ref<ArticleVO[]>([])
const favoritesLoading = ref(true)
const favoritesOpen = ref(false)
const webhook = ref<UserWebhookVO | null>(null)
const webhookForm = reactive<{ type: WebhookType; url: string; secret: string; enabled: boolean }>({
  type: 'FEISHU',
  url: '',
  secret: '',
  enabled: true,
})
const savingWebhook = ref(false)
const testingWebhook = ref(false)
const webhookMessage = ref('')
const webhookError = ref(false)

watch(favoritesOpen, (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
})

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    favoritesOpen.value = false
  }
}
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileMessage = ref('')
const profileError = ref(false)
const passwordMessage = ref('')
const passwordError = ref(false)
const loggingOut = ref<'' | 'one' | 'all'>('')

onMounted(async () => {
  window.addEventListener('keydown', onKeydown)
  void site.ensureLoaded()
  void detectDevice()
  await auth.fetchMe()
  if (auth.user) {
    profileForm.nickname = auth.user.nickname
    profileForm.bio = auth.user.bio
    usernameForm.username = auth.user.username || ''
  }
  await loadDevices()
  void loadWebhook()
  devicesTimer = setInterval(() => {
    deviceNow.value = Date.now()
  }, 30000)
  try {
    const result = await getMyFavorites(1, 20)
    favorites.value = result.records
  } catch {
    favorites.value = []
  } finally {
    favoritesLoading.value = false
  }
})

function pickAvatar() {
  avatarInput.value?.click()
}

async function onAvatarChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    avatarError.value = true
    avatarMessage.value = '请选择图片文件'
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    avatarError.value = true
    avatarMessage.value = '头像不能超过 20MB'
    return
  }
  uploadingAvatar.value = true
  avatarMessage.value = ''
  try {
    await uploadAvatar(file)
    await auth.fetchMe()
    avatarError.value = false
    avatarMessage.value = '头像已提交，等待管理员审核'
  } catch (e) {
    avatarError.value = true
    avatarMessage.value = (e as Error).message
  } finally {
    uploadingAvatar.value = false
  }
}

async function saveProfile() {
  profileMessage.value = ''
  profileError.value = false
  savingProfile.value = true
  try {
    await updateProfile({ ...profileForm })
    await auth.fetchMe()
    profileMessage.value = '资料已更新'
  } catch (e) {
    profileError.value = true
    profileMessage.value = (e as Error).message
  } finally {
    savingProfile.value = false
  }
}

const usernamePattern = /^[a-zA-Z][a-zA-Z0-9_]{3,19}$/

async function sendUsernameCode() {
  usernameMessage.value = ''
  usernameError.value = false
  if (!auth.user?.email) {
    usernameError.value = true
    usernameMessage.value = '当前账号未绑定邮箱'
    return
  }
  try {
    await sendEmailCode(auth.user.email, 'USERNAME')
    usernameMessage.value = '验证码已发送至当前邮箱'
    usernameCountdown.value = 60
    usernameTimer = setInterval(() => {
      usernameCountdown.value -= 1
      if (usernameCountdown.value <= 0 && usernameTimer) clearInterval(usernameTimer)
    }, 1000)
  } catch (e) {
    usernameError.value = true
    usernameMessage.value = (e as Error).message
  }
}

async function saveUsername() {
  usernameMessage.value = ''
  usernameError.value = false
  const username = usernameForm.username.trim()
  if (!usernamePattern.test(username)) {
    usernameError.value = true
    usernameMessage.value = '用户名需以字母开头，长度 4-20 位，仅支持字母、数字和下划线'
    return
  }
  if (!usernameForm.code) {
    usernameError.value = true
    usernameMessage.value = '请输入邮箱验证码'
    return
  }
  savingUsername.value = true
  try {
    await changeUsername({ username, code: usernameForm.code })
    await auth.fetchMe()
    usernameForm.username = auth.user?.username || username
    usernameForm.code = ''
    usernameMessage.value = '用户名已更新'
  } catch (e) {
    usernameError.value = true
    usernameMessage.value = (e as Error).message
  } finally {
    savingUsername.value = false
  }
}

async function loadDevices() {
  devicesLoading.value = true
  try {
    const list = await getMyDevices()
    devices.value = list.map((item) => ({
      ...item,
      expiresAt: item.online && item.expiresInSeconds > 0 ? Date.now() + item.expiresInSeconds * 1000 : 0,
    }))
  } catch {
    devices.value = []
  } finally {
    devicesLoading.value = false
  }
}

function isMobileDevice(item: LoginDeviceVO) {
  if (item.current) return device.value.isMobile
  return /iPhone|iPad|iPod|Android/i.test(item.deviceType || '')
}

function deviceLabel(item: LoginDeviceVO) {
  if (item.current) return device.value.name
  return item.deviceType || '未知设备'
}

function deviceOsName(item: LoginDeviceVO) {
  if (item.current) return device.value.os
  return item.osName || '未知系统'
}

function deviceOsVersion(item: LoginDeviceVO) {
  if (item.current) return device.value.version
  return item.osVersion || '—'
}

function remainingLabel(item: LoginDeviceItem) {
  if (!item.online) return '已退出'
  if (!item.expiresAt || item.expiresAt <= deviceNow.value) return '已过期'
  const seconds = Math.floor((item.expiresAt - deviceNow.value) / 1000)
  const days = Math.floor(seconds / 86400)
  const hours = Math.floor((seconds % 86400) / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  if (days > 0) return `${days} 天 ${hours} 小时后过期`
  if (hours > 0) return `${hours} 小时 ${minutes} 分后过期`
  return `${Math.max(1, minutes)} 分钟后过期`
}

async function loadWebhook() {
  try {
    const data = await getMyWebhook()
    webhook.value = data
    if (data) {
      webhookForm.type = data.type
      webhookForm.url = data.url
      webhookForm.enabled = data.enabled
      webhookForm.secret = ''
    }
  } catch {
    // 保留当前展示，避免网络抖动清空已加载的配置
  }
}

async function saveWebhook() {
  webhookMessage.value = ''
  webhookError.value = false
  const url = webhookForm.url.trim()
  if (!url) {
    webhookError.value = true
    webhookMessage.value = '请填写 Webhook 地址'
    return
  }
  savingWebhook.value = true
  try {
    const saved = await saveMyWebhook({
      type: webhookForm.type,
      url,
      secret: webhookForm.secret.trim(),
      enabled: webhookForm.enabled,
    })
    webhook.value = saved
    webhookForm.url = saved.url
    webhookForm.secret = ''
    webhookMessage.value = '推送配置已保存'
  } catch (e) {
    webhookError.value = true
    webhookMessage.value = (e as Error).message
  } finally {
    savingWebhook.value = false
  }
}

async function testWebhook() {
  webhookMessage.value = ''
  webhookError.value = false
  testingWebhook.value = true
  try {
    await testMyWebhook()
    webhookMessage.value = '测试消息已发送，请查看群消息'
    await loadWebhook()
  } catch (e) {
    webhookError.value = true
    webhookMessage.value = (e as Error).message
  } finally {
    testingWebhook.value = false
  }
}

async function removeWebhook() {
  if (!window.confirm('删除后不再接收新文章推送，确定继续？')) return
  webhookMessage.value = ''
  webhookError.value = false
  try {
    await deleteMyWebhook()
    webhook.value = null
    webhookForm.type = 'FEISHU'
    webhookForm.url = ''
    webhookForm.secret = ''
    webhookForm.enabled = true
    webhookMessage.value = '推送配置已删除'
  } catch (e) {
    webhookError.value = true
    webhookMessage.value = (e as Error).message
  }
}

async function detectDevice() {
  const ua = navigator.userAgent
  const uaData = (navigator as Navigator & {
    userAgentData?: {
      platform?: string
      getHighEntropyValues?: (hints: string[]) => Promise<{ platformVersion?: string }>
    }
  }).userAgentData
  const platform = uaData?.platform || ''
  let platformVersion = ''
  if (uaData?.getHighEntropyValues) {
    try {
      const values = await uaData.getHighEntropyValues(['platformVersion'])
      platformVersion = values.platformVersion || ''
    } catch {
      platformVersion = ''
    }
  }
  const iosVersion = ua.match(/(?:iPhone|iPad|iPod).*?OS ([\d_]+)/)?.[1]?.replace(/_/g, '.') || ''
  const androidVersion = ua.match(/Android ([\d.]+)/)?.[1] || ''
  const macVersion = ua.match(/Mac OS X ([\d_]+)/)?.[1]?.replace(/_/g, '.') || ''
  const windowsNt = ua.match(/Windows NT ([\d.]+)/)?.[1] || ''

  if (/iPhone|iPad|iPod/.test(ua)) {
    device.value = {
      name: /iPad/.test(ua) ? 'iPad' : 'iPhone',
      os: 'iOS',
      version: iosVersion || '未知版本',
      isMobile: true,
    }
  } else if (/Android/.test(ua)) {
    device.value = { name: 'Android 设备', os: 'Android', version: androidVersion || '未知版本', isMobile: true }
  } else if (/Mac OS X/.test(ua) || platform === 'macOS') {
    device.value = { name: 'Mac', os: 'macOS', version: platformVersion || macVersion || '未知版本', isMobile: false }
  } else if (/Windows/.test(ua) || platform === 'Windows') {
    const version = windowsNt === '10.0' ? '10 / 11' : windowsNt
    device.value = { name: 'Windows PC', os: 'Windows', version: version || platformVersion || '未知版本', isMobile: false }
  } else if (/Linux/.test(ua) || platform === 'Linux') {
    device.value = { name: 'Linux 设备', os: 'Linux', version: platformVersion || '未知版本', isMobile: false }
  } else {
    device.value = {
      name: '当前设备',
      os: platform || '未知系统',
      version: platformVersion || '未知版本',
      isMobile: /Mobi/.test(ua),
    }
  }
}

async function sendPasswordCode() {
  passwordMessage.value = ''
  passwordError.value = false
  const email = auth.user?.email
  if (!email) {
    passwordError.value = true
    passwordMessage.value = '当前账号未绑定邮箱'
    return
  }
  try {
    await sendEmailCode(email, 'PASSWORD')
    passwordMessage.value = '验证码已发送至绑定邮箱'
    passwordCountdown.value = 60
    passwordTimer = setInterval(() => {
      passwordCountdown.value -= 1
      if (passwordCountdown.value <= 0 && passwordTimer) clearInterval(passwordTimer)
    }, 1000)
  } catch (e) {
    passwordError.value = true
    passwordMessage.value = (e as Error).message
  }
}

async function savePasswordByCode() {
  passwordMessage.value = ''
  passwordError.value = false
  const code = passwordCodeForm.code.trim()
  if (!/^\d{6}$/.test(code)) {
    passwordError.value = true
    passwordMessage.value = '请输入 6 位邮箱验证码'
    return
  }
  if (passwordCodeForm.newPassword.length < 8 || passwordCodeForm.newPassword.length > 32) {
    passwordError.value = true
    passwordMessage.value = '密码长度需在 8 到 32 位之间'
    return
  }
  if (passwordCodeForm.newPassword !== passwordCodeForm.confirmPassword) {
    passwordError.value = true
    passwordMessage.value = '两次输入的密码不一致'
    return
  }
  savingPassword.value = true
  try {
    await setPassword({ code, newPassword: passwordCodeForm.newPassword })
    await auth.fetchMe()
    passwordCodeForm.code = ''
    passwordCodeForm.newPassword = ''
    passwordCodeForm.confirmPassword = ''
    passwordMode.value = 'old'
    passwordMessage.value = '登录密码已设置，现在可以使用密码登录'
  } catch (e) {
    passwordError.value = true
    passwordMessage.value = (e as Error).message
  } finally {
    savingPassword.value = false
  }
}

async function savePassword() {
  passwordMessage.value = ''
  passwordError.value = false
  if (passwordForm.newPassword.length < 8 || passwordForm.newPassword.length > 32) {
    passwordError.value = true
    passwordMessage.value = '密码长度需在 8 到 32 位之间'
    return
  }
  savingPassword.value = true
  try {
    await changePassword({ ...passwordForm })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordMessage.value = '密码已更新'
  } catch (e) {
    passwordError.value = true
    passwordMessage.value = (e as Error).message
  } finally {
    savingPassword.value = false
  }
}

async function sendChangeEmailCode() {
  emailMessage.value = ''
  emailError.value = false
  if (!emailForm.newEmail) {
    emailError.value = true
    emailMessage.value = '请先输入新邮箱'
    return
  }
  try {
    await sendEmailCode(emailForm.newEmail, 'CHANGE')
    emailMessage.value = '验证码已发送，请查收新邮箱'
    emailCountdown.value = 60
    emailTimer = setInterval(() => {
      emailCountdown.value -= 1
      if (emailCountdown.value <= 0 && emailTimer) clearInterval(emailTimer)
    }, 1000)
  } catch (e) {
    emailError.value = true
    emailMessage.value = (e as Error).message
  }
}

async function saveEmail() {
  emailMessage.value = ''
  emailError.value = false
  if (!emailForm.newEmail || !emailForm.code) {
    emailError.value = true
    emailMessage.value = '请完整填写新邮箱与验证码'
    return
  }
  savingEmail.value = true
  try {
    await changeEmail({ ...emailForm })
    await auth.fetchMe()
    emailForm.newEmail = ''
    emailForm.code = ''
    emailMessage.value = '邮箱已更新'
  } catch (e) {
    emailError.value = true
    emailMessage.value = (e as Error).message
  } finally {
    savingEmail.value = false
  }
}

async function handleLogout() {
  if (loggingOut.value) return
  loggingOut.value = 'one'
  try {
    await auth.logout()
    await router.push('/')
  } finally {
    loggingOut.value = ''
  }
}

async function handleLogoutAll() {
  if (loggingOut.value) return
  loggingOut.value = 'all'
  try {
    await auth.logoutAll()
    await router.push('/')
  } finally {
    loggingOut.value = ''
  }
}

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = ''
  if (emailTimer) clearInterval(emailTimer)
  if (usernameTimer) clearInterval(usernameTimer)
  if (passwordTimer) clearInterval(passwordTimer)
  if (devicesTimer) clearInterval(devicesTimer)
})
</script>
