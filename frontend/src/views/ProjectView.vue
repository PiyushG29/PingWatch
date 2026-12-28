<script setup lang="ts">
import { ref, computed, watch, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { projectApi, monitorApi } from '../api'
import { useProjects } from '../stores/projects'
import { useMonitors } from '../stores/monitors'
import { useIncidents } from '../stores/incidents'
import { useLive } from '../stores/live'
import { useAuth } from '../stores/auth'
import { useToast } from '../composables/useToast'
import { moveItem } from '../composables/listOrder'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import type { Dashboard, Monitor, MonitorInput, Member, Invite, Role, Page } from '../types/models'
import StatusBadge from '../components/StatusBadge.vue'
import MonitorForm from '../components/MonitorForm.vue'
import ConfirmModal from '../components/ConfirmModal.vue'
import Modal from '../components/Modal.vue'
import Pager from '../components/Pager.vue'
import { dateTime } from '../utils/date'

const route = useRoute()
const router = useRouter()
const projects = useProjects()
const monitors = useMonitors()
const incidents = useIncidents()
const live = useLive()
const auth = useAuth()
const { show, fail } = useToast()
const id = computed(() => Number(route.params.id))
const tab = computed(() => String(route.params.tab || 'dashboard'))
const tabs = ['dashboard', 'monitors', 'incidents', 'members', 'status page', 'settings']
const link = (t: string) => '/projects/' + id.value + (t === 'dashboard' ? '' : '/' + t.replace(' ', '-'))
const activeTab = computed(() => tab.value.replace('-', ' '))
const role = computed(() => projects.current?.role)
const edit = computed(() => role.value !== 'VIEWER')
const manage = computed(() => role.value === 'OWNER' || role.value === 'ADMIN')
const dash = ref<Dashboard | null>(null)
const members = ref<Member[]>([])
const invites = ref<Invite[]>([])
const page = ref<Page | null>(null)
const loading = ref(true)
const error = ref(false)
const formOpen = ref(false)
const selected = ref<Monitor>()
const confirm = ref<{ title: string; message: string; name?: string; success?: string; run: () => Promise<void> } | null>(null)
const inviteOpen = ref(false)
const inviteBusy = ref(false)
const inviteErrors = ref<Record<string, string>>({})
const roleOptions = computed(() => (role.value === 'OWNER'
  ? [{ label: 'Admin', value: 'ADMIN' }, { label: 'Editor', value: 'EDITOR' }, { label: 'Viewer', value: 'VIEWER' }]
  : [{ label: 'Editor', value: 'EDITOR' }, { label: 'Viewer', value: 'VIEWER' }]))
const filter = ref('')
const num = ref(0)
const name = ref('')
const email = ref('')
const inviteRole = ref<Role>('VIEWER')
const slug = ref('')
const title = ref('')
const ids = ref<number[]>([])
const pageErrors = ref<Record<string, string>>({})
const nameError = ref('')
const ordered = computed(() => [
  ...ids.value.map(n => monitors.items.find(m => m.id === n)).filter((m): m is Monitor => !!m),
  ...monitors.items.filter(m => !ids.value.includes(m.id))
])

async function refreshDash() {
  const p = id.value
  try {
    const r = await projectApi.dashboard(p)
    if (p === id.value) { dash.value = r.data; monitors.items = r.data.monitors }
  } catch (e) { fail(e) }
}
async function load() {
  loading.value = true; error.value = false
  const p = id.value
  try {
    await projects.open(p)
    name.value = projects.current?.name || ''
    await refreshDash()
    if (activeTab.value === 'incidents') await incidents.load(p, filter.value, num.value)
    if (activeTab.value === 'members') {
      members.value = (await projectApi.members(p)).data
      invites.value = manage.value ? (await projectApi.invites(p)).data : []
    }
    if (activeTab.value === 'status page') {
      try { page.value = (await projectApi.page(p)).data }
      catch (e) {
        if (axios.isAxiosError(e) && e.response?.status === 404) page.value = null
        else throw e
      }
      slug.value = page.value?.slug || ''
      title.value = page.value?.title || ''
      ids.value = [...(page.value?.monitorIds || [])]
    }
  } catch (e) { error.value = true; fail(e) }
  finally { loading.value = false }
}
watch(id, p => { live.open(p, refreshDash) }, { immediate: true })
watch([id, tab], load, { immediate: true })
onUnmounted(() => live.close())

async function run(fn: () => Promise<void>, msg: string) {
  try { await fn(); show(msg); await load() } catch (e) { fail(e) }
}
function addMonitor(m?: Monitor) { selected.value = m; formOpen.value = true }
async function saveMonitor(f: MonitorInput) {
  await run(async () => {
    if (selected.value) await monitorApi.update(selected.value.id, f)
    else await monitorApi.create(id.value, f)
    formOpen.value = false
  }, 'Monitor saved')
}
function removeMonitor(m: Monitor) {
  confirm.value = { title: 'Delete monitor', message: 'Delete ' + m.name + ' and its check history?',
    run: async () => { await monitorApi.delete(m.id) } }
}
async function doConfirm() {
  if (!confirm.value) return
  const fn = confirm.value.run
  const message = confirm.value.success || 'Change saved'
  try { await fn(); confirm.value = null; show(message); if (route.path.startsWith('/projects/')) await load() }
  catch (e) { fail(e) }
}
function removeMember(m: Member) {
  confirm.value = { title: 'Remove member', message: 'Remove ' + m.name + ' from this project?',
    run: async () => {
      await projectApi.remove(id.value, m.userId)
      if (m.userId === auth.user?.id) await router.push('/projects')
    } }
}
function revoke(i: Invite) {
  confirm.value = { title: 'Revoke invite', message: 'This invite link will stop working.',
    run: async () => { await projectApi.revoke(i.id) } }
}
function deleteProject() {
  confirm.value = { title: 'Delete project', message: 'All monitors and incident history will be deleted.',
    name: projects.current?.name, success: 'Project deleted',
    run: async () => { await projectApi.delete(id.value); await router.push('/projects') } }
}
function deletePage() {
  confirm.value = { title: 'Delete status page', message: 'The public page will be removed.',
    run: async () => { await projectApi.deletePage(id.value) } }
}
async function setRole(m: Member, value: Role) {
  await run(async () => { await projectApi.role(id.value, m.userId, value) }, 'Role updated')
}
function memberRoles() {
  return role.value === 'OWNER'
    ? [{ label: 'Admin', value: 'ADMIN' }, { label: 'Editor', value: 'EDITOR' }, { label: 'Viewer', value: 'VIEWER' }]
    : [{ label: 'Editor', value: 'EDITOR' }, { label: 'Viewer', value: 'VIEWER' }]
}
function toggleId(n: number) {
  ids.value = ids.value.includes(n) ? ids.value.filter(x => x !== n) : [...ids.value, n]
}
function move(n: number, dir: number) {
  ids.value = moveItem(ids.value, n, dir)
}
function openInvite() {
  email.value = ''
  inviteRole.value = 'VIEWER'
  inviteErrors.value = {}
  inviteOpen.value = true
}
async function sendInvite() {
  inviteErrors.value = {}
  const cleanEmail = email.value.trim()
  if (!cleanEmail) inviteErrors.value.email = 'Enter an email address.'
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleanEmail)) inviteErrors.value.email = 'Enter a valid email address.'
  if (Object.keys(inviteErrors.value).length) return

  inviteBusy.value = true
  try {
    await projectApi.invite(id.value, cleanEmail, inviteRole.value)
    inviteOpen.value = false
    show('Invite sent')
    await load()
  } catch (e) {
    inviteErrors.value.form = 'Could not send the invite. Check the address and try again.'
    fail(e)
  } finally {
    inviteBusy.value = false
  }
}
async function savePage() {
  pageErrors.value = {}
  const cleanTitle = title.value.trim()
  const cleanSlug = slug.value.trim()
  if (!cleanTitle) pageErrors.value.title = 'Enter a status page title.'
  else if (cleanTitle.length > 150) pageErrors.value.title = 'Title must be 150 characters or fewer.'
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(cleanSlug)) {
    pageErrors.value.slug = 'Use lowercase letters and numbers, separated by single hyphens.'
  }
  if (Object.keys(pageErrors.value).length) return
  try {
    await projectApi.savePage(id.value, { slug: cleanSlug, title: cleanTitle, monitorIds: ids.value })
    show('Status page saved')
    await load()
  } catch (e) {
    pageErrors.value.form = 'Could not save the status page. Please try again.'
    fail(e)
  }
}
async function saveProjectName() {
  nameError.value = ''
  const cleanName = name.value.trim()
  if (!cleanName) {
    nameError.value = 'Enter a project name.'
    return
  }
  if (cleanName.length > 120) {
    nameError.value = 'Project name must be 120 characters or fewer.'
    return
  }
  try {
    await projectApi.rename(id.value, cleanName)
    show('Project renamed')
    await load()
  } catch (e) {
    nameError.value = 'Could not save the project name.'
    fail(e)
  }
}
function date(s: string | null) { return s ? dateTime(s) : 'Never' }
</script>

