<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  LayoutDashboard, Tags, UtensilsCrossed, PackageOpen, ClipboardList,
  LogOut, Store, Menu, X, Bike, TicketPercent, UserCog, Terminal, Database
} from 'lucide-vue-next'
import { api, json, session, money } from '../api'
import Overview from './Overview.vue'
import Categories from './Categories.vue'
import Dishes from './Dishes.vue'
import SetMeals from './SetMeals.vue'
import Orders from './Orders.vue'
import Coupons from './Coupons.vue'
import Riders from './Riders.vue'
import Delivery from './Delivery.vue'
import Employees from './Employees.vue'
import Queries from './Queries.vue'
import DatabaseView from './DatabaseView.vue'

const router = useRouter()
const active = ref('overview')
const open = ref(false)
const shop = ref({ isOpen: 1, deliveryFee: '0.00' })
const notice = ref('')

const items = [
  ['overview', 'Overview', LayoutDashboard],
  ['categories', 'Categories', Tags],
  ['dishes', 'Dishes', UtensilsCrossed],
  ['setmeals', 'Set Meals', PackageOpen],
  ['orders', 'Orders', ClipboardList],
  ['delivery', 'Delivery', Bike],
  ['riders', 'Riders', Bike],
  ['coupons', 'Coupons', TicketPercent],
  ['employees', 'Employees', UserCog],
  ['queries', 'SQL Queries', Terminal],
  ['database', 'Database', Database]
]

const views = {
  overview: Overview, categories: Categories, dishes: Dishes, setmeals: SetMeals,
  orders: Orders, delivery: Delivery, riders: Riders, coupons: Coupons,
  employees: Employees, queries: Queries, database: DatabaseView
}

const current = computed(() => views[active.value])
const title = computed(() => items.find(i => i[0] === active.value)?.[1])

async function loadShop() {
  try { shop.value = await api('/api/shop') } catch { /* shown on toggle instead */ }
}

async function toggleShop() {
  try {
    shop.value = await api('/api/admin/shop', {
      method: 'PUT',
      body: json({ isOpen: shop.value.isOpen ? 0 : 1 })
    })
    flash(shop.value.isOpen ? 'The shop is now open' : 'The shop is now closed')
  } catch (e) {
    flash(e.message)
  }
}

function flash(message) {
  notice.value = message
  setTimeout(() => (notice.value = ''), 3000)
}

function logout() {
  session.clear()
  router.push('/login')
}

onMounted(loadShop)
</script>

<template>
  <div class="admin-shell">
    <aside :class="{ open }">
      <div class="side-brand">
        <span><Store :size="23" /></span>
        <strong>Sky Takeout</strong>
        <button class="icon-btn mobile" @click="open = false"><X /></button>
      </div>
      <nav>
        <button
          v-for="item in items"
          :key="item[0]"
          :class="{ active: active === item[0] }"
          @click="active = item[0]; open = false"
        >
          <component :is="item[2]" :size="19" />{{ item[1] }}
        </button>
      </nav>
      <div class="side-foot">
        <button @click="logout"><LogOut :size="18" />Sign Out</button>
      </div>
    </aside>

    <main class="workspace">
      <header class="topbar">
        <button class="icon-btn mobile" @click="open = true"><Menu /></button>
        <div>
          <span class="top-label">Signed in as {{ session.name }}</span>
          <strong>{{ title }}</strong>
        </div>
        <div class="top-actions">
          <span class="top-label">Delivery fee {{ money(shop.deliveryFee) }}</span>
          <button class="shop-switch" :class="{ closed: !shop.isOpen }" @click="toggleShop">
            <i></i>{{ shop.isOpen ? 'Open' : 'Closed' }}
          </button>
        </div>
      </header>

      <section class="content">
        <component :is="current" :key="active" />
      </section>
    </main>

    <div v-if="notice" class="toast">{{ notice }}</div>
  </div>
</template>
