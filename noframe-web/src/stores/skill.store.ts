/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import { defineStore } from 'pinia';

import { deleteAiSkill, getAiSkills, installAiSkill } from '@/shared/api/skill.api';
import type { AiSkill } from '@/shared/types/ai';

const byScopeAndName = (left: AiSkill, right: AiSkill) => {
  if (left.scope !== right.scope) return left.scope === 'user' ? -1 : 1;
  return left.name.localeCompare(right.name, 'zh-CN');
};

const normalizeSkill = (skill: AiSkill): AiSkill | null => {
  const rawScope = String(skill.scope ?? '').toLowerCase();
  if (rawScope !== 'user' && rawScope !== 'system') return null;
  const scope = rawScope;
  return {
    ...skill,
    id: skill.id ?? `${scope}:${skill.name}`,
    name: String(skill.name ?? '').trim(),
    description: String(skill.description ?? '').trim(),
    source: String(skill.source ?? '').trim(),
    resourceCount: Number.isFinite(Number(skill.resourceCount)) ? Number(skill.resourceCount) : 0,
    scope,
    deletable: scope === 'user' && Boolean(skill.deletable),
  };
};

const normalizeSkills = (skills: AiSkill[]) => skills.map(normalizeSkill)
  .filter((skill): skill is AiSkill => Boolean(skill?.name))
  .sort(byScopeAndName);

const systemSkillsOnly = (skills?: AiSkill[]) => normalizeSkills(skills ?? []).filter((skill) => skill.scope === 'system');

const mergeSystemSkills = (current: AiSkill[], incoming?: AiSkill[]) => {
  const userSkills = current.filter((skill) => skill.scope === 'user');
  return [...userSkills, ...systemSkillsOnly(incoming)].sort(byScopeAndName);
};

const errorMessage = (error: unknown, fallback: string) => {
  const message = error instanceof Error ? error.message.trim() : '';
  return message && !/^(?:ok|error)$/i.test(message) ? message : fallback;
};

const replaceSkill = (skills: AiSkill[], skill: AiSkill) => {
  const normalized = normalizeSkill(skill);
  if (!normalized) return skills;
  const next = skills.filter((item) => item.name !== normalized.name || item.scope !== normalized.scope);
  next.push(normalized);
  return next.sort(byScopeAndName);
};

export const useSkillStore = defineStore('agent-skills', {
  state: () => ({
    skills: [] as AiSkill[],
    loading: false,
    installing: false,
    deletingName: null as string | null,
    initialized: false,
    error: null as string | null,
    ownerId: null as number | null,
    refreshEpoch: 0,
    installEpoch: 0,
    deleteEpoch: 0,
  }),
  actions: {
    hydrate(skills?: AiSkill[]) {
      if (!skills) return;
      this.skills = mergeSystemSkills(this.skills, skills);
      this.initialized = true;
    },

    activateOwner(ownerId: number | null, initialSkills?: AiSkill[]) {
      const changed = this.ownerId !== ownerId;
      this.ownerId = ownerId;

      if (changed) {
        this.refreshEpoch += 1;
        this.installEpoch += 1;
        this.deleteEpoch += 1;
        this.skills = systemSkillsOnly(initialSkills ?? this.skills);
        this.error = null;
        this.loading = false;
        this.installing = false;
        this.deletingName = null;
      } else if (initialSkills) {
        this.skills = mergeSystemSkills(this.skills, initialSkills);
      }

      this.initialized = true;
      return changed;
    },

    clearError() {
      this.error = null;
    },

    async refresh() {
      const requestOwnerId = this.ownerId;
      if (requestOwnerId === null) return;
      const operationEpoch = ++this.refreshEpoch;

      this.loading = true;
      this.error = null;
      try {
        const response = await getAiSkills();
        if (this.ownerId !== requestOwnerId || this.refreshEpoch !== operationEpoch) return;
        this.skills = normalizeSkills(response.data ?? []);
        this.initialized = true;
      } catch (error) {
        if (this.ownerId !== requestOwnerId || this.refreshEpoch !== operationEpoch) return;
        this.error = errorMessage(error, '技能列表加载失败');
      } finally {
        if (this.refreshEpoch === operationEpoch) this.loading = false;
      }
    },

    async install(file: File) {
      const requestOwnerId = this.ownerId;
      if (requestOwnerId === null) throw new Error('请先登录后安装技能');
      const operationEpoch = ++this.installEpoch;

      this.installing = true;
      this.error = null;
      try {
        const response = await installAiSkill(file);
        if (this.ownerId !== requestOwnerId || this.installEpoch !== operationEpoch) return null;
        this.skills = replaceSkill(this.skills, response.data);
        this.initialized = true;
        return response.data;
      } catch (error) {
        if (this.ownerId !== requestOwnerId || this.installEpoch !== operationEpoch) return null;
        this.error = errorMessage(error, '技能安装失败');
        throw error;
      } finally {
        if (this.installEpoch === operationEpoch) this.installing = false;
      }
    },

    async remove(skill: AiSkill) {
      if (!skill.deletable || skill.scope !== 'user') return;
      const requestOwnerId = this.ownerId;
      if (requestOwnerId === null) throw new Error('请先登录后删除技能');
      const operationEpoch = ++this.deleteEpoch;

      this.deletingName = skill.name;
      this.error = null;
      try {
        await deleteAiSkill(skill.name);
        if (this.ownerId !== requestOwnerId || this.deleteEpoch !== operationEpoch) return false;
        this.skills = this.skills.filter((item) => item.name !== skill.name || item.scope !== skill.scope);
        return true;
      } catch (error) {
        if (this.ownerId !== requestOwnerId || this.deleteEpoch !== operationEpoch) return false;
        this.error = errorMessage(error, '技能删除失败');
        throw error;
      } finally {
        if (this.deleteEpoch === operationEpoch) this.deletingName = null;
      }
    },
  },
});
