import { createApp } from 'vue'
import Shop from './Shop.vue'
import Seller from './Seller.vue'

createApp(location.pathname === '/seller' ? Seller : Shop).mount('#shop')
