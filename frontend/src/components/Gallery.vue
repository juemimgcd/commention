<script setup lang="ts">
import { computed, ref } from 'vue'
import { ChevronLeft, ChevronRight, ImageOff, Layers } from '@lucide/vue'
import { photoUrls } from '../api'

const props = defineProps<{ images: string; noteId?: number; detail?: boolean; alt: string }>()
const urls = computed(() => photoUrls(props.images))
const index = ref(0)
const broken = ref(false)
// The original four seed notes reference missing files, so they share a single cover sheet.
const sample = computed(() => {
  if (!props.images.startsWith('/imgs/blogs/')) return
  return new Map([[4, 'steak'], [5, 'cafe'], [6, 'pony'], [7, 'ride']]).get(props.noteId!)
})
function step(delta: number) {
  index.value = (index.value + delta + urls.value.length) % urls.value.length
  broken.value = false
}
</script>

<template>
  <div class="gallery" :class="{ large: detail }">
    <img v-if="urls[index] && !broken" :src="urls[index]" :alt="alt" referrerpolicy="no-referrer" @error="broken = true">
    <div v-else-if="sample" :class="['sample', sample]" role="img" :aria-label="alt + '（示意图）'"></div>
    <span v-else class="unavailable"><ImageOff />暂无图片</span>
    <span v-if="sample || (!broken && urls[index]?.startsWith('/demo-notes/'))" class="illustration">示意图</span>
    <template v-if="urls.length > 1">
      <template v-if="detail">
        <button class="icon prev" aria-label="上一张" @click="step(-1)"><ChevronLeft /></button>
        <button class="icon next" aria-label="下一张" @click="step(1)"><ChevronRight /></button>
        <span class="count">{{ index + 1 }} / {{ urls.length }}</span>
      </template>
      <span v-else class="count"><Layers :size="16" />{{ urls.length }}</span>
    </template>
  </div>
</template>
