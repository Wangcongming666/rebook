<template>
  <div class="profile-page" v-if="auth.user">
    <!-- 仿小红书官网居中个人主页头 -->
    <header class="xhs-profile-hero">
      <img :src="auth.user.avatarUrl" class="hero-avatar" alt="avatar" />
      <div class="hero-info">
        <div class="name-row">
          <h1>{{ auth.user.nickname }}</h1>
          <span class="xhs-id">小红书号：10000{{ auth.user.id }} &nbsp;|&nbsp; IP属地：北京</span>
          <el-button size="small" round @click="openEditProfile">编辑资料</el-button>
        </div>
        <p class="hero-bio">{{ auth.user.bio || '还没有填写简介，去记录生活吧 ✨' }}</p>
        <div class="hero-metrics">
          <button class="metric-btn" @click="openRelationDialog('followees')"><b>{{ auth.user.followingCount }}</b> 关注</button>
          <button class="metric-btn" @click="openRelationDialog('followers')"><b>{{ auth.user.followerCount }}</b> 粉丝</button>
          <span><b>{{ totalLikesAndFavs }}</b> 获赞与收藏</span>
        </div>
      </div>
    </header>

    <!-- 居中下划线 Tab -->
    <nav class="profile-tabs">
      <button class="p-tab" :class="{ active: activeTab === 'PUBLISHED' }" @click="activeTab = 'PUBLISHED'">
        <span>笔记 ({{ publishedNotes.length }})</span>
        <i class="p-bar" />
      </button>
      <button class="p-tab" :class="{ active: activeTab === 'MANAGE' }" @click="activeTab = 'MANAGE'">
        <span>草稿与审核管理 ({{ myNotes.length }})</span>
        <i class="p-bar" />
      </button>
      <button class="p-tab" :class="{ active: activeTab === 'FOLDERS' }" @click="openFoldersTab">
        <span>收藏夹 ({{ folders.length }})</span>
        <i class="p-bar" />
      </button>
    </nav>

    <!-- 1. 已发布笔记：小红书同款瀑布流展示（左到右逐列分配，避免少数卡片出现空列） -->
    <div v-if="activeTab === 'PUBLISHED'">
      <el-empty v-if="publishedNotes.length === 0" description="还没有已发布的笔记，快去发布第一篇吧～" />
      <div v-else class="p-masonry" :style="{ gridTemplateColumns: `repeat(${profileColCount}, minmax(0, 1fr))` }">
        <div v-for="(col, colIdx) in profileColumns" :key="colIdx" class="p-masonry-col">
          <article v-for="n in col" :key="n.id" class="p-card" @click="selectedNoteId = n.id">
            <div class="p-cover-wrap">
              <img :src="n.coverUrl" class="p-cover" alt="cover" />
            </div>
            <div class="p-title">{{ n.title }}</div>
            <div class="p-foot">
              <span>{{ n.channel }}</span>
              <span>❤️ {{ n.likeCount }}</span>
            </div>
          </article>
        </div>
      </div>
    </div>

    <!-- 2. 6 状态生命周期管理视图 -->
    <div v-else-if="activeTab === 'MANAGE'">
      <div class="filter-bar">
        <el-radio-group v-model="statusFilter" size="small" @change="loadMyNotes">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="DRAFT">草稿</el-radio-button>
          <el-radio-button value="PENDING_REVIEW">待审核</el-radio-button>
          <el-radio-button value="ESCALATED">待管理员终审</el-radio-button>
          <el-radio-button value="PUBLISHED">已发布</el-radio-button>
          <el-radio-button value="REJECTED">已驳回</el-radio-button>
          <el-radio-button value="APPEALING">申诉中</el-radio-button>
          <el-radio-button value="TAKEDOWN">已下架</el-radio-button>
        </el-radio-group>
      </div>

      <el-table :data="myNotes" border style="width: 100%; border-radius: 12px; overflow: hidden">
        <el-table-column prop="title" label="笔记标题" min-width="220" />
        <el-table-column prop="channel" label="频道" width="90" />
        <el-table-column label="当前状态" width="150">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="审核 / 驳回意见" min-width="180" />
        <el-table-column label="操作" width="250">
          <template #default="{ row }">
            <el-button size="small" link @click="editNote(row.id)">编辑</el-button>
            <el-button v-if="row.status === 'DRAFT'" size="small" type="primary" round @click="submitDraft(row.id)">提审</el-button>
            <el-button v-if="row.status === 'REJECTED' || row.status === 'TAKEDOWN'" size="small" type="warning" round @click="appeal(row.id)">申诉</el-button>
            <el-button size="small" type="danger" link @click="removeNote(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 3. 自定义收藏夹管理 -->
    <div v-else>
      <div class="folder-create-bar">
        <el-input v-model="newFolderName" placeholder="新建收藏夹名称（如：探店清单、学习干货）" style="max-width: 320px" @keyup.enter="createFolder" />
        <el-button type="danger" round @click="createFolder">新建收藏夹</el-button>
      </div>
      <div class="folder-grid">
        <div v-for="f in folders" :key="f.id" class="folder-card">
          <div class="folder-card-title">📁 {{ f.name }}</div>
          <div class="folder-card-meta">
            <span>{{ f.publicFolder ? '公开' : '私密' }}</span>
            <span>{{ f.itemCount ?? 0 }} 篇收藏</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑个人资料弹窗 -->
    <el-dialog v-model="editProfileVisible" title="编辑个人资料" width="440px">
      <el-form label-position="top">
        <el-form-item label="昵称">
          <el-input v-model="profileForm.nickname" maxlength="30" show-word-limit />
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="profileForm.bio" type="textarea" :rows="3" maxlength="160" show-word-limit />
        </el-form-item>
        <el-form-item label="头像链接">
          <el-input v-model="profileForm.avatarUrl" placeholder="输入头像图片 URL" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editProfileVisible = false">取消</el-button>
        <el-button type="danger" @click="saveProfile">保存资料</el-button>
      </template>
    </el-dialog>

    <!-- 关注 / 粉丝列表弹窗 -->
    <el-dialog v-model="relationVisible" :title="relationMode === 'followees' ? '我的关注' : '我的粉丝'" width="460px">
      <el-empty v-if="relationUsers.length === 0" :description="relationMode === 'followees' ? '还没有关注任何人' : '还没有粉丝'" />
      <div v-else class="relation-list">
        <div v-for="u in relationUsers" :key="u.id" class="relation-row">
          <img :src="u.avatarUrl" class="rel-avatar" alt="avatar" />
          <div class="rel-info">
            <div class="rel-nick">{{ u.nickname }}</div>
            <div class="rel-bio">{{ u.bio || '@' + u.username }}</div>
          </div>
          <el-button size="small" round @click="toggleFollowUser(u.id)">切换关注</el-button>
        </div>
      </div>
    </el-dialog>

    <NoteDetailModal :note-id="selectedNoteId" @closed="selectedNoteId = null" @updated="loadMyNotes" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import NoteDetailModal from '../components/NoteDetailModal.vue'

