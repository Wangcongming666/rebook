<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>{{ auth.isSuperAdmin ? '👑 违规举报终审工单' : '🚨 违规举报处置工单' }}</h2>
        <p class="ws-sub">
          {{
            auth.isSuperAdmin
              ? '优先裁决审核员存疑上报的违规举报，也可巡检普通待处置工单'
              : '核实社区用户提交的违规举报；可核实下架、驳回举报，无法确定时可上报管理员终审'
          }}
        </p>
      </div>
      <el-radio-group v-model="statusFilter" size="small" @change="loadReports">
        <template v-if="auth.isSuperAdmin">
          <el-radio-button value="ESCALATED">待管理员终审</el-radio-button>
          <el-radio-button value="PENDING">审核员待处置</el-radio-button>
          <el-radio-button value="RESOLVED">已核实下架</el-radio-button>
          <el-radio-button value="DISMISSED">已驳回举报</el-radio-button>
        </template>
        <template v-else>
          <el-radio-button value="PENDING">待处置</el-radio-button>
          <el-radio-button value="ESCALATED">已上报管理员</el-radio-button>
          <el-radio-button value="RESOLVED">已核实下架</el-radio-button>
          <el-radio-button value="DISMISSED">已驳回举报</el-radio-button>
        </template>
      </el-radio-group>
    </header>

    <el-table :data="reports" border style="width: 100%; border-radius: 12px; overflow: hidden">
      <el-table-column prop="id" label="工单ID" width="80" />
      <el-table-column prop="noteId" label="被举报笔记ID" width="120" />
      <el-table-column prop="category" label="违规类别" width="120">
        <template #default="{ row }">
          <el-tag type="danger" size="small">{{ row.category }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="detail" label="举报说明" min-width="220" />
      <el-table-column prop="handleResult" label="处置 / 上报说明" min-width="200">
        <template #default="{ row }">
          <span v-if="row.handleResult" :class="{ 'escalated-text': row.status === 'ESCALATED' }">
            {{ row.handleResult }}
          </span>
          <span v-else class="muted-cell">-</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showActionColumn" label="操作" :width="auth.isSuperAdmin ? 210 : 290">
        <template #default="{ row }">
          <div class="action-row">
            <el-button type="danger" size="small" round @click="handle(row, 'TAKEDOWN')">
              {{ auth.isSuperAdmin ? '终审核实下架' : '核实下架' }}
            </el-button>
            <el-button size="small" round @click="handle(row, 'DISMISS')">
              {{ auth.isSuperAdmin ? '终审驳回' : '驳回举报' }}
            </el-button>
            <el-button
              v-if="!auth.isSuperAdmin"
              type="warning"
              plain
              size="small"
              round
              @click="escalateReport(row)"
            >
              上报管理员
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const statusFilter = ref(auth.isSuperAdmin ? 'ESCALATED' : 'PENDING')
const reports = ref<any[]>([])

const showActionColumn = computed(() => {
  if (auth.isSuperAdmin) {
    return statusFilter.value === 'ESCALATED' || statusFilter.value === 'PENDING'
  }
  return statusFilter.value === 'PENDING'
})

async function loadReports() {
  const res: any = await http.get('/admin/reports', {
    params: { status: statusFilter.value, page: 1, size: 50 }
  })
  reports.value = res.records || []
}

async function handle(row: any, action: 'TAKEDOWN' | 'DISMISS') {
  await http.post(
    `/admin/reports/${row.id}/handle`,
    {
      action,
      result:
        action === 'TAKEDOWN'
          ? '经审核核实违规，强制下架并通知作者'
          : '核实未发现违规，驳回举报'
    },
    { params: { noteId: row.noteId } }
  )
  ElMessage.success(action === 'TAKEDOWN' ? '已强制下架违规笔记' : '已驳回该举报')
  loadReports()
}

async function escalateReport(row: any) {
  const { value } = await ElMessageBox.prompt(
    '请填写存疑说明，提交后将移交超级管理员终审处置',
    '上报管理员终审',
    {
      confirmButtonText: '确认上报',
      cancelButtonText: '取消',
      inputPlaceholder: '如：涉及版权或事实争议无法核实，请管理员终审',
      inputValidator: (val) => (val && val.trim().length > 0 ? true : '请填写上报原因')
    }
  )
  await http.post(
    `/admin/reports/${row.id}/handle`,
    { action: 'ESCALATE', result: value.trim() },
    { params: { noteId: row.noteId } }
  )
  ElMessage.success('举报工单已上报至超级管理员')
  loadReports()
}

onMounted(loadReports)
</script>

<style scoped>
.workspace-page { max-width: 1160px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 20px; gap: 16px; flex-wrap: wrap; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
.action-row { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.action-row :deep(.el-button + .el-button) { margin-left: 0; }
.escalated-text { color: #ff2442; font-weight: 500; }
.muted-cell { color: var(--xhs-muted); }
</style>
