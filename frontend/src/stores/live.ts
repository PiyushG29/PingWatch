import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useLive = defineStore('live', () => {
  const connected = ref(false)
  let stream: EventSource | null = null
  function close() { stream?.close(); stream = null; connected.value = false }
  function open(id: number, refresh: () => void) {
    close()
    stream = new EventSource(`/api/projects/${id}/stream`, { withCredentials: true })
    stream.onopen = () => { connected.value = true }
    stream.onerror = () => { connected.value = false }
    for (const event of ['check', 'incident-opened', 'incident-resolved']) stream.addEventListener(event, refresh)
  }
  return { connected, open, close }
})
