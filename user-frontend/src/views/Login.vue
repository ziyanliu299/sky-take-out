<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, json, session } from '../api'

const router = useRouter()
const mode = ref('login')
const username = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)

async function submit() {
  error.value = ''
  busy.value = true
  try {
    const path = mode.value === 'login' ? '/api/user/login' : '/api/user/register'
    const data = await api(path, {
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
  <section class="login-modal">
    <h2>{{ mode === 'login' ? 'Welcome back' : 'Create an account' }}</h2>
    <p class="muted">
      {{ mode === 'login'
        ? 'Sign in to order, track deliveries and use your coupons.'
        : 'Pick a username and a password of at least six characters.' }}
    </p>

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
      <button class="primary" :disabled="busy">
        {{ busy ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account' }}
      </button>
    </form>

    <button class="switch-mode text-btn" @click="mode = mode === 'login' ? 'register' : 'login'; error = ''">
      {{ mode === 'login' ? 'New here? Create an account' : 'Already have an account? Sign in' }}
    </button>
  </section>
</template>
