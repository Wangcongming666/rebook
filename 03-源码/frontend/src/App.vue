<template>
  <router-view v-if="route.meta.hideSidebar" />
  <div v-else class="xhs-shell">
    <aside class="xhs-sidebar">
      <div class="brand-wrap" @click="goHome">
        <span class="xhs-logo-pill">小红书</span>
        <span v-if="auth.isSuperAdmin" class="ws-badge admin">超管控制台</span>
        <span v-else-if="auth.user?.role === 'REVIEWER'" class="ws-badge reviewer">审核工作台</span>
      </div>

      <!-- 1. 超级管理员专属菜单（平台治理与运营，不含普通用户发帖） -->
      <nav v-if="auth.isSuperAdmin" class="xhs-nav">
        <div class="nav-group-label">平台治理</div>
        <button class="nav-row" :class="{ active: route.path === '/admin/dashboard' }" @click="router.push('/admin/dashboard')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M4 19h16M7 16V10M12 16V6M17 16v-3" stroke-linecap="round" />
          </svg>
          <span>运营总览</span>
        </button>
        <button class="nav-row" :class="{ active: route.path === '/admin/users' }" @click="router.push('/admin/users')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="9" cy="8" r="3.2" />
            <path d="M3 19c1-3.2 3.3-4.5 6-4.5s5 1.3 6 4.5" stroke-linecap="round" />
            <path d="M16.5 8.5l2 2 3-3.5" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <span>用户权限</span>
        </button>
        <div class="nav-group-label" style="margin-top: 10px">内容监管</div>
        <button class="nav-row" :class="{ active: route.path === '/reviewer/queue' }" @click="router.push('/reviewer/queue')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6l7-3z" />
          </svg>
          <span>审核队列</span>
        </button>
        <button class="nav-row" :class="{ active: route.path === '/reviewer/reports' }" @click="router.push('/reviewer/reports')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 9v4M12 17h.01M10.3 4.3L2.8 17.5a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z" stroke-linecap="round" />
          </svg>
          <span>举报处置</span>
        </button>
        <button class="nav-row" :class="{ active: route.path === '/' }" @click="router.push('/')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="12" r="9" />
            <path d="M3 12h18" />
          </svg>
          <span>前台预览</span>
        </button>
      </nav>

      <!-- 2. 内容审核员专属菜单（专注合规风控，无发帖、无用户权限与平台运营） -->
      <nav v-else-if="auth.user?.role === 'REVIEWER'" class="xhs-nav">
        <div class="nav-group-label">风控审核</div>
        <button class="nav-row" :class="{ active: route.path === '/reviewer/queue' }" @click="router.push('/reviewer/queue')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6l7-3z" />
            <path d="M9.5 12l1.8 1.8 3.5-3.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <span>待审队列</span>
        </button>
        <button class="nav-row" :class="{ active: route.path === '/reviewer/reports' }" @click="router.push('/reviewer/reports')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 9v4M12 17h.01M10.3 4.3L2.8 17.5a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z" stroke-linecap="round" />
          </svg>
          <span>举报处置</span>
        </button>
        <button class="nav-row" :class="{ active: route.path === '/' }" @click="router.push('/')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="11" cy="11" r="7" />
            <path d="M20 20l-3.6-3.6" stroke-linecap="round" />
          </svg>
          <span>社区巡查</span>
        </button>
      </nav>

      <!-- 3. 社区用户端菜单（小红书原版 C 端体验：发现 / 发布 / 通知 / 个人数据 / 我） -->
      <nav v-else class="xhs-nav">
        <button class="nav-row" :class="{ active: route.path === '/' && route.query.channel !== '视频' }" @click="router.push('/')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6.5h-5V21H4a1 1 0 0 1-1-1v-9.5z" />
          </svg>
          <span>首页</span>
        </button>

        <button class="nav-row" :class="{ active: route.path === '/' && route.query.channel === '视频' }" @click="router.push({ path: '/', query: { channel: '视频' } })">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="12" r="9" />
            <path d="M10 8.5l6 3.5-6 3.5v-7z" fill="currentColor" stroke="none" />
          </svg>
          <span>RED</span>
        </button>

        <button class="nav-row" :class="{ active: route.path === '/publish' }" @click="goAuth('/publish')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <rect x="3.5" y="3.5" width="17" height="17" rx="4.5" />
            <path d="M12 8v8M8 12h8" stroke-linecap="round" />
          </svg>
          <span>发布</span>
        </button>

        <button class="nav-row" :class="{ active: route.path === '/notifications' }" @click="goAuth('/notifications')">
          <span class="icon-badge-wrap">
            <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <path d="M18 8a6 6 0 1 0-12 0c0 7-3 8.5-3 8.5h18s-3-1.5-3-8.5" />
              <path d="M10.2 20a2 2 0 0 0 3.6 0" />
            </svg>
            <span v-if="auth.unreadCount > 0" class="red-badge">{{ auth.unreadCount > 99 ? '99+' : auth.unreadCount }}</span>
          </span>
          <span>通知</span>
        </button>

        <button class="nav-row" :class="{ active: route.path === '/messages' }" @click="goAuth('/messages')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M21 11.5a8.5 8.5 0 0 1-12.4 7.5L3 20.5l1.6-4.9A8.5 8.5 0 1 1 21 11.5z" stroke-linejoin="round" />
            <circle cx="9" cy="11.5" r="1" fill="currentColor" stroke="none" />
            <circle cx="12.5" cy="11.5" r="1" fill="currentColor" stroke="none" />
            <circle cx="16" cy="11.5" r="1" fill="currentColor" stroke="none" />
          </svg>
          <span>消息</span>
        </button>

        <button v-if="auth.isLoggedIn" class="nav-row" :class="{ active: route.path === '/analytics' }" @click="router.push('/analytics')">
          <svg class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M4 19h16M7 16V10M12 16V6M17 16v-3" stroke-linecap="round" />
          </svg>
          <span>创作数据</span>
        </button>

        <button class="nav-row" :class="{ active: route.path === '/profile' }" @click="goAuth('/profile')">
          <img v-if="auth.isLoggedIn && auth.user" :src="auth.user.avatarUrl" class="nav-avatar" alt="me" />
          <svg v-else class="nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="8.5" r="3.5" />
            <path d="M5 20c1.4-3.6 4.2-5 7-5s5.6 1.4 7 5" stroke-linecap="round" />
          </svg>
          <span>我</span>
        </button>

        <button v-if="!auth.isLoggedIn" class="xhs-login-cta" @click="router.push('/login')">
          登录
        </button>
      </nav>

      <SidebarMoreMenu />
    </aside>

    <div class="xhs-content-col">
      <!-- 手机端顶部导航栏（仿小红书官方移动端：左侧小红书Logo + 右侧搜索 & 菜单） -->
      <header class="mobile-header">
        <div class="mobile-brand" @click="goHome">
          <span class="xhs-logo-pill mobile-logo">小红书</span>
          <span v-if="auth.isSuperAdmin" class="ws-badge admin">超管</span>
          <span v-else-if="auth.user?.role === 'REVIEWER'" class="ws-badge reviewer">审核</span>
        </div>
        <div class="mobile-header-actions">
          <button
            class="mobile-icon-btn"
            :class="{ active: mobileSearchOpen && route.path === '/' }"
            aria-label="搜索"
            @click="onMobileSearchClick"
          >
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-3.6-3.6" stroke-linecap="round" />
            </svg>
          </button>
          <SidebarMoreMenu mode="mobile" />
        </div>
      </header>

      <main class="xhs-main">
        <router-view />
      </main>

      <!-- 手机端底部固定导航栏（仿小红书官方底部图标栏） -->
      <nav v-if="auth.isSuperAdmin" class="mobile-tabbar" aria-label="移动端主导航">
        <button class="m-tab" :class="{ active: route.path === '/admin/dashboard' }" @click="router.push('/admin/dashboard')" aria-label="运营总览">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M4 19h16M7 16V10M12 16V6M17 16v-3" stroke-linecap="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/admin/users' }" @click="router.push('/admin/users')" aria-label="用户权限">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="9" cy="8" r="3.2" />
            <path d="M3 19c1-3.2 3.3-4.5 6-4.5s5 1.3 6 4.5" stroke-linecap="round" />
            <path d="M16.5 8.5l2 2 3-3.5" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/reviewer/queue' }" @click="router.push('/reviewer/queue')" aria-label="审核队列">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6l7-3z" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/reviewer/reports' }" @click="router.push('/reviewer/reports')" aria-label="举报处置">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 9v4M12 17h.01M10.3 4.3L2.8 17.5a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z" stroke-linecap="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/' }" @click="router.push('/')" aria-label="前台预览">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="12" r="9" />
            <path d="M3 12h18" />
          </svg>
        </button>
      </nav>

      <nav v-else-if="auth.user?.role === 'REVIEWER'" class="mobile-tabbar" aria-label="移动端主导航">
        <button class="m-tab" :class="{ active: route.path === '/reviewer/queue' }" @click="router.push('/reviewer/queue')" aria-label="待审队列">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6l7-3z" />
            <path d="M9.5 12l1.8 1.8 3.5-3.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/reviewer/reports' }" @click="router.push('/reviewer/reports')" aria-label="举报处置">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 9v4M12 17h.01M10.3 4.3L2.8 17.5a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z" stroke-linecap="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/' }" @click="router.push('/')" aria-label="社区巡查">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="11" cy="11" r="7" />
            <path d="M20 20l-3.6-3.6" stroke-linecap="round" />
          </svg>
        </button>
      </nav>

      <nav v-else class="mobile-tabbar" aria-label="移动端主导航">
        <button class="m-tab" :class="{ active: route.path === '/' && route.query.channel !== '视频' }" @click="router.push('/')" aria-label="首页">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6.5h-5V21H4a1 1 0 0 1-1-1v-9.5z" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/' && route.query.channel === '视频' }" @click="router.push({ path: '/', query: { channel: '视频' } })" aria-label="RED">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="12" r="9" />
            <path d="M10 8.5l6 3.5-6 3.5v-7z" fill="currentColor" stroke="none" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/publish' }" @click="goAuth('/publish')" aria-label="发布">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <rect x="3.5" y="3.5" width="17" height="17" rx="4.5" />
            <path d="M12 8v8M8 12h8" stroke-linecap="round" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/notifications' }" @click="goAuth('/notifications')" aria-label="通知">
          <span class="icon-badge-wrap">
            <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <path d="M18 8a6 6 0 1 0-12 0c0 7-3 8.5-3 8.5h18s-3-1.5-3-8.5" />
              <path d="M10.2 20a2 2 0 0 0 3.6 0" />
            </svg>
            <span v-if="auth.unreadCount > 0" class="red-badge">{{ auth.unreadCount > 99 ? '99+' : auth.unreadCount }}</span>
          </span>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/messages' }" @click="goAuth('/messages')" aria-label="消息">
          <svg class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M21 11.5a8.5 8.5 0 0 1-12.4 7.5L3 20.5l1.6-4.9A8.5 8.5 0 1 1 21 11.5z" stroke-linejoin="round" />
            <circle cx="9" cy="11.5" r="1" fill="currentColor" stroke="none" />
            <circle cx="12.5" cy="11.5" r="1" fill="currentColor" stroke="none" />
            <circle cx="16" cy="11.5" r="1" fill="currentColor" stroke="none" />
          </svg>
        </button>
        <button class="m-tab" :class="{ active: route.path === '/profile' || route.path === '/login' }" @click="goAuth('/profile')" aria-label="我">
          <img v-if="auth.isLoggedIn && auth.user" :src="auth.user.avatarUrl" class="nav-avatar" alt="me" />
          <svg v-else class="m-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <circle cx="12" cy="8.5" r="3.5" />
            <path d="M5 20c1.4-3.6 4.2-5 7-5s5.6 1.4 7 5" stroke-linecap="round" />
          </svg>
        </button>
      </nav>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, provide, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'
