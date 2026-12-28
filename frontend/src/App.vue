<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Toast from 'primevue/toast'
import { useAuth } from './stores/auth'
import { useLive } from './stores/live'
import { authApi } from './api'
import { useToast } from './composables/useToast'

const auth = useAuth()
const route = useRoute()
const router = useRouter()
const live = useLive()
const { fail } = useToast()
const shell = computed(() => !!auth.user && !route.meta.public)
const dark = ref(false)

function setDark(value: boolean) {
  dark.value = value
  document.documentElement.classList.toggle('app-dark', value)
  localStorage.setItem('pingwatch-theme', value ? 'dark' : 'light')
}

onMounted(() => setDark(localStorage.getItem('pingwatch-theme') === 'dark'))

function sessionExpired() {
  auth.set(null)
  live.close()
  if (!route.meta.public) router.replace({ path: '/login', query: { next: route.fullPath } })
}

onMounted(() => window.addEventListener('pingwatch:auth-expired', sessionExpired))
onUnmounted(() => window.removeEventListener('pingwatch:auth-expired', sessionExpired))

async function logout() {
  try {
    await authApi.logout()
    auth.set(null)
    live.close()
    await router.push('/login')
  } catch (err) {
    fail(err)
  }
}
</script>

<template>
  <div class="app">
    <header v-if="shell" class="topbar">
      <RouterLink to="/projects" class="brand">PingWatch</RouterLink>
      <nav class="top-links">
        <RouterLink to="/projects" :class="{ current: route.path.startsWith('/projects') }">Projects</RouterLink>
        <RouterLink to="/profile" :class="{ current: route.path === '/profile' }">Profile</RouterLink>
        <Button :label="dark ? 'Light mode' : 'Dark mode'" text @click="setDark(!dark)" />
        <Button label="Sign out" text @click="logout" />
      </nav>
    </header>
    <main :class="shell ? 'main' : 'guest'">
      <RouterView />
    </main>
    <Toast position="bottom-right" />
  </div>
</template>
