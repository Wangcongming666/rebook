<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>⚙️ 用户与 RBAC 角色权限管理（超级管理员专属）</h2>
        <p class="ws-sub">职能边界：任命或撤销内容审核员（USER ↔ REVIEWER）、封禁或解封违规账号</p>
      </div>
      <el-button size="small" round @click="loadUsers">刷新列表</el-button>
    </header>

    <el-table :data="users" border style="width: 100%; border-radius: 12px; overflow: hidden">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="用户" min-width="180">
        <template #default="{ row }">
          <div style="display: flex; align-items: center; gap: 10px">
            <img :src="row.avatarUrl" style="width: 28px; height: 28px; border-radius: 50%" />
            <div>
              <div style="font-weight: 600">{{ row.nickname }}</div>
              <div style="font-size: 12px; color: var(--xhs-muted)">@{{ row.username }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="系统角色" width="150">
        <template #default="{ row }">
          <el-tag :type="row.role === 'SUPER_ADMIN' ? 'danger' : row.role === 'REVIEWER' ? 'warning' : 'info'">
            {{ roleLabel(row.role) }} ({{ row.role }})
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="账号状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '已封禁' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="粉丝 / 关注" width="120">
        <template #default="{ row }">{{ row.followerCount }} / {{ row.followingCount }}</template>
      </el-table-column>
      <el-table-column label="权限治理操作" width="280">
        <template #default="{ row }">
          <template v-if="row.role !== 'SUPER_ADMIN'">
            <el-button v-if="row.role === 'USER'" size="small" type="primary" round @click="updateUser(row, { role: 'REVIEWER' })">
              任命审核员
            </el-button>
            <el-button v-else size="small" round @click="updateUser(row, { role: 'USER' })">
              撤销审核员
            </el-button>
            <el-button
              size="small"
              round
              :type="row.status === 1 ? 'danger' : 'success'"
              @click="updateUser(row, { status: row.status === 1 ? 0 : 1 })"
            >
              {{ row.status === 1 ? '封禁账号' : '解除封禁' }}
            </el-button>
          </template>
          <span v-else style="color: var(--xhs-muted); font-size: 12px">最高权限受保护</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const users = ref<any[]>([])

function roleLabel(r: string) {
  if (r === 'SUPER_ADMIN') return '超级管理员'
  if (r === 'REVIEWER') return '审核员'
  return '用户'
}

async function loadUsers() {
  users.value = (await http.get('/admin/users')) as any[]
}

async function updateUser(row: any, payload: { role?: string; status?: number }) {
  await http.put(`/admin/users/${row.id}`, payload)
  ElMessage.success(`已更新 @${row.username} 的角色/状态`)
  loadUsers()
}

onMounted(loadUsers)
</script>

<style scoped>
.workspace-page { max-width: 1120px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 20px; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
</style>
