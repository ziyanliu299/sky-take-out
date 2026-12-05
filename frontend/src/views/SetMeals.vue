<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Power, Trash2 } from 'lucide-vue-next'
import { api, json, money } from '../api'
import Modal from '../components/Modal.vue'
import Toast from '../components/Toast.vue'

const rows = ref([])
const categories = ref([])
const allDishes = ref([])
const show = ref(false)
const form = ref({ dishes: [] })
const toast = ref('')
const toastType = ref('')
const error = ref('')

async function load() {
  error.value = ''
  try {
    rows.value = await api('/api/admin/setmeal')
  } catch (e) {
    error.value = e.message
  }
}

async function loadLookups() {
  try {
    categories.value = await api('/api/admin/category?type=2')
    allDishes.value = await api('/api/admin/dish')
  } catch { /* the form shows empty lists */ }
}

function flash(message, kind = '') {
  toast.value = message
  toastType.value = kind
  setTimeout(() => (toast.value = ''), 2600)
}

async function edit(row) {
  if (!row) {
    form.value = { status: 1, price: null, dishes: [] }
    show.value = true
    return
  }
  try {
    const detail = await api(`/api/admin/setmeal/${row.setmealId}`)
    form.value = {
      ...detail.setMeal,
      dishes: detail.members.map(m => ({ dishId: m.dishId, quantity: m.quantity }))
    }
    show.value = true
  } catch (e) {
    flash(e.message, 'error')
  }
}

function addMember() {
  form.value.dishes.push({ dishId: null, quantity: 1 })
}

function removeMember(index) {
  form.value.dishes.splice(index, 1)
}

async function save() {
  try {
    const path = form.value.setmealId ? `/api/admin/setmeal/${form.value.setmealId}` : '/api/admin/setmeal'
    await api(path, { method: form.value.setmealId ? 'PUT' : 'POST', body: json(form.value) })
    show.value = false
    flash('Saved')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function toggle(row) {
  try {
    await api(`/api/admin/setmeal/${row.setmealId}/status/${row.status ? 0 : 1}`, { method: 'PUT' })
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function remove(row) {
  if (!confirm(`Delete the set meal "${row.setmealName}"?`)) return
  try {
    await api(`/api/admin/setmeal/${row.setmealId}`, { method: 'DELETE' })
    flash('Deleted')
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

const categoryName = id => categories.value.find(c => c.categoryId === id)?.categoryName ?? id

onMounted(() => { load(); loadLookups() })
</script>

<template>
  <div class="page-head">
    <div>
      <h1>Set Meals</h1>
      <p>The SET_MEAL relation together with SETMEAL_DISH, the many-to-many CONTAINS relationship.</p>
    </div>
    <button class="primary" @click="edit(null)"><Plus :size="18" />Add Set Meal</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th></th><th>Set meal</th><th>Category</th><th>Price</th><th>Status</th><th class="actions">Actions</th></tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.setmealId">
          <td class="thumb-cell">
            <img v-if="row.imageUrl" class="thumb" :src="row.imageUrl" :alt="row.setmealName" />
          </td>
          <td><strong>{{ row.setmealName }}</strong></td>
          <td>{{ categoryName(row.categoryId) }}</td>
          <td class="price">{{ money(row.price) }}</td>
          <td><span class="status" :class="row.status ? 'on' : 'off'">{{ row.status ? 'Available' : 'Unavailable' }}</span></td>
          <td class="actions">
            <button title="Edit" @click="edit(row)"><Pencil /></button>
            <button title="Toggle availability" @click="toggle(row)"><Power /></button>
            <button title="Delete" class="danger" @click="remove(row)"><Trash2 /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="6">No set meals yet.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="show" :title="form.setmealId ? 'Edit Set Meal' : 'Add Set Meal'" @close="show = false">
    <form class="form-grid" @submit.prevent="save">
      <label class="full">
        Set meal name
        <input v-model="form.setmealName" maxlength="64" />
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

      <div class="full dish-picks">
        <div class="page-head">
          <strong>Dishes in this set meal</strong>
          <button type="button" class="secondary" @click="addMember"><Plus :size="16" />Add dish</button>
        </div>
        <div v-for="(member, index) in form.dishes" :key="index" class="detail-line">
          <select v-model.number="member.dishId">
            <option :value="null" disabled>Select a dish</option>
            <option v-for="d in allDishes" :key="d.dishId" :value="d.dishId">{{ d.dishName }}</option>
          </select>
          <input v-model.number="member.quantity" type="number" min="1" class="wide" />
          <button type="button" class="text-action danger" @click="removeMember(index)">Remove</button>
        </div>
        <p v-if="!form.dishes.length" class="eyebrow">A set meal must contain at least one dish.</p>
      </div>

      <footer>
        <button type="button" class="secondary" @click="show = false">Cancel</button>
        <button class="primary">Save</button>
      </footer>
    </form>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
