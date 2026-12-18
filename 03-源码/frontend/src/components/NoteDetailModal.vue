<template>
  <el-dialog v-model="visible" width="920px" :show-close="false" class="note-modal" @closed="$emit('closed')">
    <div v-if="detail" class="modal-body">
      <div class="media-pane">
        <button class="mobile-modal-close" @click="visible = false" aria-label="返回">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.2">
            <path d="M15 18l-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <!-- 视频作品自动渲染原生高清播放器 -->
        <div v-if="videoUrl" class="video-wrap">
          <video
            v-if="!videoError"
            :key="videoUrl"
            :src="videoUrl"
            :poster="detail.coverUrl"
            class="main-video"
            controls
            autoplay
            muted
            playsinline
            preload="metadata"
            loop
            @error="videoError = true"
          />
          <div v-else class="video-fallback">
            <img v-if="detail.coverUrl" :src="detail.coverUrl" class="main-img" alt="cover" />
            <div class="video-fallback-tip">视频源暂时无法加载，请检查链接或稍后重试</div>
          </div>
          <span class="media-pill video-pill">🎬 视频作品</span>
        </div>

        <!-- 多图图文笔记轮播器 -->
        <div v-else class="carousel-wrap">
          <img :src="galleryImages[activeIdx]" class="main-img" alt="cover" />
          <span v-if="galleryImages.length > 1" class="media-pill">{{ activeIdx + 1 }} / {{ galleryImages.length }}</span>
          <button v-if="galleryImages.length > 1" class="nav-arrow prev" @click="prevImg">‹</button>
          <button v-if="galleryImages.length > 1" class="nav-arrow next" @click="nextImg">›</button>
          <div v-if="galleryImages.length > 1" class="dots-bar">
            <span
              v-for="(_, i) in galleryImages"
              :key="i"
              class="dot"
              :class="{ active: i === activeIdx }"
              @click="activeIdx = i"
            />
          </div>
          <div v-if="galleryImages.length > 1" class="thumb-row">
            <img
              v-for="(u, i) in galleryImages"
              :key="i"
              :src="u"
              class="thumb"
              :class="{ active: i === activeIdx }"
              @click="activeIdx = i"
            />
          </div>
        </div>
      </div>

      <div class="info-pane">
        <div class="author-bar">
          <img :src="detail.authorAvatar" class="author-avatar" alt="author" />
          <div class="author-name">{{ detail.authorName }}</div>
          <button
            v-if="auth.isLoggedIn && auth.user?.role === 'USER' && auth.user?.id !== detail.authorId"
            class="dm-pill"
            @click="goDmAuthor"
          >
            私信
          </button>
          <button
            v-if="auth.isLoggedIn && auth.user?.id !== detail.authorId"
            class="follow-pill"
            :class="{ following }"
            @click="handleFollow"
          >
            {{ following ? '已关注' : '关注' }}
          </button>
          <button class="close-x" @click="visible = false" title="关闭">✕</button>
        </div>

        <div class="scroll-area">
          <h2 class="note-title">{{ detail.title }}</h2>
          <p class="note-content">{{ detail.content }}</p>
          <div class="topic-row">
            <span class="topic-tag">#{{ detail.channel }}</span>
            <span v-for="t in detail.topics" :key="t" class="topic-tag">#{{ t }}</span>
          </div>
          <div class="meta-line">
            <span>浏览 {{ detail.viewCount }}</span>
            <span>热度 {{ formatHotScore(detail.hotScore) }}</span>
            <button class="report-link" @click="reportVisible = true">举报</button>
          </div>

          <div class="divider-line" />
          <div class="comments-title">共 {{ comments.length }} 条评论</div>
          <div v-if="comments.length === 0" class="empty-comment">暂无评论，来发表第一条友善互动吧～</div>
          <div v-for="c in comments" :key="c.id" class="comment-item">
            <img :src="c.userAvatar" class="c-avatar" alt="u" />
            <div class="c-body">
              <div class="c-nick-row">
                <span class="c-nick">{{ c.userNickname }}</span>
                <span v-if="isNoteAuthor(c.userId)" class="author-badge">作者</span>
              </div>
              <div class="c-text">{{ c.content }}</div>
              <div class="c-foot">
                <span class="c-time">{{ formatRelativeTime(c.createdAt) }}</span>
                <button class="reply-btn" @click="replyTo(c)">回复</button>
              </div>
              <div v-for="r in c.replies" :key="r.id" class="reply-item">
                <div class="reply-line">
                  <b>{{ r.userNickname }}</b>
                  <span v-if="isNoteAuthor(r.userId)" class="author-badge">作者</span>
                  <span v-if="r.replyToNickname"> 回复 {{ r.replyToNickname }}</span>：{{ r.content }}
                </div>
                <div class="r-time">{{ formatRelativeTime(r.createdAt) }}</div>
              </div>
            </div>
          </div>
        </div>

        <div class="footer-bar">
          <div class="interact-btns">
            <button class="icon-action" :class="{ active: liked }" @click="handleLike">
              <span>{{ liked ? '❤️' : '🤍' }}</span>
              <span>{{ likeCount }}</span>
            </button>
            <button class="icon-action" :class="{ star: favorited }" @click="handleFavorite">
              <span>{{ favorited ? '⭐' : '☆' }}</span>
              <span>{{ favCount }}</span>
            </button>
          </div>
          <div class="comment-input-row">
            <input
              v-model="commentText"
              class="comment-input"
              :placeholder="replyPlaceholder"
              @keyup.enter="submitComment"
            />
            <button class="send-btn" @click="submitComment">发送</button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="reportVisible" title="举报违规笔记" width="420px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="举报类型">
          <el-select v-model="reportCategory" style="width: 100%">
            <el-option label="虚假宣传 / 广告引流" value="广告引流" />
            <el-option label="违禁敏感内容" value="违禁内容" />
            <el-option label="抄袭侵权" value="抄袭侵权" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportDetail" type="textarea" rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="folderDialogVisible" title="选择收藏夹" width="420px" append-to-body>
      <div class="folder-list">
        <div
          v-for="f in favoriteFolders"
          :key="f.id"
          class="folder-option"
          :class="{ selected: selectedFolderId === f.id }"
          @click="selectedFolderId = f.id"
        >
          <div>
            <div class="folder-name">{{ f.name }}</div>
            <div class="folder-meta">{{ f.publicFolder ? '公开收藏夹' : '私密收藏夹' }} · {{ f.itemCount ?? 0 }} 篇</div>
          </div>
          <span v-if="selectedFolderId === f.id" class="folder-check">✓</span>
        </div>
      </div>
      <div class="new-folder-row">
        <el-input v-model="newFolderName" size="small" placeholder="新建收藏夹名称（如：旅行灵感）" @keyup.enter="createFavoriteFolder" />
        <el-button size="small" @click="createFavoriteFolder">新建</el-button>
      </div>
      <template #footer>
        <el-button @click="folderDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmFavoriteToFolder">收藏到选中夹</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const props = defineProps<{ noteId: number | null }>()
