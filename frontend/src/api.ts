import { ref, shallowRef } from 'vue'

export interface User { id: number; nickName: string; icon?: string }
export interface Note {
  id: number
  userId: number
  shopId: number
  name?: string
  icon?: string
  title: string
  content: string
  images: string
  liked: number
  comments: number
  isLike?: boolean
  createTime: string
}
export interface Shop {
  id: number
  name: string
  images: string
  address: string
  area?: string
  score: number
  comments: number
  avgPrice?: number
  openHours?: string
  distance?: number
}
export interface Voucher {
  id: number
  title: string
  subTitle?: string
  rules?: string
  payValue: number
  actualValue: number
  type: number
  beginTime?: string
  endTime?: string
}

export const me = ref<User>()
export const loginOpen = ref(false)
export const preview = shallowRef<Note>()
const tokenKey = 'commention.token'

export function clearSession() {
  sessionStorage.removeItem(tokenKey)
  me.value = undefined
  preview.value = undefined
}

export function message(error: unknown) {
  return error instanceof Error ? error.message : '请稍后再试'
}

export async function api<T = void>(path: string, method = 'GET', data?: object, headers = new Headers()): Promise<T> {
  const token = sessionStorage.getItem(tokenKey)
  if (token) headers.set('Authorization', token)
  let body
  if (data instanceof FormData) body = data
  else if (data) {
    headers.set('Content-Type', 'application/json')
    body = JSON.stringify(data)
  }
  let response
  try {
    response = await fetch('/api' + path, { method, headers, body, signal: AbortSignal.timeout(20000) })
  } catch {
    throw new Error('连接中断或超时，请检查网络和后端服务')
  }
  if (response.status === 401 && token === sessionStorage.getItem(tokenKey)) {
    clearSession()
    loginOpen.value = true
    throw new Error('请重新登录')
  }
  if (!response.headers.get('content-type')?.includes('application/json')) {
    throw new Error('无法连接服务，请确认后端已启动')
  }
  const result = await response.json()
  if (!response.ok || result?.success !== true) {
    throw new Error(result?.errorMsg || '请求失败，请稍后重试')
  }
  if (method === 'GET' && result.data == null && !path.startsWith('/user/')) {
    throw new Error('服务未返回请求的数据')
  }
  return result.data
}

export async function restoreSession() {
  if (!sessionStorage.getItem(tokenKey)) return
  const user = await api<User>('/user/me')
  if (!Number.isSafeInteger(user?.id)) throw new Error('无法读取当前用户信息')
  me.value = user
}

export async function login(phone: string, code: string) {
  const token = await api<string>('/user/login', 'POST', { phone, code })
  if (typeof token !== 'string' || !token) throw new Error('未收到登录凭证')
  sessionStorage.setItem(tokenKey, token)
  await restoreSession()
  loginOpen.value = false
}

export function photoUrls(images: string) {
  if (typeof images !== 'string') return []
  return images.split(',').map(url => url.trim().replace(/^http:/, 'https:'))
    .filter(url => /^(https:\/\/|\/demo-notes\/[a-z-]+\.jpg$|\/blogs\/\d+\/[a-f0-9-]{36}\.(jpg|png)$)/.test(url))
}
