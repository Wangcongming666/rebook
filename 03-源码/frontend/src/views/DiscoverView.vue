<template>
  <div class="explore-page">
    <!-- 顶部居中双层大搜索框（桌面端常驻；手机端点击顶部放大镜展开） -->
    <div class="hero-search-wrap" :class="{ 'mobile-open': mobileSearchOpen || !!keyword }">
      <div class="xhs-search-box">
        <div class="search-top-row">
          <input
            ref="searchInputRef"
            v-model="keyword"
            class="search-input"
            type="text"
            placeholder="搜索小红书笔记、攻略、话题..."
            @keyup.enter="resetAndLoadFeed"
          />
          <button v-if="keyword" class="clear-btn" @click="clearSearch" title="清空">✕</button>
          <button
            v-if="mobileSearchOpen"
            class="mobile-cancel-btn"
            @click="closeMobileSearch"
          >
            取消
          </button>
        </div>
        <div class="search-bottom-row">
          <div class="search-tools">
            <button v-if="!auth.canReview" class="tool-plus" title="发布新笔记" @click="router.push('/publish')">+</button>
            <button
              class="mode-pill"
              :class="{ active: feedMode === 'discover' }"
              @click="switchMode('discover')"
            >
              发现推荐
            </button>
            <button
              v-if="!auth.canReview"
              class="mode-pill"
              :class="{ active: feedMode === 'following' }"
              @click="switchMode('following')"
            >
              我的关注
            </button>
            <button
              v-for="t in hotTopics.slice(0, 3)"
              :key="t.id"
              class="topic-pill"
              :class="{ active: activeTopicId === t.id }"
              @click="selectTopic(activeTopicId === t.id ? null : t.id)"
            >
              #{{ t.name }}
            </button>
          </div>
          <button class="search-submit" @click="resetAndLoadFeed" title="搜索">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-3.6-3.6" stroke-linecap="round" />
            </svg>
          </button>
        </div>
      </div>
    </div>

    <!-- 居中频道导航条（纯文字 + 红色底部短指示线） -->
    <nav class="channel-tabs">
      <button
        v-for="ch in channels"
        :key="ch"
        class="ch-tab"
        :class="{ active: activeChannel === ch && !activeTopicId && feedMode === 'discover' }"
        @click="selectChannel(ch)"
      >
        <span>{{ ch }}</span>
        <i class="active-bar" />
      </button>
    </nav>

    <!-- 话题筛选提示 -->
    <div v-if="activeTopicId" class="active-filter-bar">
      <span>当前话题筛选：<b>#{{ activeTopicName }}</b></span>
      <button class="reset-link" @click="selectTopic(null)">查看全部</button>
    </div>

    <el-empty v-if="!loading && cards.length === 0" description="暂无符合条件的笔记，换个频道或关键词试试吧～" />

    <!-- 无边框小红书瀑布流（按从左到右逐列分配，避免少数卡片时中间出现空列） -->
    <div v-else class="xhs-masonry" :style="{ gridTemplateColumns: `repeat(${colCount}, minmax(0, 1fr))` }">
      <div v-for="(col, colIdx) in masonryColumns" :key="colIdx" class="masonry-col">
        <article v-for="card in col" :key="card.id" class="feed-card" @click="selectedNoteId = card.id">
          <div class="cover-box">
            <img :src="card.coverUrl" class="cover-photo" alt="cover" loading="lazy" />
            <span v-if="isVideoCard(card)" class="video-badge" title="视频作品">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor">
                <path d="M8 5.14v14l11-7-11-7z" />
              </svg>
            </span>
            <span v-else-if="(card.imageUrls?.length || 0) > 1" class="multi-img-badge">
              {{ card.imageUrls.length }}图
            </span>
          </div>
          <div class="card-meta">
            <div class="card-title">{{ card.title }}</div>
            <div class="card-bottom">
              <div class="author-info">
                <img :src="card.authorAvatar" class="author-pic" alt="author" />
                <span class="author-nick">{{ card.authorName }}</span>
              </div>
              <button class="like-btn" :class="{ liked: card.liked }" @click.stop="quickLike(card)">
                <svg v-if="card.liked" viewBox="0 0 24 24" width="15" height="15" fill="currentColor">
                  <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" />
                </svg>
                <svg v-else viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8">
                  <path d="M12 20.5l-1.3-1.2C5.8 14.9 2.5 12 2.5 8.4 2.5 5.6 4.7 3.5 7.4 3.5c1.6 0 3.2.8 4.1 2 .9-1.2 2.5-2 4.1-2 2.7 0 4.9 2.1 4.9 4.9 0 3.6-3.3 6.5-8.2 10.9L12 20.5z" />
                </svg>
                <span>{{ card.likeCount }}</span>
              </button>
            </div>
          </div>
        </article>
      </div>
    </div>

    <!-- 分页与加载更多 -->
    <div v-if="cards.length > 0" class="feed-pagination">
      <button v-if="hasMore" class="load-more-btn" :disabled="loading" @click="loadMore">
        {{ loading ? '加载中...' : `加载更多（已展示 ${cards.length} / ${total} 篇）` }}
      </button>
      <span v-else class="no-more-tip">已展示全部 {{ total }} 篇笔记</span>
    </div>

    <NoteDetailModal :note-id="selectedNoteId" @closed="selectedNoteId = null" @updated="resetAndLoadFeed" />
  </div>
