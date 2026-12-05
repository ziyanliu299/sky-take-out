<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Power, Trash2, Search } from 'lucide-vue-next'
import { api, json, money } from '../api'
import Modal from '../components/Modal.vue'
import Toast from '../components/Toast.vue'

const rows = ref([])
const categories = ref([])
const name = ref('')
const show = ref(false)
const form = ref({})
const toast = ref('')
const toastType = ref('')
const error = ref('')

async function load() {
  error.value = ''
  try {
    rows.value = await api(`/api/admin/dish${name.value ? '?name=' + encodeURIComponent(name.value) : ''}`)
  } catch (e) {
    error.value = e.message
  }
}

async function loadCategories() {
  try {
    categories.value = await api('/api/admin/category?type=1')
  } catch { /* the form simply shows an empty list */ }
}

function edit(row = { status: 1, price: null }) {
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
    const path = form.value.dishId ? `/api/admin/dish/${form.value.dishId}` : '/api/admin/dish'
    await api(path, { method: form.value.dishId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function toggle(row) {
  try {
    await api(`/api/admin/dish/${row.dishId}/status/${row.status ? 0 : 1}`, { method: 'PUT' })
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the dish "${row.dishName}"?`)) return
  try {
    await api(`/api/admin/dish/${row.dishId}`, { method: 'DELETE' })
    flash('Deleted')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

const categoryName = id => categories.value.find(c => c.categoryId === id)?.categoryName ?? id

onMounted(() => { load(); loadCategories() })
</script>

<template>
  <div class="page-head">
    <div>
      <h1>Dishes</h1>
      <p>The DISH relation. A dish is hidden from the customer menu when its status is 0.</p>
    </div>
    <button class="primary" @click="edit()"><Plus :size="18" />Add Dish</button>
  </div>

  <div class="filters">
    <div class="search">
      <Search />
      <input v-model="name" placeholder="Search by dish name" @keyup.enter="load" />
    </div>
    <button class="secondary" @click="load">Search</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th></th><th>Dish</th><th>Category</th><th>Price</th><th>Status</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.dishId">
          <td class="thumb-cell">
            <img v-if="row.imageUrl" class="thumb" :src="row.imageUrl" :alt="row.dishName" />
          </td>
          <td><strong>{{ row.dishName }}</strong></td>
          <td>{{ categoryName(row.categoryId) }}</td>
          <td class="price">{{ money(row.price) }}</td>
          <td><span class="status" :class="row.status ? 'on' : 'off'">{{ row.status ? 'Available' : 'Unavailable' }}</span></td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Toggle availability" @click="toggle(row)"><Power /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="6">No dishes match.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.dishId ? 'Edit Dish' : 'Add Dish'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label class="full">
        Dish name
        <input v-model="form.dishName" maxlength="64" />
      </label>
      <label>
        Category
        <select v-model.number="form.categoryId">
          <option :value="undefined" disabled>Select one</option>
          <option v-for="c in categories" :key="c.categoryId" :value="c.categoryId">{{ c.categoryName }}</option>
        </select>
      </label>
      <label>
        Price
        <input v-model="form.price" type="number" step="0.01" />
      </label>
      <label class="full">
        Image URL
        <input v-model="form.imageUrl" placeholder="optional" />
      </label>
      <label class="full">
        Status
        <select v-model.number="form.status">
          <option :value="1">Available</option>
          <option :value="0">Unavailable</option>
        </select>
      </label>
      <footer>
        <button type="button" class="secondary" @click="show = false">Cancel</button>
        <button class="primary">Save</button>
      </footer>
    </form>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
