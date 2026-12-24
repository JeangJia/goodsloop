import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import {
  deleteAccountApi,
  getMeApi,
  loginApi,
  logoutApi,
  registerApi,
  updateProfileApi,
} from '@/api/auth'
import type { LoginForm, LoginVO, ProfileForm, RegisterForm, UserVO } from '@/types/user'
import { clearToken, getToken, setToken } from '@/utils/auth'

const USER_KEY = 'goodsloop_user'

function loadUser(): UserVO | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as UserVO
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const profile = ref<UserVO | null>(loadUser())

  const isAdmin = computed(() => profile.value?.role === 'ADMIN')
  const displayName = computed(
    () => profile.value?.nickname || profile.value?.realName || profile.value?.username || '同学',
  )

  function persist(user: UserVO | null) {
    profile.value = user
    if (user) {
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  async function login(form: LoginForm) {
    const data: LoginVO = await loginApi(form)
    token.value = data.token
    setToken(data.token)
    persist({
      id: data.id,
      username: data.username,
      realName: data.realName,
      nickname: data.nickname,
      role: data.role,
      avatar: data.avatar,
      status: 1,
    })
    await fetchMe()
    return data
  }

  async function register(form: RegisterForm) {
    // 注册只创建账号，不自动保存登录态；注册完成后回到登录页
    return registerApi(form)
  }

  async function updateProfile(form: ProfileForm) {
    const user = await updateProfileApi(form)
    persist(user)
    return user
  }

  async function fetchMe() {
    const user = await getMeApi()
    persist(user)
    return user
  }

  async function deleteAccount(password: string) {
    await deleteAccountApi({ password })
    // 账号已从服务端删除，不能再调用注销接口，只清理本地登录态
    await logout(false)
  }

  async function logout(revoke = true) {
    // 必须先等待注销请求携带当前令牌发出，再清理本地状态；否则 axios 拦截器读不到 token
    if (revoke && token.value) {
      try {
        await logoutApi()
      } catch {
        // 网络异常或令牌已失效时仍需完成本地退出
      }
    }
    clearToken()
    token.value = ''
    persist(null)
  }

  return {
    token,
    profile,
    isAdmin,
    displayName,
    login,
    register,
    fetchMe,
    updateProfile,
    deleteAccount,
    logout,
  }
})
