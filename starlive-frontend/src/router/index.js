import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/Home.vue'),
    meta: { title: '首页' }
  },
  {
    path: '/notice',
    name: 'Notice',
    component: () => import('../views/Notice.vue'),
    meta: { title: '通知' }
  },
  {
    path: '/discover',
    redirect: '/notice'
  },
  {
    path: '/upload',
    name: 'Upload',
    component: () => import('../views/Upload.vue'),
    meta: { title: '上传视频' }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('../views/Profile.vue'),
    meta: { title: '个人中心' }
  },
  {
    path: '/video/:id',
    name: 'VideoPlayer',
    component: () => import('../views/VideoPlayer.vue'),
    meta: { title: '视频播放' }
  },
  {
    path: '/events',
    name: 'EventList',
    component: () => import('../views/EventList.vue'),
    meta: { title: '活动广场' }
  },
  {
    path: '/event/create',
    name: 'CreateEvent',
    component: () => import('../views/CreateEvent.vue'),
    meta: { title: '创建活动' }
  },
  {
    path: '/event/:id',
    name: 'EventDetail',
    component: () => import('../views/EventDetail.vue'),
    meta: { title: '活动详情' }
  },
  {
    path: '/user/:id',
    name: 'UserHome',
    component: () => import('../views/UserHome.vue'),
    meta: { title: '用户主页' }
  },
  {
    path: '/collection',
    name: 'Collection',
    component: () => import('../views/Collection.vue'),
    meta: { title: '我的收藏' }
  },
  {
    path: '/collection/detail',
    name: 'CollectionDetail',
    component: () => import('../views/CollectionDetail.vue'),
    meta: { title: '收藏夹详情' }
  },
  {
    path: '/chat/:targetId',
    name: 'PrivateChat',
    component: () => import('../views/PrivateChat.vue'),
    meta: { title: '私信' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title || 'StarLive'
  next()
})

export default router

