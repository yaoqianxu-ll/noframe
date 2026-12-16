<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import {
  CheckCircle2,
  CircleAlert,
  FileArchive,
  FileText,
  LoaderCircle,
  Play,
  RefreshCw,
  ShieldCheck,
  Trash2,
  Upload,
  UserRound,
  Wrench,
  X,
} from 'lucide-vue-next';
import { computed, onBeforeUnmount, ref, watch } from 'vue';

import { useAiAuth } from '@/modules/ai/composables/useAiAuth';
import type { AiSkill, AiSkillScope } from '@/shared/types/ai';
import { useSkillStore } from '@/stores/skill.store';

const props = withDefaults(defineProps<{
  initialSkills?: AiSkill[];
  compact?: boolean;
}>(), {
  initialSkills: () => [],
  compact: false,
});

const emit = defineEmits<{
  use: [skill: AiSkill];
}>();

const skillStore = useSkillStore();
const { currentUser, ensureAuthenticated } = useAiAuth();
const fileInput = ref<HTMLInputElement | null>(null);
const activeScope = ref<'all' | AiSkillScope>('all');
const validationError = ref('');
const notice = ref('');
const pendingDelete = ref<AiSkill | null>(null);
const filePickerOwnerId = ref<number | null>(null);
let noticeTimer: number | null = null;

skillStore.hydrate(props.initialSkills);

watch(
  () => props.initialSkills,
  (skills) => skillStore.hydrate(skills),
);

watch(
  () => currentUser.value?.userId ?? null,
  (ownerId, previousOwnerId) => {
    if (ownerId !== previousOwnerId) {
      pendingDelete.value = null;
      filePickerOwnerId.value = null;
      validationError.value = '';
      notice.value = '';
      if (noticeTimer) window.clearTimeout(noticeTimer);
    }
    const changed = skillStore.activateOwner(ownerId, props.initialSkills);
    if (ownerId !== null && changed) void skillStore.refresh();
  },
  { immediate: true },
);

const ensureSkillOwner = async () => {
  if (!(await ensureAuthenticated())) return null;
  const ownerId = currentUser.value?.userId ?? null;
  if (ownerId === null) return null;
  if (skillStore.ownerId !== ownerId) skillStore.activateOwner(ownerId, props.initialSkills);
  return ownerId;
};

const refreshSkills = async () => {
  if ((await ensureSkillOwner()) === null) return;
  await skillStore.refresh();
};

onBeforeUnmount(() => {
  if (noticeTimer) window.clearTimeout(noticeTimer);
});

const userCount = computed(() => skillStore.skills.filter((skill) => skill.scope === 'user').length);
const systemCount = computed(() => skillStore.skills.filter((skill) => skill.scope === 'system').length);
const visibleSkills = computed(() => {
  if (activeScope.value === 'all') return skillStore.skills;
  return skillStore.skills.filter((skill) => skill.scope === activeScope.value);
});

const emptyLabel = computed(() => {
  if (activeScope.value === 'user') return '暂无个人技能';
  if (activeScope.value === 'system') return '暂无系统技能';
  return '暂无已安装技能';
});

const showNotice = (message: string) => {
  notice.value = message;
  if (noticeTimer) window.clearTimeout(noticeTimer);
  noticeTimer = window.setTimeout(() => {
    notice.value = '';
  }, 3200);
};

const openFilePicker = async () => {
  const ownerId = await ensureSkillOwner();
  if (ownerId === null) return;
  filePickerOwnerId.value = ownerId;
  validationError.value = '';
  skillStore.clearError();
  fileInput.value?.click();
};

const installSelectedFile = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  const ownerId = await ensureSkillOwner();
  if (ownerId === null || ownerId !== filePickerOwnerId.value) return;

  if (!/\.(?:md|zip)$/i.test(file.name)) {
    validationError.value = '仅支持 .md 或 .zip 技能包';
    return;
  }

  validationError.value = '';
  try {
    const installed = await skillStore.install(file);
    if (!installed) return;
    showNotice(`${installed.name} 已安装并启用`);
    activeScope.value = 'user';
  } catch {
    // The store keeps the server-provided error visible in the workspace.
  }
};

