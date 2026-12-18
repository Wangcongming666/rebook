<template>
  <div ref="rootRef" class="sidebar-bottom-official" :class="{ 'is-mobile-mode': mode === 'mobile' }">
    <div v-if="mode === 'mobile' && menuOpen" class="mobile-menu-backdrop" @click="closeMenu" />
    <!-- 弹出菜单（仿小红书官网左下角「更多」浮层 / 手机端右上角菜单） -->
    <transition name="xhs-pop">
      <div v-if="menuOpen" class="more-popover" :class="{ 'mobile-popover': mode === 'mobile' }" role="menu" @click.stop>
        <!-- 1. 主菜单视图 -->
        <div v-if="subView === 'main'" class="pop-main">
          <div class="pop-group">
            <button class="pop-item" @click="subView = 'privacy'">
              <span>隐私、协议</span>
              <svg class="chev-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M9 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item" @click="openInfoDialog('帮助与客服', '如需使用帮助或反馈问题，可前往个人中心或通过社区反馈通道联系客服团队。')">
              <span>帮助与客服</span>
            </button>
          </div>

          <div class="pop-divider" />

          <div class="pop-group">
            <button class="pop-item" @click="subView = 'creator'">
              <span>创作中心</span>
              <svg class="chev-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M9 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item" @click="subView = 'business'">
              <span>业务合作</span>
              <svg class="chev-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M9 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>

          <div class="pop-divider" />

          <div class="pop-group">
            <div class="pop-section-title">访问方式</div>
            <button class="pop-item" @click="openShortcuts">
              <span>键盘快捷键</span>
            </button>
            <button class="pop-item" @click="handleTip('小红书搜索插件：已在浏览器扩展生态提供一键搜索支持')">
              <span>小红书搜索插件</span>
            </button>
            <button class="pop-item" @click="handleTip('添加小红书到桌面：点击浏览器地址栏右侧安装图标即可创建桌面快捷方式')">
              <span>添加小红书到桌面</span>
            </button>
            <button class="pop-item" @click="handleMiniWindow">
              <span>打开小窗模式</span>
            </button>
          </div>

          <div class="pop-divider" />

          <div class="pop-group">
            <div class="pop-section-title">设置</div>
            <div class="pop-item pop-item-static">
              <span>深色模式</span>
              <div class="theme-segmented" role="radiogroup" aria-label="深色模式切换">
                <button
                  class="seg-btn"
                  :class="{ active: themeMode === 'auto' }"
                  title="跟随系统"
                  @click="setTheme('auto')"
                >
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M4 8h10M18 8h2M4 16h2M10 16h10" stroke-linecap="round" />
                    <circle cx="16" cy="8" r="2" />
                    <circle cx="8" cy="16" r="2" />
                  </svg>
                </button>
                <button
                  class="seg-btn"
                  :class="{ active: themeMode === 'light' }"
                  title="浅色模式"
                  @click="setTheme('light')"
                >
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <circle cx="12" cy="12" r="4" />
                    <path d="M12 2.5v2M12 19.5v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2.5 12h2M19.5 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" stroke-linecap="round" />
                  </svg>
                </button>
                <button
                  class="seg-btn"
                  :class="{ active: themeMode === 'dark' }"
                  title="深色模式"
                  @click="setTheme('dark')"
                >
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M20.5 14.5A8.5 8.5 0 1 1 9.5 3.5a6.8 6.8 0 0 0 11 11z" stroke-linecap="round" stroke-linejoin="round" />
                  </svg>
                </button>
              </div>
            </div>
            <button class="pop-item" @click="goTo('/notifications')">
              <span>通知设置</span>
            </button>
            <button v-if="mode === 'mobile'" class="pop-item" @click="closeMenu(); aboutVisible = true">
              <span>关于我们</span>
            </button>
            <button v-if="auth.isLoggedIn" class="pop-item" @click="handleLogout">
              <span>退出登录</span>
            </button>
            <button v-else class="pop-item" @click="goTo('/login')">
              <span>登录账号</span>
            </button>
          </div>
        </div>

        <!-- 2. 子菜单：创作中心（完全还原官网二级浮层） -->
        <div v-else-if="subView === 'creator'" class="pop-sub">
          <div class="sub-header">
            <button class="sub-back" aria-label="返回" @click="subView = 'main'">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
                <path d="M15 6l-6 6 6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <span class="sub-title">创作中心</span>
            <span class="sub-spacer" />
          </div>
          <div class="sub-body">
            <button class="pop-item sub-item" @click="goCreator('/publish')">
              <span>创作服务</span>
              <svg class="ext-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M7 17L17 7M9 7h8v8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item sub-item" @click="goCreator('/publish?tab=analytics')">
              <span>创作数据看板</span>
            </button>
            <button class="pop-item sub-item" @click="goCreator('/publish?tab=live')">
              <span>直播管理</span>
            </button>
            <button class="pop-item sub-item" @click="openInfoDialog('电脑直播助手', '下载小红书电脑直播助手客户端，支持高清推流、连麦互动与多场景切换开播。')">
              <span>电脑直播助手</span>
            </button>
          </div>
        </div>

        <!-- 3. 子菜单：隐私、协议 -->
        <div v-else-if="subView === 'privacy'" class="pop-sub">
          <div class="sub-header">
            <button class="sub-back" aria-label="返回" @click="subView = 'main'">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
                <path d="M15 6l-6 6 6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <span class="sub-title">隐私、协议</span>
            <span class="sub-spacer" />
          </div>
          <div class="sub-body">
            <button class="pop-item sub-item" @click="openInfoDialog('用户协议', '欢迎使用红书社区。请遵守社区规范，发布真实、友善、原创的内容。')">
              <span>用户协议</span>
              <svg class="ext-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M7 17L17 7M9 7h8v8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item sub-item" @click="openInfoDialog('隐私政策', '我们高度重视您的个人信息与隐私保护，所有敏感操作均经过鉴权与加密传输。')">
              <span>隐私政策</span>
              <svg class="ext-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M7 17L17 7M9 7h8v8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item sub-item" @click="openInfoDialog('社区公约', '真诚分享，友好互动。尊重每一位创作者的表达，共同维护温暖多元的社区氛围。')">
              <span>社区公约</span>
            </button>
            <button class="pop-item sub-item" @click="openInfoDialog('侵权投诉指引', '若发现侵权或违规内容，可直接在笔记详情页点击举报，审核工作台将及时处理。')">
              <span>侵权投诉指引</span>
            </button>
          </div>
        </div>

        <!-- 4. 子菜单：业务合作（同时保留多端登录快捷入口） -->
        <div v-else-if="subView === 'business'" class="pop-sub">
          <div class="sub-header">
            <button class="sub-back" aria-label="返回" @click="subView = 'main'">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
                <path d="M15 6l-6 6 6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <span class="sub-title">业务合作</span>
            <span class="sub-spacer" />
          </div>
          <div class="sub-body">
            <button class="pop-item sub-item" @click="handleTip('专业号认证与品牌合作中心')">
              <span>专业号</span>
              <svg class="ext-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M7 17L17 7M9 7h8v8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="pop-item sub-item" @click="handleTip('蒲公英达人内容合作平台')">
              <span>蒲公英</span>
              <svg class="ext-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M7 17L17 7M9 7h8v8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <div class="pop-divider" />
            <div class="pop-section-title">管理端工作台入口</div>
            <button class="pop-item sub-item" @click="goTo('/login')">
              <span>社区用户登录</span>
            </button>
            <button class="pop-item sub-item" @click="goTo('/ops/login')">
              <span>审核运营工作台</span>
            </button>
            <button class="pop-item sub-item" @click="goTo('/admin/login')">
              <span>超管控制台</span>
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- 底部固定入口（桌面端）：更多 + 关于我们；手机端：右上角汉堡菜单按钮 -->
    <button
      v-if="mode === 'mobile'"
      class="mobile-hamburger-btn"
      :class="{ active: menuOpen }"
      aria-label="更多菜单"
      @click.stop="toggleMenu"
    >
      <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M4 7h16M4 12h16M4 17h16" stroke-linecap="round" />
      </svg>
    </button>

    <template v-else>
      <button
        class="bottom-nav-row"
        :class="{ active: menuOpen }"
        @click.stop="toggleMenu"
      >
        <svg class="bottom-nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M4 6.5h16M4 12h16M4 17.5h16" stroke-linecap="round" />
        </svg>
        <span>更多</span>
      </button>

      <button class="bottom-nav-row" @click="aboutVisible = true">
        <svg class="bottom-nav-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 11v5" stroke-linecap="round" />
          <circle cx="12" cy="7.8" r="0.9" fill="currentColor" stroke="none" />
        </svg>
        <span>关于我们</span>
      </button>
    </template>

    <!-- 键盘快捷键弹窗 -->
    <el-dialog v-model="shortcutsVisible" title="键盘快捷键" width="420px" append-to-body>
      <div class="shortcut-list">
        <div class="shortcut-row">
          <span>关闭当前浮层 / 笔记详情</span>
          <kbd>Esc</kbd>
        </div>
        <div class="shortcut-row">
          <span>返回首页发现流</span>
          <kbd>G</kbd> + <kbd>H</kbd>
        </div>
        <div class="shortcut-row">
          <span>打开创作服务平台</span>
          <kbd>C</kbd>
        </div>
        <div class="shortcut-row">
          <span>切换深色 / 浅色外观</span>
          <kbd>D</kbd>
        </div>
      </div>
    </el-dialog>

    <!-- 关于我们弹窗 -->
    <el-dialog v-model="aboutVisible" title="关于小红书社区" width="440px" append-to-body>
      <div class="about-body">
        <div class="about-brand">
          <span class="about-pill">小红书</span>
          <span class="about-slogan">你的生活兴趣社区</span>
        </div>
        <p class="about-desc">
          发现真实多元的生活方式，记录美好瞬间，分享实用攻略与灵感。支持图文/视频创作发布、智能机审与人工审核流转、实时互动与创作数据看板。
        </p>
        <div class="about-links">
          <button class="about-link-btn" @click="aboutVisible = false; goCreator('/publish')">创作服务平台</button>
          <button class="about-link-btn" @click="aboutVisible = false; goTo('/ops/login')">审核工作台</button>
          <button class="about-link-btn" @click="aboutVisible = false; goTo('/admin/login')">超管控制台</button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script lang="ts">