const router = useRouter()
const auth = useAuthStore()
const myNotes = ref<any[]>([])
const statusFilter = ref('')
const activeTab = ref<'PUBLISHED' | 'MANAGE' | 'FOLDERS'>('PUBLISHED')
const selectedNoteId = ref<number | null>(null)
const folders = ref<any[]>([])
const newFolderName = ref('')
const editProfileVisible = ref(false)
const profileForm = reactive({ nickname: '', bio: '', avatarUrl: '' })
const relationVisible = ref(false)
const relationMode = ref<'followees' | 'followers'>('followees')
const relationUsers = ref<any[]>([])

const publishedNotes = computed(() => myNotes.value.filter((n) => n.status === 'PUBLISHED'))

function resolveProfileCols(width: number): number {
  if (width >= 1000) return 4
  if (width >= 720) return 3
  return 2
}

const profileColCount = ref(resolveProfileCols(typeof window !== 'undefined' ? window.innerWidth : 1200))
function handleProfileResize() {
  profileColCount.value = resolveProfileCols(window.innerWidth)
}

const profileColumns = computed(() => {
  const cols: any[][] = Array.from({ length: profileColCount.value }, () => [])
  publishedNotes.value.forEach((n, idx) => {
    cols[idx % profileColCount.value].push(n)
  })
  return cols
})
const totalLikesAndFavs = computed(() =>
  myNotes.value.reduce((acc, n) => acc + (n.likeCount || 0) + (n.favoriteCount || 0), 0)
)