const confirmDelete = async () => {
  const skill = pendingDelete.value;
  if (!skill) return;
  const pendingOwnerId = skillStore.ownerId;
  const ownerId = await ensureSkillOwner();
  if (ownerId === null || ownerId !== pendingOwnerId || pendingDelete.value !== skill) return;

  try {
    const removed = await skillStore.remove(skill);
    if (!removed) return;
    pendingDelete.value = null;
    showNotice(`${skill.name} 已删除`);
  } catch {
    // Keep the confirmation open so the user can retry or cancel.
  }
};

const sourceLabel = (skill: AiSkill) => {
  const source = skill.source?.trim();
  if (!source || /[/\\]|filesystem|agent.?skills|config/i.test(source)) return skill.scope === 'user' ? '个人沙箱' : '系统内置';
  return source;
};

const formatInstalledAt = (value?: string | number) => {
  if (value === undefined || value === null || value === '') return '';
  const normalized = typeof value === 'number' && value < 1_000_000_000_000 ? value * 1000 : value;
  const date = new Date(normalized);
  if (Number.isNaN(date.getTime())) return '';
  return new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).format(date);
};
</script>

<template>
  <section class="skill-manager" :class="{ 'skill-manager--compact': compact }" aria-label="Agent 技能管理">
    <header class="skill-manager__header">
      <div class="skill-manager__title">
        <span class="skill-manager__eyebrow"><Wrench :size="16" /> Agent</span>
        <h1>技能</h1>
        <p>{{ userCount }} 个人技能 <i /> {{ systemCount }} 系统技能</p>
      </div>

      <div class="skill-manager__commands">
        <button
          class="skill-manager__refresh"
          type="button"
          :disabled="skillStore.loading"
          aria-label="刷新技能"
          title="刷新技能"
          @click="refreshSkills"
        >
          <RefreshCw :size="17" :class="{ 'is-spinning': skillStore.loading }" />
        </button>
        <input ref="fileInput" class="visually-hidden" type="file" accept=".md,.zip,text/markdown,application/zip" @change="installSelectedFile" />
        <button class="skill-manager__install" type="button" :disabled="skillStore.installing" @click="openFilePicker">
          <LoaderCircle v-if="skillStore.installing" :size="17" class="is-spinning" />
          <Upload v-else :size="17" />
          {{ skillStore.installing ? '正在安装' : '安装技能' }}
        </button>
      </div>
    </header>

    <div class="skill-manager__toolbar">
      <div class="skill-manager__tabs" aria-label="技能筛选">
        <button type="button" :class="{ 'is-active': activeScope === 'all' }" @click="activeScope = 'all'">全部</button>
        <button type="button" :class="{ 'is-active': activeScope === 'user' }" @click="activeScope = 'user'">我的</button>
        <button type="button" :class="{ 'is-active': activeScope === 'system' }" @click="activeScope = 'system'">系统</button>
      </div>
      <span class="skill-manager__sandbox"><ShieldCheck :size="15" /> 个人沙箱隔离</span>
    </div>

    <div v-if="validationError || skillStore.error" class="skill-manager__alert" role="alert">
      <CircleAlert :size="20" />
      <span>{{ validationError || skillStore.error }}</span>
      <button v-if="skillStore.error && !skillStore.installing && !skillStore.deletingName" type="button" @click="refreshSkills">重试</button>
    </div>

    <div v-if="notice" class="skill-manager__notice" role="status">
      <CheckCircle2 :size="20" /> {{ notice }}
    </div>

    <div class="skill-manager__list" :aria-busy="skillStore.loading">
      <div v-if="skillStore.loading && !skillStore.skills.length" class="skill-manager__empty">
        <LoaderCircle :size="24" class="is-spinning" />
        <span>正在加载技能</span>
      </div>

      <div v-else-if="!visibleSkills.length" class="skill-manager__empty">
        <Wrench :size="24" />
        <span>{{ emptyLabel }}</span>
      </div>

      <article v-for="skill in visibleSkills" v-else :key="`${skill.scope}:${skill.name}`" class="skill-row">
        <span class="skill-row__icon" :class="`skill-row__icon--${skill.scope}`">
          <FileArchive v-if="skill.resourceCount > 0" :size="21" />
          <FileText v-else :size="21" />
        </span>

        <div class="skill-row__content">
          <div class="skill-row__heading">
            <strong>{{ skill.name }}</strong>
            <span :class="`skill-row__scope skill-row__scope--${skill.scope}`">
              <UserRound v-if="skill.scope === 'user'" :size="12" />
              <ShieldCheck v-else :size="12" />
              {{ skill.scope === 'user' ? '我的' : '系统' }}
            </span>
            <code class="skill-row__command" title="在对话输入框中输入该指令即可使用">/{{ skill.name }}</code>
          </div>
          <p>{{ skill.description || '暂无描述' }}</p>
          <div class="skill-row__meta">
            <span>{{ sourceLabel(skill) }}</span>
            <i />
            <span>{{ skill.resourceCount || 0 }} 个资源</span>
            <template v-if="formatInstalledAt(skill.installedAt)">
              <i />
              <time>{{ formatInstalledAt(skill.installedAt) }}</time>
            </template>
          </div>
        </div>

        <button
          class="skill-row__use"
          type="button"
          :aria-label="`使用技能 ${skill.name}`"
          :title="`使用 ${skill.name}`"
          @click="emit('use', skill)"
        >
          <Play :size="13" :stroke-width="2.4" />
          使用
        </button>

        <button
          v-if="skill.deletable && skill.scope === 'user'"
          class="skill-row__delete"
          type="button"
          :disabled="Boolean(skillStore.deletingName)"
          :aria-label="`删除 ${skill.name}`"
          :title="`删除 ${skill.name}`"
          @click="pendingDelete = skill"
        >
          <LoaderCircle v-if="skillStore.deletingName === skill.name" :size="17" class="is-spinning" />
          <Trash2 v-else :size="17" />
        </button>
        <span v-else class="skill-row__protected" title="系统技能由管理员维护"><ShieldCheck :size="20" /></span>
      </article>
    </div>

    <div v-if="pendingDelete" class="skill-confirm" role="presentation" @click.self="pendingDelete = null">
      <section role="dialog" aria-modal="true" aria-labelledby="skill-delete-title">
        <button class="skill-confirm__close" type="button" aria-label="关闭" @click="pendingDelete = null"><X :size="21" /></button>
        <span class="skill-confirm__icon"><Trash2 :size="25" /></span>
        <h2 id="skill-delete-title">删除技能</h2>
        <p>确定删除“{{ pendingDelete.name }}”吗？其个人沙箱资源将一并移除。</p>
        <span v-if="skillStore.error" class="skill-confirm__error">{{ skillStore.error }}</span>
        <div>
          <button type="button" :disabled="Boolean(skillStore.deletingName)" @click="pendingDelete = null">取消</button>
          <button class="skill-confirm__danger" type="button" :disabled="Boolean(skillStore.deletingName)" @click="confirmDelete">
            <LoaderCircle v-if="skillStore.deletingName" :size="18" class="is-spinning" />
            {{ skillStore.deletingName ? '正在删除' : '确认删除' }}
          </button>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.skill-manager {
  position: relative;
  display: flex;
  min-height: 0;
  height: 100%;
  flex-direction: column;
  color: #20242a;
}

