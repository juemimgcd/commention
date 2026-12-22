<script setup lang="ts">
import { ref } from 'vue'
import { Heart } from '@lucide/vue'
import { api, loginOpen, me, message, type Note } from '../api'

const props = defineProps<{ note: Note }>()
const emit = defineEmits<{ changed: [change: Pick<Note, 'isLike' | 'liked'>] }>()
const busy = ref(false)
const error = ref('')
async function toggle() {
  if (!me.value) {
    loginOpen.value = true
    return
  }
  busy.value = true
  error.value = ''
  try {
    await api('/blog/like/' + props.note.id, 'PUT')
    const isLike = !props.note.isLike
    emit('changed', { isLike, liked: props.note.liked + (isLike ? 1 : -1) })
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
</script>

<template>
  <button class="like" :disabled="busy" :aria-pressed="!!note.isLike" aria-label="点赞" @click="toggle">
    <Heart :size="18" :fill="note.isLike ? 'currentColor' : 'none'" />{{ note.liked }}
  </button>
  <small v-if="error" class="error" role="alert">{{ error }}</small>
</template>
