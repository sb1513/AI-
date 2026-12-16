import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('../views/HomeView.vue')
    },
    {
      path: '/preview/:id',
      name: 'preview',
      component: () => import('../views/PreviewView.vue'),
      props: true
    },
    {
      path: '/compare',
      name: 'compare',
      component: () => import('../views/CompareView.vue')
    },
    {
      path: '/history',
      name: 'history',
      component: () => import('../views/HistoryView.vue')
    },
    {
      path: '/comparisons',
      name: 'comparisons',
      component: () => import('../views/ComparisonHistoryView.vue')
    }
  ]
})

export default router