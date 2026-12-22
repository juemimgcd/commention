<script setup lang="ts">
import type { ObjectDirective } from 'vue'
import { Heart } from '@lucide/vue'
import { preview, type Note, type User } from '../api'
import Gallery from './Gallery.vue'
import Avatar from './Avatar.vue'
import Like from './Like.vue'

defineProps<{ notes: Note[]; author?: User; compact?: boolean }>()

// Size each item in one-pixel grid rows while preserving keyboard and reading order.
const observer = new ResizeObserver(entries => {
  for (const entry of entries) {
    const item = entry.target as HTMLElement
    item.style.setProperty('--rows', String(Math.ceil(entry.borderBoxSize[0].blockSize)))
  }
})
const vMasonry: ObjectDirective<HTMLElement> = {
  mounted(el) { observer.observe(el, { box: 'border-box' }) },
  unmounted(el) { observer.unobserve(el) },
}
</script>

<template>
  <div class="notes" :class="{ compact }">
    <article v-masonry v-for="note in notes" :key="note.id">
      <RouterLink class="note-link" :to="'/note/' + note.id" @click="preview = author ? undefined : note">
        <Gallery :images="note.images" :note-id="note.id" :alt="note.title" />
        <h3>{{ note.title }}</h3>
      </RouterLink>
      <div class="byline">
        <RouterLink :to="'/user/' + note.userId" class="author">
          <Avatar :id="note.userId" :icon="author?.icon || note.icon" />
          <span>{{ author?.nickName || note.name || '用户 ' + note.userId }}</span>
        </RouterLink>
        <span v-if="author" class="row"><Heart :size="17" />{{ note.liked }}</span>
        <Like v-else :note="note" @changed="Object.assign(note, $event)" />
      </div>
    </article>
  </div>
</template>
