<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { api, loginOpen, me, message, type Voucher } from '../api'

const props = defineProps<{ voucher: Voucher }>()
const busy = ref(false)
const error = ref('')
const status = ref('')
const orderId = ref('')
let timer: number
let attempts = 0
let key = ''
let active = true
onUnmounted(() => {
  active = false
  clearTimeout(timer)
})

async function checkOrder() {
  busy.value = true
  error.value = ''
  try {
    const order = await api<{ status: string; reason?: string }>('/voucher-order/status/' + orderId.value)
    if (order.status === 'CREATED') status.value = '抢购成功'
    else if (order.status === 'REJECTED') status.value = '抢购失败，' + (order.reason === 'DB_STOCK_UNAVAILABLE' ? '库存不足' : '订单已拒绝')
    else if (order.status === 'RESERVED') {
      status.value = '订单处理中'
      if (active && ++attempts < 10) {
        timer = window.setTimeout(checkOrder, 1500)
        return
      }
    } else throw new Error('无法识别订单状态')
  } catch (e) { error.value = message(e) }
  busy.value = false
}

async function buy() {
  if (!me.value) {
    loginOpen.value = true
    return
  }
  busy.value = true
  error.value = ''
  try {
    key ||= crypto.randomUUID()
    const id = await api<string>('/voucher-order/seckill/' + props.voucher.id, 'POST', undefined,
      new Headers({ 'Idempotency-Key': key }))
    if (typeof id !== 'string' || !/^[1-9]\d*$/.test(id)) throw new Error('订单号异常，请重试')
    orderId.value = id
    await checkOrder()
  } catch (e) {
    error.value = message(e)
    busy.value = false
  }
}
</script>

<template>
  <article class="coupon stack">
    <div class="between">
      <h3>{{ voucher.title }}</h3>
      <strong>¥{{ (voucher.payValue / 100).toFixed(2) }}</strong>
    </div>
    <p v-if="voucher.subTitle">{{ voucher.subTitle }}</p>
    <details v-if="voucher.rules"><summary>使用规则</summary><p class="prose">{{ voucher.rules.replaceAll('\\n', '\n') }}</p></details>
    <template v-if="voucher.type === 1">
      <small>{{ voucher.beginTime?.replace('T', ' ') }} 至 {{ voucher.endTime?.replace('T', ' ') }}</small>
      <button v-if="!orderId" class="primary" :disabled="busy" @click="buy">{{ busy ? '提交中…' : '立即抢购' }}</button>
      <template v-else>
        <p role="status">{{ status }} · 订单号 {{ orderId }}</p>
        <button v-if="!busy && (!status || status === '订单处理中')" class="soft" @click="checkOrder">查询订单状态</button>
      </template>
      <p class="error" v-if="error" role="alert">{{ error }}</p>
    </template>
  </article>
</template>
