<script setup lang="ts">
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { ChevronRight, Store } from '@lucide/vue'
import { api, loginOpen, me, message, preview, type Note, type Shop, type User } from '../api'
import Gallery from '../components/Gallery.vue'
import Avatar from '../components/Avatar.vue'
import Like from '../components/Like.vue'
import Follow from '../components/Follow.vue'
import Comments from '../components/Comments.vue'

const id = Number(useRoute().params.id)
const note = ref<Note>()
const shop = ref<Shop>()
const readers = ref<User[]>([])
const error = ref('')
const shopError = ref('')
const likeError = ref('')
async function loadShop(shopId: number) {
  shopError.value = ''
  try { shop.value = await api('/shop/' + shopId) }
  catch (e) { shopError.value = message(e) }
}
function updateLike(change: Pick<Note, 'isLike' | 'liked'>) {
  Object.assign(note.value!, change)
  if (preview.value?.id === id) Object.assign(preview.value, change)
  likes()
}
async function likes() {
  likeError.value = ''
  try { readers.value = await api('/blog/likes/' + id) }
  catch (e) { likeError.value = message(e) }
}
async function load() {
  error.value = ''
  try {
    if (me.value) note.value = await api<Note>('/blog/' + id)
    else if (preview.value?.id === id) note.value = preview.value
    if (!note.value) return
    loadShop(note.value.shopId)
    if (me.value) likes()
  } catch (e) { error.value = message(e) }
}
load()
</script>

<template>
  <section class="split" v-if="note">
    <Gallery :images="note.images" :note-id="note.id" :alt="note.title" detail />
    <div class="stack post-body">
      <div class="between post-author">
        <RouterLink class="author" :to="'/user/' + note.userId"><Avatar :id="note.userId" :icon="note.icon" />{{ note.name || '用户 ' + note.userId }}</RouterLink>
        <Follow :id="note.userId" />
      </div>
      <h1>{{ note.title }}</h1>
      <p class="prose">{{ note.content.replace(/<br\s*\/?>(\r?\n)?/gi, '\n') }}</p>
      <small class="muted">{{ note.createTime.slice(0, 10) }}</small>
      <RouterLink v-if="shop" class="shop-link" :to="'/shop/' + shop.id"><Store />{{ shop.name }}<ChevronRight /></RouterLink>
      <div v-if="shopError" class="error">{{ shopError }} <button @click="loadShop(note.shopId)">重新加载店铺</button></div>
      <div class="row">
        <Like :note="note" @changed="updateLike" />
        <RouterLink v-for="u in readers" :key="u.id" :to="'/user/' + u.id" :aria-label="u.nickName"><Avatar :id="u.id" :icon="u.icon" /></RouterLink>
        <button class="error" v-if="likeError" @click="likes">重新加载点赞用户</button>
      </div>
      <h3>评论 {{ note.comments }}</h3>
      <Comments v-if="me" :id="id" @posted="note.comments++" />
      <button v-else class="soft" @click="loginOpen = true">登录后查看和参与评论</button>
    </div>
  </section>
  <div class="state" v-else-if="error">{{ error }}<button class="soft" @click="load">重试</button></div>
  <div class="state" v-else-if="!me"><button class="primary" @click="loginOpen = true">登录查看这篇笔记</button></div>
  <div class="state" v-else>加载中…</div>
</template>
