<script setup lang="ts">
import { ref } from 'vue'
import Modal from './Modal.vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
defineProps<{ title: string; message: string; name?: string }>()
const emit = defineEmits<{ close: []; confirm: [] }>()
const value = ref('')
</script>

<template>
  <Modal :title="title" @close="emit('close')">
    <p class="muted">{{ message }}</p>
    <label v-if="name">Type {{ name }} to confirm<InputText v-model="value" /></label>
    <div class="actions">
      <Button label="Cancel" severity="secondary" outlined @click="emit('close')" />
      <Button label="Confirm" severity="danger" :disabled="!!name && value !== name" @click="emit('confirm')" />
    </div>
  </Modal>
</template>