.skill-manager__header,
.skill-manager__commands,
.skill-manager__toolbar,
.skill-manager__tabs,
.skill-manager__alert,
.skill-manager__notice,
.skill-row,
.skill-row__heading,
.skill-row__meta,
.skill-confirm section > div {
  display: flex;
  align-items: center;
}

.skill-manager__header {
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 22px;
  border-bottom: 1px solid #e5e7eb;
}

.skill-manager__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #4e765a;
  font-size: 13px;
  font-weight: 750;
  text-transform: uppercase;
}

.skill-manager__title h1 {
  margin: 6px 0 0;
  color: #171a1f;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 0;
  line-height: 1.1;
}

.skill-manager__title p {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 9px 0 0;
  color: #727983;
  font-size: 14px;
  font-weight: 550;
  white-space: nowrap;
}

.skill-manager__title p i,
.skill-row__meta i {
  width: 4px;
  height: 4px;
  flex: 0 0 auto;
  border-radius: 50%;
  background: #c4c8ce;
}

.skill-manager__commands {
  gap: 8px;
  flex: 0 0 auto;
}

.skill-manager button {
  border: 0;
  cursor: pointer;
  font-family: inherit;
}

.skill-manager button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.skill-manager__refresh {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border: 1px solid #dfe2e6 !important;
  border-radius: 6px;
  background: #ffffff;
  color: #555d67;
}

