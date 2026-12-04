import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import Login from './views/Login.vue'
import MenuView from './views/MenuView.vue'
import Cart from './views/Cart.vue'
import Addresses from './views/Addresses.vue'
import Coupons from './views/Coupons.vue'
import Orders from './views/Orders.vue'
import { session } from './api'
import './style.css'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', component: Login },
    { path: '/', component: MenuView },
    { path: '/cart', component: Cart, meta: { auth: true } },
    { path: '/addresses', component: Addresses, meta: { auth: true } },
    { path: '/coupons', component: Coupons, meta: { auth: true } },
    { path: '/orders', component: Orders, meta: { auth: true } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(to => {
  if (to.meta.auth && !session.signedIn) return '/login'
})

createApp(App).use(router).mount('#app')