</template>

<script setup lang="ts">
import { computed, inject, nextTick, onMounted, onUnmounted, ref, watch, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import NoteDetailModal from '../components/NoteDetailModal.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const mobileSearch = inject<{ open: Ref<boolean>; toggle: () => void; close: () => void } | null>('mobileSearch', null)
const mobileSearchOpen = computed(() => mobileSearch?.open.value ?? false)
const searchInputRef = ref<HTMLInputElement | null>(null)

function closeMobileSearch() {
  if (keyword.value) {
    keyword.value = ''
    loadFeed()
  }
  mobileSearch?.close()
}

watch(mobileSearchOpen, async (val) => {
  if (val) {
    await nextTick()
    searchInputRef.value?.focus()
  }
})
function isVideoCard(card: any): boolean {
  const urls: string[] = card.imageUrls || []
  return urls.some((u) => /\.(mp4|webm|mov)(\?|$)/i.test(u)) || card.channel === '视频'
}

const channels = ['推荐', '视频', '穿搭', '美食', '旅行', '科技', '学习', '生活']
const activeChannel = ref('推荐')
const activeTopicId = ref<number | null>(null)
const keyword = ref('')
const feedMode = ref<'discover' | 'following'>('discover')
const cards = ref<any[]>([])
const hotTopics = ref<any[]>([])
const loading = ref(false)
const selectedNoteId = ref<number | null>(null)
const currentPage = ref(1)
const pageSize = 16
const total = ref(0)

function resolveColCount(width: number): number {
  if (width >= 1480) return 5
  if (width >= 1120) return 4
  if (width >= 780) return 3
  return 2
}

const colCount = ref(resolveColCount(typeof window !== 'undefined' ? window.innerWidth : 1280))
function handleResize() {
  colCount.value = resolveColCount(window.innerWidth)
}

const masonryColumns = computed(() => {
  const cols: any[][] = Array.from({ length: colCount.value }, () => [])
  cards.value.forEach((card, idx) => {
    cols[idx % colCount.value].push(card)
  })
  return cols
})

const hasMore = computed(() => cards.value.length < total.value)

const activeTopicName = computed(() => {
  return hotTopics.value.find((t) => t.id === activeTopicId.value)?.name || ''
})

async function loadFeed(append = false) {
  loading.value = true
  try {
    if (!append) {
      currentPage.value = 1
    }
    if (feedMode.value === 'following') {
      const res: any = await http.get('/feed/following', {
        params: { page: currentPage.value, size: pageSize }
      })
      const records = res.records || []
      total.value = res.total ?? records.length
      cards.value = append ? [...cards.value, ...records] : records
    } else {
      const res: any = await http.get('/feed/discover', {
        params: {
          channel: activeChannel.value === '推荐' ? undefined : activeChannel.value,
          keyword: keyword.value || undefined,
          topicId: activeTopicId.value || undefined,
          page: currentPage.value,
          size: pageSize
        }
      })
      const records = res.records || []
      total.value = res.total ?? records.length
      cards.value = append ? [...cards.value, ...records] : records
    }
  } finally {
    loading.value = false
  }
}

function resetAndLoadFeed() {
  loadFeed(false)
}

async function loadMore() {
  if (loading.value || !hasMore.value) return
  currentPage.value += 1
  await loadFeed(true)
}

function clearSearch() {
  keyword.value = ''
  loadFeed()
}

function switchMode(mode: 'discover' | 'following') {
  if (mode === 'following' && !auth.isLoggedIn) {
    ElMessage.info('请先登录后查看关注动态')
    router.push('/login')
    return
  }
  feedMode.value = mode
  activeTopicId.value = null
  loadFeed()
}

function selectChannel(ch: string) {
  feedMode.value = 'discover'
  activeTopicId.value = null
  activeChannel.value = ch
  loadFeed()
}

function selectTopic(tid: number | null) {
  feedMode.value = 'discover'
  activeTopicId.value = tid
  loadFeed()
}

async function quickLike(card: any) {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后点赞')
    router.push('/login')
    return
  }
  const res: any = await http.post(`/notes/${card.id}/like`)
  card.liked = res.liked
  card.likeCount = res.likeCount
}

