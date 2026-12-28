<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api'
import { errorText } from '../api/client'
import { useAuth } from '../stores/auth'
import { useToast } from '../composables/useToast'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
const props = defineProps<{ register: boolean }>()
const route = useRoute()
const router = useRouter()
const auth = useAuth()
const { fail } = useToast()
const name = ref('')
const email = ref('')
const password = ref('')
const busy = ref(false)
const errors = ref<Record<string, string>>({})
async function submit() {
  errors.value = {}
  if (props.register && !name.value.trim()) errors.value.name = 'Enter your name.'
  if (!email.value.trim()) errors.value.email = 'Enter your email address.'
  else if (!/^\S+@\S+\.\S+$/.test(email.value.trim())) errors.value.email = 'Enter a valid email address.'
  if (!password.value) errors.value.password = 'Enter your password.'
  else if (props.register && password.value.length < 8) errors.value.password = 'Use at least 8 characters.'
  if (Object.keys(errors.value).length) return

  busy.value = true
  try {
    const r = props.register
      ? await authApi.register(name.value, email.value, password.value)
      : await authApi.login(email.value, password.value)
    auth.set(r.data)
    const next = String(route.query.next || '/projects')
    await router.push(next.startsWith('/') && !next.startsWith('//') ? next : '/projects')
  } catch (e) {
    const message = errorText(e)
    if (/email|registered/i.test(message)) errors.value.email = message
    else if (/password|invalid/i.test(message)) errors.value.password = message
    else errors.value.form = message
    fail(e)
  } finally { busy.value = false }
}
</script>

<template>
  <section class="auth-card panel">
    <div class="brand">PingWatch</div>
    <h1>{{ register ? 'Create an account' : 'Sign in' }}</h1>
    <p class="muted">Monitor your websites and APIs in one place.</p>
    <form @submit.prevent="submit">
      <label v-if="register" for="auth-name">Name</label>
      <InputText v-if="register" id="auth-name" v-model="name" maxlength="100" :invalid="!!errors.name" />
      <small v-if="errors.name" class="field-error">{{ errors.name }}</small>
      <label for="auth-email">Email</label>
      <InputText id="auth-email" v-model="email" type="email" autocomplete="email" :invalid="!!errors.email" />
      <small v-if="errors.email" class="field-error">{{ errors.email }}</small>
      <label for="auth-password">Password</label>
      <InputText id="auth-password" v-model="password" type="password" autocomplete="current-password" maxlength="72" :invalid="!!errors.password" />
      <small v-if="errors.password" class="field-error">{{ errors.password }}</small>
      <small v-if="errors.form" class="field-error">{{ errors.form }}</small>
      <Button type="submit" :disabled="busy" class="full" :label="busy ? 'Please wait...' : register ? 'Register' : 'Sign in'" />
    </form>
    <p class="muted">{{ register ? 'Already registered?' : 'New to PingWatch?' }}
      <RouterLink :to="{ path: register ? '/login' : '/register', query: route.query }">{{ register ? 'Sign in' : 'Create account' }}</RouterLink>
    </p>
  </section>
</template>
