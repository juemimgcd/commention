<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, me, clearSession, message, type Note, type User } from '../api'
import { usePages } from '../paging'
import Avatar from '../components/Avatar.vue'
import Follow from '../components/Follow.vue'
import Notes from '../components/Notes.vue'
import PageEnd from '../components/PageEnd.vue'

interface Info { city?: string; introduce?: string; fans: number; followee: number }
const id = Number(useRoute().params.id)
const router = useRouter()
const mine = id === me.value?.id
const user = ref<User>()
const info = ref<Info>()
const common = ref<User[]>([])
const count = ref(0)
const busy = ref(false)
const error = ref('')
const notes = usePages<Note>(page => api(mine ? '/blog/of/me?current=' + page : '/blog/of/user?id=' + id + '&current=' + page))

async function load() {
  error.value = ''
  busy.value = true
  try {
    user.value = mine ? me.value : await api<User>('/user/' + id)
    if (!user.value) throw new Error('用户不存在')
    info.value = await api('/user/info/' + id)
    if (mine) count.value = await api('/user/sign/count')
    else common.value = await api('/follow/common/' + id)
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
async function action(sign: boolean) {
  busy.value = true
  error.value = ''
  try {
    if (sign) {
      await api('/user/sign', 'POST')
      count.value = await api('/user/sign/count')
    } else {
      await api('/user/logout', 'POST')
      clearSession()
      await router.replace('/')
    }
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
load()
</script>

<template>
  <section v-if="user" class="profile stack">
    <div class="row"><Avatar :id="id" :icon="user.icon" /><h1>{{ user.nickName }}</h1></div>
    <p v-if="info" class="muted">{{ info.city }} 关注 {{ info.followee }} · 粉丝 {{ info.fans }}</p>
    <p v-if="info?.introduce">{{ info.introduce }}</p>
    <div v-if="mine" class="row">
      <button class="primary" :disabled="busy || count > 0" @click="action(true)">{{ count ? '已连续签到 ' + count + ' 天' : '今日签到' }}</button>
      <button class="soft" :disabled="busy" @click="action(false)">退出登录</button>
    </div>
    <Follow v-else :id="id" @changed="load" />
    <div v-if="common.length" class="row filters">共同关注
      <RouterLink v-for="u in common" :key="u.id" :to="'/user/' + u.id">{{ u.nickName }}</RouterLink>
    </div>
  </section>
  <p v-if="error" role="alert" class="state error">{{ error }}<button class="soft" @click="load">重试</button></p>
  <div v-if="user">
    <h2 class="section-title">{{ mine ? '我的笔记' : '探店笔记' }}</h2>
    <Notes :notes="notes.items" :author="user" />
    <PageEnd :pages="notes" empty="还没有发布笔记" />
  </div>
</template>
