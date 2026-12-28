import { defineStore } from 'pinia'
import { ref } from 'vue'
import { incidentApi } from '../api'
import type { Incident } from '../types/models'

export const useIncidents = defineStore('incidents', () => {
  const items = ref<Incident[]>([])
  const total = ref(0)
  async function load(p: number, status = '', page = 0) {
    const r = (await incidentApi.list(p, status, page)).data
    items.value = r.items
    total.value = r.total
  }
  return { items, total, load }
})
