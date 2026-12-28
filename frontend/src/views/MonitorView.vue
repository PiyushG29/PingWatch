<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { monitorApi } from '../api'
import type { Monitor, Stats, Paged, Check } from '../types/models'
import { useToast } from '../composables/useToast'
import StatusBadge from '../components/StatusBadge.vue'
import ResponseChart from '../components/ResponseChart.vue'
import Pager from '../components/Pager.vue'
import { dateTime } from '../utils/date'
const route = useRoute()
const { fail } = useToast()
const item = ref<Monitor | null>(null)
const stats = ref<Stats | null>(null)
const checks = ref<Paged<Check> | null>(null)
const range = ref('24h')
const page = ref(0)
const loading = ref(true)
const error = ref(false)
async function load() {
  loading.value = true; error.value = false
  const id = Number(route.params.id)
  try {
    const [m, s, c] = await Promise.all([monitorApi.get(id), monitorApi.stats(id, range.value), monitorApi.checks(id, page.value)])
    item.value = m.data; stats.value = s.data; checks.value = c.data
  } catch (e) { error.value = true; fail(e) } finally { loading.value = false }
}
watch([() => route.params.id, range, page], load, { immediate: true })
</script>

<template>
  <div class="content">
    <p v-if="loading" class="panel">Loading monitor...</p>
    <p v-else-if="error" class="panel">Could not load monitor. <button class="secondary" @click="load">Retry</button></p>
    <template v-else-if="item && stats">
      <div class="eyebrow"><RouterLink :to="'/projects/' + item.projectId + '/monitors'">MONITORS</RouterLink> / DETAILS</div>
      <div class="row between heading"><div><h1>{{ item.name }}</h1><p class="muted">{{ item.url }}</p></div><StatusBadge :status="item.status" /></div>
      <div class="stats"><div class="panel stat"><span class="muted">Uptime</span><strong>{{ stats.uptime }}%</strong></div>
        <div class="panel stat"><span class="muted">Average response</span><strong>{{ stats.averageMs }} ms</strong></div></div>
      <div class="section-head"><h2>Response time</h2><select v-model="range"><option>24h</option><option>7d</option><option>30d</option></select></div>
      <div class="panel"><ResponseChart v-if="stats.points.length" :points="stats.points" /><p v-else class="muted">No checks in this range.</p></div>
      <div class="section-head"><h2>Recent checks</h2></div>
      <div class="panel table-wrap"><table><thead><tr><th>Checked</th><th>Result</th><th>HTTP</th><th>Response</th></tr></thead>
        <tbody><tr v-for="c in checks?.items" :key="c.id"><td>{{ dateTime(c.checkedAt) }}</td>
          <td><StatusBadge :status="c.success ? 'UP' : 'DOWN'" /></td><td>{{ c.statusCode ?? '-' }}</td><td>{{ c.responseMs }} ms</td></tr></tbody></table>
        <Pager v-if="checks" :page="page" :total="checks.total" :size="20" @change="page = $event" /></div>
    </template>
  </div>
</template>