function statusColor(s: string) {
  if (s === 'PUBLISHED') return 'success'
  if (s === 'REJECTED' || s === 'TAKEDOWN') return 'danger'
  if (s === 'PENDING_REVIEW' || s === 'APPEALING' || s === 'ESCALATED') return 'warning'
  return 'info'
}

function statusLabel(s: string) {
  const map: Record<string, string> = {
    DRAFT: '草稿',
    PENDING_REVIEW: '待审核',
    ESCALATED: '待管理员终审',
    PUBLISHED: '已发布',
    REJECTED: '已驳回',
    APPEALING: '申诉中',
    TAKEDOWN: '已下架'
  }
  return map[s] || s
}

async function loadMyNotes() {
  const res: any = await http.get('/notes/mine', { params: { status: statusFilter.value || undefined, page: 1, size: 50 } })
  myNotes.value = res.records || []
}

async function submitDraft(id: number) {
  await http.post(`/notes/${id}/submit`)
  ElMessage.success('已提交审核队列')
  loadMyNotes()
}

async function appeal(id: number) {
  const { value } = await ElMessageBox.prompt('请输入申诉说明（将进入 APPEALING 复审队列）', '发起申诉', {
    confirmButtonText: '提交申诉',
    cancelButtonText: '取消'
  })
  await http.post(`/notes/${id}/appeal`, { reason: value })
  ElMessage.success('申诉已提交，等待审核员复审')
  loadMyNotes()
}

async function removeNote(id: number) {
  await http.delete(`/notes/${id}`)
  ElMessage.success('已删除笔记')
  loadMyNotes()
}

function editNote(id: number) {
  router.push({ path: '/publish', query: { editId: String(id) } })
}

function openEditProfile() {
  if (!auth.user) return
  profileForm.nickname = auth.user.nickname || ''
  profileForm.bio = auth.user.bio || ''
  profileForm.avatarUrl = auth.user.avatarUrl || ''
  editProfileVisible.value = true
}

async function saveProfile() {
  const updated: any = await http.put('/users/me', {
    nickname: profileForm.nickname.trim(),
    bio: profileForm.bio.trim(),
    avatarUrl: profileForm.avatarUrl.trim()
  })
  if (auth.user) {
    auth.user = { ...auth.user, ...updated }
    localStorage.setItem('rednote_user', JSON.stringify(auth.user))
  }
  editProfileVisible.value = false
  ElMessage.success('个人资料已更新')
}

async function openRelationDialog(mode: 'followees' | 'followers') {
  if (!auth.user) return
  relationMode.value = mode
  relationVisible.value = true
  relationUsers.value = (await http.get(`/users/${auth.user.id}/${mode}`, { params: { page: 1, size: 50 } })) as any[]
}

async function toggleFollowUser(targetId: number) {
  await http.post(`/users/${targetId}/follow`)
  ElMessage.success('关注状态已更新')
  const profile: any = await http.get('/users/me')
  if (auth.user && profile) {
    auth.user = { ...auth.user, followerCount: profile.followerCount, followingCount: profile.followingCount }
    localStorage.setItem('rednote_user', JSON.stringify(auth.user))
  }
  if (auth.user) {
    relationUsers.value = (await http.get(`/users/${auth.user.id}/${relationMode.value}`, { params: { page: 1, size: 50 } })) as any[]
  }
}

async function loadFolders() {
  folders.value = (await http.get('/favorites/folders')) as any[]
}

async function openFoldersTab() {
  activeTab.value = 'FOLDERS'
  await loadFolders()
}

async function createFolder() {
  const name = newFolderName.value.trim()
  if (!name) return
  await http.post('/favorites/folders', { name, isPublic: true })
  newFolderName.value = ''
  ElMessage.success('收藏夹创建成功')
  await loadFolders()
}

onMounted(() => {
  window.addEventListener('resize', handleProfileResize)
  loadMyNotes()
  loadFolders()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleProfileResize)
})
</script>

