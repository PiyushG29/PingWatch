import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from '../stores/auth'
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/projects' },
    { path: '/login', component: () => import('../views/AuthView.vue'), props: { register: false }, meta: { public: true } },
    { path: '/register', component: () => import('../views/AuthView.vue'), props: { register: true }, meta: { public: true } },
    { path: '/projects', component: () => import('../views/ProjectsView.vue') },
    { path: '/projects/:id/:tab?', component: () => import('../views/ProjectView.vue') },
    { path: '/monitors/:id', component: () => import('../views/MonitorView.vue') },
    { path: '/incidents/:id', component: () => import('../views/IncidentView.vue') },
    { path: '/profile', component: () => import('../views/ProfileView.vue') },
    { path: '/invite/:token', component: () => import('../views/InviteView.vue') },
    { path: '/status/:slug', component: () => import('../views/StatusView.vue'), meta: { public: true } },
    { path: '/:pathMatch(.*)*', redirect: '/projects' }
  ]
})
router.beforeEach(async to => {
  const auth = useAuth()
  await auth.load()
  if (!to.meta.public && !auth.user) return { path: '/login', query: { next: to.fullPath } }
})
export default router
