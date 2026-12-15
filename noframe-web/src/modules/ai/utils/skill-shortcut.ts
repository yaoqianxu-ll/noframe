/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type { AiSkillShortcut } from '@/shared/types/ai';

const normalizeText = (value: unknown) => (typeof value === 'string' ? value.trim() : typeof value === 'number' ? String(value).trim() : '');

export const normalizeSkillShortcut = (skill: Partial<AiSkillShortcut> | null | undefined): AiSkillShortcut | null => {
  if (!skill) return null;
  const name = normalizeText(skill.name);
  if (!name) return null;
  const source = normalizeText(skill.source) || normalizeText(skill.scope) || 'system';
  return {
    ...skill,
    id: skill.id ?? name,
    name,
    description: normalizeText(skill.description),
    source,
    scope: (skill.scope as AiSkillShortcut['scope']) || (source === 'user' ? 'user' : 'system'),
    resourceCount: typeof skill.resourceCount === 'number' ? skill.resourceCount : 0,
    deletable: typeof skill.deletable === 'boolean' ? skill.deletable : source === 'user',
    command: normalizeText(skill.command) || `/${name}`,
    installed: typeof skill.installed === 'boolean' ? skill.installed : source === 'user',
    keyword: normalizeText(skill.keyword) || name,
  };
};

export const normalizeSkillShortcuts = (skills: Array<Partial<AiSkillShortcut> | null | undefined> | undefined) =>
  (Array.isArray(skills) ? skills : [])
    .map(normalizeSkillShortcut)
    .filter((skill): skill is AiSkillShortcut => Boolean(skill))
    .sort((left, right) => {
      const scopeCompare = Number(!!right.installed) - Number(!!left.installed);
      if (scopeCompare !== 0) return scopeCompare;
      const nameCompare = left.name.localeCompare(right.name, 'zh-Hans-CN');
      if (nameCompare !== 0) return nameCompare;
      return (left.command ?? '').localeCompare(right.command ?? '', 'zh-Hans-CN');
    });

export const parseSkillShortcutDraft = (value: string) => {
  const trimmedStart = value.trimStart();
  if (!trimmedStart.startsWith('/')) {
    return {
      active: false,
      command: '',
      query: '',
      remainder: value,
    };
  }

  const token = trimmedStart.slice(1);
  const [commandToken = '', ...restTokens] = token.split(/\s+/);
  const command = commandToken.trim();
  const query = command;
  const remainder = restTokens.join(' ').trim();
  return {
    active: true,
    command: command ? `/${command}` : '/',
    query,
    remainder,
  };
};

export const filterSkillShortcuts = (skills: AiSkillShortcut[], query: string) => {
  const normalized = query.trim().toLowerCase();
  if (!normalized) return skills.slice();

  return skills.filter((skill) => {
    const haystack = [
      skill.name,
      skill.description,
      skill.command,
      skill.keyword,
      skill.source,
      skill.scope,
    ].join(' ').toLowerCase();
    return haystack.includes(normalized);
  });
};

export const buildSkillShortcutMetadata = (skill: AiSkillShortcut | null | undefined, skillQuery?: string) => {
  if (!skill) return undefined;
  const metadata: Record<string, unknown> = {
    selectedSkill: skill.name,
    selectedSkillSource: skill.source || skill.scope || (skill.installed ? 'user' : 'system'),
    skillCommand: skill.command || `/${skill.name}`,
  };
  const query = normalizeText(skillQuery);
  if (query) metadata.skillQuery = query;
  return metadata;
};
