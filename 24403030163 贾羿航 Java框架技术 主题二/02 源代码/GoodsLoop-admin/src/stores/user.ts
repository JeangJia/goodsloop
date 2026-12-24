import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { adminLoginApi, adminLogoutApi, getAdminMeApi } from '@/api/auth'
import type { LoginForm, LoginVO, UserVO } from '@/types/user'
import { clearToken, getToken, setToken } from '@/utils/auth'

const USER_KEY = 'goodsloop_admin_user'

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

export const useUserStore = defineStore('adminUser', () => {
  const token = ref(getToken())
  const profile = ref<UserVO | null>(loadUser())

  const isAdmin = computed(() => profile.value?.role === 'ADMIN')
  const isHandover = computed(() => profile.value?.role === 'HANDOVER')
  const homePath = computed(() => (isHandover.value ? '/audit' : '/dashboard'))
  const displayName = computed(
    () => profile.value?.realName || profile.value?.username || (isHandover.value ? '交接员' : '管理员'),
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
    const data: LoginVO = await adminLoginApi(form)
    token.value = data.token
    setToken(data.token)
    persist({
      id: data.id,
      username: data.username,
      realName: data.realName,
      role: data.role,
      avatar: data.avatar,
      status: 1,
    })
    await fetchMe()
    return data
  }

  async function fetchMe() {
    const user = await getAdminMeApi()
    persist(user)
    return user
  }

  async function logout(revoke = true) {
    // 先等待注销请求发出，避免本地令牌先被清空导致请求不带 token
    if (revoke && token.value) {
      try {
        await adminLogoutApi()
      } catch {
        // 网络异常或令牌已失效时仍需完成本地退出
      }
    }
    clearToken()
    token.value = ''
    persist(null)
  }

  return { token, profile, displayName, isAdmin, isHandover, homePath, login, fetchMe, logout }
})
