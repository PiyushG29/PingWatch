<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { incidentApi, monitorApi, projectApi } from '../api'
import { errorText } from '../api/client'
import { useAuth } from '../stores/auth'
import { useToast } from '../composables/useToast'
import type { Incident, Role, Note } from '../types/models'
import StatusBadge from '../components/StatusBadge.vue'
import ConfirmModal from '../components/ConfirmModal.vue'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import { dateTime } from '../utils/date'
const route = useRoute()
const auth = useAuth()
const { fail, show } = useToast()
const item = ref<Incident | null>(null)
const role = ref<Role>('VIEWER')
const project = ref(0)
const message = ref('')
const messageError = ref('')
const editing = ref(0)
const deleting = ref(0)
const loading = ref(true)
const error = ref(false)
async function load() {
  loading.value = true; error.value = false
  try {
    item.value = (await incidentApi.get(Number(route.params.id))).data
    const m = (await monitorApi.get(item.value.monitorId)).data
    project.value = m.projectId
    role.value = (await projectApi.get(m.projectId)).data.role
  } catch (e) { error.value = true; fail(e) } finally { loading.value = false }
}
function canEdit(n: Note) { return role.value !== 'VIEWER' && n.authorId === auth.user?.id }
function canDelete(n: Note) { return canEdit(n) || role.value === 'OWNER' || role.value === 'ADMIN' }
function edit(n: Note) { editing.value = n.id; message.value = n.message }
async function save() {
  messageError.value = ''
  const cleanMessage = message.value.trim()
  if (!cleanMessage) {
    messageError.value = 'Enter a note before saving.'
    return
  }
  if (cleanMessage.length > 5000) {
    messageError.value = 'Notes must be 5000 characters or fewer.'
    return
  }
  try {
    const id = Number(route.params.id)
    if (editing.value) await incidentApi.edit(id, editing.value, cleanMessage)
    else await incidentApi.add(id, cleanMessage)
    message.value = ''; editing.value = 0; show('Note saved'); await load()
  } catch (e) { messageError.value = errorText(e); fail(e) }
}
async function remove() {
  try {
    await incidentApi.delete(Number(route.params.id), deleting.value)
    deleting.value = 0; show('Note deleted'); await load()
  } catch (e) { fail(e) }
}
watch(() => route.params.id, load, { immediate: true })
</script>

<template>
  <div class="content">
    <p v-if="loading" class="panel">Loading incident...</p>
    <p v-else-if="error" class="panel">Could not load incident. <button class="secondary" @click="load">Retry</button></p>
    <template v-else-if="item">
      <div class="eyebrow"><RouterLink :to="'/projects/' + project + '/incidents'">INCIDENTS</RouterLink> / DETAILS</div>
      <div class="row between heading"><h1>{{ item.monitorName }}</h1><StatusBadge :status="item.status" /></div>
      <div class="panel"><p>Started {{ dateTime(item.startedAt) }}</p>
        <p v-if="item.resolvedAt" class="muted">Resolved {{ dateTime(item.resolvedAt) }}</p></div>
      <div class="section-head"><h2>Timeline notes</h2></div>
      <div v-for="n in item.updates" :key="n.id" class="panel note">
        <div class="row between"><strong>{{ n.authorName || 'Former member' }}</strong><span class="muted small">{{ dateTime(n.createdAt) }}</span></div>
        <p>{{ n.message }}</p><div class="row">
          <button v-if="canEdit(n)" class="text-btn" @click="edit(n)">Edit</button>
          <button v-if="canDelete(n)" class="text-btn red" @click="deleting = n.id">Delete</button>
        </div>
      </div>
      <p v-if="!item.updates?.length" class="panel muted">No notes yet.</p>
      <form v-if="role !== 'VIEWER'" class="form-panel" @submit.prevent="save" novalidate>
        <label for="incident-note">{{ editing ? 'Edit note' : 'Add a note' }}</label>
        <Textarea id="incident-note" v-model="message" maxlength="5000" :invalid="!!messageError" />
        <small v-if="messageError" class="field-error">{{ messageError }}</small>
        <div class="actions"><Button v-if="editing" type="button" label="Cancel" severity="secondary" outlined @click="editing = 0; message = ''; messageError = ''" /><Button type="submit" label="Save note" /></div>
      </form>
    </template>
    <ConfirmModal v-if="deleting" title="Delete note" message="This note will be removed." @close="deleting = 0" @confirm="remove" />
  </div>
</template>
