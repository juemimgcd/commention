import { createApp } from 'vue'
import { createRouter, createWebHashHistory, type RouteLocationNormalizedLoaded } from 'vue-router'
import App from './App.vue'
import Feed from './pages/Feed.vue'
import Shops from './pages/Shops.vue'
import ShopDetail from './pages/ShopDetail.vue'
import Post from './pages/Post.vue'
import Profile from './pages/Profile.vue'
import Editor from './pages/Editor.vue'
import './style.css'

declare module 'vue-router' {
  interface RouteMeta {
    background?: RouteLocationNormalizedLoaded
  }
}

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'discover', component: Feed },
    { path: '/following', name: 'following', component: Feed, props: { following: true }, meta: { auth: true } },
    { path: '/shops', component: Shops },
    { path: '/shop/:id([0-9]+)', component: ShopDetail },
    { path: '/note/:id([0-9]+)', name: 'note', component: Post },
    { path: '/user/:id([0-9]+)', component: Profile, meta: { auth: true } },
    { path: '/write', component: Editor, meta: { auth: true } },
    { path: '/:other(.*)', redirect: '/' },
  ],
  scrollBehavior(to, _, saved) {
    if (to.meta.background) return false
    return saved || { top: 0 }
  },
})

// Only desktop navigation from a mounted feed opens a reader above the list.
router.beforeEach((to, from) => {
  if (to.name !== 'note' || (from.name !== 'discover' && from.name !== 'following')) return
  if (matchMedia('(min-width: 961px)').matches) to.meta.background = from
})
createApp(App).use(router).mount('#app')
