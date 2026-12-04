<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Trash2 } from 'lucide-vue-next'
import { api, json } from '../api'
import Modal from '../components/Modal.vue'
import Toast from '../components/Toast.vue'

const rows = ref([])
const type = ref('')
const show = ref(false)
const form = ref({})
const toast = ref('')
const toastType = ref('')
const error = ref('')

async function load() {
  error.value = ''
  try {
    rows.value = await api(`/api/admin/category${type.value ? '?type=' + type.value : ''}`)
  } catch (e) {
    error.value = e.message
  }
}

function edit(row = { categoryType: 1 }) {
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
    const path = form.value.categoryId
      ? `/api/admin/category/${form.value.categoryId}`
      : '/api/admin/category'
    await api(path, { method: form.value.categoryId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the category "${row.categoryName}"?`)) return
  try {
    await api(`/api/admin/category/${row.categoryId}`, { method: 'DELETE' })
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
      <h1>Categories</h1>
      <p>The CATEGORY relation. Type 1 groups dishes, type 2 groups set meals.</p>
    </div>
    <button class="primary" @click="edit()"><Plus :size="18" />Add Category</button>
  </div>

  <div class="filters">
    <select v-model="type" @change="load">
      <option value="">All types</option>
      <option value="1">Dish categories</option>
      <option value="2">Set meal categories</option>
    </select>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Name</th><th>Type</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.categoryId">
          <td><strong>{{ row.categoryName }}</strong></td>
          <td>{{ row.categoryType === 1 ? 'Dish' : 'Set Meal' }}</td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="3">No categories yet.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.categoryId ? 'Edit Category' : 'Add Category'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label class="full">
        Category name
        <input v-model="form.categoryName" maxlength="32" />
      </label>
      <label class="full">
        Type
        <select v-model.number="form.categoryType">
          <option :value="1">Dish category</option>
          <option :value="2">Set meal category</option>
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