<style scoped>
.profile-page { max-width: 1100px; margin: 0 auto; }
.xhs-profile-hero {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32px;
  padding: 28px 0 32px;
}
.hero-avatar {
  width: 108px;
  height: 108px;
  border-radius: 50%;
  background: var(--xhs-surface);
  border: 2px solid var(--xhs-border);
}
.hero-info { max-width: 520px; }
.name-row { display: flex; align-items: baseline; gap: 12px; }
.name-row h1 { font-size: 24px; font-weight: 700; color: var(--xhs-text); }
.xhs-id { font-size: 12px; color: var(--xhs-muted); }
.hero-bio { font-size: 14px; color: var(--xhs-text-secondary); margin: 10px 0 14px; line-height: 1.6; }
.hero-metrics { display: flex; gap: 24px; font-size: 14px; color: var(--xhs-muted); align-items: center; }
.hero-metrics b { color: var(--xhs-text); margin-right: 4px; font-size: 15px; }
.metric-btn { border: none; background: transparent; color: var(--xhs-muted); font-size: 14px; cursor: pointer; padding: 0; }
.metric-btn:hover { color: var(--xhs-red); }
.folder-create-bar { display: flex; gap: 10px; margin-bottom: 16px; }
.folder-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.folder-card { background: var(--xhs-surface); border: 1px solid var(--xhs-border); border-radius: 14px; padding: 16px; }
.folder-card-title { font-size: 15px; font-weight: 600; color: var(--xhs-text); margin-bottom: 8px; }
.folder-card-meta { display: flex; justify-content: space-between; font-size: 12px; color: var(--xhs-muted); }
.relation-list { display: flex; flex-direction: column; gap: 12px; max-height: 360px; overflow-y: auto; }
.relation-row { display: flex; align-items: center; gap: 12px; padding: 8px 4px; border-bottom: 1px solid var(--xhs-border); }
.rel-avatar { width: 38px; height: 38px; border-radius: 50%; object-fit: cover; }
.rel-info { flex: 1; min-width: 0; }
.rel-nick { font-size: 14px; font-weight: 600; }
.rel-bio { font-size: 12px; color: var(--xhs-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.profile-tabs {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding-bottom: 16px;
  margin-bottom: 22px;
}
.p-tab {
  position: relative;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 15px;
  font-weight: 500;
  padding: 8px 18px;
  border-radius: 999px;
  cursor: pointer;
}
.p-tab.active { background: var(--xhs-surface); color: var(--xhs-text); font-weight: 700; }
.p-bar { display: none; }

.p-masonry { display: grid; gap: 20px; align-items: start; }
.p-masonry-col { display: flex; flex-direction: column; gap: 20px; min-width: 0; }
.p-card { cursor: pointer; }
.p-cover-wrap { border-radius: 14px; overflow: hidden; background: var(--xhs-surface); border: 1px solid var(--xhs-card-rim); }
.p-cover { width: 100%; display: block; object-fit: cover; max-height: 300px; }
.p-title { font-size: 14px; font-weight: 500; margin: 8px 2px 6px; color: var(--xhs-text); line-height: 1.4; }
.p-foot { display: flex; justify-content: space-between; font-size: 12px; color: var(--xhs-muted); padding: 0 2px; }
.filter-bar { margin-bottom: 14px; overflow-x: auto; scrollbar-width: none; }
.filter-bar::-webkit-scrollbar { display: none; }

@media (max-width: 768px) {
  .xhs-profile-hero {
    justify-content: flex-start;
    gap: 14px;
    padding: 14px 6px 18px;
  }
  .hero-avatar {
    width: 68px;
    height: 68px;
    flex-shrink: 0;
  }
  .name-row {
    flex-direction: column;
    gap: 4px;
  }
  .name-row h1 {
    font-size: 19px;
  }
  .hero-bio {
    font-size: 13px;
    margin: 6px 0 10px;
  }
  .hero-metrics {
    gap: 16px;
    font-size: 13px;
  }
  .profile-tabs {
    padding-bottom: 10px;
    margin-bottom: 12px;
  }
  .p-tab {
    font-size: 14px;
    padding: 6px 14px;
  }
  .p-masonry {
    gap: 8px;
  }
  .p-masonry-col {
    gap: 12px;
  }
  .p-cover-wrap {
    border-radius: 10px;
  }
  .p-title {
    font-size: 13px;
  }
}
</style>