const emit = defineEmits(['closed', 'updated'])
const router = useRouter()
const auth = useAuthStore()

function goDmAuthor() {
  if (!detail.value) return
  visible.value = false
  router.push({ path: '/messages', query: { peerId: detail.value.authorId } })
}

const visible = ref(false)
const detail = ref<any>(null)
const activeIdx = ref(0)
const videoError = ref(false)
const videoUrl = computed(() => {
  const urls: string[] = detail.value?.imageUrls || []
  return urls.find((u) => /\.(mp4|webm|mov)(\?|$)/i.test(u)) || ''
})
const galleryImages = computed(() => {
  const urls: string[] = (detail.value?.imageUrls || []).filter((u: string) => !/\.(mp4|webm|mov)(\?|$)/i.test(u))
  if (urls.length > 0) return urls
  return detail.value?.coverUrl ? [detail.value.coverUrl] : []
})
function prevImg() {
  const len = galleryImages.value.length
  activeIdx.value = (activeIdx.value - 1 + len) % len
}
function nextImg() {
  const len = galleryImages.value.length
  activeIdx.value = (activeIdx.value + 1) % len
}
const comments = ref<any[]>([])
const liked = ref(false)
const favorited = ref(false)
const following = ref(false)
const likeCount = ref(0)
const favCount = ref(0)
const commentText = ref('')
const replyParentId = ref<number>(0)
const replyToUserId = ref<number | null>(null)
const replyPlaceholder = ref('说点什么...')
const reportVisible = ref(false)
const reportCategory = ref('广告引流')
const reportDetail = ref('')
const folderDialogVisible = ref(false)
const favoriteFolders = ref<any[]>([])
const selectedFolderId = ref<number | null>(null)
const newFolderName = ref('')

