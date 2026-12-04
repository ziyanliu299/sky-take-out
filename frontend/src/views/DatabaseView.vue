<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../api'

const schema = ref(null)
const checks = ref([])
const source = ref(null)
const error = ref('')
const tab = ref('tables')

const TABS = [
  ['tables', 'Tables'],
  ['views', 'Views'],
  ['routines', 'Function & Procedure'],
  ['triggers', 'Triggers'],
  ['indexes', 'Indexes'],
  ['checks', 'CHECK constraints']
]

async function load() {
  error.value = ''
  try {
    schema.value = await api('/api/admin/db/objects')
    checks.value = await api('/api/admin/db/checks')
  } catch (e) {
    error.value = e.message
  }
}

async function showSource(type, name) {
  try {
    source.value = await api(`/api/admin/db/source/${type}/${name}`)
  } catch (e) {
    error.value = e.message
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1>Database</h1>
      <p>
        Read straight from information_schema, so what you see is what is really running
        in <strong>{{ schema?.database }}</strong>.
      </p>
    </div>
    <button class="secondary" @click="load">Refresh</button>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <div v-if="schema" class="metric-grid">
    <article><span class="metric-icon green"></span><div><label>Tables</label><strong>{{ schema.tables.length }}</strong></div></article>
    <article><span class="metric-icon blue"></span><div><label>Views</label><strong>{{ schema.views.length }}</strong></div></article>
    <article><span class="metric-icon amber"></span><div><label>Routines</label><strong>{{ schema.routines.length }}</strong></div></article>
    <article><span class="metric-icon red"></span><div><label>Triggers</label><strong>{{ schema.triggers.length }}</strong></div></article>
  </div>

  <div class="filters">
    <button
      v-for="item in TABS"
      :key="item[0]"
      :class="tab === item[0] ? 'primary' : 'secondary'"
      @click="tab = item[0]; source = null"
    >{{ item[1] }}</button>
  </div>

  <div v-if="schema" class="table-wrap">
    <table v-if="tab === 'tables'">
      <thead><tr><th>Table</th><th>Columns</th><th>Approx. rows</th><th class="actions"></th></tr></thead>
      <tbody>
        <tr v-for="row in schema.tables" :key="row.table_name">
          <td><strong>{{ row.table_name }}</strong></td>
          <td>{{ row.column_count }}</td>
          <td>{{ row.approx_rows }}</td>
          <td class="actions"><button class="text-action" @click="showSource('table', row.table_name)">Show DDL</button></td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="tab === 'views'">
      <thead><tr><th>View</th><th class="actions"></th></tr></thead>
      <tbody>
        <tr v-for="row in schema.views" :key="row.view_name">
          <td><strong>{{ row.view_name }}</strong></td>
          <td class="actions"><button class="text-action" @click="showSource('view', row.view_name)">Show definition</button></td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="tab === 'routines'">
      <thead><tr><th>Name</th><th>Type</th><th>Returns</th><th class="actions"></th></tr></thead>
      <tbody>
        <tr v-for="row in schema.routines" :key="row.routine_name">
          <td><strong>{{ row.routine_name }}</strong></td>
          <td>{{ row.routine_type }}</td>
          <td>{{ row.returns_type || '—' }}</td>
          <td class="actions">
            <button class="text-action" @click="showSource(row.routine_type.toLowerCase(), row.routine_name)">Show source</button>
          </td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="tab === 'triggers'">
      <thead><tr><th>Trigger</th><th>Timing</th><th>Event</th><th>On table</th><th class="actions"></th></tr></thead>
      <tbody>
        <tr v-for="row in schema.triggers" :key="row.trigger_name">
          <td><strong>{{ row.trigger_name }}</strong></td>
          <td>{{ row.timing }}</td>
          <td>{{ row.event }}</td>
          <td>{{ row.on_table }}</td>
          <td class="actions"><button class="text-action" @click="showSource('trigger', row.trigger_name)">Show source</button></td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="tab === 'indexes'">
      <thead><tr><th>Index</th><th>Table</th><th>Columns</th><th>Unique</th></tr></thead>
      <tbody>
        <tr v-for="row in schema.indexes" :key="row.on_table + row.index_name">
          <td><strong>{{ row.index_name }}</strong></td>
          <td>{{ row.on_table }}</td>
          <td>{{ row.columns }}</td>
          <td>{{ Number(row.is_unique) ? 'Yes' : 'No' }}</td>
        </tr>
      </tbody>
    </table>

    <table v-else>
      <thead><tr><th>Constraint</th><th>Table</th><th>Clause</th></tr></thead>
      <tbody>
        <tr v-for="row in checks" :key="row.constraint_name">
          <td><strong>{{ row.constraint_name }}</strong></td>
          <td>{{ row.on_table }}</td>
          <td><code>{{ row.check_clause }}</code></td>
        </tr>
      </tbody>
    </table>
  </div>

  <section v-if="source" class="plain-section">
    <h2>{{ source.type }} {{ source.name }}</h2>
    <pre class="sql-block">{{ source.ddl }}</pre>
  </section>
</template>