import { ref as sharedRef } from 'vue'

type ThemeMode = 'auto' | 'light' | 'dark'
const savedTheme = (typeof window !== 'undefined' ? (localStorage.getItem('rednote_theme') as ThemeMode | null) : null) || 'light'
const sharedThemeMode = sharedRef<ThemeMode>(
  savedTheme === 'auto' || savedTheme === 'dark' || savedTheme === 'light' ? savedTheme : 'light'
)
</script>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '../stores/auth'

type SubView = 'main' | 'creator' | 'privacy' | 'business'

const props = withDefaults(defineProps<{ mode?: 'desktop' | 'mobile' }>(), {
  mode: 'desktop'
})

const router = useRouter()
const auth = useAuthStore()

const rootRef = ref<HTMLElement | null>(null)
const menuOpen = ref(false)
const subView = ref<SubView>('main')
const shortcutsVisible = ref(false)
const aboutVisible = ref(false)

const themeMode = sharedThemeMode

let mediaQuery: MediaQueryList | null = null

function applyTheme(mode: ThemeMode) {
  const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
  const shouldDark = mode === 'dark' || (mode === 'auto' && prefersDark)
  document.documentElement.classList.toggle('dark', shouldDark)
}

function setTheme(mode: ThemeMode) {
  themeMode.value = mode
  localStorage.setItem('rednote_theme', mode)
  applyTheme(mode)
}

