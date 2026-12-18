<template>
  <footer class="site-footer">
    <div class="container-nf">
      <div class="footer-top">
        <div>
          <p class="eyebrow mb-5">LET'S BUILD SOMETHING</p>
          <a v-if="site.contactEmail" :href="`mailto:${site.contactEmail}`" class="contact-link">
            {{ site.contactEmail }}
            <ArrowUpRight :size="22" />
          </a>
          <SubscriptionPanel compact :show-push="false" />
        </div>
        <div class="footer-columns">
          <div>
            <p class="column-title">Sitemap</p>
            <template v-for="item in footerLinks" :key="item.path">
              <a
                v-if="item.external"
                :href="item.path"
                target="_blank"
                rel="noopener noreferrer"
                class="footer-link"
              >
                {{ item.label }}
              </a>
              <RouterLink v-else :to="item.path" class="footer-link">{{ item.label }}</RouterLink>
            </template>
          </div>
          <div>
            <p class="column-title">Social</p>
            <a
              v-for="link in site.socialLinks"
              :key="link.name"
              :href="link.url"
              target="_blank"
              rel="noopener noreferrer"
              class="footer-link footer-social"
            >
              <SocialIcon :name="link.name" />
              {{ link.name }}
            </a>
          </div>
        </div>
      </div>

      <div class="footer-brand">
        <span>{{ site.siteName.toUpperCase() }}</span>
        <span class="footer-brand-mark">®</span>
      </div>

      <div class="footer-presence">
        <OnlineNowBadge />
      </div>

      <div class="footer-bottom">
        <p v-if="site.footer?.showCopyright">
          © {{ site.footer?.copyrightYear }} {{ site.footer?.copyrightOwner }}
          <span v-if="site.footer?.copyrightStatement"> · {{ site.footer.copyrightStatement }}</span>
        </p>
        <p class="powered">{{ site.footer?.poweredBy }}</p>
        <div class="filing">
          <a
            v-if="site.footer?.showIcp && site.footer?.icpNumber"
            :href="site.footer.icpLink || 'https://beian.miit.gov.cn/'"
            target="_blank"
            rel="noopener noreferrer"
          >
            {{ site.footer.icpNumber }}
          </a>
          <a
            v-if="site.footer?.showPolice && site.footer?.policeNumber"
            :href="site.footer.policeLink || 'https://www.beian.gov.cn/'"
            target="_blank"
            rel="noopener noreferrer"
          >
            {{ site.footer.policeNumber }}
          </a>
        </div>
      </div>
      <p v-if="site.footer?.footerExtra" class="footer-extra">{{ site.footer.footerExtra }}</p>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import SocialIcon from '@/components/SocialIcon.vue'
import SubscriptionPanel from '@/components/SubscriptionPanel.vue'
import OnlineNowBadge from '@/components/OnlineNowBadge.vue'
import { useSiteStore } from '@/stores/site'

const site = useSiteStore()
const navItems = computed(() => site.navItems)

// 页脚承载「探索」次级入口与工具页，避免顶部导航过载
const secondaryLinks = [
  { label: 'Stats', path: '/stats', external: false },
  { label: 'Now', path: '/now', external: false },
  { label: 'Offline', path: '/offline', external: false },
]

const footerLinks = computed(() => {
  const exploreLinks = navItems.value
    .filter((item) => item.groupName === 'explore')
    .map((item) => ({ label: item.label, path: item.path, external: !item.path.startsWith('/') }))
  const seen = new Set(exploreLinks.map((item) => item.path))
  const extras = secondaryLinks.filter((item) => !seen.has(item.path))
  return [...exploreLinks, ...extras]
})
</script>

<style scoped>
.site-footer {
  position: relative;
  margin-top: 120px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding-top: 72px;
  overflow: hidden;
}
.footer-top {
  display: flex;
  justify-content: space-between;
  gap: 48px;
  flex-wrap: wrap;
  padding-bottom: 64px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.contact-link {
  display: inline-flex;
  align-items: flex-end;
  gap: 10px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(24px, 3.2vw, 44px);
  font-weight: 600;
  letter-spacing: -0.04em;
  color: rgb(var(--paper-rgb));
  transition: color 0.25s;
  word-break: break-all;
}
.contact-link:hover {
  color: rgb(var(--acid-rgb));
}
.footer-columns {
  display: flex;
  gap: 80px;
}
.column-title {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.42);
  margin-bottom: 18px;
}
.footer-link {
  display: block;
  margin-bottom: 11px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  color: rgb(var(--paper-rgb) / 0.66);
  transition: color 0.2s, transform 0.2s;
}
.footer-link:hover {
  color: rgb(var(--acid-rgb));
  transform: translateX(3px);
}
.footer-social {
  display: flex;
  align-items: center;
  gap: 9px;
}
.footer-social :deep(.social-icon) {
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.footer-social:hover :deep(.social-icon) {
  color: rgb(var(--acid-rgb));
}
.footer-brand {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 40px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(64px, 17vw, 280px);
  font-weight: 700;
  line-height: 0.8;
  letter-spacing: -0.07em;
  color: rgb(var(--paper-rgb) / 0.07);
  user-select: none;
}
.footer-brand-mark {
  font-size: clamp(14px, 2vw, 28px);
  color: rgb(var(--acid-rgb) / 0.5);
}
.footer-presence {
  display: flex;
  justify-content: flex-end;
  padding: 4px 0 16px;
}
.footer-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 28px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.42);
}
.filing {
  display: flex;
  gap: 18px;
}
.filing a {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.filing a:hover {
  color: rgb(var(--acid-rgb));
}
.footer-extra {
  padding: 0 0 24px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.3);
  white-space: pre-wrap;
}
@media (max-width: 768px) {
  .footer-columns {
    gap: 48px;
  }
  .footer-brand {
    padding-top: 24px;
  }
}
</style>
