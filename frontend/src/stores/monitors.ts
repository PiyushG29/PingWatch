import { defineStore } from 'pinia'
import { ref } from 'vue'
import { monitorApi } from '../api'
import type { Monitor } from '../types/models'

export const useMonitors = defineStore('monitors', () => {
  const items = ref<Monitor[]>([])
  async function load(p: number) { items.value = (await monitorApi.list(p)).data }
  return { items, load }
})
