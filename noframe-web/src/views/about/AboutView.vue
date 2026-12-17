<template>
  <div>
    <section v-reveal class="container-nf about-hero">
      <LightRays />
      <div class="hero-grid">
        <div>
          <p class="eyebrow mb-6">WHO / WHAT / WHY</p>
          <h1 class="display-title text-[clamp(64px,11vw,160px)]">ABOUT<span class="text-acid">.</span></h1>
          <p class="intro">
            你好，我是 <span>{{ site.siteName }}</span>。一个在代码、设计与创造之间游走的独立开发者。
            这里是我的个人站点，也是一个开放的文字空间：我在这里记录思考，注册用户也可以发布文章，和我一起共同创作。
            我相信技术不只是工具，也是一种表达方式。
          </p>
        </div>
        <div class="portrait">
          <div class="portrait-grid" />
          <span class="portrait-mark">N</span>
          <div class="portrait-meta">
            <span>INDEPENDENT DEVELOPER</span>
            <span>DESIGNER / MAKER</span>
          </div>
          <span class="portrait-dot" />
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>01</span><p>INTRODUCTION</p></div>
      <div class="section-body">
        <p class="lead">
          我喜欢把复杂的想法拆解成清晰的结构，再用代码和设计把它们重新组装起来。
          这个站点是我的数字实验室：文章是思考的切片，作品是落地的尝试，实验是没有标准答案的提问。
        </p>
        <p class="lead-sub">
          不追求完美的模板，只关心真实的问题。持续构建，持续记录。
        </p>
        <div class="facts">
          <div><strong>8+</strong><span>年开发经验</span></div>
          <div><strong>30+</strong><span>完成项目</span></div>
          <div><strong>∞</strong><span>对未知的好奇</span></div>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>02</span><p>PUBLISH &amp; CO-CREATE</p></div>
      <div class="section-body">
        <p class="lead">
          这里不只有我的文字。任何人都可以阅读，注册用户也可以成为作者，在创作中心发布自己的文章。
        </p>
        <p class="lead-sub">
          写作也可以不是一个人的事：邀请其他注册用户加入，一起把一篇文章写到更好。
        </p>
        <div class="publish-grid">
          <div class="publish-card">
            <span class="publish-index">A</span>
            <h3>写作与发布</h3>
            <p>在创作中心撰写文章，支持草稿、提交审核、发布三个阶段，进度随时保存。</p>
          </div>
          <div class="publish-card">
            <span class="publish-index">B</span>
            <h3>审核后进入 Journal</h3>
            <p>文章通过管理员审核后进入 Journal，向所有读者公开。</p>
          </div>
          <div class="publish-card">
            <span class="publish-index">C</span>
            <h3>邀请码共创</h3>
            <p>
              作者可生成 6 位邀请码，邀请其他注册用户共同创作一篇文章。
              文章详情页会展示共创者，邀请码设有有效期与使用次数。
            </p>
          </div>
        </div>
        <p class="publish-note">
          协作邀请、评论与点赞的通知，会实时送达通知中心。
        </p>
        <div class="publish-actions">
          <RouterLink to="/journal" class="publish-btn">
            去读文章
            <ArrowUpRight :size="16" />
          </RouterLink>
          <RouterLink to="/studio" class="publish-btn publish-btn--acid">
            进入创作中心
            <ArrowUpRight :size="16" />
          </RouterLink>
          <RouterLink to="/guestbook" class="publish-btn">
            去留言板留言
            <ArrowUpRight :size="16" />
          </RouterLink>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>03</span><p>FOCUS</p></div>
      <div class="section-body">
        <div class="focus-grid">
          <div v-for="focus in focusAreas" :key="focus.title" class="focus-card">
            <span class="focus-index">{{ focus.index }}</span>
            <h3>{{ focus.title }}</h3>
            <p>{{ focus.description }}</p>
            <div class="focus-tags">
              <span v-for="tag in focus.tags" :key="tag">{{ tag }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>04</span><p>SKILLS</p></div>
      <div class="section-body">
        <div class="skills">
          <div v-for="group in skillGroups" :key="group.name" class="skill-group">
            <p class="skill-name">{{ group.name }}</p>
            <div class="skill-tags">
              <span v-for="skill in group.items" :key="skill">{{ skill }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>05</span><p>JOURNEY</p></div>
      <div class="section-body">
        <div class="timeline">
          <div v-for="item in timeline" :key="item.year" class="timeline-item">
            <span class="timeline-year">{{ item.year }}</span>
            <div class="timeline-content">
              <h3>{{ item.title }}</h3>
              <p>{{ item.description }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf about-section">
      <div class="section-label"><span>06</span><p>CONTACT</p></div>
      <div class="section-body">
        <div class="contact">
          <div>
            <p class="contact-lead">想聊聊项目、合作，或者只是交换一些想法？</p>
            <a v-if="site.contactEmail" :href="`mailto:${site.contactEmail}`" class="contact-mail">
              {{ site.contactEmail }}
              <ArrowUpRight :size="20" />
            </a>
          </div>
          <div class="socials">
            <a
              v-for="link in site.socialLinks"
              :key="link.name"
              :href="link.url"
              target="_blank"
              rel="noopener noreferrer"
              class="social-link"
            >
              <span class="social-name">
                <SocialIcon :name="link.name" />
                {{ link.name }}
              </span>
              <ArrowUpRight :size="14" />
            </a>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ArrowUpRight } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import SocialIcon from '@/components/SocialIcon.vue'
import LightRays from '@/components/bits/LightRays.vue'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()

const focusAreas = [
  {
    index: 'A',
    title: '前端工程',
    description: '用 Vue 3、TypeScript 与现代化工具链构建高性能、可维护的界面系统。',
    tags: ['Vue 3', 'TypeScript', 'Vite', 'Tailwind CSS'],
  },
  {
    index: 'B',
    title: '后端架构',
    description: '以 Spring Boot 与 MySQL 为核心，设计清晰的领域边界与稳定的 API 服务。',
    tags: ['Spring Boot', 'MySQL', 'Redis', 'MyBatis-Plus'],
  },
  {
    index: 'C',
    title: '设计表达',
    description: '关注排版、动效与信息层级，让产品在好用之外，也有独特的视觉气质。',
    tags: ['UI Design', 'Motion', 'Typography', 'Figma'],
  },
]

const skillGroups = [
  { name: 'Languages', items: ['Java', 'TypeScript', 'JavaScript', 'SQL', 'HTML / CSS'] },
  { name: 'Frameworks', items: ['Spring Boot', 'Vue 3', 'Naive UI', 'Tailwind CSS', 'MyBatis-Plus'] },
  { name: 'Infrastructure', items: ['MySQL', 'Redis', 'Docker', 'Nginx', 'Aliyun OSS'] },
  { name: 'Tools', items: ['Git', 'Vite', 'Maven', 'Figma', 'ECharts'] },
]

const timeline = [
  {
    year: '现在',
    title: '独立构建 NOFRAME',
    description: '把博客、作品、实验室与笔记整合为一个可以长期生长的个人数字平台。',
  },
  {
    year: '2024',
    title: '专注全栈与设计系统',
    description: '在业务项目之外，持续打磨组件体系、设计 Token 与工程化实践。',
  },
  {
    year: '2022',
    title: '开始长期写作',
    description: '把开发过程中的思考与踩坑记录下来，逐渐形成自己的知识体系。',
  },
  {
    year: '2018',
    title: '进入软件开发行业',
    description: '从第一行生产代码开始，学习如何把想法变成可靠的软件。',
  },
]

useSeo(() => ({
  title: 'About · 关于',
  description: `关于 ${site.siteName}：独立开发者、设计师与持续构建者。`,
  keywords: site.siteKeywords,
  canonical: '/about',
  jsonLd: {
    '@context': 'https://schema.org',
    '@type': 'Person',
    name: site.siteName,
    description: site.siteDescription,
    email: site.contactEmail ? `mailto:${site.contactEmail}` : undefined,
    sameAs: site.socialLinks.map((link) => link.url),
  },
}))
</script>

<style scoped>
.about-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 64px;
}
.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 0.8fr);
  gap: 64px;
  align-items: center;
}
.intro {
  margin: 40px 0 0;
  max-width: 560px;
  font-size: clamp(17px, 1.9vw, 22px);
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.5);
}
.intro span {
  color: rgb(var(--acid-rgb));
}
.portrait {
  position: relative;
  aspect-ratio: 3 / 4;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  overflow: hidden;
  background:
    radial-gradient(circle at 30% 75%, rgb(var(--acid-rgb) / 0.16), transparent 50%),
    radial-gradient(circle at 80% 20%, rgb(var(--ember-rgb) / 0.12), transparent 45%),
    rgb(var(--surface-4-rgb));
}
.portrait-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgb(var(--paper-rgb) / 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--paper-rgb) / 0.05) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: linear-gradient(180deg, black, transparent);
}
.portrait-mark {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(120px, 16vw, 220px);
  font-weight: 700;
  color: rgb(var(--paper-rgb) / 0.08);
  transform: rotate(-6deg);
}
.portrait-meta {
  position: absolute;
  left: 20px;
  bottom: 20px;
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.22em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.portrait-dot {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 24px rgb(var(--acid-rgb) / 0.6);
}
.about-section {
  display: grid;
  grid-template-columns: 180px minmax(0, 1fr);
  gap: 48px;
  padding: 56px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.section-label {
  display: flex;
  gap: 14px;
  align-items: baseline;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
}
.section-label span {
  font-size: 11px;
  color: rgb(var(--acid-rgb));
}
.section-label p {
  margin: 0;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.lead {
  margin: 0 0 24px;
  max-width: 760px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(22px, 2.8vw, 36px);
  line-height: 1.5;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.8);
}
.lead-sub {
  margin: 0 0 48px;
  max-width: 620px;
  font-size: 14px;
  line-height: 1.9;
  color: rgb(var(--paper-rgb) / 0.4);
}
.facts {
  display: flex;
  gap: 56px;
  flex-wrap: wrap;
}
.facts div {
  display: flex;
  flex-direction: column;
}
.facts strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 36px;
  font-weight: 600;
}
.facts span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.focus-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}
.focus-card {
  padding: 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: border-color 0.3s, background 0.3s;
}
.focus-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--paper-rgb) / 0.02);
}
.focus-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--acid-rgb));
}
.focus-card h3 {
  margin: 18px 0 12px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
}
.focus-card p {
  margin: 0 0 20px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.42);
}
.focus-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.focus-tags span {
  padding: 3px 8px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.publish-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}