function onSystemThemeChange() {
  if (themeMode.value === 'auto') {
    applyTheme('auto')
  }
}

function toggleMenu() {
  if (menuOpen.value) {
    menuOpen.value = false
  } else {
    subView.value = 'main'
    menuOpen.value = true
  }
}

function closeMenu() {
  menuOpen.value = false
  subView.value = 'main'
}

function goTo(path: string) {
  closeMenu()
  router.push(path)
}

function goCreator(path: string) {
  closeMenu()
  if (!auth.isLoggedIn) {
    router.push('/login')
    return
  }
  router.push(path)
}

function handleLogout() {
  closeMenu()
  const role = auth.user?.role
  auth.logout()
  if (role === 'SUPER_ADMIN') router.push('/admin/login')
  else if (role === 'REVIEWER') router.push('/ops/login')
  else router.push('/login')
}

function openShortcuts() {
  closeMenu()
  shortcutsVisible.value = true
}

function openInfoDialog(title: string, message: string) {
  closeMenu()
  ElMessageBox.alert(message, title, { confirmButtonText: '我知道了', roundButton: true })
}

function handleTip(msg: string) {
  closeMenu()
  ElMessage.info(msg)
}

function handleMiniWindow() {
  closeMenu()
  window.open(window.location.href, 'xhs_mini_window', 'width=430,height=760')
}

