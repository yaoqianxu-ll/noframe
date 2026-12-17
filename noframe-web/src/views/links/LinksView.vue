<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">FRIENDS / LINKS / CONNECTION</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,140px)]">
          LINKS<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>这里是我的朋友们与常去的站点。想交换友链的话，在下方提交申请，通过后会出现在这面墙上。</p>
          <span class="count">{{ links.length }} LINKS</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf links-body">
      <div v-if="loading && links.length === 0" class="state-text">友链加载中…</div>
      <div v-else-if="links.length" class="link-grid">
        <a
          v-for="link in links"
          :key="link.id"
          :href="link.url"
          target="_blank"
          rel="noopener"
          class="link-card"
        >
          <div class="link-avatar">
            <img v-if="link.avatar" :src="link.avatar" :alt="link.name" loading="lazy" />
            <span v-else>{{ (link.name || '#').slice(0, 1).toUpperCase() }}</span>
          </div>
          <div class="link-main">
            <div class="link-title">
              <span class="link-name">{{ link.name }}</span>
              <ArrowUpRight :size="15" class="link-arrow" />
            </div>
            <p class="link-desc">{{ link.description || '—' }}</p>
          </div>
        </a>
      </div>
      <div v-else class="state-text">还没有友链，来成为第一位朋友吧。</div>

      <div class="apply">
        <div class="apply-head">
          <span class="eyebrow">ADD YOUR SITE</span>
          <span class="apply-rule" />
        </div>
        <template v-if="auth.isLoggedIn">
          <div class="apply-fields">
            <input v-model="form.name" maxlength="64" placeholder="站点名称" />
            <input v-model="form.url" maxlength="500" placeholder="站点地址（https://…）" />
            <input v-model="form.avatar" maxlength="500" placeholder="头像 / Logo 地址（可选）" />
            <textarea
              v-model="form.description"
              maxlength="255"
              rows="3"
              placeholder="一句话介绍你的站点…（可选）"
            />
          </div>
          <div class="form-actions">
            <span class="form-hint">提交后需要审核，通过后将展示在友链墙</span>
            <button :disabled="submitting || !form.name.trim() || !form.url.trim()" @click="submit">
              {{ submitting ? '提交中…' : '申请友链' }}
            </button>
          </div>
          <p v-if="feedback" class="feedback" :class="{ error: feedbackError }">{{ feedback }}</p>
        </template>
        <div v-else class="login-prompt">
          <p>登录后即可申请友链。</p>
          <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }" class="login-btn">
            登录 / 注册
            <ArrowUpRight :size="15" />
          </RouterLink>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { applyFriendLink, getFriendLinks, type FriendLinkVO } from '@/api/friendlink'
import { useAuthStore } from '@/stores/auth'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const auth = useAuthStore()
const route = useRoute()
const site = useSiteStore()
const links = ref<FriendLinkVO[]>([])
const loading = ref(false)
const submitting = ref(false)
const feedback = ref('')
const feedbackError = ref(false)

const form = reactive({
  name: '',
  url: '',
  avatar: '',
  description: '',
})

useSeo(() => ({
  title: 'Links · 友链',
  description: 'NOFRAME 友链：朋友们的站点与常去的地方。',
  keywords: site.siteKeywords,
  canonical: '/links',
}))

async function load() {
  loading.value = true
  try {
    links.value = await getFriendLinks()
  } catch {
    links.value = []
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.name.trim() || !form.url.trim()) return
  feedback.value = ''
  submitting.value = true
  try {
    await applyFriendLink({
      name: form.name.trim(),
      url: form.url.trim(),
      avatar: form.avatar.trim(),
      description: form.description.trim(),
    })
    form.name = ''
    form.url = ''
    form.avatar = ''
    form.description = ''
    feedbackError.value = false
    feedback.value = '申请已提交，审核通过后将在友链墙展示。'
  } catch (e) {
    feedbackError.value = true
    feedback.value = (e as Error).message
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<style scoped>
.page-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 40px;
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 280px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.links-body {
  padding-bottom: 96px;
}
.link-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}
.link-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  transition: border-color 0.2s, background 0.2s, transform 0.2s;
}
.link-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.04);
  transform: translateY(-2px);
}
.link-avatar {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  flex: none;
  overflow: hidden;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.1);
  border: 1px solid rgb(var(--acid-rgb) / 0.25);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  font-weight: 600;
}
.link-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.link-main {
  flex: 1;
  min-width: 0;
}
.link-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.link-name {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.link-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.3);
  transition: color 0.2s;
}
.link-card:hover .link-arrow {
  color: rgb(var(--acid-rgb));
}
.link-desc {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.state-text {
  padding: 48px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.apply {
  margin-top: 56px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 22px;
}
.apply-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}
.apply-rule {
  flex: 1;
  height: 1px;
  background: rgb(var(--paper-rgb) / 0.08);
}
.apply-fields {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.apply-fields input,
.apply-fields textarea {
  width: 100%;
  resize: vertical;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 13px 16px;
  color: rgb(var(--paper-rgb));
  font-size: 14px;
  line-height: 1.7;
  outline: none;
  transition: border-color 0.2s;
}
.apply-fields input:focus,
.apply-fields textarea:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.apply-fields input::placeholder,
.apply-fields textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 12px;
}
.form-hint {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.form-actions button {
  padding: 11px 24px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s, opacity 0.2s;
}
.form-actions button:hover:not(:disabled) {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.form-actions button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.feedback {
  margin: 12px 0 0;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
}
.feedback.error {
  color: rgb(var(--ember-rgb));
}
.login-prompt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 8px 2px;
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
}
.login-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 10px 20px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  transition: background 0.2s;
}
.login-btn:hover {
  background: rgb(var(--acid-rgb) / 0.08);
}
@media (max-width: 720px) {
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    padding-bottom: 0;
  }
  .login-prompt {
    flex-direction: column;
    align-items: flex-start;
  }
  .form-actions {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
