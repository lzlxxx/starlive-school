import { createRouter, createWebHistory } from 'vue-router'
import AdminVideoReview from '../views/AdminVideoReview.vue'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/Home.vue'),
    meta: { title: 'StarLive Home' }
  },
  {
    path: '/notice',
    name: 'Notice',
    component: () => import('../views/Notice.vue'),
    meta: { title: 'Notice' }
  },
  {
    path: '/discover',
    redirect: '/notice'
  },
  {
    path: '/upload',
    name: 'Upload',
    component: () => import('../views/Upload.vue'),
    meta: { title: 'Upload Video' }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('../views/Profile.vue'),
    meta: { title: 'Profile' }
  },
  {
    path: '/video/:id',
    name: 'VideoPlayer',
    component: () => import('../views/VideoPlayer.vue'),
    meta: { title: 'Video Player' }
  },
  {
    path: '/events',
    name: 'EventList',
    component: () => import('../views/EventList.vue'),
    meta: { title: 'Events' }
  },
  {
    path: '/event/create',
    name: 'CreateEvent',
    component: () => import('../views/CreateEvent.vue'),
    meta: { title: 'Create Event' }
  },
  {
    path: '/event/:id',
    name: 'EventDetail',
    component: () => import('../views/EventDetail.vue'),
    meta: { title: 'Event Detail' }
  },
  {
    path: '/user/:id',
    name: 'UserHome',
    component: () => import('../views/UserHome.vue'),
    meta: { title: 'User Home' }
  },
  {
    path: '/collection',
    name: 'Collection',
    component: () => import('../views/Collection.vue'),
    meta: { title: 'Collection' }
  },
  {
    path: '/collection/detail',
    name: 'CollectionDetail',
    component: () => import('../views/CollectionDetail.vue'),
    meta: { title: 'Collection Detail' }
  },
  {
    path: '/chat/:targetId',
    name: 'PrivateChat',
    component: () => import('../views/PrivateChat.vue'),
    meta: { title: 'Private Chat' }
  },
  {
    path: '/admin/video-review',
    name: 'AdminVideoReview',
    component: AdminVideoReview,
    meta: { title: 'Video Review' }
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
