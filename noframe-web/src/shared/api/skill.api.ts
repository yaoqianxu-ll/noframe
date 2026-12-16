import { request } from '@/api/http';
import type { AiSkill, AiSkillShortcut } from '@/shared/types/ai';

const envelope = async <T>(pending: Promise<T>) => ({
  code: 200,
  data: await pending,
  message: '操作成功',
});

export const getAiSkills = () => envelope(request<AiSkill[]>({ url: '/ai/skills' }));

export const getAiSkillShortcuts = (query = '', limit = 10) => envelope(
  request<AiSkillShortcut[]>({
    url: '/ai/skills/shortcuts',
    params: { query: query.trim() || undefined, limit },
  }),
);

export const installAiSkill = async (file: File): Promise<{ code: number; data: AiSkill; message: string }> => {
  const form = new FormData();
  form.append('file', file);
  return envelope(request<AiSkill>({
    url: '/ai/skills',
    method: 'POST',
    data: form,
  }));
};

export const deleteAiSkill = async (name: string): Promise<void> => {
  await request<void>({
    url: `/ai/skills/${encodeURIComponent(name)}`,
    method: 'DELETE',
  });
};
