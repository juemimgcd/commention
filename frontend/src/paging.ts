import { reactive, ref, type Ref } from 'vue'
import { message } from './api'

export function usePages<T>(fetchPage: (page: number) => Promise<T[]>, hasMore = (items: T[]) => items.length === 10) {
  const items = ref([]) as Ref<T[]>
  const busy = ref(false)
  const error = ref('')
  const more = ref(true)
  let page = 1

  async function load(reset = false) {
    if (busy.value) return
    if (reset) {
      page = 1
      items.value = []
    }
    busy.value = true
    error.value = ''
    try {
      const batch = await fetchPage(page)
      if (!Array.isArray(batch)) throw new Error('列表数据异常，请重新加载')
      items.value = items.value.concat(batch)
      more.value = hasMore(batch)
      page++
    } catch (e) { error.value = message(e) }
    finally { busy.value = false }
  }
  load()
  return reactive({ items, busy, error, more, load })
}
