<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { publicApi } from '../api'
import type { PublicPage } from '../types/models'
import StatusBadge from '../components/StatusBadge.vue'
import Button from 'primevue/button'
import { dateOnly } from '../utils/date'
const route = useRoute()
const page = ref<PublicPage | null>(null)
const loading = ref(true)
const error = ref(false)
async function load() {
  loading.value = true; error.value = false
  try { page.value = (await publicApi.page(String(route.params.slug))).data }
  catch { error.value = true } finally { loading.value = false }
}
watch(() => route.params.slug, load, { immediate: true })
</script>

<template>
  <div class="content narrow">
    <div class="brand">PingWatch</div>
    <p v-if="loading" class="panel">Loading status...</p>
    <p v-else-if="error" class="panel">Status page unavailable. <Button label="Retry" severity="secondary" outlined @click="load" /></p>
    <template v-else-if="page">
      <h1>{{ page.title }}</h1><div class="banner" :class="{ offline: page.status === 'DOWN' }">{{ page.status === 'OPERATIONAL' ? 'All systems operational' : page.status === 'DOWN' ? 'Service disruption' : 'Status unknown' }}</div>
      <div class="section-head"><h2>Services</h2></div>
      <div v-for="m in page.monitors" :key="m.name" class="panel note">
        <div class="row between"><strong>{{ m.name }}</strong><StatusBadge :status="m.status" /></div>
        <div class="uptime-bar"><div :style="{ width: m.uptime + '%' }" /></div>
        <span class="muted small">{{ m.uptime }}% uptime over 30 days</span>
        <div v-for="i in m.incidents" :key="i.startedAt" class="list-row"><span>{{ dateOnly(i.startedAt) }}</span><StatusBadge :status="i.status" /></div>
      </div>
    </template>
  </div>
</template>