function handleOutsideClick(e: MouseEvent) {
  if (!menuOpen.value || !rootRef.value) return
  const path = typeof e.composedPath === 'function' ? e.composedPath() : []
  if (path.includes(rootRef.value) || rootRef.value.contains(e.target as Node)) {
    return
  }
  closeMenu()
}

function handleKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape' && menuOpen.value) {
    closeMenu()
    return
  }
  const tag = (e.target as HTMLElement | null)?.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA' || (e.target as HTMLElement | null)?.isContentEditable) {
    return
  }
  if (e.metaKey || e.ctrlKey || e.altKey) return
  if (e.key === 'c' || e.key === 'C') {
    goCreator('/publish')
  } else if (e.key === 'd' || e.key === 'D') {
    setTheme(document.documentElement.classList.contains('dark') ? 'light' : 'dark')
  }
}

onMounted(() => {
  applyTheme(themeMode.value)
  if (props.mode === 'desktop' && window.matchMedia) {
    mediaQuery = window.matchMedia('(prefers-color-scheme: dark)')
    mediaQuery.addEventListener?.('change', onSystemThemeChange)
  }
  document.addEventListener('click', handleOutsideClick)
  if (props.mode === 'desktop') {
    document.addEventListener('keydown', handleKeydown)
  }
})

onBeforeUnmount(() => {
  mediaQuery?.removeEventListener?.('change', onSystemThemeChange)
  document.removeEventListener('click', handleOutsideClick)
  if (props.mode === 'desktop') {
    document.removeEventListener('keydown', handleKeydown)
  }
})
</script>

<style scoped>
.sidebar-bottom-official {
  position: relative;
  padding-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.bottom-nav-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 14px;
  border: none;
  background: transparent;
  color: var(--xhs-text);
  font-size: 16px;
  font-weight: 500;
  padding: 11px 16px;
  border-radius: 999px;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
}

.bottom-nav-row:hover,
.bottom-nav-row.active {
  background: var(--xhs-surface);
}

.bottom-nav-svg {
  width: 22px;
  height: 22px;
  flex-shrink: 0;
  color: var(--xhs-text);
}

/* 官方风格弹出浮层 */
.more-popover {
  position: absolute;
  left: -4px;
  bottom: calc(100% + 8px);
  width: 224px;
  max-height: calc(100vh - 140px);
  overflow-y: auto;
  background: var(--xhs-sidebar-bg);
  border: 1px solid var(--xhs-border);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
  z-index: 300;
  user-select: none;
}

