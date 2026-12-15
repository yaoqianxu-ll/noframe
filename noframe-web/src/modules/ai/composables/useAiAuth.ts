import { computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';

import { useAuthStore } from '@/stores/auth';

/** NOFRAME 站内 AI 页面与现有登录态的桥接。 */
export const useAiAuth = () => {
  const auth = useAuthStore();
  const router = useRouter();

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

  const ensureAuthenticated = async () => true;

  const handleUserAction = () => {
    void router.push(auth.isLoggedIn ? '/profile' : { path: '/login', query: { redirect: '/ask' } });
  };

  return {
    currentUser,
    isLoggedIn,
    displayUserName,
    displayUserAccount,
    displayUserAvatar,
    ensureAuthenticated,
    handleUserAction,
  };
};
