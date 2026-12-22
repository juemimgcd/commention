<script setup lang="ts">
import { ref } from 'vue'
import { photoUrls } from '../api'
defineProps<{ id: number; icon?: string }>()
const broken = ref(false)
</script>

<template>
  <span class="avatar" :class="'tone-' + (id % 4)">
    <img v-if="icon && photoUrls(icon)[0] && !broken" :src="photoUrls(icon)[0]" alt="" referrerpolicy="no-referrer" @error="broken = true">
    <svg v-else viewBox="0 0 32 32" aria-hidden="true">
      <path fill="currentColor" d="M5 30Q1 15 7 6L12 10Q16 9 20 10L26 5Q31 13 28 30Z"/>
      <path d="M11 16v2m10-2v2m-7 3q2 3 4 0" fill="none" stroke="#382818" stroke-width="1.8" stroke-linecap="round"/>
    </svg>
  </span>
</template>
