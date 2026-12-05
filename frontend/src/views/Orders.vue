<script setup>
import { ref, onMounted } from 'vue'
import { Eye, Check, Ban } from 'lucide-vue-next'
import { api, json, money } from '../api'
import Modal from '../components/Modal.vue'
import Toast from '../components/Toast.vue'

const STATUSES = [
  'Pending Payment', 'Awaiting Acceptance', 'Accepted',
  'Out for Delivery', 'Completed', 'Cancelled'
]

const rows = ref([])
const status = ref('')
const detail = ref(null)
const toast = ref('')
const toastType = ref('')
const error = ref('')

async function load() {
  error.value = ''
  try {
    rows.value = await api(`/api/admin/order${status.value ? '?status=' + encodeURIComponent(status.value) : ''}`)
  } catch (e) {
    error.value = e.message
  }
}

function flash(message, kind = '') {
  toast.value = message
  toastType.value = kind
  setTimeout(() => (toast.value = ''), 3200)
}

async function open(row) {
  try {
    detail.value = await api(`/api/admin/order/${row.orderId}`)
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function accept(row) {
  try {
    await api(`/api/admin/order/${row.orderId}/accept`, { method: 'PUT' })
    flash(`Order ${row.orderNumber} accepted`)
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function cancel(row) {
  const reason = prompt('Why is this order being cancelled?', 'Out of stock')
  if (reason === null) return
  try {
    await api(`/api/admin/order/${row.orderId}/cancel`, { method: 'PUT', body: json({ reason }) })
    flash(`Order ${row.orderNumber} cancelled`)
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
      <h1>Orders</h1>
      <p>The ORDERS relation. Completed and cancelled orders are final: a trigger refuses any further change.</p>
    </div>
    <button class="secondary" @click="load">Refresh</button>
  </div>

  <div class="filters">
    <select v-model="status" @change="load">
      <option value="">All statuses</option>
      <option v-for="s in STATUSES" :key="s" :value="s">{{ s }}</option>
    </select>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="table-wrap">
    <table>
      <thead>
        <tr>
          <th>Order number</th><th>Placed</th><th>Recipient</th>
          <th>Total</th><th>Payment</th><th>Status</th><th class="actions">Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.orderId">
          <td><strong>{{ row.orderNumber }}</strong></td>
          <td>{{ (row.orderTime || '').replace('T', ' ') }}</td>
          <td>{{ row.recipientName }}</td>
          <td class="price">{{ money(row.totalAmount) }}</td>
          <td><span class="status" :class="row.paymentStatus === 'Paid' ? 'on' : 'off'">{{ row.paymentStatus }}</span></td>
          <td><span class="status on">{{ row.orderStatus }}</span></td>
          <td class="actions">
            <button title="View" @click="open(row)"><Eye /></button>
            <button
              v-if="row.orderStatus === 'Awaiting Acceptance'"
              title="Accept this order"
              @click="accept(row)"
            ><Check /></button>
            <button
              v-if="!['Completed', 'Cancelled'].includes(row.orderStatus)"
              title="Cancel this order"
              class="danger"
              @click="cancel(row)"
            ><Ban /></button>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="7">No orders match.</td></tr>
      </tbody>
    </table>
  </div>

  <Modal v-if="detail" :title="'Order ' + detail.order.orderNumber" @close="detail = null">
    <div class="order-detail">
      <p class="detail-line"><span>Status</span><strong>{{ detail.order.orderStatus }}</strong></p>
      <p class="detail-line"><span>Payment</span><strong>{{ detail.order.paymentStatus }}</strong></p>
      <p class="detail-line"><span>Recipient</span><strong>{{ detail.order.recipientName }} &middot; {{ detail.order.recipientPhone }}</strong></p>
      <p class="detail-line"><span>Address</span><strong>{{ detail.order.recipientAddress }}</strong></p>

      <div class="table-wrap">
        <table>
          <thead><tr><th>#</th><th>Item</th><th>Unit price</th><th>Qty</th></tr></thead>
          <tbody>
            <tr v-for="item in detail.items" :key="item.itemNo">
              <td>{{ item.itemNo }}</td>
              <td>{{ item.itemName }}</td>
              <td class="price">{{ money(item.unitPrice) }}</td>
              <td>{{ item.quantity }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <p class="detail-line"><span>Items subtotal</span><strong>{{ money(detail.order.originalAmount) }}</strong></p>
      <p class="detail-line"><span>Coupon discount</span><strong>-{{ money(detail.order.discountAmount) }}</strong></p>
      <p class="detail-line"><span>Delivery fee</span><strong>{{ money(detail.order.deliveryFee) }}</strong></p>
      <p class="detail-line detail-total"><span>Total</span><strong>{{ money(detail.order.totalAmount) }}</strong></p>

      <p v-if="detail.completion" class="eyebrow">
        COMPLETED_ORDER row written by trg_orders_after_update at
        {{ (detail.completion.completionTime || '').replace('T', ' ') }}
      </p>
      <p v-if="detail.cancellation" class="eyebrow">
        CANCELLED_ORDER row, reason: {{ detail.cancellation.cancellationReason }}
      </p>
    </div>
  </Modal>

  <Toast :message="toast" :type="toastType" />
</template>
