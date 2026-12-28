<script setup lang="ts">
defineProps<{ page: number; total: number; size: number }>()
const emit = defineEmits<{ change: [page: number] }>()
</script>

<template>
  <div class="row between pager">
    <span class="muted small">{{ total }} results, page {{ page + 1 }}</span>
    <div class="row">
      <button class="secondary" :disabled="page === 0" @click="emit('change', page - 1)">Previous</button>
      <button class="secondary" :disabled="(page + 1) * size >= total" @click="emit('change', page + 1)">Next</button>
    </div>
  </div>
</template>
