<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { projectApi } from '../api'
import { useToast } from '../composables/useToast'
const route = useRoute()
const router = useRouter()
const { fail, show } = useToast()
const busy = ref(false)
async function accept() {
  busy.value = true
  try { await projectApi.accept(String(route.params.token)); show('Invite accepted'); await router.push('/projects') }
  catch (e) { fail(e) } finally { busy.value = false }
}
</script>

<template>
  <div class="content narrow"><div class="eyebrow">WORKSPACE</div><h1>Project invitation</h1>
    <div class="panel"><p class="muted">Accept this invitation using the account matching the invited email.</p>
      <button :disabled="busy" @click="accept">Accept invitation</button></div></div>
</template>
