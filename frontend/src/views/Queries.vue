<script setup>
import { ref, onMounted } from 'vue'
import { Play, RotateCcw } from 'lucide-vue-next'
import { api, json } from '../api'

const catalog = ref([])
const selected = ref(null)
const inputs = ref({})
const result = ref(null)
const error = ref('')
const busy = ref(false)

async function loadCatalog() {
  try {
    catalog.value = await api('/api/admin/query')
    if (catalog.value.length) select(catalog.value[0])
  } catch (e) {
    error.value = e.message
  }
}

function select(query) {
  selected.value = query
  result.value = null
  error.value = ''
  resetInputs()
}

function resetInputs() {
  const next = {}
  for (const param of selected.value.params) next[param.name] = param.defaultValue
  inputs.value = next
}

async function run() {
  error.value = ''
  busy.value = true
  try {
    result.value = await api(`/api/admin/query/${selected.value.id}/run`, {
      method: 'POST',
      body: json({ params: inputs.value })
    })
  } catch (e) {
    error.value = e.message
    result.value = null
  } finally {
    busy.value = false
  }
}

onMounted(loadCatalog)
</script>

<template>
  <div class="page-head">
    <div>
      <h1>SQL Queries</h1>
      <p>
        The nine queries from dbSQL.sql, which are the SQL versions of the Phase 3 relational algebra.
        Only these statements can run, and every value below is bound as a parameter.
      </p>
    </div>
  </div>

  <div class="query-console">
    <aside class="query-list">
      <button
        v-for="query in catalog"
        :key="query.id"
        :class="{ active: selected && selected.id === query.id }"
        @click="select(query)"
      >
        <strong>{{ query.id }}</strong>
        <span>{{ query.title }}</span>
      </button>
    </aside>

    <section v-if="selected" class="query-pane">
      <h2>{{ selected.id }} &middot; {{ selected.title }}</h2>
      <p class="query-question">{{ selected.question }}</p>
      <p class="eyebrow">Features: {{ selected.features }}</p>

      <pre class="sql-block">{{ selected.sql }}</pre>

      <div v-if="selected.params.length" class="param-grid">
        <label v-for="param in selected.params" :key="param.name">
          {{ param.label }}
          <input v-model="inputs[param.name]" :placeholder="param.defaultValue" />
          <small>{{ param.type }}</small>
        </label>
      </div>
      <p v-else class="eyebrow">This query takes no parameters.</p>

      <div class="filters">
        <button class="primary" :disabled="busy" @click="run">
          <Play :size="17" />{{ busy ? 'Running...' : 'Run query' }}
        </button>
        <button v-if="selected.params.length" class="secondary" @click="resetInputs">
          <RotateCcw :size="16" />Reset to defaults
        </button>
      </div>

      <p v-if="error" class="error">{{ error }}</p>

      <div v-if="result" class="query-result">
        <p class="eyebrow">{{ result.rowCount }} row(s) returned in {{ result.elapsedMs }} ms</p>
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th v-for="column in result.columns" :key="column">{{ column }}</th></tr>
            </thead>
            <tbody>
              <tr v-for="(row, index) in result.rows" :key="index">
                <td v-for="(cell, c) in row" :key="c">{{ cell === null ? 'NULL' : cell }}</td>
              </tr>
              <tr v-if="!result.rows.length">
                <td :colspan="result.columns.length || 1">No rows matched.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </div>
</template>
