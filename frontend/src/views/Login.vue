<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Store } from 'lucide-vue-next'
import { api, json, session } from '../api'

const router = useRouter()
const username = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)

async function submit() {
  error.value = ''
  busy.value = true
  try {
    const data = await api('/api/admin/employee/login', {
      method: 'POST',
      body: json({ username: username.value, password: password.value })
    })
    session.save(data)
    router.push('/')
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="login-panel">
      <div class="login-brand">
        <span class="brand-mark"><Store :size="26" /></span>
        <div>
          <strong>Sky Takeout</strong>
          <p>Restaurant management</p>
        </div>
      </div>

      <form @submit.prevent="submit">
        <label>
          Username
          <input v-model="username" autocomplete="username" placeholder="Your username" />
        </label>
        <label>
          Password
          <input v-model="password" type="password" autocomplete="current-password" />
        </label>
        <p v-if="error" class="error">{{ error }}</p>
        <button class="primary full" :disabled="busy">{{ busy ? 'Signing in...' : 'Sign In' }}</button>
      </form>

      <p class="eyebrow">Employee accounts sign in here. Customers use the ordering site.</p>
    </section>
  </div>
</template>
