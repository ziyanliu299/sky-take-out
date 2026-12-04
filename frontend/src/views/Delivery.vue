<script setup>
import { ref, onMounted } from 'vue'
import { Bike, PackageCheck, Truck } from 'lucide-vue-next'
import { api, json } from '../api'
import Toast from '../components/Toast.vue'

const activeRows = ref([])
const allRows = ref([])
const waiting = ref([])
const availableRiders = ref([])
const pick = ref({ orderId: null, riderId: null })
const toast = ref('')
const toastType = ref('')
const error = ref('')

function flash(message, kind = '') {
  toast.value = message
  toastType.value = kind
  setTimeout(() => (toast.value = ''), 3200)
}

async function load() {
  error.value = ''
  try {
    activeRows.value = await api('/api/admin/delivery/active')
    allRows.value = await api('/api/admin/delivery')
    // The two halves of Phase 3 query 13: orders waiting for a rider, and the
    // riders free to take them.
    waiting.value = (await api('/api/admin/query/Q13a/run', { method: 'POST', body: json({}) })).rows
    availableRiders.value = (await api('/api/admin/query/Q13b/run', { method: 'POST', body: json({}) })).rows
  } catch (e) {
    error.value = e.message
  }
}

async function assign() {
  if (!pick.value.orderId || !pick.value.riderId) {
    flash('Choose both an order and a rider', 'error')
    return
  }
  try {
    await api('/api/admin/delivery', {
      method: 'POST',
      body: json({ orderId: Number(pick.value.orderId), riderId: Number(pick.value.riderId) })
    })
    flash('Rider assigned')
    pick.value = { orderId: null, riderId: null }
    load()
  } catch (e) {
    flash(e.message, 'error')
  }
}

async function advance(row, step) {
  try {
    await api(`/api/admin/delivery/${row.delivery_id}/${step}`, { method: 'PUT' })
    flash(step === 'pickup' ? 'Picked up, order is now out for delivery' : 'Delivered, order is now completed')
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
      <h1>Delivery</h1>
      <p>Assigning a rider inserts a DELIVERY row; the triggers check the rider and the order, then drive both statuses.</p>
    </div>
    <button class="secondary" @click="load">Refresh</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <section class="plain-section">
    <h2>Assign a rider</h2>
    <div class="filters">
      <select v-model="pick.orderId">
        <option :value="null" disabled>Order waiting for a rider</option>
        <option v-for="row in waiting" :key="row[0]" :value="row[0]">
          {{ row[1] }} &mdash; {{ row[3] }}
        </option>
      </select>
      <select v-model="pick.riderId">
        <option :value="null" disabled>Available rider</option>
        <option v-for="row in availableRiders" :key="row[0]" :value="row[0]">
          {{ row[1] }} ({{ row[2] }})
        </option>
      </select>
      <button class="primary" @click="assign"><Bike :size="18" />Assign</button>
    </div>
    <p v-if="!waiting.length" class="eyebrow">No accepted orders are waiting for a rider right now.</p>
  </section>

  <section class="plain-section">
    <h2>In progress</h2>
    <p class="eyebrow">Read from v_active_deliveries</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr><th>Order</th><th>Rider</th><th>Delivery status</th><th>Order status</th><th>Address</th><th class="actions">Actions</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in activeRows" :key="row.delivery_id">
            <td><strong>{{ row.order_number }}</strong></td>
            <td>{{ row.rider_name }}<br /><small>{{ row.rider_phone }}</small></td>
            <td><span class="status amber">{{ row.delivery_status }}</span></td>
            <td>{{ row.order_status }}</td>
            <td>{{ row.recipient_address }}</td>
            <td class="actions">
              <button
                v-if="row.delivery_status === 'Rider Assigned'"
                title="Mark as picked up"
                @click="advance(row, 'pickup')"
              ><Truck /></button>
              <button
                v-if="row.delivery_status === 'On the Way'"
                title="Mark as delivered"
                @click="advance(row, 'deliver')"
              ><PackageCheck /></button>
            </td>
          </tr>
          <tr v-if="!activeRows.length"><td colspan="6">Nothing out for delivery.</td></tr>
        </tbody>
      </table>
    </div>
  </section>

  <section class="plain-section">
    <h2>All assignments</h2>
    <div class="table-wrap">
      <table>
        <thead>
          <tr><th>Order</th><th>Rider</th><th>Assigned by</th><th>Assigned at</th><th>Delivery status</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in allRows" :key="row.delivery_id">
            <td>{{ row.order_number }}</td>
            <td>{{ row.rider_name }}</td>
            <td>{{ row.employee_name }}</td>
            <td>{{ String(row.assigned_time || '').replace('T', ' ') }}</td>
            <td>{{ row.delivery_status }}</td>
          </tr>
          <tr v-if="!allRows.length"><td colspan="5">No deliveries recorded.</td></tr>
        </tbody>
      </table>
    </div>
  </section>

  <Toast :message="toast" :type="toastType" />
</template>
