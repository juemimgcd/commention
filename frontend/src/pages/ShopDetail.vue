<script setup lang="ts">
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { Clock, MapPin, PenLine, Star } from '@lucide/vue'
import { api, message, type Shop, type Voucher } from '../api'
import Gallery from '../components/Gallery.vue'
import Coupon from '../components/Coupon.vue'

const id = useRoute().params.id
const shop = ref<Shop>()
const vouchers = ref<Voucher[]>([])
const error = ref('')
const voucherError = ref('')
async function load() {
  error.value = ''
  try { shop.value = await api('/shop/' + id) }
  catch (e) { error.value = message(e) }
}
async function coupons() {
  voucherError.value = ''
  try { vouchers.value = await api('/voucher/list/' + id) }
  catch (e) { voucherError.value = message(e) }
}
load()
coupons()
</script>

<template>
  <section v-if="shop" class="split">
    <Gallery :images="shop.images" :alt="shop.name" detail />
    <div class="stack">
      <h1>{{ shop.name }}</h1>
      <div class="shop-meta">
        <strong v-if="shop.score"><Star :size="16" fill="currentColor" />{{ (shop.score / 10).toFixed(1) }}</strong>
        <span>{{ shop.comments }} 条评价</span><span v-if="shop.avgPrice">人均 ¥{{ shop.avgPrice }}</span>
      </div>
      <p class="row"><MapPin :size="18" />{{ shop.area }} {{ shop.address }}</p>
      <p class="row" v-if="shop.openHours"><Clock :size="18" />{{ shop.openHours }}</p>
      <RouterLink class="primary fit" :to="{ path: '/write', query: { shop: shop.id } }"><PenLine :size="17" />写探店笔记</RouterLink>
      <h2 v-if="vouchers.length">店铺优惠</h2>
      <Coupon v-for="voucher in vouchers" :key="voucher.id" :voucher="voucher" />
      <div v-if="voucherError" class="error">{{ voucherError }} <button @click="coupons">重新加载优惠券</button></div>
    </div>
  </section>
  <div class="state" v-else-if="error">{{ error }}<button class="soft" @click="load">重试</button></div>
  <div class="state" v-else>加载中…</div>
</template>
