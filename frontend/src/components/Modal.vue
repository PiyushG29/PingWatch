<script setup lang="ts">
import Dialog from 'primevue/dialog'
defineProps<{ title: string }>()
const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <Dialog :visible="true" :modal="true" append-to="body" :header="title" :style="{ width: 'min(480px, calc(100vw - 32px))', maxHeight: 'calc(100vh - 32px)' }"
    @update:visible="visible => !visible && emit('close')">
    <slot />
  </Dialog>
</template>