<template>
  <div class="content">
    <div class="eyebrow"><RouterLink to="/projects">PROJECTS</RouterLink> / PROJECT</div>
    <div class="row between heading"><div><h1>{{ projects.current?.name || 'Project' }}</h1>
      <span class="muted">Project workspace</span></div><span class="badge">{{ role }}</span></div>
    <nav class="tabs">
      <RouterLink v-for="t in tabs" :key="t" :to="link(t)" :class="{ current: activeTab === t }">{{ t }}</RouterLink>
    </nav>
    <p v-if="loading" class="panel muted">Loading project...</p>
    <p v-else-if="error" class="panel">Could not load this view. <button class="secondary" @click="load">Retry</button></p>
    <template v-else>
      <template v-if="activeTab === 'dashboard' && dash">
        <div class="dashboard-stats">
          <div v-for="s in [{ label: 'Monitors', val: dash.total }, { label: 'Up', val: dash.up }, { label: 'Down', val: dash.down }, { label: 'Paused', val: dash.paused }]" :key="s.label">
            <span class="muted">{{ s.label }}</span><strong :class="s.label.toLowerCase() + '-text'">{{ s.val }}</strong>
          </div>
        </div>
        <div class="section-head"><h2>Monitor health</h2><RouterLink :to="link('monitors')">View monitors</RouterLink></div>
        <DataTable :value="dash.monitors" responsive-layout="scroll" class="plain-table" empty-message="No monitors yet. Add one from Monitors.">
          <Column field="name" header="Monitor"><template #body="{ data }"><RouterLink :to="'/monitors/' + data.id">{{ data.name }}</RouterLink></template></Column>
          <Column header="Status"><template #body="{ data }"><StatusBadge :status="data.status" /></template></Column>
          <Column header="Response"><template #body="{ data }">{{ data.responseMs == null ? 'No response yet' : data.responseMs + ' ms' }}</template></Column>
        </DataTable>
        <div class="section-head"><h2>Ongoing incidents</h2></div>
        <div class="incident-list">
          <p v-if="!dash.incidents.length" class="muted">No ongoing incidents.</p>
          <RouterLink v-for="i in dash.incidents" :key="i.id" class="list-row" :to="'/incidents/' + i.id">
            {{ i.monitorName }} <StatusBadge :status="i.status" />
          </RouterLink>
        </div>
      </template>
      <template v-else-if="activeTab === 'monitors'">
        <div class="section-head"><h2>Monitors</h2><Button v-if="edit" label="Add monitor" @click="addMonitor()" /></div>
        <DataTable :value="monitors.items" striped-rows size="small" responsive-layout="scroll"
          empty-message="No monitors added.">
          <Column header="Monitor">
            <template #body="{ data }">
              <RouterLink :to="'/monitors/' + data.id">{{ data.name }}</RouterLink>
              <div class="small muted">{{ data.url }}</div>
            </template>
          </Column>
          <Column header="Status"><template #body="{ data }"><StatusBadge :status="data.status" /></template></Column>
          <Column header="Last checked"><template #body="{ data }">{{ date(data.lastCheckedAt) }}</template></Column>
          <Column header="Response"><template #body="{ data }">{{ data.responseMs ?? '-' }} ms</template></Column>
          <Column v-if="edit" header="Actions">
            <template #body="{ data }">
              <div class="row wrap">
                <Button label="Edit" text size="small" @click="addMonitor(data)" />
                <Button :label="data.active ? 'Pause' : 'Resume'" text size="small"
                  @click="run(async () => { await monitorApi.active(data.id, !data.active) }, 'Monitor updated')" />
                <Button label="Delete" text severity="danger" size="small" @click="removeMonitor(data)" />
              </div>
            </template>
          </Column>
        </DataTable>
      </template>
      <template v-else-if="activeTab === 'incidents'">
        <div class="section-head"><h2>Incident history</h2>
          <select v-model="filter" @change="num = 0; load()"><option value="">All statuses</option><option>ONGOING</option><option>RESOLVED</option></select></div>
        <div class="panel table-wrap"><table><thead><tr><th>Monitor</th><th>Status</th><th>Started</th></tr></thead>
          <tbody><tr v-for="i in incidents.items" :key="i.id"><td><RouterLink :to="'/incidents/' + i.id">{{ i.monitorName }}</RouterLink></td>
            <td><StatusBadge :status="i.status" /></td><td>{{ date(i.startedAt) }}</td></tr></tbody></table>
          <p v-if="!incidents.items.length" class="muted">No incidents found.</p>
          <Pager :page="num" :size="20" :total="incidents.total" @change="n => { num = n; load() }" />
        </div>
      </template>
      <template v-else-if="activeTab === 'members'">
        <div class="section-head"><h2>Members</h2><Button v-if="manage" label="Invite member" @click="openInvite" /></div>
        <div class="panel table-wrap"><table><thead><tr><th>Member</th><th>Role</th><th></th></tr></thead>
          <tbody><tr v-for="m in members" :key="m.userId"><td>{{ m.name }}<div class="muted small">{{ m.email }}</div></td>
            <td><Select v-if="manage && m.role !== 'OWNER' && (role === 'OWNER' || m.role !== 'ADMIN')"
              :model-value="m.role" :options="memberRoles()" option-label="label" option-value="value"
              @update:model-value="setRole(m, $event)" /><span v-else>{{ m.role }}</span></td>
            <td><button v-if="m.role !== 'OWNER' && (m.userId === auth.user?.id || role === 'OWNER' || (role === 'ADMIN' && m.role !== 'ADMIN'))"
              class="text-btn red" @click="removeMember(m)">{{ m.userId === auth.user?.id ? 'Leave' : 'Remove' }}</button></td>
          </tr></tbody></table></div>
        <template v-if="manage">
          <div class="section-head"><h2>Pending invites</h2></div>
          <div class="panel"><p v-if="!invites.length" class="muted">No pending invites.</p>
            <div v-for="i in invites" :key="i.id" class="list-row"><span>{{ i.email }} / {{ i.role }}</span><button class="text-btn red" @click="revoke(i)">Revoke</button></div></div>
        </template>
      </template>
      <template v-else-if="activeTab === 'status page'">
        <div class="section-head"><h2>Public status page</h2>
          <RouterLink v-if="page" :to="'/status/' + page.slug">View public page</RouterLink></div>
        <form class="form-panel" @submit.prevent="savePage" novalidate>
          <label for="page-title">Title</label><InputText id="page-title" v-model="title" :disabled="!manage" maxlength="150" :invalid="!!pageErrors.title" />
          <small v-if="pageErrors.title" class="field-error">{{ pageErrors.title }}</small>
          <label for="page-slug">Slug</label><InputText id="page-slug" v-model="slug" :disabled="!manage" maxlength="100" :invalid="!!pageErrors.slug" />
          <small v-if="pageErrors.slug" class="field-error">{{ pageErrors.slug }}</small>
          <small v-if="pageErrors.form" class="field-error">{{ pageErrors.form }}</small>
          <h3>Visible monitors</h3>
          <div v-for="m in ordered" :key="m.id" class="list-row">
            <label class="check-label"><input type="checkbox" :checked="ids.includes(m.id)" :disabled="!manage" @change="toggleId(m.id)" />{{ m.name }}</label>
            <div v-if="manage && ids.includes(m.id)" class="row"><button type="button" class="text-btn" @click="move(m.id, -1)">Move up</button><button type="button" class="text-btn" @click="move(m.id, 1)">Move down</button></div>
          </div>
          <div class="actions" v-if="manage"><Button v-if="page" type="button" label="Delete page" severity="danger" @click="deletePage" /><Button type="submit" label="Save page" /></div>
        </form>
      </template>
      <template v-else-if="activeTab === 'settings'">
        <div class="section-head"><h2>Project settings</h2></div>
        <form class="form-panel" @submit.prevent="saveProjectName" novalidate>
          <label for="settings-name">Project name</label><InputText id="settings-name" v-model="name" :disabled="!manage" maxlength="120" :invalid="!!nameError" />
          <small v-if="nameError" class="field-error">{{ nameError }}</small>
          <div v-if="manage" class="actions"><Button type="submit" label="Save name" /></div>
        </form>
        <div v-if="role === 'OWNER'" class="panel form-panel"><h3>Delete project</h3><p class="muted" style="margin: 6px 0 12px">This removes the project and all its data.</p><Button label="Delete project" severity="danger" @click="deleteProject" /></div>
        <div v-else class="panel form-panel"><Button label="Leave project" severity="danger" @click="removeMember({ userId: auth.user!.id, name: auth.user!.name, email: '', role: role! })" /></div>
      </template>
      <p v-else class="panel">Unknown project tab. <RouterLink :to="link('dashboard')">Dashboard</RouterLink></p>
    </template>
    <MonitorForm v-if="formOpen" :monitor="selected" @close="formOpen = false" @save="saveMonitor" />
    <Modal v-if="inviteOpen" title="Invite member" @close="inviteOpen = false">
      <form @submit.prevent="sendInvite" novalidate>
        <label for="invite-email">Email</label>
        <InputText id="invite-email" v-model="email" type="email" autocomplete="email" autofocus :invalid="!!inviteErrors.email" />
        <small v-if="inviteErrors.email" class="field-error">{{ inviteErrors.email }}</small>
        <label for="invite-role">Role</label>
        <Select id="invite-role" v-model="inviteRole" :options="roleOptions" option-label="label" option-value="value" />
        <small v-if="inviteErrors.form" class="field-error">{{ inviteErrors.form }}</small>
        <div class="actions">
          <Button type="button" label="Cancel" severity="secondary" outlined @click="inviteOpen = false" />
          <Button type="submit" label="Send invite" :disabled="inviteBusy" />
        </div>
      </form>
    </Modal>
    <ConfirmModal v-if="confirm" :title="confirm.title" :message="confirm.message" :name="confirm.name" @close="confirm = null" @confirm="doConfirm" />
  </div>
</template>
