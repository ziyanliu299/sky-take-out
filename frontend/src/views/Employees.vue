<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Power, Trash2 } from 'lucide-vue-next'
import { api, json } from '../api'
import Modal from '../components/Modal.vue'
import Toast from '../components/Toast.vue'

const rows = ref([])
const show = ref(false)
const form = ref({})
const toast = ref('')
const toastType = ref('')
const error = ref('')

async function load() {
  error.value = ''
  try {
    rows.value = await api('/api/admin/employee')
  } catch (e) {
    error.value = e.message
  }
}

function edit(row = { status: 1 }) {
  form.value = { ...row, password: '' }
  show.value = true
}

function flash(message, kind = '') {
  toast.value = message
  toastType.value = kind
  setTimeout(() => (toast.value = ''), 2600)
}

async function save() {
  try {
    const path = form.value.employeeId
      ? `/api/admin/employee/${form.value.employeeId}`
      : '/api/admin/employee'
    await api(path, { method: form.value.employeeId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function toggle(row) {
  try {
    await api(`/api/admin/employee/${row.employeeId}/status/${row.status ? 0 : 1}`, { method: 'PUT' })
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the account "${row.username}"?`)) return
  try {
    await api(`/api/admin/employee/${row.employeeId}`, { method: 'DELETE' })
    flash('Deleted')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1>Employees</h1>
      <p>The EMPLOYEE relation. Passwords are stored as BCrypt hashes and never returned.</p>
    </div>
    <button class="primary" @click="edit()"><Plus :size="18" />Add Employee</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Name</th><th>Username</th><th>Status</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.employeeId">
          <td><strong>{{ row.name }}</strong></td>
          <td>{{ row.username }}</td>
          <td><span class="status" :class="row.status ? 'on' : 'off'">{{ row.status ? 'Active' : 'Disabled' }}</span></td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Toggle status" @click="toggle(row)"><Power /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="4">No employees yet.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.employeeId ? 'Edit Employee' : 'Add Employee'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label>
        Full name
        <input v-model="form.name" maxlength="50" />
      </label>
      <label>
        Username
        <input v-model="form.username" maxlength="32" :disabled="!!form.employeeId" />
      </label>
      <label class="full">
        {{ form.employeeId ? 'New password (leave blank to keep the current one)' : 'Password' }}
        <input v-model="form.password" type="password" />
      </label>
      <footer>
        <button type="button" class="secondary" @click="show = false">Cancel</button>
        <button class="primary">Save</button>
      </footer>
    </form>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
