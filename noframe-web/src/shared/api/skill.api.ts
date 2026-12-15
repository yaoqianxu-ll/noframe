import type { AiSkill, AiSkillShortcut } from '@/shared/types/ai';

const emptyResponse = <T>(data: T) => Promise.resolve({ code: 0, data, message: 'success' });

export const getAiSkills = () => emptyResponse<AiSkill[]>([]);

export const getAiSkillShortcuts = (_query = '', _limit = 10) => emptyResponse<AiSkillShortcut[]>([]);

export const installAiSkill = async (_file: File): Promise<{ code: number; data: AiSkill; message: string }> => {
  throw new Error('当前 NOFRAME AI 暂不支持安装技能');
};

export const deleteAiSkill = async (_name: string): Promise<void> => {
  throw new Error('当前 NOFRAME AI 暂不支持删除技能');
};
