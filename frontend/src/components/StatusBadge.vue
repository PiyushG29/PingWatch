<script setup lang="ts">
import { computed } from 'vue'
import Tag from 'primevue/tag'
const props = defineProps<{ status: string }>()
const severity = computed(() => {
  if (props.status === 'UP' || props.status === 'RESOLVED') return 'success'
  if (props.status === 'DOWN' || props.status === 'ONGOING') return 'danger'
  if (props.status === 'PAUSED') return 'warn'
  return 'secondary'
})
</script>

<template><Tag :value="status" :severity="severity" rounded /></template>
