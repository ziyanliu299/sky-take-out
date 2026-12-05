<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { UtensilsCrossed, ShoppingCart, MapPin, TicketPercent, ReceiptText, LogOut, LogIn } from 'lucide-vue-next'
import { api, session } from './api'

const router = useRouter()
const route = useRoute()
const shop = ref({ isOpen: 1, deliveryFee: '0.00' })

const tabs = [
  ['/', 'Menu', UtensilsCrossed],
  ['/cart', 'Cart', ShoppingCart],
  ['/orders', 'Orders', ReceiptText],
  ['/coupons', 'Coupons', TicketPercent],
  ['/addresses', 'Addresses', MapPin]
]

const signedIn = computed(() => session.signedIn)

async function loadShop() {
  try { shop.value = await api('/api/shop') } catch { /* the banner just stays neutral */ }
}

function logout() {
  session.clear()
  router.push('/login')
}

onMounted(loadShop)
</script>

<template>
  <div class="app">
    <header class="top">
      <div class="top-inner">
        <div class="brand">
          <UtensilsCrossed :size="22" />
          <div>
            <strong>Sky Takeout</strong>
            <span class="kicker">Order food for delivery</span>
          </div>
        </div>
        <div class="profile">
          <span class="shop-state" :class="shop.isOpen ? 'online' : 'closed'">
            {{ shop.isOpen ? 'Open now' : 'Closed' }}
          </span>
          <button v-if="signedIn" class="text-btn" @click="logout">
            <LogOut :size="16" />{{ session.name }}
          </button>
          <button v-else class="text-btn" @click="router.push('/login')">
            <LogIn :size="16" />Sign in
          </button>
        </div>
      </div>
    </header>

    <!-- The sign-in page is a single centred card, so it opts out of the
         two-column layout the rest of the site uses. -->
    <main :class="['layout', { 'layout-single': route.path === '/login' }]">
      <router-view />
    </main>

    <nav v-if="route.path !== '/login'" class="bottom-nav">
      <button
        v-for="tab in tabs"
        :key="tab[0]"
        :class="{ active: route.path === tab[0] }"
        @click="router.push(tab[0])"
      >
        <component :is="tab[2]" :size="19" />
        <span>{{ tab[1] }}</span>
      </button>
    </nav>
  </div>
</template>
