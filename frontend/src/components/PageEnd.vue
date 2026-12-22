<script setup lang="ts">
import type { usePages } from '../paging'
defineProps<{ pages: ReturnType<typeof usePages>; empty: string }>()
</script>

<template>
  <div class="state" v-if="pages.busy" role="status">加载中…</div>
  <div class="state error" v-else-if="pages.error" role="alert">
    {{ pages.error }} <button class="soft" @click="pages.load()">重新加载</button>
  </div>
  <div class="state" v-else-if="pages.more"><button class="soft" @click="pages.load()">加载更多</button></div>
  <div class="state" v-else-if="!pages.items.length">{{ empty }}</div>
</template>