.publish-card {
  padding: 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: border-color 0.3s, background 0.3s;
}
.publish-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--paper-rgb) / 0.02);
}
.publish-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--acid-rgb));
}
.publish-card h3 {
  margin: 18px 0 12px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
}
.publish-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.42);
}
.publish-note {
  margin: 24px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.35);
}
.publish-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 36px;
}
.publish-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 52px;
  padding: 0 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.75);
  transition: all 0.25s;
}
.publish-btn:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
  transform: translateY(-2px);
}
.publish-btn--acid {
  border-color: transparent;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.publish-btn--acid:hover {
  border-color: transparent;
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.skills {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 36px 48px;
}
.skill-name {
  margin: 0 0 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.skill-tags span {
  padding: 7px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.6);
  transition: all 0.2s;
}
.skill-tags span:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.timeline {
  display: flex;
  flex-direction: column;
}
.timeline-item {
  display: grid;
  grid-template-columns: 100px minmax(0, 1fr);
  gap: 32px;
  padding: 22px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.timeline-year {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
  padding-top: 4px;
}
.timeline-content h3 {
  margin: 0 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
}
.timeline-content p {
  margin: 0;
  max-width: 600px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.4);
}
.contact {
  display: flex;
  justify-content: space-between;
  gap: 48px;
  flex-wrap: wrap;
}
.contact-lead {
  margin: 0 0 24px;
  max-width: 520px;
  font-size: 15px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.5);
}
.contact-mail {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 6px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.25);
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(24px, 3vw, 40px);
  color: rgb(var(--paper-rgb));
  transition: color 0.2s, border-color 0.2s;
}
.contact-mail:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
.socials {
  display: flex;
  flex-direction: column;
  min-width: 220px;
}
.social-link {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: color 0.2s;
}
.social-name {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.social-name :deep(.social-icon) {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.social-link:hover :deep(.social-icon) {
  color: rgb(var(--acid-rgb));
}
.social-link:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.social-link:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 1024px) {
  .about-section {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .focus-grid {
    grid-template-columns: 1fr;
  }
  .publish-grid {
    grid-template-columns: 1fr;
  }
  .skills {
    grid-template-columns: 1fr;
  }
  .hero-grid {
    grid-template-columns: 1fr;
  }
  .portrait {
    max-width: 380px;
  }
}
@media (max-width: 640px) {
  .about-hero {
    padding-top: 40px;
  }
  .timeline-item {
    grid-template-columns: 1fr;
    gap: 8px;
  }
  .facts {
    gap: 32px;
  }
  .publish-actions {
    flex-direction: column;
  }
}
</style>