function formatHotScore(score: number | string | null | undefined): string {
  const num = Number(score)
  if (!Number.isFinite(num) || num <= 0) return '0'
  if (num >= 10000) return `${(num / 10000).toFixed(1)}万`
  return String(Math.round(num))
}

function isNoteAuthor(userId: number | string | null | undefined): boolean {
  if (!detail.value || userId == null) return false
  return Number(userId) === Number(detail.value.authorId)
}

function formatRelativeTime(input: string | number[] | null | undefined): string {
  if (!input) return ''
  let date: Date
  if (Array.isArray(input)) {
    const [y, m, d, hh = 0, mm = 0, ss = 0] = input
    date = new Date(y, (m || 1) - 1, d || 1, hh, mm, ss)
  } else {
    const normalized = input.includes('T') ? input : input.replace(' ', 'T')
    date = new Date(normalized)
  }
  if (Number.isNaN(date.getTime())) return ''

  const diffSec = Math.floor((Date.now() - date.getTime()) / 1000)
  if (diffSec < 60) return '刚刚'
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}分钟前`
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}小时前`
  if (diffSec < 86400 * 2) return '昨天'
  if (diffSec < 86400 * 7) return `${Math.floor(diffSec / 86400)}天前`

  const now = new Date()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  if (date.getFullYear() === now.getFullYear()) {
    return `${month}-${day}`
  }
  return `${date.getFullYear()}-${month}-${day}`
}

watch(() => props.noteId, async (id) => {
  if (!id) return
  visible.value = true
  videoError.value = false
  try {
    const d: any = await http.get(`/notes/${id}`)
    detail.value = d
    activeIdx.value = 0
    likeCount.value = d.likeCount
    favCount.value = d.favoriteCount
    comments.value = (await http.get(`/notes/${id}/comments`)) as any[]
  } catch {
    visible.value = false
  }
})

async function handleLike() {
  if (!detail.value) return
  const res: any = await http.post(`/notes/${detail.value.id}/like`)
  liked.value = res.liked
  likeCount.value = res.likeCount
  emit('updated')
}

async function handleFavorite() {
  if (!detail.value) return
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后收藏')
    router.push('/login')
    return
  }
  if (favorited.value) {
    const res: any = await http.post(`/notes/${detail.value.id}/favorite`)
    favorited.value = res.favorited
    favCount.value = res.favoriteCount
    emit('updated')
    return
  }
  favoriteFolders.value = (await http.get('/favorites/folders')) as any[]
  selectedFolderId.value = favoriteFolders.value[0]?.id ?? null
  folderDialogVisible.value = true
}

async function createFavoriteFolder() {
  const name = newFolderName.value.trim()
  if (!name) return
  const created: any = await http.post('/favorites/folders', { name, isPublic: true })
  favoriteFolders.value.push(created)
  selectedFolderId.value = created.id
  newFolderName.value = ''
  ElMessage.success(`已创建收藏夹「${created.name}」`)
}

async function confirmFavoriteToFolder() {
  if (!detail.value) return
  const res: any = await http.post(`/notes/${detail.value.id}/favorite`, null, {
    params: selectedFolderId.value ? { folderId: selectedFolderId.value } : undefined
  })
  favorited.value = res.favorited
  favCount.value = res.favoriteCount
  folderDialogVisible.value = false
  ElMessage.success('已收藏至所选收藏夹')
  emit('updated')
}

async function handleFollow() {
  if (!detail.value) return
  const res: any = await http.post(`/users/${detail.value.authorId}/follow`)
  following.value = res.following
  ElMessage.success(res.following ? '已关注作者' : '已取消关注')
}

function replyTo(c: any) {
  replyParentId.value = c.id
  replyToUserId.value = c.userId
  replyPlaceholder.value = `回复 ${c.userNickname}：`
}

async function submitComment() {
  if (!detail.value || !commentText.value.trim()) return
  await http.post(`/notes/${detail.value.id}/comments`, {
    content: commentText.value.trim(),
    parentId: replyParentId.value,
    replyToUserId: replyToUserId.value
  })
  commentText.value = ''
  replyParentId.value = 0
  replyToUserId.value = null
  replyPlaceholder.value = '说点什么...'
  comments.value = (await http.get(`/notes/${detail.value.id}/comments`)) as any[]
  ElMessage.success('评论发表成功')
  emit('updated')
}