.skill-manager__install {
  display: inline-flex;
  min-height: 40px;
  align-items: center;
  gap: 7px;
  padding: 0 14px;
  border-radius: 6px;
  background: #315f42;
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
}

.skill-manager__toolbar {
  justify-content: space-between;
  gap: 18px;
  padding: 16px 0 12px;
}

.skill-manager__tabs {
  gap: 4px;
  padding: 4px;
  border: 1px solid #e1e4e8;
  border-radius: 6px;
  background: #f4f5f6;
}

.skill-manager__tabs button {
  min-width: 60px;
  min-height: 32px;
  padding: 0 12px;
  border-radius: 4px;
  background: transparent;
  color: #69717b;
  font-size: 13px;
  font-weight: 650;
}

.skill-manager__tabs button.is-active {
  background: #FFF4F2;
  color: #20242a;
  box-shadow: 0 1px 3px rgba(24, 30, 38, 0.1);
}

.skill-manager__sandbox {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #548063;
  font-size: 13px;
  font-weight: 650;
}

.skill-manager__alert,
.skill-manager__notice {
  gap: 8px;
  min-height: 40px;
  margin-bottom: 10px;
  padding: 0 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 650;
}

.skill-manager__alert {
  border: 1px solid #f0c9d0;
  background: #fff7f8;
  color: #a43a4e;
}

.skill-manager__alert span {
  min-width: 0;
  flex: 1;
}

.skill-manager__alert button {
  padding: 7px 10px;
  border-radius: 6px;
  background: transparent;
  color: inherit;
  font-weight: 800;
}

.skill-manager__notice {
  border: 1px solid #cce2d2;
  background: #f3faf5;
  color: #3e724d;
}

.skill-manager__list {
  min-height: 0;
  flex: 1 1 auto;
  overflow-y: auto;
  border-top: 1px solid #e5e7eb;
  scrollbar-color: #c7cbd1 transparent;
  scrollbar-width: thin;
}

.skill-manager__empty {
  display: grid;
  min-height: 180px;
  place-content: center;
  justify-items: center;
  gap: 10px;
  color: #8b929b;
  font-size: 14px;
  font-weight: 600;
}

.skill-row {
  min-height: 88px;
  gap: 14px;
  padding: 15px 6px 15px 4px;
  border-bottom: 1px solid #e7e9ec;
}

.skill-row__icon {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 6px;
}

.skill-row__icon--user {
  background: #e9f4ec;
  color: #3c7650;
}

.skill-row__icon--system {
  background: #eef0f4;
  color: #59616c;
}

.skill-row__content {
  min-width: 0;
  flex: 1;
}

.skill-row__heading {
  gap: 9px;
}

