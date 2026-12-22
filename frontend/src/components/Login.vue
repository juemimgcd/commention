<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { X } from '@lucide/vue'
import { api, login, loginOpen, message } from '../api'

const dialog = ref<HTMLDialogElement>()
const phone = ref('')
const code = ref('')
const busy = ref(false)
const error = ref('')
const remaining = ref(0)
let timer: number
onMounted(() => dialog.value!.showModal())
onUnmounted(() => clearInterval(timer))

async function submit(sendCode: boolean) {
  if (busy.value) return
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    error.value = '请输入正确的 11 位手机号'
    return
  }
  busy.value = true
  error.value = ''
  try {
    if (sendCode) {
      await api('/user/code?phone=' + phone.value, 'POST')
      remaining.value = 60
      timer = window.setInterval(() => {
        if (--remaining.value === 0) clearInterval(timer)
      }, 1000)
    } else {
      await login(phone.value, code.value)
    }
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
</script>

<template>
  <dialog ref="dialog" aria-labelledby="login-title" @close="loginOpen = false">
    <button class="icon close" aria-label="关闭" @click="dialog?.close()"><X /></button>
    <h2 id="login-title">手机号登录</h2>
    <p class="muted">首次登录将自动创建账号</p>
    <form class="stack" @submit.prevent="submit(false)">
      <label>手机号<input v-model.trim="phone" required type="tel" autocomplete="tel" maxlength="11" placeholder="请输入手机号"></label>
      <label>验证码
        <span class="row">
          <input v-model.trim="code" required inputmode="numeric" autocomplete="one-time-code" pattern="[0-9]{6}" maxlength="6" placeholder="6 位验证码">
          <button type="button" class="soft" :disabled="busy || remaining > 0" @click="submit(true)">{{ remaining ? remaining + ' 秒后重发' : '获取验证码' }}</button>
        </span>
      </label>
      <small class="muted" role="status">{{ remaining ? '验证码已生成，2 分钟内有效。' : '' }}本地环境不发送短信，请从项目 Redis 获取验证码。</small>
      <p class="error" role="alert" v-if="error">{{ error }}</p>
      <button class="primary" :disabled="busy">登录</button>
    </form>
  </dialog>
</template>
