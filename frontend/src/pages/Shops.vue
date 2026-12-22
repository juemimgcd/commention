<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LocateFixed } from '@lucide/vue'
import { api, type Shop } from '../api'
import { usePages } from '../paging'
import ShopCard from '../components/ShopCard.vue'
import Channels from '../components/Channels.vue'
import PageEnd from '../components/PageEnd.vue'

const route = useRoute()
const router = useRouter()
const query = String(route.query.q || '')
const type = Number(route.query.type)
const point = ref<GeolocationCoordinates>()
const locating = ref(false)
const locationError = ref('')
const shops = usePages<Shop>(page => {
  if (!type) return api('/shop/of/name?current=' + page + '&name=' + encodeURIComponent(query))
  const coords = point.value
  const geo = coords ? '&x=' + coords.longitude + '&y=' + coords.latitude : ''
  return api('/shop/of/type?current=' + page + '&typeId=' + type + geo)
})
function nearby() {
  locationError.value = ''
  if (point.value) {
    point.value = undefined
    shops.load(true)
    return
  }
  if (!navigator.geolocation) {
    locationError.value = '当前浏览器或页面不支持定位'
    return
  }
  locating.value = true
  navigator.geolocation.getCurrentPosition(({ coords }) => {
    point.value = coords
    locating.value = false
    shops.load(true)
  }, () => {
    locating.value = false
    locationError.value = '定位失败，请检查定位权限后重试'
  }, { timeout: 10000 })
}
</script>

<template>
  <div v-if="query" class="between results">
    <h2>“{{ query }}” 的搜索结果</h2>
    <button class="soft" @click="router.push('/shops')">清除搜索</button>
  </div>
  <template v-else>
    <div class="filters">
      <Channels :type="type" />
      <button v-if="type" class="soft" :disabled="locating || shops.busy" :aria-pressed="!!point" @click="nearby">
        <LocateFixed :size="16" />{{ locating ? '定位中…' : point ? '取消附近筛选' : '附近 5 公里' }}
      </button>
    </div>
    <p v-if="locationError" class="error" role="alert">{{ locationError }}</p>
  </template>
  <div class="shops"><ShopCard v-for="shop in shops.items" :key="shop.id" :shop="shop" /></div>
  <PageEnd :pages="shops" :empty="query ? '没有找到匹配的店铺，换个店名试试' : point ? '附近 5 公里内暂未找到这类店铺' : '该分类暂无店铺'" />
</template>
