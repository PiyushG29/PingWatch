import { reactive } from 'vue'
import type { Monitor, MonitorInput } from '../types/models'

export function useMonitorForm() {
  const form = reactive<MonitorInput>({ name: '', url: '', priority: 1, intervalSeconds: 60, timeoutSeconds: 10 })
  function reset(m?: Monitor) {
    Object.assign(form, m ? { name: m.name, url: m.url, priority: m.priority, intervalSeconds: m.intervalSeconds, timeoutSeconds: m.timeoutSeconds }
      : { name: '', url: '', priority: 1, intervalSeconds: 60, timeoutSeconds: 10 })
  }
  return { form, reset }
}
