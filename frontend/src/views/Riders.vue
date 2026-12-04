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

const STATUS = { 0: 'Disabled', 1: 'Available', 2: 'Busy' }

async function load() {
  error.value = ''
  try {
    rows.value = await api('/api/admin/rider')
  } catch (e) {
    error.value = e.message
  }
}

function edit(row = {}) {
  form.value = { ...row }
  show.value = true
}

function flash(message, kind = '') {
  toast.value = message
  toastType.value = kind
  setTimeout(() => (toast.value = ''), 2600)
}

async function save() {
  try {
    const path = form.value.riderId ? `/api/admin/rider/${form.value.riderId}` : '/api/admin/rider'
    await api(path, { method: form.value.riderId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function toggle(row) {
  try {
    await api(`/api/admin/rider/${row.riderId}/status/${row.riderStatus === 1 ? 0 : 1}`, { method: 'PUT' })
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the rider "${row.riderName}"?`)) return
  try {
    await api(`/api/admin/rider/${row.riderId}`, { method: 'DELETE' })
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
      <h1>Riders</h1>
      <p>The RIDER relation. The delivery triggers move a rider between Available and Busy on their own.</p>
    </div>
    <button class="primary" @click="edit()"><Plus :size="18" />Add Rider</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Name</th><th>Phone</th><th>Status</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.riderId">
          <td><strong>{{ row.riderName }}</strong></td>
          <td>{{ row.riderPhone }}</td>
          <td>
            <span class="status" :class="row.riderStatus === 1 ? 'on' : row.riderStatus === 2 ? 'amber' : 'off'">
              {{ STATUS[row.riderStatus] }}
            </span>
          </td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Enable or disable" @click="toggle(row)"><Power /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="4">No riders yet.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.riderId ? 'Edit Rider' : 'Add Rider'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label>
        Rider name
        <input v-model="form.riderName" maxlength="50" />
      </label>
      <label>
        Phone
        <input v-model="form.riderPhone" maxlength="20" />
      </label>
      <footer>
        <button type="button" class="secondary" @click="show = false">Cancel</button>
        <button class="primary">Save</button>
      </footer>
    </form>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
