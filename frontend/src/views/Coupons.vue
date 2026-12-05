<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Trash2 } from 'lucide-vue-next'
import { api, json, money } from '../api'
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
    rows.value = await api('/api/admin/coupon')
  } catch (e) {
    error.value = e.message
  }
}

function edit(row = { minSpend: 0 }) {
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
    const path = form.value.couponId ? `/api/admin/coupon/${form.value.couponId}` : '/api/admin/coupon'
    await api(path, { method: form.value.couponId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the coupon "${row.couponCode}"?`)) return
  try {
    await api(`/api/admin/coupon/${row.couponId}`, { method: 'DELETE' })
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
      <h1>Coupons</h1>
      <p>The COUPON relation: a fixed discount, a minimum spend, and a validity window.</p>
    </div>
    <button class="primary" @click="edit()"><Plus :size="18" />Add Coupon</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Code</th><th>Discount</th><th>Minimum spend</th><th>Valid from</th><th>Valid to</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.couponId">
          <td><strong>{{ row.couponCode }}</strong></td>
          <td class="price">{{ money(row.discountAmount) }}</td>
          <td class="price">{{ money(row.minSpend) }}</td>
          <td>{{ row.startDate }}</td>
          <td>{{ row.endDate }}</td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="6">No coupons yet.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.couponId ? 'Edit Coupon' : 'Add Coupon'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label>
        Coupon code
        <input v-model="form.couponCode" maxlength="32" />
      </label>
      <label>
        Discount amount
        <input v-model="form.discountAmount" type="number" step="0.01" />
      </label>
      <label>
        Minimum spend
        <input v-model="form.minSpend" type="number" step="0.01" />
      </label>
      <label>
        Valid from
        <input v-model="form.startDate" type="date" />
      </label>
      <label>
        Valid to
        <input v-model="form.endDate" type="date" />
      </label>
      <footer>
        <button type="button" class="secondary" @click="show = false">Cancel</button>
        <button class="primary">Save</button>
      </footer>
    </form>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