watch(() => route.query.channel, (ch) => {
  activeChannel.value = typeof ch === 'string' && ch ? ch : '推荐'
  activeTopicId.value = null
  feedMode.value = 'discover'
  loadFeed()
})

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  if (typeof route.query.channel === 'string' && route.query.channel) {
    activeChannel.value = route.query.channel
  }
  loadFeed()
  hotTopics.value = (await http.get('/feed/topics/hot', { params: { limit: 8 } })) as any[]
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.explore-page {
  max-width: 1320px;
  margin: 0 auto;
}

.hero-search-wrap {
  display: flex;
  justify-content: center;
  margin: 4px 0 22px;
}

.xhs-search-box {
  width: 100%;
  max-width: 720px;
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-border);
  border-radius: 22px;
  padding: 14px 18px 10px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.xhs-search-box:focus-within {
  border-color: rgba(255, 255, 255, 0.2);
  box-shadow: var(--xhs-shadow);
}

.search-top-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.search-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  color: var(--xhs-text);
  font-size: 15px;
  line-height: 1.5;
}

.search-input::placeholder {
  color: var(--xhs-muted);
}

.clear-btn {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  cursor: pointer;
  font-size: 13px;
  padding: 2px 6px;
}

.mobile-cancel-btn {
  display: none;
  border: none;
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 13px;
  padding: 2px 4px;
  cursor: pointer;
  flex-shrink: 0;
}

.search-bottom-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.search-tools {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.tool-plus {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.tool-plus:hover {
  background: var(--xhs-surface-hover);
  color: var(--xhs-text);
}

.mode-pill,
.topic-pill {
  border: 1px solid transparent;
  background: rgba(128, 128, 128, 0.12);
  color: var(--xhs-text-secondary);
  font-size: 12px;
  padding: 4px 11px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.15s;
}

.mode-pill:hover,
.topic-pill:hover {
  color: var(--xhs-text);
  background: var(--xhs-surface-hover);
}

.mode-pill.active,
.topic-pill.active {
  background: rgba(255, 36, 66, 0.14);
  color: var(--xhs-red);
  border-color: rgba(255, 36, 66, 0.35);
}

.search-submit {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--xhs-text-secondary);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.search-submit:hover {
  background: var(--xhs-surface-hover);
  color: var(--xhs-text);
}

.channel-tabs {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 28px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.ch-tab {
  position: relative;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 15px;
  font-weight: 500;
  padding: 6px 2px 10px;
  cursor: pointer;
  transition: color 0.16s;
}

.ch-tab:hover {
  color: var(--xhs-text);
}

.ch-tab.active {
  color: var(--xhs-text);
  font-weight: 700;
}

.ch-tab .active-bar {
  position: absolute;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  width: 0;
  height: 2.5px;
  border-radius: 999px;
  background: var(--xhs-red);
  transition: width 0.2s ease;
}

.ch-tab.active .active-bar {
  width: 22px;
}

.active-filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--xhs-muted);
}

.reset-link {
  border: none;
  background: transparent;
  color: var(--xhs-red);
  cursor: pointer;
  font-size: 13px;
}

.xhs-masonry {
  display: grid;
  gap: 20px;
  align-items: start;
}

.masonry-col {
  display: flex;
  flex-direction: column;
  gap: 22px;
  min-width: 0;
}

.feed-card {
  cursor: pointer;
}

.cover-box {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-card-rim);
}

