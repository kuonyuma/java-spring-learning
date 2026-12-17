import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi, notificationApi } from '@/api'
import { tokenStorage } from '@/api/http'
import type { AuthResponse, UserProfile } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<UserProfile | null>(null)
  const unreadCount = ref(0)
  const initialized = ref(false)

  const isLoggedIn = computed(() => Boolean(user.value && tokenStorage.getAccess()))
  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  function setSession(res: AuthResponse) {
    tokenStorage.setTokens(res.accessToken, res.refreshToken)
    user.value = res.user
    initialized.value = true
    refreshUnread()
  }

  async function initSession() {
    if (initialized.value) return
    const token = tokenStorage.getAccess()
    if (!token) {
      initialized.value = true
      return
    }
    try {
      const res = await authApi.me()
      user.value = res.data
      await refreshUnread()
    } catch {
      tokenStorage.clear()
      user.value = null
    } finally {
      initialized.value = true
    }
  }

  async function refreshProfile() {
    if (!tokenStorage.getAccess()) return
    const res = await authApi.me()
    user.value = res.data
  }

  async function refreshUnread() {
    if (!tokenStorage.getAccess()) {
      unreadCount.value = 0
      return
    }
    try {
      const res = await notificationApi.unreadCount()
      unreadCount.value = res.data.count
    } catch {
      // ignore transient error
    }
  }

  async function logout() {
    try {
      await authApi.logout(tokenStorage.getRefresh())
    } catch {
      // ignore
    } finally {
      tokenStorage.clear()
      user.value = null
      unreadCount.value = 0
    }
  }

  return {
    user,
    unreadCount,
    initialized,
    isLoggedIn,
    isAdmin,
    setSession,
    initSession,
    refreshProfile,
    refreshUnread,
    logout
  }
})
