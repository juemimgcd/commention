<script setup lang="ts">
import { ref } from 'vue'
import { Grid2x2, Rows2 } from '@lucide/vue'
import { api, type Note } from '../api'
import { usePages } from '../paging'
import Notes from '../components/Notes.vue'
import PageEnd from '../components/PageEnd.vue'

const { following } = defineProps<{ following?: boolean }>()
const compact = ref(false)
let lastId = Date.now()
let offset = 0
const feed = usePages<Note>(async page => {
  if (!following) {
    const notes = await api<Note[]>('/blog/hot?current=' + page)
    // Keep popularity order, but show distinct titles first within a tie.
    const titles = new Set<string>()
    const repeated = new Set<number>()
    for (const note of notes) {
      if (titles.has(note.title)) repeated.add(note.id)
      titles.add(note.title)
    }
    return notes.sort((a, b) => b.liked - a.liked || Number(repeated.has(a.id)) - Number(repeated.has(b.id)))
  }
  const batch = await api<{ list: Note[]; minTime: number; offset: number }>(
    '/blog/of/follow?lastId=' + lastId + '&offset=' + offset)
  if (!Number.isSafeInteger(batch.minTime) || !Number.isSafeInteger(batch.offset) || !Array.isArray(batch.list)) {
    throw new Error('关注动态数据异常，请重试')
  }
  lastId = batch.minTime
  offset = batch.offset
  return batch.list
}, items => following ? lastId > 0 : items.length === 10)
</script>

<template>
  <div class="filters">
    <h2>{{ following ? '关注动态' : '热门笔记' }}</h2>
    <div class="view-options">
      <button class="icon" aria-label="图片视图" :aria-pressed="!compact" @click="compact = false"><Grid2x2 :size="18" /></button>
      <button class="icon" aria-label="列表视图" :aria-pressed="compact" @click="compact = true"><Rows2 :size="19" /></button>
    </div>
  </div>
  <Notes :notes="feed.items" :compact="compact" />
  <PageEnd :pages="feed" :empty="following ? '还没有新动态。关注作者后，新发布的笔记会出现在这里。' : '还没有探店笔记'" />
</template>