.video-badge {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.52);
  backdrop-filter: blur(4px);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding-left: 2px;
}

.multi-img-badge {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.52);
  backdrop-filter: blur(4px);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
}

.cover-photo {
  width: 100%;
  display: block;
  object-fit: cover;
  max-height: 360px;
  transition: transform 0.28s ease, filter 0.2s ease;
}

.feed-card:hover .cover-photo {
  transform: scale(1.025);
  filter: brightness(0.95);
}

.card-meta {
  padding: 10px 4px 2px;
}

.card-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--xhs-text);
  line-height: 1.45;
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.author-pic {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  flex-shrink: 0;
  background: var(--xhs-surface);
}

.author-nick {
  font-size: 12px;
  color: var(--xhs-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.like-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 12px;
  cursor: pointer;
  padding: 2px 4px;
  border-radius: 6px;
}

.like-btn:hover {
  color: var(--xhs-text);
}

.like-btn.liked {
  color: var(--xhs-red);
}

.feed-pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 0 36px;
}

.load-more-btn {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text);
  padding: 9px 26px;
  border-radius: 999px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.16s;
}

.load-more-btn:hover:not(:disabled) {
  border-color: var(--xhs-red);
  color: var(--xhs-red);
}

.load-more-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.no-more-tip {
  font-size: 12px;
  color: var(--xhs-muted);
}

@media (max-width: 768px) {
  .hero-search-wrap {
    display: none;
    margin: 4px 0 8px;
  }

  .hero-search-wrap.mobile-open {
    display: flex;
  }

  .xhs-search-box {
    border-radius: 16px;
    padding: 10px 12px 8px;
  }

  .search-top-row {
    margin-bottom: 8px;
  }

  .search-input {
    font-size: 14px;
  }

  .mobile-cancel-btn {
    display: inline-flex;
  }

  .search-bottom-row {
    gap: 8px;
  }

  .search-tools {
    flex-wrap: nowrap;
    overflow-x: auto;
    scrollbar-width: none;
    -webkit-overflow-scrolling: touch;
    gap: 6px;
    flex: 1;
    min-width: 0;
  }

  .search-tools::-webkit-scrollbar {
    display: none;
  }

  .tool-plus,
  .mode-pill,
  .topic-pill {
    flex-shrink: 0;
    white-space: nowrap;
  }

  .channel-tabs {
    justify-content: flex-start;
    flex-wrap: nowrap;
    overflow-x: auto;
    scrollbar-width: none;
    -webkit-overflow-scrolling: touch;
    gap: 20px;
    padding: 4px 6px 6px;
    margin-bottom: 10px;
  }

  .channel-tabs::-webkit-scrollbar {
    display: none;
  }

  .ch-tab {
    flex-shrink: 0;
    white-space: nowrap;
    font-size: 15px;
    padding: 4px 2px 8px;
  }

  .xhs-masonry {
    gap: 8px;
  }

  .masonry-col {
    gap: 12px;
  }

  .cover-box {
    border-radius: 10px;
  }

  .cover-photo {
    max-height: 260px;
  }

  .card-meta {
    padding: 7px 4px 2px;
  }

  .card-title {
    font-size: 13px;
    line-height: 1.38;
    margin-bottom: 6px;
  }

  .author-pic {
    width: 16px;
    height: 16px;
  }

  .author-nick {
    font-size: 11px;
  }

  .like-btn {
    font-size: 11px;
    gap: 3px;
    padding: 2px;
  }
}
</style>
