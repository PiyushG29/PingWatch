import { defineStore } from 'pinia'
import { ref } from 'vue'
import { projectApi } from '../api'
import type { Project } from '../types/models'

export const useProjects = defineStore('projects', () => {
  const items = ref<Project[]>([])
  const current = ref<Project | null>(null)
  async function load() { items.value = (await projectApi.list()).data }
  async function open(id: number) { current.value = (await projectApi.get(id)).data }
  return { items, current, load, open }
})
