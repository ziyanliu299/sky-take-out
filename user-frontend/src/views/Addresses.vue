<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Star, Trash2, Pencil } from 'lucide-vue-next'
import { api, json } from '../api'

const rows = ref([])
const form = ref(null)
const error = ref('')
const toast = ref('')

function flash(message) {
  toast.value = message
  setTimeout(() => (toast.value = ''), 2600)
}

async function load() {
  error.value = ''
  try {
    rows.value = await api('/api/user/address')
  } catch (e) {
    error.value = e.message
  }
}

function edit(row) {
  form.value = row
    ? { ...row }
    : { recipientName: '', recipientPhone: '', addressDetail: '', isDefault: 0 }
}

async function save() {
  try {
    const path = form.value.addressId ? `/api/user/address/${form.value.addressId}` : '/api/user/address'
    await api(path, { method: form.value.addressId ? 'PUT' : 'POST', body: json(form.value) })
    form.value = null
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message)
  }
}

async function makeDefault(row) {
  try {
    await api(`/api/user/address/${row.addressId}/default`, { method: 'PUT' })
    load()
  } catch (e) {
    flash(e.message)
  }
}

async function remove(row) {
  if (!confirm('Delete this address?')) return
  try {
    await api(`/api/user/address/${row.addressId}`, { method: 'DELETE' })
    flash('Deleted')
    load()
  } catch (e) {
    flash(e.message)
  }
}

onMounted(load)
</script>

<template>
  <h2 class="section-heading">Addresses</h2>
  <p class="muted">The ADDRESS relation. Placing an order copies the chosen address onto the order.</p>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="address-list">
    <article v-for="row in rows" :key="row.addressId" class="activity-card">
      <div>
        <strong>{{ row.recipientName }}</strong>
        <span v-if="row.isDefault" class="kicker green">Default</span>
        <p class="muted">{{ row.recipientPhone }}</p>
        <p>{{ row.addressDetail }}</p>
      </div>
      <div class="pf-actions">
        <button v-if="!row.isDefault" class="text-btn" @click="makeDefault(row)"><Star :size="15" />Set default</button>
        <button class="text-btn" @click="edit(row)"><Pencil :size="15" />Edit</button>
        <button class="text-btn" @click="remove(row)"><Trash2 :size="15" />Delete</button>
      </div>
    </article>
    <p v-if="!rows.length" class="empty">No addresses saved yet.</p>
  </div>

  <button class="add-address primary" @click="edit(null)"><Plus :size="17" />Add an address</button>

  <div v-if="form" class="modal-backdrop" @click.self="form = null">
    <section class="address-modal">
      <h3>{{ form.addressId ? 'Edit address' : 'New address' }}</h3>
      <form class="pf-form" @submit.prevent="save">
        <label>Recipient name<input v-model="form.recipientName" maxlength="50" /></label>
        <label>Phone<input v-model="form.recipientPhone" maxlength="20" /></label>
        <label>Address<input v-model="form.addressDetail" maxlength="255" /></label>
        <label class="hint">
          <input v-model.number="form.isDefault" type="checkbox" :true-value="1" :false-value="0" />
          Make this my default address
        </label>
        <div class="pf-actions">
          <button type="button" class="text-btn" @click="form = null">Cancel</button>
          <button class="primary">Save</button>
        </div>
      </form>
    </section>
  </div>

  <div v-if="toast" class="toast">{{ toast }}</div>
</template>