async function submitReport() {
  if (!detail.value) return
  await http.post(`/notes/${detail.value.id}/report`, {
    category: reportCategory.value,
    detail: reportDetail.value
  })
  reportVisible.value = false
  reportDetail.value = ''
  ElMessage.success('已收到举报，管理员将尽快核实处理')
}
</script>

<style scoped>
.modal-body {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  height: 600px;
  background: var(--xhs-sidebar-bg);
  color: var(--xhs-text);
}

.media-pane {
  position: relative;
  background: #0a0a0b;
  display: flex;
  flex-direction: column;
  justify-content: center;
  overflow: hidden;
  height: 600px;
}

.video-wrap,
.carousel-wrap {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.main-video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
}

.main-img {
  width: 100%;
  flex: 1;
  min-height: 0;
  object-fit: cover;
}

.media-pill {
  position: absolute;
  top: 14px;
  right: 14px;
  background: rgba(0, 0, 0, 0.58);
  color: #fff;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 999px;
}

.media-pill.video-pill {
  left: 14px;
  right: auto;
  pointer-events: none;
}

.video-fallback {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.video-fallback-tip {
  position: absolute;
  bottom: 24px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(0, 0, 0, 0.72);
  color: #fff;
  font-size: 13px;
  padding: 8px 16px;
  border-radius: 999px;
  white-space: nowrap;
}

.nav-arrow {
  position: absolute;
  top: 46%;
  transform: translateY(-50%);
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  font-size: 22px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.nav-arrow:hover { background: rgba(0, 0, 0, 0.78); }
.nav-arrow.prev { left: 12px; }
.nav-arrow.next { right: 12px; }

.dots-bar {
  position: absolute;
  bottom: 72px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 6px;
}
.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.45);
  cursor: pointer;
}
.dot.active { background: var(--xhs-red); width: 16px; border-radius: 999px; }

.thumb-row {
  display: flex;
  gap: 6px;
  padding: 8px;
  background: #141416;
}

.thumb {
  width: 48px;
  height: 48px;
  object-fit: cover;
  border-radius: 8px;
  cursor: pointer;
  opacity: 0.55;
}

.thumb.active {
  opacity: 1;
  border: 2px solid var(--xhs-red);
}

.info-pane {
  display: flex;
  flex-direction: column;
  height: 600px;
  padding: 18px 20px;
  border-left: 1px solid var(--xhs-border);
}

.author-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--xhs-border);
}

.author-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
}

.author-name {
  font-weight: 600;
  font-size: 15px;
  flex: 1;
}

.dm-pill {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text);
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
}

.follow-pill {
  border: none;
  background: var(--xhs-red);
  color: #fff;
  padding: 6px 18px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.follow-pill.following {
  background: var(--xhs-surface);
  color: var(--xhs-muted);
}

.close-x {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 16px;
  cursor: pointer;
  padding: 4px 6px;
}

.scroll-area {
  flex: 1;
  overflow-y: auto;
  padding: 14px 2px;
}

.note-title {
  font-size: 18px;
  font-weight: 700;
  margin-bottom: 10px;
  line-height: 1.4;
}

.note-content {
  font-size: 14px;
  line-height: 1.75;
  white-space: pre-wrap;
  color: var(--xhs-text-secondary);
}

.topic-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.topic-tag {
  color: #5b9bff;
  font-size: 13px;
}

.meta-line {
  display: flex;
  gap: 14px;
  align-items: center;
  margin-top: 12px;
  font-size: 12px;
  color: var(--xhs-muted);
}

.report-link {
  margin-left: auto;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  cursor: pointer;
  font-size: 12px;
}

.divider-line {
  height: 1px;
  background: var(--xhs-border);
  margin: 16px 0;
}

.comments-title {
  font-size: 13px;
  color: var(--xhs-muted);
  margin-bottom: 12px;
}

.empty-comment {
  font-size: 13px;
  color: var(--xhs-muted);
  text-align: center;
  padding: 24px 0;
}

.comment-item {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.c-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
}

.c-body {
  flex: 1;
  font-size: 13px;
}

.c-nick-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.c-nick {
  color: var(--xhs-muted);
  font-size: 12px;
}

.author-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 6px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 600;
  line-height: 1.4;
  background: rgba(255, 36, 66, 0.12);
  color: var(--xhs-red);
}

