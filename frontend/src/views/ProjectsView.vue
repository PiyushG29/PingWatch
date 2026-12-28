<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import { useProjects } from '../stores/projects'
import { projectApi } from '../api'
import { useToast } from '../composables/useToast'
import Modal from '../components/Modal.vue'

const store = useProjects()
const router = useRouter()
const { fail, show } = useToast()
const loading = ref(true)
const error = ref(false)
const modal = ref(false)
const busy = ref(false)
const name = ref('')
const nameError = ref('')
const formError = ref('')
let refresh: ReturnType<typeof setInterval>

async function load() {
  loading.value = true
  try {
    await store.load()
    error.value = false
  } catch (err) {
    error.value = true
    fail(err)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  name.value = ''
  nameError.value = ''
  formError.value = ''
  modal.value = true
}

function closeCreate() {
  modal.value = false
  nameError.value = ''
  formError.value = ''
}

async function create() {
  nameError.value = ''
  formError.value = ''
  const cleanName = name.value.trim()
  if (!cleanName) {
    nameError.value = 'Enter a project name.'
    return
  }
  if (cleanName.length > 120) {
    nameError.value = 'Project name must be 120 characters or fewer.'
    return
  }

  busy.value = true
  try {
    const result = await projectApi.create(cleanName)
    closeCreate()
    show('Project created')
    await router.push('/projects/' + result.data.id)
  } catch (err) {
    formError.value = 'Could not create the project. Please try again.'
    fail(err)
  } finally {
    busy.value = false
  }
}

onMounted(() => {
  load()
  refresh = setInterval(() => { store.load().catch(() => {}) }, 15000)
})
onUnmounted(() => clearInterval(refresh))
</script>

<template>
  <div class="content">
    <div class="row between heading">
      <div>
        <div class="eyebrow">WORKSPACE</div>
        <h1>Projects</h1>
        <p class="muted">Your monitoring projects and their current health.</p>
      </div>
      <Button label="New project" @click="openCreate" />
    </div>

    <p v-if="loading" class="muted">Loading projects...</p>
    <div v-else-if="error" class="empty-state">
      <p>Could not load projects.</p>
      <Button label="Retry" severity="secondary" outlined @click="load" />
    </div>
    <p v-else-if="!store.items.length" class="empty-state muted">No projects yet. Create a project to get started.</p>
    <DataTable v-else :value="store.items" responsive-layout="scroll" class="plain-table">
      <Column field="name" header="Project">
        <template #body="{ data }"><RouterLink :to="'/projects/' + data.id">{{ data.name }}</RouterLink></template>
      </Column>
      <Column header="Up"><template #body="{ data }"><span class="up-text">{{ data.upCount }}</span></template></Column>
      <Column header="Down"><template #body="{ data }"><span :class="data.downCount ? 'down-text' : ''">{{ data.downCount }}</span></template></Column>
      <Column field="role" header="Your role" />
    </DataTable>

    <Modal v-if="modal" title="New project" @close="closeCreate">
      <form @submit.prevent="create" novalidate>
        <label for="project-name">Project name</label>
        <InputText id="project-name" v-model="name" maxlength="120" autofocus :invalid="!!nameError" />
        <small v-if="nameError" class="field-error">{{ nameError }}</small>
        <small v-if="formError" class="field-error">{{ formError }}</small>
        <div class="actions">
          <Button type="button" label="Cancel" severity="secondary" outlined @click="closeCreate" />
          <Button type="submit" label="Create project" :disabled="busy" />
        </div>
      </form>
    </Modal>
  </div>
</template>
