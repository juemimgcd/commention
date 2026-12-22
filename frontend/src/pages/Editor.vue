<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ImagePlus, X } from '@lucide/vue'
import { api, message, type Shop } from '../api'

interface Photo { file: File; preview: string; path?: string }
const router = useRouter()
const initial = Number(useRoute().query.shop)
const shop = ref<Shop>()
const query = ref('')
const matches = ref<Shop[]>([])
const page = ref(0)
const searching = ref(false)
const title = ref('')
const content = ref('')
const photos = ref<Photo[]>([])
const busy = ref(false)
const error = ref('')

async function findShop(current = 1) {
  searching.value = true
  error.value = ''
  try {
    matches.value = await api('/shop/of/name?name=' + encodeURIComponent(query.value.trim()) + '&current=' + current)
    page.value = current
  } catch (e) { error.value = message(e) }
  finally { searching.value = false }
}
if (initial > 0) {
  searching.value = true
  api<Shop>('/shop/' + initial).then(value => { shop.value = value })
    .catch(e => { error.value = message(e) }).finally(() => { searching.value = false })
}

function selectPhotos(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files || [])
  input.value = ''
  error.value = ''
  if (files.length + photos.value.length > 9) {
    error.value = '最多选择 9 张照片'
    return
  }
  if (files.some(f => !['image/png', 'image/jpeg'].includes(f.type) || !f.size || f.size > 2097152)) {
    error.value = '请选择 2 MB 以内的 JPG 或 PNG 图片'
    return
  }
  for (const file of files) photos.value.push({ file, preview: URL.createObjectURL(file) })
}
function remove(index: number) {
  URL.revokeObjectURL(photos.value[index].preview)
  photos.value.splice(index, 1)
}
onUnmounted(() => photos.value.forEach(p => URL.revokeObjectURL(p.preview)))

async function publish() {
  if (!shop.value || !photos.value.length || !title.value.trim() || !content.value.trim() || busy.value) return
  busy.value = true
  error.value = ''
  try {
    for (const photo of photos.value) {
      if (photo.path) continue
      const body = new FormData()
      body.append('file', photo.file)
      const path = await api<string>('/upload/blog', 'POST', body)
      if (!/^\/blogs\/[1-9]\d*\/[0-9a-f-]{36}\.(jpg|png)$/.test(path)) throw new Error('未收到有效的图片地址')
      photo.path = path
    }
    const id = await api<number>('/blog', 'POST', {
      shopId: shop.value.id,
      title: title.value.trim(),
      content: content.value.trim(),
      images: photos.value.map(p => p.path).join(','),
    })
    if (!Number.isSafeInteger(id) || id < 1) throw new Error('未收到笔记编号，请在个人主页确认发布结果')
    await router.replace('/note/' + id)
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
</script>

<template>
  <section class="editor stack">
    <h1>写探店笔记</h1>
    <h3>关联店铺</h3>
    <div class="between" v-if="shop">{{ shop.name }} <button class="soft" :disabled="busy" @click="shop = undefined">更换</button></div>
    <template v-else>
      <form class="row" @submit.prevent="findShop()">
        <input v-model="query" aria-label="店铺名称" placeholder="输入店名，或直接搜索所有店铺" :disabled="searching" @input="matches = []; page = 0">
        <button class="soft" :disabled="searching">{{ searching ? '搜索中…' : '搜索' }}</button>
      </form>
      <div v-if="page" class="choices">
        <button type="button" v-for="s in matches" :key="s.id" @click="shop = s">{{ s.name }} <small>{{ s.address }}</small></button>
        <p v-if="!matches.length">未找到店铺</p>
        <div class="row">
          <button v-if="page > 1" :disabled="searching" @click="findShop(page - 1)">上一页</button>
          <button v-if="matches.length === 10" :disabled="searching" @click="findShop(page + 1)">下一页</button>
        </div>
      </div>
    </template>
    <form @submit.prevent="publish" class="stack">
      <label>标题<input v-model="title" required maxlength="255" :disabled="busy" placeholder="给这次探店起个标题"></label>
      <label>正文<textarea v-model="content" required maxlength="2048" :disabled="busy" rows="7" placeholder="分享你喜欢的菜品、环境和到店体验"></textarea></label>
      <div class="photos">
        <div v-for="(photo, i) in photos" :key="photo.preview">
          <img :src="photo.preview" :alt="'照片 ' + (i + 1)">
          <button type="button" :disabled="busy" :aria-label="'移除照片 ' + (i + 1)" @click="remove(i)"><X :size="18" /></button>
        </div>
        <label v-if="photos.length < 9"><ImagePlus />添加照片<input type="file" accept="image/jpeg,image/png" multiple :disabled="busy" @change="selectPhotos"></label>
      </div>
      <small class="muted">1 至 9 张 JPG 或 PNG，单张不超过 2 MB、1200 万像素。首张将用作封面。</small>
      <p v-if="error" role="alert" class="error">{{ error }}</p>
      <button class="primary" :disabled="busy || !shop || !photos.length || !title.trim() || !content.trim()">{{ busy ? '正在发布…' : '发布笔记' }}</button>
    </form>
  </section>
</template>
