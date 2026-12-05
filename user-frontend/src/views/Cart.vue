<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Minus, Plus, Trash2 } from 'lucide-vue-next'
import { api, json, money } from '../api'

const router = useRouter()
const cart = ref({ lines: [], subtotal: 0 })
const addresses = ref([])
const coupons = ref([])
const addressId = ref(null)
const couponId = ref(null)
const shop = ref({ deliveryFee: '0.00' })
const error = ref('')
const toast = ref('')
const placing = ref(false)

const chosenCoupon = computed(() => coupons.value.find(c => c.coupon_id === couponId.value))

/** What the order will cost, mirroring what sp_place_order will compute. */
const total = computed(() => {
  const subtotal = Number(cart.value.subtotal || 0)
  if (subtotal === 0) return 0
  const discount = chosenCoupon.value ? Math.min(Number(chosenCoupon.value.discount_amount), subtotal) : 0
  return (subtotal - discount + Number(shop.value.deliveryFee || 0)).toFixed(2)
})

function flash(message) {
  toast.value = message
  setTimeout(() => (toast.value = ''), 2800)
}

async function load() {
  error.value = ''
  try {
    cart.value = await api('/api/user/cart')
    shop.value = await api('/api/shop')
    addresses.value = await api('/api/user/address')
    addressId.value = addresses.value.find(a => a.isDefault)?.addressId ?? addresses.value[0]?.addressId ?? null
    coupons.value = (await api('/api/user/coupon/mine')).filter(c => c.status === 'Unused' && Number(c.in_window))
  } catch (e) {
    error.value = e.message
  }
}

async function setQuantity(line, quantity) {
  try {
    cart.value = await api(`/api/user/cart/${line.cartItemId}`, {
      method: 'PUT',
      body: json({ quantity })
    })
  } catch (e) {
    flash(e.message)
  }
}

async function remove(line) {
  try {
    cart.value = await api(`/api/user/cart/${line.cartItemId}`, { method: 'DELETE' })
  } catch (e) {
    flash(e.message)
  }
}

async function checkout() {
  error.value = ''
  placing.value = true
  try {
    // Everything below happens inside sp_place_order as one transaction.
    const result = await api('/api/user/order', {
      method: 'POST',
      body: json({ addressId: addressId.value, couponId: couponId.value })
    })
    flash(`Order ${result.order.orderNumber} placed`)
    router.push('/orders')
  } catch (e) {
    error.value = e.message
  } finally {
    placing.value = false
  }
}

onMounted(load)
</script>

<template>
  <h2 class="section-heading">Your cart</h2>
  <p class="muted">The subtotal comes from the fn_cart_subtotal function in the database.</p>

  <p v-if="error" class="error">{{ error }}</p>

  <div v-if="cart.lines.length" class="sheet">
    <div v-for="line in cart.lines" :key="line.cartItemId" class="cart-row">
      <div class="cart-name">
        <strong>{{ line.itemName }}</strong>
        <span class="kicker">{{ line.itemType }} &middot; {{ money(line.unitPrice) }} each</span>
      </div>
      <div class="stepper">
        <button @click="setQuantity(line, line.quantity - 1)"><Minus :size="15" /></button>
        <b>{{ line.quantity }}</b>
        <button @click="setQuantity(line, line.quantity + 1)"><Plus :size="15" /></button>
      </div>
      <b>{{ money(line.lineTotal) }}</b>
      <button class="icon-btn" title="Remove" @click="remove(line)"><Trash2 :size="16" /></button>
    </div>
  </div>
  <p v-else class="empty">Your cart is empty. Add something from the menu.</p>

  <section v-if="cart.lines.length" class="checkout">
    <h3>Checkout</h3>

    <label class="coupon-box">
      Deliver to
      <select v-model="addressId">
        <option :value="null" disabled>Choose an address</option>
        <option v-for="a in addresses" :key="a.addressId" :value="a.addressId">
          {{ a.recipientName }} &mdash; {{ a.addressDetail }}
        </option>
      </select>
    </label>
    <p v-if="!addresses.length" class="hint">
      You have no saved addresses yet. Add one on the Addresses tab first.
    </p>

    <label class="coupon-box">
      Coupon
      <select v-model="couponId">
        <option :value="null">No coupon</option>
        <option v-for="c in coupons" :key="c.coupon_id" :value="c.coupon_id">
          {{ c.coupon_code }} &mdash; {{ money(c.discount_amount) }} off, minimum spend {{ money(c.min_spend) }}
        </option>
      </select>
    </label>

    <div class="activity-row"><span>Items subtotal</span><b>{{ money(cart.subtotal) }}</b></div>
    <div v-if="chosenCoupon" class="activity-row"><span>Coupon discount</span><b>-{{ money(chosenCoupon.discount_amount) }}</b></div>
    <div class="activity-row"><span>Delivery fee</span><b>{{ money(shop.deliveryFee) }}</b></div>
    <div class="activity-row"><span><strong>Total</strong></span><b>{{ money(total) }}</b></div>

    <button class="primary" :disabled="placing" @click="checkout">
      {{ placing ? 'Placing your order...' : 'Place Order' }}
    </button>
  </section>

  <div v-if="toast" class="toast">{{ toast }}</div>
</template>
