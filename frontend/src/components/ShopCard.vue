<script setup lang="ts">
import { Star } from '@lucide/vue'
import type { Shop } from '../api'
import Gallery from './Gallery.vue'
defineProps<{ shop: Shop }>()
</script>

<template>
  <RouterLink class="shop-card" :to="'/shop/' + shop.id">
    <Gallery :images="shop.images" :alt="shop.name" />
    <h3>{{ shop.name }}</h3>
    <div class="shop-meta">
      <strong v-if="shop.score"><Star :size="15" fill="currentColor" />{{ (shop.score / 10).toFixed(1) }}</strong>
      <span v-if="shop.avgPrice">¥{{ shop.avgPrice }}/人</span>
      <span>{{ shop.area }}</span>
      <span v-if="shop.distance != null">{{ Math.round(shop.distance) }} m</span>
    </div>
  </RouterLink>
</template>
