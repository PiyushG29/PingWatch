import { useToast as usePrimeToast } from 'primevue/usetoast'
import { errorText } from '../api/client'

export function useToast() {
  const toast = usePrimeToast()
  function show(msg: string) {
    toast.add({ severity: 'success', summary: msg, life: 3500 })
  }
  function fail(e: unknown) { toast.add({ severity: 'error', summary: errorText(e), life: 5000 }) }
  return { show, fail }
}
