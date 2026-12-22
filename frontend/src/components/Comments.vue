<script setup lang="ts">
import { ref } from 'vue'
import { api, message } from '../api'
import { usePages } from '../paging'
import Avatar from './Avatar.vue'
import PageEnd from './PageEnd.vue'

interface Comment { id: number; userId: number; content: string; createTime: string }
const props = defineProps<{ id: number }>()
const emit = defineEmits<{ posted: [] }>()
const comments = usePages<Comment>(page => api('/blog-comments/of/blog/' + props.id + '?current=' + page))
const content = ref('')
const busy = ref(false)
const error = ref('')

async function submit() {
  if (busy.value || comments.busy || !content.value.trim()) return
  busy.value = true
  error.value = ''
  try {
    await api('/blog-comments', 'POST', { blogId: props.id, content: content.value.trim() })
    content.value = ''
    emit('posted')
    await comments.load(true)
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
</script>

<template>
  <form class="row" @submit.prevent="submit">
    <input v-model="content" :disabled="busy" aria-label="评论内容" placeholder="说说你的想法…">
    <button class="primary" :disabled="busy || comments.busy || !content.trim() || [...content.trim()].length > 255">发布</button>
  </form>
  <small class="error" v-if="[...content.trim()].length > 255">评论最多 255 个字</small>
  <p class="error" role="alert" v-if="error">{{ error }}</p>
  <article v-for="c in comments.items" :key="c.id" class="comment">
    <RouterLink class="author" :to="'/user/' + c.userId"><Avatar :id="c.userId" />用户 {{ c.userId }} · {{ c.createTime.slice(0, 10) }}</RouterLink>
    <p class="prose">{{ c.content }}</p>
  </article>
  <PageEnd :pages="comments" empty="还没有评论，来聊聊吧" />
</template>
