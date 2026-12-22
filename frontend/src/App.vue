<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Compass, UsersRound, Store, SquarePlus, MapPin, Search, UserRound, X } from '@lucide/vue'
import Login from './components/Login.vue'
import { loginOpen, me, message, restoreSession } from './api'

const route = useRoute()
const router = useRouter()
const background = computed(() => route.meta.background)
const reader = ref<HTMLDialogElement>()
watch(reader, dialog => dialog?.showModal())

const search = ref('')
const ready = ref(false)
const error = ref('')
async function start() {
  error.value = ''
  try { await restoreSession() }
  catch (e) { if (!loginOpen.value) error.value = message(e) }
  finally { ready.value = true }
}
start()
watch(() => route.query.q, q => { search.value = String(q || '') }, { immediate: true })
function back() {
  if (window.history.state?.back) router.back()
  else router.push('/')
}
</script>

<template>
  <header class="top">
    <div class="wrap top-inner">
      <RouterLink class="brand" to="/" aria-label="Commention 首页"><img src="/logo.svg" alt=""><span>Commention</span></RouterLink>
      <form class="search" role="search" @submit.prevent="router.push({ path: '/shops', query: { q: search.trim() || undefined } })">
        <input type="search" aria-label="搜索店铺" placeholder="搜索店铺" v-model="search">
        <button aria-label="搜索"><Search :size="20" /></button>
      </form>
      <span class="location"><MapPin :size="17" />杭州</span>
    </div>
  </header>
  <div class="wrap layout">
    <nav class="rail" aria-label="主导航">
      <RouterLink to="/" :class="{ selected: background?.name === 'discover' }"><Compass />发现</RouterLink>
      <RouterLink to="/following" :class="{ selected: background?.name === 'following' }"><UsersRound />关注</RouterLink>
      <RouterLink class="create" to="/write" aria-label="写笔记"><SquarePlus /><span>发布笔记</span></RouterLink>
      <RouterLink to="/shops" :class="{ selected: route.path.startsWith('/shop/') }"><Store />找店</RouterLink>
      <RouterLink v-if="me" :to="'/user/' + me.id" class="account"><UserRound />我的</RouterLink>
      <button v-else class="account" @click="loginOpen = true"><UserRound />登录</button>
    </nav>
    <main>
      <button v-if="!background && !['/', '/following', '/shops'].includes(route.path)" class="back" @click="back"><ArrowLeft :size="18" />返回</button>
      <div class="state" v-if="error" role="alert">{{ error }} <button class="soft" @click="start">重试</button></div>
      <div v-else-if="!ready" class="state">加载中…</div>
      <div v-else-if="(background || route).meta.auth && !me" class="state">
        {{ route.path === '/following' ? '登录后查看关注的人发布的新笔记' : route.path === '/write' ? '登录后发布探店笔记' : '登录后查看个人主页' }}
        <button class="primary" @click="loginOpen = true">手机号登录</button>
      </div>
      <RouterView v-else :route="background" :key="(background || route).fullPath + ':' + (me?.id || '')" />
    </main>
  </div>
  <dialog v-if="background" ref="reader" class="reader" aria-label="笔记详情" @cancel.prevent="back" @click.self="back">
    <button class="icon close" aria-label="关闭笔记" @click="back"><X /></button>
    <RouterView :key="route.fullPath + ':' + (me?.id || '')" />
  </dialog>
  <Login v-if="loginOpen" />
</template>
