import { computed, onMounted, ref } from 'vue';

import { useAuthStore } from '@/stores/auth';

/**
 * AI 页面共用的「请先登录」弹窗状态。
 * 桌面端、移动端与技能管理各自调用 useAiAuth，通过模块级 ref 共享同一份状态。
 */
export const aiLoginPromptVisible = ref(false);

export const openAiLoginPrompt = () => {
  aiLoginPromptVisible.value = true;
};

export const closeAiLoginPrompt = () => {
  aiLoginPromptVisible.value = false;
};

/** NOFRAME 站内 AI 页面与现有登录态的桥接。 */
export const useAiAuth = () => {
  const auth = useAuthStore();

  onMounted(() => {
    if (auth.isLoggedIn) {
      void auth.fetchMe().catch(() => undefined);
    }
  });

  const currentUser = computed(() => {
    const user = auth.user;
    if (!user) return null;
    return {
      userId: user.id,
      nickname: user.nickname,
      accountNo: user.username || '',
      avatarUrl: user.avatar || '',
    };
  });

  const isLoggedIn = computed(() => auth.isLoggedIn);

  const displayUserName = computed(() => (
    auth.user?.nickname?.trim()
    || auth.user?.username?.trim()
    || auth.user?.email?.trim()
    || '访客'
  ));

  const displayUserAccount = computed(() => {
    if (!auth.isLoggedIn) return '未登录 · 点击登录';
    if (auth.user?.username) return `@${auth.user.username}`;
    return auth.user?.email || '已登录';
  });

  const displayUserAvatar = computed(() => auth.user?.avatar?.trim() || '/ai-user-default.svg');

  /** 未登录时拦截操作并弹出登录提示，已登录直接放行。 */
  const ensureAuthenticated = async () => {
    if (auth.isLoggedIn) return true;
    openAiLoginPrompt();
    return false;
  };

  const logout = async () => {
    await auth.logout();
  };

  return {
    currentUser,
    isLoggedIn,
    displayUserName,
    displayUserAccount,
    displayUserAvatar,
    loginPromptVisible: aiLoginPromptVisible,
    ensureAuthenticated,
    logout,
  };
};
