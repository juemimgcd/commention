<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { api, message } from '../api'

defineProps<{ type: number }>()
const channels = ref<HTMLElement>()
const types = ref<{ id: number; name: string }[]>([])
const error = ref('')
async function getTypes() {
  error.value = ''
  try {
    types.value = await api('/shop-type/list')
    await nextTick()
    channels.value?.querySelector('.selected')?.scrollIntoView({ inline: 'nearest', block: 'nearest' })
  } catch (e) { error.value = message(e) }
}
getTypes()
</script>

<template>
  <nav ref="channels" class="channels" aria-label="店铺分类">
    <RouterLink to="/shops" :class="{ selected: !type }">全部</RouterLink>
    <RouterLink v-for="t in types" :key="t.id" :to="{ path: '/shops', query: { type: t.id } }"
      :class="{ selected: type === t.id }">{{ t.name }}</RouterLink>
    <button v-if="error" class="error" @click="getTypes">{{ error }}，重新加载分类</button>
  </nav>
</template>
