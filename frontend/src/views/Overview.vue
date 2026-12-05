<script setup>
import { ref, onMounted, computed } from 'vue'
import { ShoppingBag, CircleDollarSign, Clock3, CheckCircle2 } from 'lucide-vue-next'
import { api, money } from '../api'

const stats = ref({ byStatus: [], totals: {} })
const error = ref('')

const byStatus = computed(() => stats.value.byStatus || [])
const countOf = status => byStatus.value.find(r => r.order_status === status)?.order_count ?? 0

async function load() {
  error.value = ''
  try {
    stats.value = await api('/api/admin/order/statistics')
  } catch (e) {
    error.value = e.message
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1>Overview</h1>
      <p>Order counts and revenue, aggregated over the ORDERS relation</p>
    </div>
    <button class="secondary" @click="load">Refresh</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div class="metric-grid">
    <article>
      <span class="metric-icon green"><ShoppingBag /></span>
      <div>
        <label>All Orders</label>
        <strong>{{ stats.totals?.total_orders ?? 0 }}</strong>
      </div>
    </article>
    <article>
      <span class="metric-icon amber"><Clock3 /></span>
      <div>
        <label>Awaiting Acceptance</label>
        <strong>{{ countOf('Awaiting Acceptance') }}</strong>
      </div>
    </article>
    <article>
      <span class="metric-icon blue"><CheckCircle2 /></span>
      <div>
        <label>Completed</label>
        <strong>{{ countOf('Completed') }}</strong>
      </div>
    </article>
    <article>
      <span class="metric-icon red"><CircleDollarSign /></span>
      <div>
        <label>Completed Revenue</label>
        <strong>{{ money(stats.totals?.completed_revenue ?? 0) }}</strong>
      </div>
    </article>
  </div>

  <section class="plain-section">
    <h2>Orders by status</h2>
    <div class="table-wrap">
      <table>
        <thead>
          <tr><th>Order status</th><th>Orders</th><th>Total amount</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in byStatus" :key="row.order_status">
            <td><span class="status on">{{ row.order_status }}</span></td>
            <td>{{ row.order_count }}</td>
            <td class="price">{{ money(row.amount) }}</td>
          </tr>
          <tr v-if="!byStatus.length"><td colspan="3">No orders yet.</td></tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
