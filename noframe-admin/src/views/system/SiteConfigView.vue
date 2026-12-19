<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">站点配置</h1>
        <p class="page-desc">站点基础、版权、备案、SEO 与其他配置，保存后前台立即生效。</p>
      </div>
      <n-button type="primary" :loading="saving" @click="save">保存全部修改</n-button>
    </div>

    <n-card>
      <n-spin :show="loading">
        <n-tabs v-model:value="activeGroup" type="line" animated>
          <n-tab-pane v-for="group in groupOrder" :key="group.key" :name="group.key" :tab="group.label">
            <div v-if="group.key === 'security'" class="storage-hint">
              登录有效期控制 Token 总时长（修改后新登录生效）；无操作超时填 0 表示不启用，填 30 表示 30 分钟无操作自动退出。修改后点击顶部「保存全部修改」生效。
            </div>
            <div v-if="group.key === 'homepage'" class="storage-hint">
              首页首屏文案、区块标题、按钮与合作区文案均在此维护。3D 内容星图默认只在高性能桌面设备且未开启「减少动态效果」时加载；
              手机、低性能设备、WebGL 不可用或关闭开关时，会自动展示可点击的静态内容星图，文章、作品与实验室仍可直接进入。
              物件数量建议 4-8，粒子数量建议 180-600。
            </div>
            <div v-if="group.key === 'storage'" class="storage-hint">
              OSS 为默认存储方式：凭证完整时启用 OSS 前端直传，凭证不完整时自动回退本地存储。
              AccessKey Secret 不会回显，显示 ******** 时保持原值即可；填入新值才会覆盖。
            </div>
            <div v-if="group.key === 'content'" class="storage-hint">
              Markdown 增强与图片压缩配置：KaTeX 公式（$...$ / $$...$$）、Mermaid 图表（```mermaid 代码块）、
              代码块复制与行高亮开关，以及上传图片前自动压缩为 WebP 的质量与最大宽度。配置会随公开站点配置下发到前台。
            </div>
            <div v-if="group.key === 'map'" class="storage-hint">
              百度地图 AK 用于聊天「位置」消息：前台发送位置时加载地图选点，接收方查看位置卡片。
              请前往百度地图开放平台创建「浏览器端」应用并配置 Referer 白名单，AK 会随公开站点配置下发到前台。
            </div>
            <div v-if="group.key === 'mail'" class="mail-panel">
              <div class="storage-hint">
                用于注册、登录、重置密码的邮箱验证码。填写后请先保存；密码 / 授权码不会回显。
                465 端口使用 SSL，587 端口请关闭 SSL 使用 STARTTLS。
              </div>
              <div class="mail-test">
                <n-input v-model:value="testEmail" placeholder="接收测试邮件的邮箱" style="max-width: 280px" />
                <n-button :loading="testingMail" @click="sendTestMailAction">保存并发送测试邮件</n-button>
              </div>
            </div>
            <div v-if="group.key === 'alert'" class="mail-panel">
              <div class="storage-hint">
                告警链路：Prometheus → Alertmanager → 后端 → 飞书 / 钉钉。
                启用并填写 Webhook 地址后生效；留空则回退到 deploy/.env 的 ALERT_WEBHOOK_* 配置。
                Webhook 地址与加签密钥不会回显；Alertmanager 调用后端所用的 ALERT_WEBHOOK_TOKEN 仍需在 deploy/.env 配置。
              </div>
              <div class="mail-test">
                <n-button :loading="testingAlert" @click="sendTestAlertAction">保存并发送测试告警</n-button>
              </div>
            </div>
            <div v-if="group.key === 'newsletter'" class="mail-panel">
              <div class="storage-hint">
                Newsletter 周报按「星期 + 时刻」自动发送最近 7 天发布的文章，邮件经 RabbitMQ 异步投递；
                需先在「邮件配置」启用并填写 SMTP。订阅者在后台「运营管理 → Newsletter 订阅」查看。
              </div>
              <div class="mail-test">
                <n-input v-model:value="newsletterTestEmail" placeholder="接收测试周报的邮箱" style="max-width: 280px" />
                <n-button :loading="testingNewsletter" @click="sendNewsletterTestAction">保存并发送测试周报</n-button>
                <n-button :loading="sendingNewsletter" @click="sendNewsletterNowAction">保存并立即发送本期</n-button>
              </div>
            </div>
            <div v-if="group.key === 'push'" class="mail-panel">
              <div class="storage-hint">
                PWA Web Push 用于新文章发布后的浏览器通知。点击「生成 VAPID 密钥」会自动填写公钥与私钥，再点击顶部保存生效；
                私钥不会回显，留空表示不修改。前台需在 HTTPS（或 localhost）下注册 Service Worker 后才能订阅推送。
              </div>
              <div class="mail-test">
                <n-button :loading="generatingPushKeys" @click="generatePushKeysAction">生成 VAPID 密钥</n-button>
              </div>
            </div>
            <div v-if="group.key === 'proxy'" class="storage-hint">
              代理控制台读取 mihomo 外部控制器（默认 http://noframe-proxy:9090），用于「系统设置 → 代理节点」切换出口、测速与查看进出流量。
              测速目标默认使用 https://www.gstatic.com/generate_204；修改后点击顶部「保存全部修改」生效。
            </div>
            <div v-if="group.key === 'now'" class="storage-hint">
              「Now」页面（前台 <code>/now</code>）用于展示此刻正在做什么，支持 Markdown。
              修改后保存即可生效；更新时间可手动填写，留空则不展示时间。
            </div>
            <div v-if="group.key === 'ai'" class="storage-hint">
              AI 语义检索与站内问答使用 OpenAI 兼容接口（Embedding 与 Chat 可共用 Base URL / Key）。
              密钥不会回显，留空表示不修改；本地 Ollama 可留空 Key。
              Embedding 维度必须与模型一致（例如 bge-m3 为 1024），修改模型或维度后需要重建语义索引。
              下方「数字分身」配置可维护人设名称、语气、回答边界与个人语料；长期记忆会按上限注入每次对话，访客可在工作台自行查看、编辑、停用或删除。
              <div class="mail-test ai-test">
                <n-button size="small" :loading="reindexing" @click="reindexAiAction">重建语义索引</n-button>
                <n-button size="small" :loading="aiStatusLoading" @click="loadAiStatus">刷新状态</n-button>
                <span v-if="aiStatus" class="ai-status-text">{{ aiStatusText }}</span>
              </div>
            </div>
            <div v-if="group.key === 'telegram'" class="storage-hint">
              Telegram 灵感机器人：填写 Bot Token、Webhook Secret 和接收灵感的站内用户 ID（留空自动取第一个管理员）。
              保存后把 webhook 注册到 <code>{{ values.site_domain || 'https://your-domain' }}/api/v1/webhook/telegram</code>，
              可用 Telegram Bot API 的 <code>setWebhook</code> 设置 <code>url</code> 与相同的 <code>secret_token</code>。
            </div>
            <div v-if="group.key === 'federation'" class="storage-hint">
              ActivityPub 联邦：打开 <code>ap_enabled</code> 后，Mastodon 等实例可通过
              <code>@{{ values.ap_username || 'blog' }}@{{ siteDomainShort }}</code>
              搜索并关注本站。私钥首次使用时自动生成且不会回显；上线后需要重新加载 Nginx 配置，使
              <code>/.well-known/webfinger</code> 与 <code>/ap/</code> 转发到后端。
            </div>
            <div v-if="group.key === 'image'" class="storage-hint">
              图片优化：开启后，前台 Markdown 图片与文章封面命中 OSS 公开域名时会自动生成响应式
              <code>srcset</code>（默认宽度 480 / 800 / 1200，格式 WebP），并统一懒加载。
            </div>
            <div v-if="group.key === 'oauth'" class="storage-hint">              GitHub / Gitee / Google / QQ OAuth 应用回调地址请分别填写
              <code>{{ values.site_domain || 'https://your-domain' }}/api/v1/auth/oauth/github/callback</code>、
              <code>{{ values.site_domain || 'https://your-domain' }}/api/v1/auth/oauth/gitee/callback</code>、
              <code>{{ values.site_domain || 'https://your-domain' }}/api/v1/auth/oauth/google/callback</code>
              与
              <code>{{ values.site_domain || 'https://your-domain' }}/api/v1/auth/oauth/qq/callback</code>。
              在对应开放平台创建 OAuth 应用后填写 Client ID / Client Secret；Secret 不会回显，留空表示不修改。
              QQ 互联不返回邮箱，首次 QQ 登录会生成占位邮箱，用户需在个人中心绑定真实邮箱后再设置密码。
            </div>
            <div class="config-grid">
              <div v-for="item in grouped[group.key] || []" :key="item.configKey" class="config-item">
                <div class="config-label">
                  <span>{{ item.description || item.configKey }}</span>
                  <code>{{ item.configKey }}</code>
                </div>

                <n-switch
                  v-if="item.configType === 'boolean'"
                  :value="values[item.configKey] === 'true'"
                  @update:value="(value: boolean) => (values[item.configKey] = value ? 'true' : 'false')"
                />

                <n-input
                  v-else-if="item.configType === 'textarea' || item.configType === 'json'"
                  v-model:value="values[item.configKey]"
                  type="textarea"
                  :autosize="{ minRows: 3, maxRows: 8 }"
                  :placeholder="item.configType === 'json' ? '请输入合法 JSON' : ''"
                />

                <div v-else-if="item.configType === 'image'" class="image-field">
                  <n-input v-model:value="values[item.configKey]" placeholder="图片地址" />
                  <n-button size="small" :loading="uploadingKey === item.configKey" @click="uploadImage(item.configKey)">
                    上传
                  </n-button>
                  <n-image v-if="values[item.configKey]" :src="values[item.configKey]" width="44" height="44" object-fit="cover" class="image-preview" />
                </div>

                <n-input
                  v-else-if="item.configType === 'password'"
                  v-model:value="values[item.configKey]"
                  type="password"
                  show-password-on="click"
                  placeholder="留空表示不修改"
                />

                <n-input
                  v-else
                  v-model:value="values[item.configKey]"
                  :placeholder="item.configKey"
                />
              </div>
            </div>
          </n-tab-pane>
        </n-tabs>
      </n-spin>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NImage,
  NInput,
  NSpin,
  NSwitch,
  NTabPane,
  NTabs,
  useMessage,
} from 'naive-ui'
import { getSiteConfigs, sendTestAlert, sendTestMail, updateSiteConfigs, type SiteConfigVO } from '@/api/site'
import { generateWebPushKeys, sendNewsletterNow, sendNewsletterTest } from '@/api/newsletter'
import { uploadFile } from '@/api/files'
import { getAiAdminStatus, reindexAi, type AiAdminStatusVO } from '@/api/ai'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const uploadingKey = ref('')
const activeGroup = ref('basic')
const configs = ref<SiteConfigVO[]>([])
const values = reactive<Record<string, string>>({})
const testEmail = ref('')
const testingMail = ref(false)
const testingAlert = ref(false)
const newsletterTestEmail = ref('')
const testingNewsletter = ref(false)
const sendingNewsletter = ref(false)
const generatingPushKeys = ref(false)
const aiStatus = ref<AiAdminStatusVO | null>(null)
const aiStatusLoading = ref(false)
const reindexing = ref(false)

const aiStatusText = computed(() => {
  const status = aiStatus.value
  if (!status) {
    return ''
  }
  const parts: string[] = []
  if (status.indexing) {
    parts.push('重建中…')
  } else if (status.chunkCount > 0) {
    parts.push(`${status.chunkCount} 个片段`)
  } else {
    parts.push('索引为空')
  }
  if (status.lastMessage) {
    parts.push(status.lastMessage)
  }
  if (status.lastRunAt) {
    parts.push(status.lastRunAt)
  }
  return parts.join(' · ')
})

const groupOrder = [
  { key: 'basic', label: '基本配置' },
  { key: 'homepage', label: '首页配置' },
  { key: 'copyright', label: '版权配置' },
  { key: 'filing', label: '备案配置' },
  { key: 'seo', label: 'SEO 配置' },
  { key: 'content', label: '内容增强' },
  { key: 'map', label: '地图配置' },
  { key: 'now', label: 'Now 页面' },
  { key: 'ai', label: 'AI / 语义检索' },
  { key: 'security', label: '安全配置' },
  { key: 'mail', label: '邮件配置' },
  { key: 'newsletter', label: '周报配置' },
  { key: 'push', label: '推送配置' },
  { key: 'telegram', label: 'Telegram 机器人' },
  { key: 'federation', label: 'ActivityPub 联邦' },
  { key: 'image', label: '图片优化' },
  { key: 'proxy', label: '代理配置' },
  { key: 'oauth', label: '第三方登录' },
  { key: 'storage', label: '存储配置' },
  { key: 'alert', label: '告警配置' },
  { key: 'other', label: '其他配置' },
]

const siteDomainShort = computed(() => String(values.site_domain || 'your-domain')
  .replace(/^https?:\/\//, '')
  .replace(/\/$/, ''))

const grouped = computed(() => {
  const result: Record<string, SiteConfigVO[]> = {}
  for (const item of configs.value) {
    ;(result[item.configGroup] ||= []).push(item)
  }
  return result
})

async function load() {
  loading.value = true
  try {
    configs.value = await getSiteConfigs()
    configs.value.forEach((item) => {
      values[item.configKey] = item.configValue ?? ''
    })
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function save() {
  for (const item of configs.value) {
    if (item.configType === 'json' && values[item.configKey]?.trim()) {
      try {
        JSON.parse(values[item.configKey])
      } catch {
        message.error(`配置项 ${item.configKey} 不是合法 JSON`)
        activeGroup.value = item.configGroup
        return
      }
    }
  }
  saving.value = true
  try {
    await updateSiteConfigs(
      configs.value.map((item) => ({ configKey: item.configKey, configValue: values[item.configKey] ?? '' })),
    )
    message.success('站点配置已保存，前台刷新即可生效')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function sendTestMailAction() {
  if (!testEmail.value.trim()) {
    message.error('请输入接收测试邮件的邮箱')
    return
  }
  testingMail.value = true
  try {
    // 先保存当前配置，确保测试使用最新 SMTP 参数
    await updateSiteConfigs(
      configs.value.map((item) => ({ configKey: item.configKey, configValue: values[item.configKey] ?? '' })),
    )
    await sendTestMail(testEmail.value.trim())
    message.success('测试邮件已发送，请检查收件箱')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    testingMail.value = false
  }
}

async function sendTestAlertAction() {
  testingAlert.value = true
  try {
    // 先保存当前配置，确保测试使用最新告警参数
    await updateSiteConfigs(
      configs.value.map((item) => ({ configKey: item.configKey, configValue: values[item.configKey] ?? '' })),
    )
    await sendTestAlert()
    message.success('测试告警已发送，请检查飞书 / 钉钉')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    testingAlert.value = false
  }
}

async function saveSilently() {
  await updateSiteConfigs(
    configs.value.map((item) => ({ configKey: item.configKey, configValue: values[item.configKey] ?? '' })),
  )
}

async function sendNewsletterTestAction() {
  if (!newsletterTestEmail.value.trim()) {
    message.error('请输入接收测试周报的邮箱')
    return
  }
  testingNewsletter.value = true
  try {
    await saveSilently()
    await sendNewsletterTest(newsletterTestEmail.value.trim())
    message.success('测试周报已发送，请检查收件箱')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    testingNewsletter.value = false
  }
}

async function sendNewsletterNowAction() {
  sendingNewsletter.value = true
  try {
    await saveSilently()
    const result = await sendNewsletterNow()
    message.success(result?.status === 'SKIPPED' ? `已跳过：${result.message}` : '本期周报已提交异步发送')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    sendingNewsletter.value = false
  }
}

async function generatePushKeysAction() {
  generatingPushKeys.value = true
  try {
    const keys = await generateWebPushKeys()
    values.web_push_vapid_public_key = keys.publicKey
    values.web_push_vapid_private_key = keys.privateKey
    message.success('已生成新的 VAPID 密钥，请点击顶部「保存全部修改」生效')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    generatingPushKeys.value = false
  }
}

async function reindexAiAction() {
  reindexing.value = true
  try {
    await saveSilently()
    const result = await reindexAi()
    message.success(result || '已开始重建语义索引')
    window.setTimeout(() => loadAiStatus(), 1500)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    reindexing.value = false
  }
}

async function loadAiStatus() {
  aiStatusLoading.value = true
  try {
    aiStatus.value = await getAiAdminStatus()
  } catch {
    // 后台状态接口不可用时保持安静
  } finally {
    aiStatusLoading.value = false
  }
}

function uploadImage(key: string) {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) return
    uploadingKey.value = key
    try {
      const result = await uploadFile(file, 'logo', `site-config:${key}`)
      values[key] = result.url
      message.success('图片上传成功')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      uploadingKey.value = ''
    }
  }
  input.click()
}

onMounted(async () => {
  await load()
  await loadAiStatus()
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.storage-hint {
  margin: 8px 4px 0;
  padding: 12px 16px;
  border: 1px solid rgb(var(--a-primary-rgb) / 0.18);
  background: rgb(var(--a-primary-rgb) / 0.04);
  font-size: 12px;
  line-height: 1.8;
  color: var(--a-text-2);
}
.mail-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.mail-test {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0 4px;
  flex-wrap: wrap;
}
.ai-test {
  margin-top: 12px;
}
.ai-status-text {
  font-size: 11px;
  color: var(--a-muted-2);
}
.config-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 22px 28px;
  padding: 8px 4px 24px;
}
.config-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.config-label {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: var(--a-text-2);
}
.config-label code {
  font-size: 10px;
  color: var(--a-muted-2);
}
.image-field {
  display: flex;
  align-items: center;
  gap: 8px;
}
.image-preview {
  border-radius: 8px;
  flex: none;
}
</style>
