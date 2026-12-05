<script setup>
import { ref, onMounted } from 'vue'
import { TicketPercent } from 'lucide-vue-next'
import { api, money } from '../api'

const available = ref([])
const mine = ref([])
const error = ref('')
const toast = ref('')

function flash(message) {
  toast.value = message
  setTimeout(() => (toast.value = ''), 2600)
}

async function load() {
  error.value = ''
  try {
    available.value = await api('/api/user/coupon/available')
    mine.value = await api('/api/user/coupon/mine')
  } catch (e) {
    error.value = e.message
  }
}

async function claim(coupon) {
  try {
    await api(`/api/user/coupon/${coupon.coupon_id}/claim`, { method: 'POST' })
    flash(`${coupon.coupon_code} is yours`)
    load()
  } catch (e) {
    flash(e.message)
  }
}

onMounted(load)
</script>

<template>
  <h2 class="section-heading">Coupons</h2>
  <p class="muted">
    Claiming writes a CUSTOMER_COUPON row. Redemption happens inside sp_place_order,
    which also marks the row as used.
  </p>

  <p v-if="error" class="error">{{ error }}</p>

  <h3 class="section-heading">Available to claim</h3>
  <div class="address-list">
    <article v-for="coupon in available" :key="coupon.coupon_id" class="coupon-option">
      <div class="coupon-title">
        <TicketPercent :size="18" />
        <strong>{{ coupon.coupon_code }}</strong>
      </div>
      <p>{{ money(coupon.discount_amount) }} off, minimum spend {{ money(coupon.min_spend) }}</p>
      <p class="muted">Valid {{ coupon.start_date }} to {{ coupon.end_date }}</p>
      <button class="primary" @click="claim(coupon)">Claim</button>
    </article>
    <p v-if="!available.length" class="empty">Nothing new to claim right now.</p>
  </div>

  <h3 class="section-heading">Your coupons</h3>
  <div class="address-list">
    <article v-for="coupon in mine" :key="coupon.coupon_id" class="coupon-option">
      <div class="coupon-title">
        <strong>{{ coupon.coupon_code }}</strong>
        <span class="kicker" :class="coupon.status === 'Unused' ? 'green' : 'muted'">{{ coupon.status }}</span>
      </div>
      <p>{{ money(coupon.discount_amount) }} off, minimum spend {{ money(coupon.min_spend) }}</p>
      <p class="muted">
        Valid {{ coupon.start_date }} to {{ coupon.end_date }}
        <template v-if="!Number(coupon.in_window)"> &middot; not valid today</template>
      </p>
      <p v-if="coupon.order_id" class="muted">Used on order #{{ coupon.order_id }}</p>
    </article>
    <p v-if="!mine.length" class="empty">You have not claimed any coupons yet.</p>
  </div>

  <div v-if="toast" class="toast">{{ toast }}</div>
</template>
