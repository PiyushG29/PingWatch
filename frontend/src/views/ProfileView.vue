<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import { authApi } from '../api'
import { errorText } from '../api/client'
import { useAuth } from '../stores/auth'
import { useToast } from '../composables/useToast'
import Modal from '../components/Modal.vue'
import ConfirmModal from '../components/ConfirmModal.vue'

const auth = useAuth()
const router = useRouter()
const { fail, show } = useToast()
const editing = ref(false)
const deleting = ref(false)
const busy = ref(false)
const name = ref('')
const currentPassword = ref('')
const newPassword = ref('')
const errors = ref<Record<string, string>>({})

function openEdit() {
  name.value = auth.user?.name || ''
  currentPassword.value = ''
  newPassword.value = ''
  errors.value = {}
  editing.value = true
}

function closeEdit() {
  editing.value = false
  errors.value = {}
}

async function save() {
  errors.value = {}
  const cleanName = name.value.trim()
  const oldName = auth.user?.name.trim() || ''
  const hasCurrent = currentPassword.value.length > 0
  const hasNew = newPassword.value.length > 0

  if (!cleanName) errors.value.name = 'Enter your name.'
  if (cleanName.length > 100) errors.value.name = 'Name must be 100 characters or fewer.'
  if (hasCurrent && !hasNew) errors.value.newPassword = 'Enter a new password.'
  if (hasNew && !hasCurrent) errors.value.currentPassword = 'Enter your current password.'
  if (hasNew && (newPassword.value.length < 8 || newPassword.value.length > 72)) {
    errors.value.newPassword = 'Use 8 to 72 characters.'
  }

  const nameChanged = cleanName !== oldName
  const passwordChanged = hasCurrent && hasNew
  if (!Object.keys(errors.value).length && !nameChanged && !passwordChanged) {
    errors.value.form = 'Nothing has changed.'
  }
  if (Object.keys(errors.value).length) return

  busy.value = true
  try {
    const result = await authApi.profile({
      name: cleanName,
      ...(passwordChanged ? { currentPassword: currentPassword.value, password: newPassword.value } : {})
    })
    auth.set(result.data)
    closeEdit()
    show(passwordChanged ? 'Profile and password updated' : 'Profile saved')
  } catch (err) {
    const message = errorText(err)
    if (/current password/i.test(message)) errors.value.currentPassword = message
    else if (/password/i.test(message)) errors.value.newPassword = message
    else errors.value.form = message
    fail(err)
  } finally {
    busy.value = false
  }
}

async function remove() {
  try {
    await authApi.delete()
    auth.set(null)
    await router.push('/login')
  } catch (err) {
    fail(err)
  }
}
</script>

<template>
  <div class="content">
    <div class="heading profile-heading">
      <h1>Profile</h1>
      <p class="muted">Manage your account details and password.</p>
    </div>

    <section class="profile-section">
      <div>
        <h2>Your details</h2>
        <p class="muted small">Your email address can’t be changed.</p>
      </div>
      <div class="profile-details">
        <div class="profile-value"><span>Name</span><strong>{{ auth.user?.name }}</strong></div>
        <div class="profile-value"><span>Email</span><strong>{{ auth.user?.email }}</strong></div>
        <Button class="profile-match-btn" label="Edit profile" @click="openEdit" />
      </div>
    </section>

    <section class="profile-section">
      <div>
        <h2>Delete account</h2>
        <p class="muted small">Delete owned projects first. This action cannot be undone.</p>
      </div>
      <div class="profile-action-wrap">
        <Button class="profile-match-btn" label="Delete account" severity="danger" @click="deleting = true" />
      </div>
    </section>

    <Modal v-if="editing" title="Edit profile" @close="closeEdit">
      <form @submit.prevent="save" novalidate>
        <label for="profile-name">Name</label>
        <InputText id="profile-name" v-model="name" maxlength="100" :invalid="!!errors.name" />
        <small v-if="errors.name" class="field-error">{{ errors.name }}</small>

        <label for="profile-email">Email</label>
        <InputText id="profile-email" :model-value="auth.user?.email || ''" disabled />

        <h2 class="form-subtitle">Change password</h2>
        <p class="muted small">Leave both password fields empty to keep your current password.</p>
        <label for="current-password">Current password</label>
        <InputText id="current-password" v-model="currentPassword" type="password" autocomplete="current-password"
          :invalid="!!errors.currentPassword" />
        <small v-if="errors.currentPassword" class="field-error">{{ errors.currentPassword }}</small>

        <label for="new-password">New password</label>
        <InputText id="new-password" v-model="newPassword" type="password" autocomplete="new-password"
          minlength="8" maxlength="72" :invalid="!!errors.newPassword" />
        <small v-if="errors.newPassword" class="field-error">{{ errors.newPassword }}</small>
        <small v-if="errors.form" class="field-error">{{ errors.form }}</small>

        <div class="actions">
          <Button type="button" label="Cancel" severity="secondary" outlined @click="closeEdit" />
          <Button type="submit" label="Save profile" :disabled="busy" />
        </div>
      </form>
    </Modal>

    <ConfirmModal v-if="deleting" title="Delete account" message="Your account will be permanently deleted."
      @close="deleting = false" @confirm="remove" />
  </div>
</template>