.skill-row__heading strong {
  min-width: 0;
  overflow: hidden;
  color: #20242a;
  font-size: 17px;
  font-weight: 750;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-row__scope {
  display: inline-flex;
  min-height: 22px;
  align-items: center;
  gap: 4px;
  padding: 0 7px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 700;
}

.skill-row__scope--user {
  background: #e9f4ec;
  color: #3a744e;
}

.skill-row__scope--system {
  background: #eff1f4;
  color: #626a75;
}

.skill-row__command {
  padding: 2px 6px;
  border-radius: 4px;
  background: #f4f5f6;
  color: #7a828d;
  font-family: 'JetBrains Mono', 'SFMono-Regular', Consolas, monospace;
  font-size: 11px;
  font-weight: 500;
  white-space: nowrap;
}

.skill-row__content p {
  margin: 5px 0 0;
  overflow: hidden;
  color: #606872;
  font-size: 14px;
  font-weight: 500;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-row__meta {
  gap: 8px;
  margin-top: 7px;
  color: #8a919a;
  font-size: 12px;
  font-weight: 550;
}

.skill-row__use {
  display: inline-flex;
  min-height: 34px;
  flex: 0 0 auto;
  align-items: center;
  gap: 5px;
  padding: 0 12px;
  border: 1px solid #dfe2e6 !important;
  border-radius: 6px;
  background: #ffffff;
  color: #20242a;
  font-size: 13px;
  font-weight: 650;
}

.skill-row__use:hover {
  border-color: #20242a !important;
  background: #20242a;
  color: #ffffff;
}

.skill-row__delete,
.skill-row__protected {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 6px;
}

.skill-row__delete {
  background: transparent;
  color: #8c6269;
}

.skill-row__delete:hover {
  background: #fff1f3;
  color: #b13449;
}

.skill-row__protected {
  color: #a1a7af;
}

.skill-confirm {
  position: absolute;
  z-index: 20;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 30px;
  background: rgba(31, 36, 43, 0.28);
  backdrop-filter: blur(3px);
}

.skill-confirm section {
  position: relative;
  width: min(520px, 100%);
  padding: 34px;
  border: 1px solid #e1e3e6;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 28px 80px rgba(31, 36, 43, 0.2);
}

.skill-confirm__close {
  position: absolute;
  top: 14px;
  right: 14px;
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 7px;
  background: transparent;
  color: #69717b;
}

.skill-confirm__icon {
  display: grid;
  width: 50px;
  height: 50px;
  place-items: center;
  border-radius: 8px;
  background: #fff0f2;
  color: #ad354a;
}

.skill-confirm h2 {
  margin: 20px 0 0;
  color: #20242a;
  font-size: 27px;
  font-weight: 900;
  letter-spacing: 0;
}

.skill-confirm p {
  margin: 12px 0 0;
  color: #68707a;
  font-size: 18px;
  font-weight: 600;
  line-height: 1.6;
}

.skill-confirm__error {
  display: block;
  margin-top: 12px;
  color: #ad354a;
  font-size: 16px;
  font-weight: 700;
}

.skill-confirm section > div {
  justify-content: flex-end;
  gap: 10px;
  margin-top: 26px;
}

.skill-confirm section > div button {
  display: inline-flex;
  min-height: 46px;
  align-items: center;
  gap: 8px;
  padding: 0 18px;
  border: 1px solid #dfe2e6;
  border-radius: 7px;
  background: #ffffff;
  color: #4c535d;
  font-size: 17px;
  font-weight: 800;
}

.skill-confirm section > div .skill-confirm__danger {
  border-color: #a9364b;
  background: #a9364b;
  color: #ffffff;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.is-spinning {
  animation: skill-spin 850ms linear infinite;
}

.skill-manager--compact .skill-manager__header {
  align-items: flex-start;
  gap: 12px;
  padding-bottom: 15px;
}

.skill-manager--compact .skill-manager__title h1 {
  margin-top: 5px;
  font-size: 27px;
}

.skill-manager--compact .skill-manager__eyebrow {
  gap: 5px;
  font-size: 12px;
}

.skill-manager--compact .skill-manager__title p {
  gap: 6px;
  margin-top: 6px;
  font-size: 12px;
}

.skill-manager--compact .skill-manager__commands {
  gap: 10px;
}

.skill-manager--compact .skill-manager__refresh {
  width: 40px;
  height: 40px;
}

.skill-manager--compact .skill-manager__install {
  min-height: 40px;
  gap: 6px;
  padding: 0 11px;
  font-size: 13px;
}

.skill-manager--compact .skill-manager__toolbar {
  align-items: flex-start;
  gap: 8px;
  padding: 12px 0 10px;
}

.skill-manager--compact .skill-manager__sandbox {
  font-size: 11px;
}

.skill-manager--compact .skill-manager__tabs button {
  min-width: 54px;
  min-height: 31px;
  padding: 0 9px;
  font-size: 12px;
}

.skill-manager--compact .skill-manager__alert,
.skill-manager--compact .skill-manager__notice {
  min-height: 38px;
  margin-bottom: 9px;
  padding: 7px 10px;
  font-size: 12px;
}

.skill-manager--compact .skill-row {
  min-height: 86px;
  gap: 10px;
  padding: 13px 2px;
}

.skill-manager--compact .skill-row__icon {
  width: 40px;
  height: 40px;
}

.skill-manager--compact .skill-row__icon svg {
  width: 20px;
  height: 20px;
}

.skill-manager--compact .skill-row__heading strong {
  font-size: 15px;
}

.skill-manager--compact .skill-row__scope {
  min-height: 22px;
  padding: 0 6px;
  font-size: 10px;
}

.skill-manager--compact .skill-row__content p {
  margin-top: 5px;
  font-size: 12px;
}

.skill-manager--compact .skill-row__meta {
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
  font-size: 10px;
}

.skill-manager--compact .skill-row__use {
  min-height: 32px;
  padding: 0 9px;
  font-size: 12px;
}

.skill-manager--compact .skill-row__command {
  display: none;
}

.skill-manager--compact .skill-row__delete,
.skill-manager--compact .skill-row__protected {
  width: 36px;
  height: 36px;
}

.skill-manager--compact .skill-confirm {
  padding: 18px;
}

.skill-manager--compact .skill-confirm section {
  padding: 24px;
}

.skill-manager--compact .skill-confirm h2 {
  margin-top: 14px;
  font-size: 20px;
}

.skill-manager--compact .skill-confirm p {
  margin-top: 8px;
  font-size: 14px;
}

.skill-manager--compact .skill-confirm section > div button {
  min-height: 40px;
  padding: 0 13px;
  font-size: 13px;
}

@keyframes skill-spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 560px) {
  .skill-manager__header {
    align-items: flex-start;
  }

  .skill-manager__commands {
    flex-direction: column-reverse;
    align-items: flex-end;
  }

  .skill-manager--compact .skill-manager__commands {
    flex-direction: row;
    align-items: center;
  }

  .skill-manager__toolbar {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }
}

/* Skill management follows the same shadcn primitives as the chat surface. */
.skill-manager {
  --skill-background: var(--sh-background, #fafafa);
  --skill-foreground: var(--sh-foreground, #18181b);
  --skill-card: var(--sh-card, #ffffff);
  --skill-muted: var(--sh-muted, #f4f4f5);
  --skill-muted-foreground: var(--sh-muted-foreground, #71717a);
  --skill-border: var(--sh-border, #e4e4e7);
  --skill-primary: var(--sh-primary, #18181b);
  --skill-primary-foreground: var(--sh-primary-foreground, #fafafa);
  --skill-ring: var(--sh-ring, #a1a1aa);
  color: var(--skill-foreground);
}

.skill-manager__header {
  gap: 16px;
  padding-bottom: 18px;
  border-bottom-color: var(--skill-border);
}

.skill-manager__eyebrow {
  color: var(--skill-muted-foreground);
  font-size: 11px;
  font-weight: 650;
}

.skill-manager__title h1 {
  color: var(--skill-foreground);
  font-size: 26px;
  font-weight: 700;
}

.skill-manager__title p {
  color: var(--skill-muted-foreground);
  font-size: 12px;
}

.skill-manager__refresh,
.skill-manager__install,
.skill-manager__tabs,
.skill-manager__tabs button,
.skill-manager__alert,
.skill-manager__notice,
.skill-row__icon,
.skill-row__scope,
.skill-row__delete,
.skill-row__protected,
.skill-confirm section,
.skill-confirm__close,
.skill-confirm section > div button {
  border-radius: 6px;
}

.skill-manager__refresh {
  width: 36px;
  height: 36px;
  border-color: var(--skill-border) !important;
  background: var(--skill-card);
  color: var(--skill-muted-foreground);
}

.skill-manager__refresh:hover {
  border-color: var(--skill-ring) !important;
  background: var(--skill-muted);
  color: var(--skill-foreground);
}

.skill-manager__install {
  min-height: 36px;
  padding: 0 12px;
  border: 1px solid var(--skill-primary);
  background: var(--skill-primary);
  color: var(--skill-primary-foreground);
  font-size: 12px;
  font-weight: 600;
}

.skill-manager__install:hover {
  background: #27272a;
}

.skill-manager__toolbar {
  padding: 14px 0 10px;
}

.skill-manager__tabs {
  gap: 2px;
  padding: 3px;
  border-color: var(--skill-border);
  background: var(--skill-muted);
}

.skill-manager__tabs button {
  min-width: 52px;
  min-height: 28px;
  padding: 0 10px;
  color: var(--skill-muted-foreground);
  font-size: 12px;
  font-weight: 550;
}

.skill-manager__tabs button.is-active {
  background: var(--skill-card);
  color: var(--skill-foreground);
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.1);
}

.skill-manager__sandbox {
  color: var(--skill-muted-foreground);
  font-size: 12px;
  font-weight: 550;
}

.skill-manager__alert,
.skill-manager__notice {
  min-height: 36px;
  margin-bottom: 8px;
  border-radius: 6px;
  font-size: 12px;
}

.skill-manager__alert {
  border-color: #fecaca;
  background: #fef2f2;
  color: #b91c1c;
}

.skill-manager__notice {
  border-color: var(--skill-border);
  background: var(--skill-muted);
  color: var(--skill-foreground);
}

.skill-manager__list {
  border-top-color: var(--skill-border);
}

.skill-row {
  min-height: 76px;
  gap: 12px;
  padding: 12px 4px;
  border-bottom-color: var(--skill-border);
}

.skill-row__icon {
  width: 38px;
  height: 38px;
  background: var(--skill-muted);
  color: var(--skill-muted-foreground);
}

.skill-row__icon--user,
.skill-row__scope--user {
  background: var(--skill-muted);
  color: var(--skill-foreground);
}

.skill-row__icon--system,
.skill-row__scope--system {
  background: #fafafa;
  color: var(--skill-muted-foreground);
}

.skill-row__heading strong {
  color: var(--skill-foreground);
  font-size: 14px;
  font-weight: 650;
}

.skill-row__scope {
  min-height: 20px;
  padding: 0 6px;
  font-size: 10px;
  font-weight: 600;
}

.skill-row__content p {
  color: var(--skill-muted-foreground);
  font-size: 12px;
}

.skill-row__meta {
  color: #a1a1aa;
  font-size: 10px;
}

.skill-row__delete:hover {
  background: #fef2f2;
  color: #b91c1c;
}

.skill-confirm {
  background: rgba(24, 24, 27, 0.28);
  backdrop-filter: blur(2px);
}

.skill-confirm section {
  padding: 26px;
  border-color: var(--skill-border);
  background: var(--skill-card);
  box-shadow: 0 20px 45px rgba(24, 24, 27, 0.16);
}

.skill-confirm__icon {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  background: #fef2f2;
  color: #b91c1c;
}

.skill-confirm h2 {
  margin-top: 16px;
  color: var(--skill-foreground);
  font-size: 22px;
  font-weight: 700;
}

.skill-confirm p {
  margin-top: 8px;
  color: var(--skill-muted-foreground);
  font-size: 14px;
  font-weight: 450;
}

.skill-confirm section > div button {
  min-height: 38px;
  padding: 0 14px;
  border-color: var(--skill-border);
  background: var(--skill-card);
  color: var(--skill-foreground);
  font-size: 13px;
  font-weight: 600;
}

.skill-confirm section > div button:hover {
  background: var(--skill-muted);
}

.skill-confirm section > div .skill-confirm__danger {
  border-color: #b91c1c;
  background: #b91c1c;
  color: #ffffff;
}

.skill-confirm section > div .skill-confirm__danger:hover {
  border-color: #991b1b;
  background: #991b1b;
}
</style>
