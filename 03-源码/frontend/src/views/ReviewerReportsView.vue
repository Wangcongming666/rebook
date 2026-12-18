<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>🚨 违规举报处置工单</h2>
        <p class="ws-sub">职能边界：核实社区用户提交的违规举报，决定强制下架（TAKEDOWN）或驳回举报</p>
      </div>
      <el-radio-group v-model="statusFilter" size="small" @change="loadReports">
        <el-radio-button value="PENDING">待处置</el-radio-button>
        <el-radio-button value="RESOLVED">已核实下架</el-radio-button>
        <el-radio-button value="DISMISSED">已驳回举报</el-radio-button>
      </el-radio-group>
    </header>

    <el-table :data="reports" border style="width: 100%; border-radius: 12px; overflow: hidden">
      <el-table-column prop="id" label="工单ID" width="80" />
      <el-table-column prop="noteId" label="被举报笔记ID" width="120" />
      <el-table-column prop="category" label="违规类别" width="130">
        <template #default="{ row }">
          <el-tag type="danger" size="small">{{ row.category }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="detail" label="举报说明" min-width="240" />
      <el-table-column prop="handleResult" label="处置结论" min-width="180" />
      <el-table-column label="操作" width="220" v-if="statusFilter === 'PENDING'">
        <template #default="{ row }">
          <el-button type="danger" size="small" round @click="handle(row, 'TAKEDOWN')">核实下架</el-button>
          <el-button size="small" round @click="handle(row, 'DISMISS')">驳回举报</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const statusFilter = ref('PENDING')
const reports = ref<any[]>([])

async function loadReports() {
  const res: any = await http.get('/admin/reports', { params: { status: statusFilter.value, page: 1, size: 50 } })
  reports.value = res.records || []
}

async function handle(row: any, action: 'TAKEDOWN' | 'DISMISS') {
  await http.post(`/admin/reports/${row.id}/handle`, {
    action,
    result: action === 'TAKEDOWN' ? '经审核核实违规，强制下架并通知作者' : '核实未发现违规，驳回举报'
  }, { params: { noteId: row.noteId } })
  ElMessage.success(action === 'TAKEDOWN' ? '已强制下架违规笔记' : '已驳回该举报')
  loadReports()
}

onMounted(loadReports)
</script>

<style scoped>
.workspace-page { max-width: 1120px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 20px; gap: 16px; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
</style>
