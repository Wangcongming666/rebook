<template>
  <div class="notify-page">
    <div class="notify-header">
      <div class="tab-strip">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="n-tab"
          :class="{ active: activeTab === t.key }"
          @click="activeTab = t.key"
        >
          <span>{{ t.label }}</span>
          <i class="tab-bar" />
        </button>
      </div>
      <button v-if="list.some((i) => !i.read)" class="read-all-btn" @click="markAll">
        ✓ 全部标为已读
      </button>
    </div>

    <el-empty v-if="filteredList.length === 0" description="这里空空如也，还没有新消息～" />

    <div v-else class="notify-stream">
      <div
        v-for="item in filteredList"
        :key="item.id"
        class="notify-row"
        :class="{ unread: !item.read }"
        @click="markOne(item)"
      >
        <div class="type-avatar" :class="typeStyle(item.type)">
          <span>{{ typeEmoji(item.type) }}</span>
          <span v-if="!item.read" class="unread-dot" />
        </div>

        <div class="row-body">
          <div class="row-text">{{ item.content }}</div>
          <div class="row-meta">
            <span class="type-pill">{{ typeLabel(item.type) }}</span>
            <span>{{ formatTime(item.createdAt) }}</span>
          </div>
        </div>

        <div class="row-right">
          <span v-if="!item.read" class="unread-label">未读</span>
          <span v-else class="read-label">已读</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const list = ref<any[]>([])
const activeTab = ref('ALL')

const tabs = [
  { key: 'ALL', label: '全部通知' },
  { key: 'COMMENT', label: '评论和@' },
  { key: 'LIKE_FAV', label: '赞和收藏' },
  { key: 'FOLLOW', label: '新增关注' },
  { key: 'SYSTEM', label: '系统审核' }
]

const filteredList = computed(() => {
  if (activeTab.value === 'ALL') return list.value
  if (activeTab.value === 'COMMENT') return list.value.filter((i) => i.type === 'COMMENT')
  if (activeTab.value === 'LIKE_FAV') return list.value.filter((i) => i.type === 'LIKE' || i.type === 'FAVORITE')
  if (activeTab.value === 'FOLLOW') return list.value.filter((i) => i.type === 'FOLLOW')
  return list.value.filter((i) => ['REVIEW_APPROVED', 'REVIEW_REJECTED', 'TAKEDOWN'].includes(i.type))
})

function typeLabel(t: string) {
  const map: Record<string, string> = {
    LIKE: '收到点赞',
    FAVORITE: '收到收藏',
    COMMENT: '评论互动',
    FOLLOW: '新增粉丝',
    REVIEW_APPROVED: '审核通过',
    REVIEW_REJECTED: '审核驳回',
    TAKEDOWN: '违规下架'
  }
  return map[t] || '社区通知'
}

function typeEmoji(t: string) {
  if (t === 'LIKE') return '❤️'
  if (t === 'FAVORITE') return '⭐'
  if (t === 'COMMENT') return '💬'
  if (t === 'FOLLOW') return '👤'
  if (t === 'REVIEW_APPROVED') return '✅'
  return '🛡️'
}

function typeStyle(t: string) {
  if (t === 'LIKE') return 't-red'
  if (t === 'FAVORITE') return 't-amber'
  if (t === 'COMMENT') return 't-blue'
  if (t === 'FOLLOW') return 't-pink'
  if (t === 'REVIEW_APPROVED') return 't-green'
  return 't-warn'
}

function formatTime(t: string) {
  return t ? t.replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  const res: any = await http.get('/notifications', { params: { page: 1, size: 50 } })
  list.value = res.records || []
  auth.refreshUnread()
}

async function markOne(item: any) {
  if (item.read) return
  await http.put(`/notifications/${item.id}/read`)
  item.read = true
  auth.refreshUnread()
}

async function markAll() {
  await http.put('/notifications/read-all')
  list.value.forEach((i) => (i.read = true))
  auth.refreshUnread()
}

onMounted(load)
</script>

<style scoped>
.notify-page {
  max-width: 820px;
  margin: 0 auto;
}

.notify-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--xhs-border);
  margin-bottom: 12px;
  padding-bottom: 4px;
}

.tab-strip {
  display: flex;
  gap: 10px;
  padding: 8px 0;
}

.n-tab {
  position: relative;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 15px;
  font-weight: 500;
  padding: 8px 16px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.16s;
}

.n-tab:hover {
  color: var(--xhs-text);
}

.n-tab.active {
  background: var(--xhs-surface);
  color: var(--xhs-text);
  font-weight: 700;
}

.tab-bar {
  display: none;
}

.read-all-btn {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text-secondary);
  font-size: 12px;
  padding: 6px 14px;
  border-radius: 999px;
  cursor: pointer;
}

.read-all-btn:hover {
  color: var(--xhs-text);
  background: var(--xhs-surface-hover);
}

.notify-stream {
  display: flex;
  flex-direction: column;
}

.notify-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 14px;
  border-bottom: 1px solid var(--xhs-border);
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.15s;
}

.notify-row:hover {
  background: var(--xhs-surface);
}

.notify-row.unread {
  background: rgba(255, 36, 66, 0.06);
}

.type-avatar {
  position: relative;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}

.type-avatar.t-red { background: rgba(255, 36, 66, 0.16); }
.type-avatar.t-amber { background: rgba(245, 158, 11, 0.16); }
.type-avatar.t-blue { background: rgba(59, 130, 246, 0.16); }
.type-avatar.t-pink { background: rgba(236, 72, 153, 0.16); }
.type-avatar.t-green { background: rgba(16, 185, 129, 0.16); }
.type-avatar.t-warn { background: rgba(239, 68, 68, 0.16); }

.unread-dot {
  position: absolute;
  top: 0;
  right: 0;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--xhs-red);
  border: 2px solid var(--xhs-bg);
}

.row-body {
  flex: 1;
  min-width: 0;
}

.row-text {
  font-size: 15px;
  color: var(--xhs-text);
  line-height: 1.5;
  font-weight: 500;
}

.row-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--xhs-muted);
}

.type-pill {
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-border);
  color: var(--xhs-text-secondary);
}

.row-right {
  font-size: 12px;
  flex-shrink: 0;
}

.unread-label {
  color: var(--xhs-red);
  font-weight: 600;
}

.read-label {
  color: var(--xhs-muted);
}

@media (max-width: 768px) {
  .notify-header {
    flex-direction: column;
    align-items: stretch;
    gap: 6px;
    padding-bottom: 8px;
  }

  .tab-strip {
    overflow-x: auto;
    scrollbar-width: none;
    -webkit-overflow-scrolling: touch;
    gap: 6px;
    padding: 4px 0;
  }

  .tab-strip::-webkit-scrollbar {
    display: none;
  }

  .n-tab {
    flex-shrink: 0;
    white-space: nowrap;
    font-size: 13px;
    padding: 6px 12px;
  }

  .read-all-btn {
    align-self: flex-end;
  }

  .notify-row {
    gap: 12px;
    padding: 14px 8px;
  }

  .type-avatar {
    width: 38px;
    height: 38px;
    font-size: 16px;
  }

  .row-text {
    font-size: 14px;
  }
}
</style>