.c-text {
  margin: 3px 0 4px;
  color: var(--xhs-text);
  line-height: 1.5;
}

.c-foot {
  display: flex;
  align-items: center;
  gap: 12px;
}

.c-time,
.r-time {
  font-size: 11px;
  color: var(--xhs-muted);
}

.r-time {
  margin-top: 3px;
}

.reply-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
  line-height: 1.5;
}

.reply-btn {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 12px;
  cursor: pointer;
  padding: 0;
}

.reply-item {
  background: var(--xhs-surface);
  padding: 6px 10px;
  border-radius: 10px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--xhs-text-secondary);
}

.footer-bar {
  border-top: 1px solid var(--xhs-border);
  padding-top: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.interact-btns {
  display: flex;
  gap: 8px;
}

.icon-action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: var(--xhs-surface);
  color: var(--xhs-text);
  padding: 7px 12px;
  border-radius: 999px;
  font-size: 13px;
  cursor: pointer;
}

.icon-action.active {
  color: var(--xhs-red);
}

.comment-input-row {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--xhs-surface);
  border-radius: 999px;
  padding: 4px 6px 4px 14px;
}

.comment-input {
  flex: 1;
  border: none;
  background: transparent;
  outline: none;
  color: var(--xhs-text);
  font-size: 13px;
}

.send-btn {
  border: none;
  background: var(--xhs-red);
  color: #fff;
  padding: 5px 14px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.mobile-modal-close {
  display: none;
}

.folder-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 240px;
  overflow-y: auto;
  margin-bottom: 12px;
}

.folder-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid var(--xhs-border);
  cursor: pointer;
}

.folder-option.selected {
  border-color: var(--xhs-red);
  background: rgba(255, 36, 66, 0.08);
}

.folder-name {
  font-size: 14px;
  font-weight: 600;
}

.folder-meta {
  font-size: 12px;
  color: var(--xhs-muted);
  margin-top: 2px;
}

.folder-check {
  color: var(--xhs-red);
  font-weight: 700;
}

.new-folder-row {
  display: flex;
  gap: 8px;
}

@media (max-width: 768px) {
  .modal-body {
    display: flex;
    flex-direction: column;
    height: 100dvh;
    width: 100%;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
  }

  .media-pane {
    width: 100%;
    height: auto;
    min-height: 0;
    max-height: 55dvh;
    flex-shrink: 0;
  }

  .video-wrap,
  .carousel-wrap {
    height: auto;
  }

  .mobile-modal-close {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    position: absolute;
    top: calc(12px + env(safe-area-inset-top, 0px));
    left: 12px;
    z-index: 20;
    width: 34px;
    height: 34px;
    border-radius: 50%;
    border: none;
    background: rgba(0, 0, 0, 0.5);
    backdrop-filter: blur(4px);
    color: #fff;
    cursor: pointer;
  }

  .media-pill {
    top: calc(15px + env(safe-area-inset-top, 0px));
    right: 12px;
  }

  .main-img,
  .main-video {
    width: 100%;
    height: auto;
    max-height: 55dvh;
    display: block;
    object-fit: contain;
    background: #0a0a0b;
  }

  .thumb-row {
    display: none;
  }

  .dots-bar {
    bottom: 12px;
  }

  .info-pane {
    height: auto;
    flex: 1;
    border-left: none;
    padding: 12px 16px calc(76px + env(safe-area-inset-bottom, 0px));
  }

  .author-bar {
    padding-bottom: 12px;
    gap: 10px;
  }

  .author-avatar {
    width: 34px;
    height: 34px;
  }

  .author-bar .close-x {
    display: none;
  }

  .scroll-area {
    overflow-y: visible;
    padding: 14px 0 8px;
  }

  .note-title {
    font-size: 17px;
  }

  .footer-bar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 30;
    background: var(--xhs-sidebar-bg);
    padding: 10px 14px calc(10px + env(safe-area-inset-bottom, 0px));
    gap: 8px;
  }

  .interact-btns {
    gap: 6px;
    flex-shrink: 0;
  }

  .icon-action {
    padding: 7px 10px;
    font-size: 12px;
  }

  .comment-input-row {
    min-width: 0;
  }

  .comment-input {
    min-width: 0;
  }

  .send-btn {
    flex-shrink: 0;
  }
}
</style>
