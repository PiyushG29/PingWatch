import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '../api'
import type { User } from '../types/models'

export const useAuth = defineStore('auth', () => {
  const user = ref<User | null>(null)
  let checked = false
  async function load() {
    if (checked) return
    try { user.value = (await authApi.me()).data } catch { user.value = null }
    checked = true
  }
  function set(u: User | null) { user.value = u; checked = true }
  return { user, load, set }
})