.pop-main {
  padding: 6px;
}

.pop-group {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.pop-divider {
  height: 1px;
  background: var(--xhs-border);
  margin: 5px 10px;
}

.pop-section-title {
  font-size: 12px;
  color: var(--xhs-muted);
  padding: 5px 12px 3px;
  font-weight: 400;
}

.pop-item {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  border: none;
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 14px;
  font-weight: 400;
  padding: 9px 12px;
  border-radius: 10px;
  cursor: pointer;
  text-align: left;
  transition: background 0.14s ease, color 0.14s ease;
}

.pop-item:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.pop-item-static {
  cursor: default;
}

.pop-item-static:hover {
  background: transparent;
  color: var(--xhs-text-secondary);
}

.chev-svg,
.ext-svg {
  width: 16px;
  height: 16px;
  color: var(--xhs-muted);
  flex-shrink: 0;
}

/* 三态深色模式切换胶囊（跟随系统 / 浅色 / 深色） */
.theme-segmented {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  border-radius: 999px;
  background: var(--xhs-surface);
}

.seg-btn {
  width: 30px;
  height: 26px;
  border-radius: 999px;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease, box-shadow 0.16s ease;
}

.seg-btn svg {
  width: 15px;
  height: 15px;
}

.seg-btn:hover {
  color: var(--xhs-text);
}

.seg-btn.active {
  background: var(--xhs-sidebar-bg);
  color: var(--xhs-text);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.12);
}

/* 二级子菜单（创作中心等） */
.pop-sub {
  display: flex;
  flex-direction: column;
}

.sub-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 12px 10px;
  border-bottom: 1px solid var(--xhs-border);
}

.sub-back {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--xhs-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.14s ease, color 0.14s ease;
}

.sub-back:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.sub-back svg {
  width: 18px;
  height: 18px;
}

.sub-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--xhs-text);
}

.sub-spacer {
  width: 28px;
}

.sub-body {
  padding: 8px 6px 10px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sub-item {
  padding: 12px 14px;
  font-size: 15px;
}

.sidebar-bottom-official.is-mobile-mode {
  padding-top: 0;
  gap: 0;
}

.mobile-hamburger-btn {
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
  transition: background 0.16s ease;
}

.mobile-hamburger-btn:active,
.mobile-hamburger-btn.active {
  background: var(--xhs-surface);
}

.mobile-menu-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.32);
  z-index: 290;
}

.more-popover.mobile-popover {
  position: fixed;
  top: 56px;
  right: 12px;
  left: auto;
  bottom: auto;
  width: min(260px, calc(100vw - 24px));
  max-height: calc(100dvh - 130px);
  z-index: 300;
}

/* 弹窗动效 */
.xhs-pop-enter-active,
.xhs-pop-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.xhs-pop-enter-from,
.xhs-pop-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

/* 快捷键和关于弹窗内容 */
.shortcut-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.shortcut-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  color: var(--xhs-text-secondary);
}

.shortcut-row kbd {
  display: inline-block;
  padding: 2px 8px;
  font-size: 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: var(--xhs-text);
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-border);
  border-radius: 6px;
}

.about-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.about-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.about-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--xhs-red);
  color: #fff;
  font-weight: 800;
  font-size: 15px;
  padding: 4px 12px;
  border-radius: 999px;
}

.about-slogan {
  font-size: 14px;
  font-weight: 600;
  color: var(--xhs-text);
}

.about-desc {
  font-size: 13px;
  line-height: 1.7;
  color: var(--xhs-text-secondary);
}

.about-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 4px;
}

.about-link-btn {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text);
  font-size: 13px;
  padding: 6px 14px;
  border-radius: 999px;
  cursor: pointer;
}

.about-link-btn:hover {
  background: var(--xhs-surface-hover);
}
</style>
