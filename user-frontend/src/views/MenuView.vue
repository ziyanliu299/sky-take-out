<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from 'lucide-vue-next'
import { api, json, session, money } from '../api'

const router = useRouter()
const items = ref([])
const category = ref('')
const error = ref('')
const toast = ref('')

const categories = computed(() => [...new Set(items.value.map(i => i.category_name))])
const shown = computed(() =>
  category.value ? items.value.filter(i => i.category_name === category.value) : items.value
)

async function load() {
  error.value = ''
  try {
    // Served by v_available_menu, so only items with status 1 appear.
    items.value = await api('/api/user/menu/available')
  } catch (e) {
    error.value = e.message
  }
}

function flash(message) {
  toast.value = message
  setTimeout(() => (toast.value = ''), 2400)
}

async function add(item) {
  if (!session.signedIn) {
    router.push('/login')
    return
  }
  const body = item.item_type === 'Dish'
    ? { dishId: item.item_id, quantity: 1 }
    : { setmealId: item.item_id, quantity: 1 }
  try {
    await api('/api/user/cart', { method: 'POST', body: json(body) })
    flash(`${item.item_name} added to your cart`)
  } catch (e) {
    flash(e.message)
  }
}

onMounted(load)
</script>

<template>
  <h2 class="section-heading">Menu</h2>
  <p class="muted">Everything currently available, read from the v_available_menu view.</p>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="categories">
    <button :class="{ selected: category === '' }" @click="category = ''">All</button>
    <button
      v-for="name in categories"
      :key="name"
      :class="{ selected: category === name }"
      @click="category = name"
    >{{ name }}</button>
  </div>

  <div class="food-grid">
    <article v-for="item in shown" :key="item.item_type + item.item_id" class="food-card">
      <div class="food-image" :class="{ setmeal: item.item_type === 'Set Meal' }">
        <img v-if="item.image_url" :src="item.image_url" :alt="item.item_name" />
        <span v-else>{{ item.item_type }}</span>
      </div>
      <div class="food-info">
        <strong>{{ item.item_name }}</strong>
        <span class="kicker">{{ item.category_name }}</span>
        <div class="order-bottom">
          <b>{{ money(item.price) }}</b>
          <button class="add-btn" @click="add(item)"><Plus :size="16" /></button>
        </div>
      </div>
    </article>
    <p v-if="!shown.length" class="empty">Nothing on the menu right now.</p>
  </div>

  <div v-if="toast" class="toast">{{ toast }}</div>
</template>
