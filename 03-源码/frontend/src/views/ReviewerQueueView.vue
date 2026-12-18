<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>{{ auth.isSuperAdmin ? '👑 管理员终审队列' : '🛡️ 内容审核队列' }}</h2>
        <p class="ws-sub">
          {{
            auth.isSuperAdmin
              ? '接收审核员无法确定的存疑笔记上报，作出最终通过或驳回裁决（也可切换查看普通初审队列）'
              : '负责社区笔记初审与申诉复审；若内容存疑无法确定，可点击「上报管理员」提交终审'
          }}
        </p>
      </div>
      <div class="ws-stats">
        <el-radio-group v-if="auth.isSuperAdmin" v-model="scope" size="small" @change="loadQueue">
          <el-radio-button value="ESCALATED">审核员上报（待终审）</el-radio-button>
          <el-radio-button value="PRIMARY">初审 / 申诉</el-radio-button>
          <el-radio-button value="ALL">全部待处理</el-radio-button>
        </el-radio-group>
        <div class="stat-pill warn">
          {{ auth.isSuperAdmin && scope === 'ESCALATED' ? '待终审' : '待审核' }}
          <b>{{ pendingNotes.length }}</b>
        </div>
        <el-button size="small" round @click="loadQueue">刷新</el-button>
      </div>
    </header>

    <el-empty
      v-if="pendingNotes.length === 0"
      :description="
        auth.isSuperAdmin && scope === 'ESCALATED'
          ? '当前暂无审核员上报的疑难笔记 ✨'
          : '当前审核队列已清空，干得漂亮 ✨'
      "
    />

    <div v-else class="review-list">
      <div v-for="note in pendingNotes" :key="note.id" class="review-card">
        <img :src="note.coverUrl" class="r-cover" alt="cover" />
        <div class="r-body">
          <div class="r-top">
            <el-tag
              size="small"
              :type="note.status === 'ESCALATED' ? 'danger' : note.status === 'APPEALING' ? 'danger' : 'warning'"
              :effect="note.status === 'ESCALATED' ? 'dark' : 'light'"
            >
              {{ statusBadgeText(note.status) }}
            </el-tag>
            <el-tag size="small" effect="plain">{{ note.channel }}</el-tag>
            <span class="r-id">笔记 #{{ note.id }} · 作者ID {{ note.authorId }}</span>
          </div>
          <h3 class="r-title">{{ note.title }}</h3>
          <p class="r-content">{{ note.content }}</p>
          <div
            v-if="note.rejectReason"
            class="r-reason"
            :class="{ escalated: note.status === 'ESCALATED' }"
          >
            {{ note.status === 'ESCALATED' ? '审核员上报存疑说明：' : '申诉 / 上次驳回记录：' }}{{ note.rejectReason }}
          </div>
        </div>
        <div class="r-actions">
          <el-button type="success" round @click="decide(note.id, 'APPROVE')">
            {{ auth.isSuperAdmin ? '✓ 终审通过并上架' : '✓ 通过并上架' }}
          </el-button>
          <el-button type="danger" plain round @click="rejectNote(note.id)">
            {{ auth.isSuperAdmin ? '✕ 终审驳回' : '✕ 驳回修改' }}
          </el-button>
          <el-button
            v-if="!auth.isSuperAdmin"
            type="warning"
            plain
            round
            @click="escalateNote(note.id)"
          >
            ⬆ 存疑上报管理员
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const scope = ref<'ESCALATED' | 'PRIMARY' | 'ALL'>(auth.isSuperAdmin ? 'ESCALATED' : 'PRIMARY')
const pendingNotes = ref<any[]>([])

function statusBadgeText(status: string) {
  if (status === 'ESCALATED') return '审核员上报 · 待管理员终审'
  if (status === 'APPEALING') return '申诉复审 (APPEALING)'
  return '首次待审 (PENDING_REVIEW)'
}

async function loadQueue() {
  const res: any = await http.get('/admin/reviews/pending', {
    params: {
      scope: auth.isSuperAdmin ? scope.value : 'PRIMARY',
      page: 1,
      size: 50
    }
  })
  pendingNotes.value = res.records || []
}

async function decide(noteId: number, decision: string, reason = '内容合规，审核通过') {
  await http.post(`/admin/reviews/${noteId}`, { decision, reason })
  if (decision === 'APPROVE') {
    ElMessage.success(auth.isSuperAdmin ? '终审通过并已发布上线，已通知作者' : '已审核通过并发布，已异步通知作者')
  } else if (decision === 'ESCALATE') {
    ElMessage.success('已上报至超级管理员终审队列')
  } else {
    ElMessage.success('已驳回并通知作者')
  }
  loadQueue()
}

async function rejectNote(noteId: number) {
  const { value } = await ElMessageBox.prompt('请填写具体的驳回原因（将推送给作者）', auth.isSuperAdmin ? '管理员终审驳回' : '审核驳回', {
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消',
    inputPlaceholder: '如：包含广告引流 / 封面模糊 / 违反社区规范'
  })
  await decide(noteId, 'REJECT', value)
}

async function escalateNote(noteId: number) {
  const { value } = await ElMessageBox.prompt(
    '请填写存疑说明，提交后将由超级管理员进行最终裁决',
    '上报管理员终审',
    {
      confirmButtonText: '确认上报',
      cancelButtonText: '取消',
      inputPlaceholder: '如：无法判断是否属于商业软广 / 涉及专业领域内容存疑，需管理员复核',
      inputValidator: (val) => (val && val.trim().length > 0 ? true : '请填写上报原因')
    }
  )
  await decide(noteId, 'ESCALATE', value.trim())
}

onMounted(loadQueue)
</script>

<style scoped>
.workspace-page { max-width: 1160px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 22px; gap: 16px; flex-wrap: wrap; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
.ws-stats { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.stat-pill { background: var(--xhs-surface); border: 1px solid var(--xhs-border); padding: 6px 14px; border-radius: 999px; font-size: 13px; }
.stat-pill b { color: var(--xhs-red); margin-left: 4px; }
.review-list { display: flex; flex-direction: column; gap: 16px; }
.review-card {
  display: grid;
  grid-template-columns: 160px 1fr 176px;
  gap: 18px;
  padding: 16px;
  border-radius: 16px;
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-border);
  align-items: center;
}
.r-cover { width: 160px; height: 120px; object-fit: cover; border-radius: 10px; background: #111; }
.r-top { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.r-id { font-size: 12px; color: var(--xhs-muted); margin-left: auto; }
.r-title { font-size: 16px; margin-bottom: 6px; color: var(--xhs-text); }
.r-content { font-size: 13px; color: var(--xhs-text-secondary); line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.r-reason { margin-top: 8px; font-size: 12px; color: #f59e0b; background: rgba(245, 158, 11, 0.1); padding: 6px 10px; border-radius: 8px; }
.r-reason.escalated { color: #ff2442; background: rgba(255, 36, 66, 0.08); font-weight: 500; }
.r-actions { display: flex; flex-direction: column; gap: 10px; }
.r-actions :deep(.el-button + .el-button) { margin-left: 0; }
</style>
