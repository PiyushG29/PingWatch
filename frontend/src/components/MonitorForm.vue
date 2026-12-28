<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Modal from './Modal.vue'
import { useMonitorForm } from '../composables/useMonitorForm'
import type { Monitor, MonitorInput } from '../types/models'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import InputNumber from 'primevue/inputnumber'
import Select from 'primevue/select'

const props = defineProps<{ monitor?: Monitor }>()
const emit = defineEmits<{ close: []; save: [form: MonitorInput] }>()
const { form, reset } = useMonitorForm()
const errors = ref<Record<string, string>>({})
const priorities = [
  { label: '1 - High (every 1 minute)', value: 1 },
  { label: '2 - Normal (every 5 minutes)', value: 2 },
  { label: '3 - Low (every 20 minutes)', value: 3 }
]
onMounted(() => reset(props.monitor))

function save() {
  errors.value = {}
  form.name = form.name.trim()
  if (!form.name) errors.value.name = 'Enter a monitor name.'
  if (form.name.length > 120) errors.value.name = 'Name must be 120 characters or fewer.'

  try {
    const url = new URL(form.url.trim())
    if (!['http:', 'https:'].includes(url.protocol)) errors.value.url = 'Use an HTTP or HTTPS URL.'
  } catch {
    errors.value.url = 'Enter a valid website URL.'
  }

  if (!Number.isInteger(form.timeoutSeconds) || form.timeoutSeconds < 1 || form.timeoutSeconds > 30) {
    errors.value.timeoutSeconds = 'Choose a timeout from 1 to 30 seconds.'
  }
  if (Object.keys(errors.value).length) return
  form.url = form.url.trim()
  emit('save', { ...form })
}
</script>

<template>
  <Modal :title="monitor ? 'Edit monitor' : 'Add monitor'" @close="emit('close')">
    <form @submit.prevent="save" novalidate>
      <label for="monitor-name">Name</label>
      <InputText id="monitor-name" v-model="form.name" maxlength="120" autofocus :invalid="!!errors.name" />
      <small v-if="errors.name" class="field-error">{{ errors.name }}</small>

      <label for="monitor-url">URL</label>
      <InputText id="monitor-url" v-model="form.url" type="url" placeholder="https://example.com" :invalid="!!errors.url" />
      <small v-if="errors.url" class="field-error">{{ errors.url }}</small>

      <label for="monitor-priority">Check priority</label>
      <Select id="monitor-priority" v-model="form.priority" :options="priorities" option-label="label" option-value="value" />

      <label for="monitor-timeout">Timeout (seconds)</label>
      <InputNumber input-id="monitor-timeout" v-model="form.timeoutSeconds" :min="1" :max="30"
        :use-grouping="false" show-buttons button-layout="stacked" fluid :invalid="!!errors.timeoutSeconds" />
      <small v-if="errors.timeoutSeconds" class="field-error">{{ errors.timeoutSeconds }}</small>

      <div class="actions">
        <Button type="button" label="Cancel" severity="secondary" outlined @click="emit('close')" />
        <Button type="submit" label="Save monitor" />
      </div>
    </form>
  </Modal>
</template>