import SidebarMoreMenu from './components/SidebarMoreMenu.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const mobileSearchOpen = ref(false)

function toggleMobileSearch() {
  mobileSearchOpen.value = !mobileSearchOpen.value
}

function closeMobileSearch() {
  mobileSearchOpen.value = false
}

function onMobileSearchClick() {
  if (route.path !== '/') {
    mobileSearchOpen.value = true
    router.push('/')
  } else {
    toggleMobileSearch()
  }
}

provide('mobileSearch', {
  open: mobileSearchOpen,
  toggle: toggleMobileSearch,
  close: closeMobileSearch
})

function goHome() {
  if (auth.isSuperAdmin) router.push('/admin/dashboard')
  else if (auth.user?.role === 'REVIEWER') router.push('/reviewer/queue')
  else router.push('/')
}

function goAuth(path: string) {
  if (!auth.isLoggedIn) router.push('/login')
  else router.push(path)
}

onMounted(() => {
  if (auth.user?.role === 'USER') {
    auth.refreshUnread()
  }
})
</script>

<style scoped>
.xhs-shell { display: flex; min-height: 100vh; background: var(--xhs-bg); }
.xhs-sidebar {
  width: 216px;
  flex-shrink: 0;
  background: var(--xhs-sidebar-bg);
  padding: 20px 14px 18px;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  z-index: 100;
  border-right: 1px solid var(--xhs-border);
}
.brand-wrap { display: flex; flex-direction: column; align-items: flex-start; gap: 8px; padding: 2px 10px 22px; cursor: pointer; }
.xhs-logo-pill {
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--xhs-red); color: #fff; font-weight: 800; font-size: 17px;
  padding: 5px 13px; border-radius: 999px; line-height: 1.2;
}
.ws-badge { font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 6px; }
.ws-badge.reviewer { background: rgba(245, 158, 11, 0.16); color: #f59e0b; }
.ws-badge.admin { background: rgba(255, 36, 66, 0.16); color: #ff2442; }
.nav-group-label { font-size: 11px; color: var(--xhs-muted); padding: 4px 16px; letter-spacing: 0.5px; }
.xhs-nav { display: flex; flex-direction: column; gap: 6px; flex: 1; }
.nav-row {
  width: 100%; display: flex; align-items: center; gap: 14px; border: none; background: transparent;
  color: var(--xhs-text-secondary); font-size: 15px; font-weight: 500; padding: 11px 16px;
  border-radius: 999px; cursor: pointer; transition: background 0.16s, color 0.16s;
}
.nav-row:hover { background: var(--xhs-surface); color: var(--xhs-text); }
.nav-row.active { background: var(--xhs-surface); color: var(--xhs-text); font-weight: 600; }
.nav-svg { width: 21px; height: 21px; flex-shrink: 0; }
.nav-avatar { width: 23px; height: 23px; border-radius: 50%; object-fit: cover; }
.icon-badge-wrap { position: relative; display: inline-flex; align-items: center; }
.red-badge {
  position: absolute; top: -6px; right: -8px; min-width: 17px; height: 17px; padding: 0 4px;
  border-radius: 999px; background: var(--xhs-red); color: #fff; font-size: 10px; font-weight: 700;
  display: inline-flex; align-items: center; justify-content: center;
}
.xhs-login-cta {
  margin-top: 14px; width: 100%; height: 44px; border: none; border-radius: 999px;
  background: var(--xhs-red); color: #fff; font-size: 15px; font-weight: 600; cursor: pointer;
}
.xhs-content-col { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.xhs-main { flex: 1; min-width: 0; padding: 22px 32px 48px; background: var(--xhs-bg); }

.mobile-header,
.mobile-tabbar {
  display: none;
}

@media (max-width: 768px) {
  .xhs-sidebar {
    display: none;
  }

  .mobile-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    position: sticky;
    top: 0;
    z-index: 120;
    height: 52px;
    padding: 0 12px 0 14px;
    background: var(--xhs-sidebar-bg);
    border-bottom: 1px solid var(--xhs-border);
  }

  .mobile-brand {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
  }

  .mobile-logo {
    font-size: 15px;
    padding: 4px 11px;
  }

  .mobile-header-actions {
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .mobile-icon-btn {
    width: 36px;
    height: 36px;
    border: none;
    border-radius: 50%;
    background: transparent;
    color: var(--xhs-text);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: background 0.16s ease, color 0.16s ease;
  }

  .mobile-icon-btn:active,
  .mobile-icon-btn.active {
    background: var(--xhs-surface);
    color: var(--xhs-red);
  }

  .xhs-main {
    padding: 6px 8px calc(68px + env(safe-area-inset-bottom, 0px));
  }

  .mobile-tabbar {
    display: flex;
    align-items: center;
    justify-content: space-around;
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 120;
    height: calc(54px + env(safe-area-inset-bottom, 0px));
    padding-bottom: env(safe-area-inset-bottom, 0px);
    background: var(--xhs-sidebar-bg);
    border-top: 1px solid var(--xhs-border);
  }

  .m-tab {
    flex: 1;
    height: 100%;
    border: none;
    background: transparent;
    color: var(--xhs-muted);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: color 0.16s ease, transform 0.12s ease;
    -webkit-tap-highlight-color: transparent;
  }

  .m-tab:active {
    transform: scale(0.92);
  }

  .m-tab.active {
    color: var(--xhs-text);
  }

  .m-svg {
    width: 22px;
    height: 22px;
  }
}
</style>
