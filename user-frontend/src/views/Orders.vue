<script setup>
import { ref, onMounted } from 'vue'
import { api, json, money } from '../api'

const rows = ref([])
const error = ref('')
const toast = ref('')

function flash(message) {
  toast.value = message
  setTimeout(() => (toast.value = ''), 3000)
}

async function load() {
  error.value = ''
  try {
    rows.value = await api('/api/user/order')
  } catch (e) {
    error.value = e.message
  }
}

async function pay(view) {
  try {
    await api(`/api/user/order/${view.order.orderId}/pay`, { method: 'PUT' })
    flash('Payment recorded. The shop will accept your order shortly.')
    load()
  } catch (e) {
    flash(e.message)
  }
}

async function cancel(view) {
  const reason = prompt('Why are you cancelling?', 'Changed my mind')
  if (reason === null) return
  try {
    await api(`/api/user/order/${view.order.orderId}/cancel`, { method: 'PUT', body: json({ reason }) })
    flash('Order cancelled')
    load()
  } catch (e) {
    flash(e.message)
  }
}

const canPay = order => order.orderStatus === 'Pending Payment'
const canCancel = order => ['Pending Payment', 'Awaiting Acceptance'].includes(order.orderStatus)

onMounted(load)
</script>

<template>
  <h2 class="section-heading">Your orders</h2>
  <p class="muted">Once an order is completed or cancelled, a trigger makes that status final.</p>

  <p v-if="error" class="error">{{ error }}</p>

  <div v-for="view in rows" :key="view.order.orderId" class="order-card">
    <div class="order-top">
      <strong>{{ view.order.orderNumber }}</strong>
      <span class="kicker">{{ view.order.orderStatus }}</span>
    </div>

    <p class="muted">{{ (view.order.orderTime || '').replace('T', ' ') }}</p>

    <div v-for="item in view.items" :key="item.itemNo" class="activity-row">
      <span>{{ item.itemName }} &times; {{ item.quantity }}</span>
      <b>{{ money(item.unitPrice) }}</b>
    </div>

    <div class="activity-row"><span>Items subtotal</span><b>{{ money(view.order.originalAmount) }}</b></div>
    <div v-if="Number(view.order.discountAmount) > 0" class="activity-row">
      <span>Coupon discount</span><b>-{{ money(view.order.discountAmount) }}</b>
    </div>
    <div class="activity-row"><span>Delivery fee</span><b>{{ money(view.order.deliveryFee) }}</b></div>
    <div class="activity-row"><span><strong>Total</strong></span><b>{{ money(view.order.totalAmount) }}</b></div>

    <p class="delivery-info">{{ view.order.recipientName }} &middot; {{ view.order.recipientAddress }}</p>

    <div class="order-bottom">
      <button v-if="canPay(view.order)" class="primary" @click="pay(view)">Pay now</button>
      <button v-if="canCancel(view.order)" class="text-btn delete-order" @click="cancel(view)">Cancel order</button>
    </div>
  </div>

  <p v-if="!rows.length" class="empty">You have not placed any orders yet.</p>

  <div v-if="toast" class="toast">{{ toast }}</div>
</template>
