<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>🛡️ 内容审核队列</h2>
        <p class="ws-sub">职能边界：专注社区图文初审与创作者驳回申诉复审（仅审核员 / 超管可见）</p>
      </div>
      <div class="ws-stats">
        <div class="stat-pill warn">待审/申诉总计 <b>{{ pendingNotes.length }}</b></div>
        <el-button size="small" round @click="loadQueue">刷新队列</el-button>
      </div>
    </header>

    <el-empty v-if="pendingNotes.length === 0" description="当前审核队列已清空，干得漂亮 ✨" />

    <div v-else class="review-list">
      <div v-for="note in pendingNotes" :key="note.id" class="review-card">
        <img :src="note.coverUrl" class="r-cover" alt="cover" />
        <div class="r-body">
          <div class="r-top">
            <el-tag size="small" :type="note.status === 'APPEALING' ? 'danger' : 'warning'">
              {{ note.status === 'APPEALING' ? '申诉复审 (APPEALING)' : '首次待审 (PENDING_REVIEW)' }}
            </el-tag>
            <el-tag size="small" effect="plain">{{ note.channel }}</el-tag>
            <span class="r-id">笔记 #{{ note.id }} · 作者ID {{ note.authorId }}</span>
          </div>
          <h3 class="r-title">{{ note.title }}</h3>
          <p class="r-content">{{ note.content }}</p>
          <div v-if="note.rejectReason" class="r-reason">
            申诉 / 上次驳回记录：{{ note.rejectReason }}
          </div>
        </div>
        <div class="r-actions">
          <el-button type="success" round @click="decide(note.id, 'APPROVE')">✓ 通过并上架</el-button>
          <el-button type="danger" plain round @click="rejectNote(note.id)">✕ 驳回修改</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'

const pendingNotes = ref<any[]>([])

async function loadQueue() {
  const res: any = await http.get('/admin/reviews/pending', { params: { page: 1, size: 50 } })
  pendingNotes.value = res.records || []
}

async function decide(noteId: number, decision: string, reason = '内容合规，审核通过') {
  await http.post(`/admin/reviews/${noteId}`, { decision, reason })
  ElMessage.success(decision === 'APPROVE' ? '已审核通过并发布，已异步通知作者' : '已驳回并通知作者')
  loadQueue()
}

async function rejectNote(noteId: number) {
  const { value } = await ElMessageBox.prompt('请填写具体的驳回原因（将推送给作者）', '审核驳回', {
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消',
    inputPlaceholder: '如：包含广告引流 / 封面模糊 / 违反社区规范'
  })
  await decide(noteId, 'REJECT', value)
}

onMounted(loadQueue)
</script>

<style scoped>
.workspace-page { max-width: 1120px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 22px; gap: 16px; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
.ws-stats { display: flex; align-items: center; gap: 12px; }
.stat-pill { background: var(--xhs-surface); border: 1px solid var(--xhs-border); padding: 6px 14px; border-radius: 999px; font-size: 13px; }
.stat-pill b { color: var(--xhs-red); margin-left: 4px; }
.review-list { display: flex; flex-direction: column; gap: 16px; }
.review-card {
  display: grid;
  grid-template-columns: 160px 1fr 160px;
  gap: 18px;
  padding: 16px;
  border-radius: 16px;
  background: var(--xhs-surface);
  border: 1px solid var(--xhs-border);
  align-items: center;
}
.r-cover { width: 160px; height: 120px; object-fit: cover; border-radius: 10px; background: #111; }
.r-top { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.r-id { font-size: 12px; color: var(--xhs-muted); margin-left: auto; }
.r-title { font-size: 16px; margin-bottom: 6px; color: var(--xhs-text); }
.r-content { font-size: 13px; color: var(--xhs-text-secondary); line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.r-reason { margin-top: 8px; font-size: 12px; color: #f59e0b; background: rgba(245, 158, 11, 0.1); padding: 6px 10px; border-radius: 8px; }
.r-actions { display: flex; flex-direction: column; gap: 10px; }
</style>
