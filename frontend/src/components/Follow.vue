<script setup lang="ts">
import { ref } from 'vue'
import { api, me, loginOpen, message } from '../api'

const props = defineProps<{ id: number }>()
const emit = defineEmits<{ changed: [following: boolean] }>()
const following = ref<boolean>()
const busy = ref(false)
const error = ref('')
async function update() {
  if (!me.value) {
    loginOpen.value = true
    return
  }
  busy.value = true
  error.value = ''
  try {
    if (following.value === undefined) {
      following.value = await api('/follow/or/not/' + props.id)
    } else {
      await api('/follow/' + props.id + '/' + !following.value, 'PUT')
      following.value = !following.value
      emit('changed', following.value)
    }
  } catch (e) { error.value = message(e) }
  finally { busy.value = false }
}
if (me.value && me.value.id !== props.id) update()
</script>

<template>
  <div v-if="me?.id !== id">
    <button :class="following ? 'soft' : 'primary'" :disabled="busy" @click="update">
      {{ busy ? '请稍候…' : following ? '取消关注' : following === undefined && error ? '重试' : '关注' }}
    </button>
    <small class="error" v-if="error" role="alert">{{ error }}</small>
  </div>
</template>
