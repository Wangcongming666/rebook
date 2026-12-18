<template>
  <div class="admin-portal">
    <div class="admin-card">
      <div class="admin-badge">SUPER ADMIN CONSOLE · 最高权限隔离入口</div>
      <h1>👑 红书社区 · 超级管理员控制台</h1>
      <p class="admin-desc">
        仅限平台 <b>SUPER_ADMIN</b> 角色访问 · 支持全站 RBAC 角色任命、违规账号封禁与运营大盘治理
      </p>

      <el-form label-position="top" style="margin-top: 24px">
        <el-form-item label="管理员账号">
          <el-input v-model="form.username" placeholder="请输入超级管理员账号" />
        </el-form-item>
        <el-form-item label="高安全口令">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入管理员密码" @keyup.enter="doLogin" />
        </el-form-item>
        <el-button type="danger" round style="width: 100%; height: 44px; font-size: 15px; font-weight: 700" @click="doLogin">
          验证并进入总控台
        </el-button>
      </el-form>

      <div class="demo-row">
        <span>答辩演示超管账号：</span>
        <el-button size="small" round @click="fillDemo">填充 admin / RedNote@123</el-button>
      </div>

      <div class="admin-footer">
        <router-link to="/login">← 社区用户登录</router-link>
        <router-link to="/ops/login">内容审核运营登录 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const form = reactive({ username: 'admin', password: 'RedNote@123' })

function fillDemo() {
  form.username = 'admin'
  form.password = 'RedNote@123'
}

async function doLogin() {
  const res: any = await http.post('/auth/login', { ...form, portal: 'ADMIN' })
  auth.setAuth(res)
  ElMessage.success('超级管理员安全验证通过')
  router.push('/admin/dashboard')
}
</script>

<style scoped>
.admin-portal {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 50% 0%, #3a1019 0%, #121215 55%, #09090b 100%);
  padding: 24px;
}
.admin-card {
  width: 460px;
  max-width: 100%;
  padding: 38px 36px 28px;
  border-radius: 22px;
  background: #17171b;
  border: 1px solid rgba(255, 36, 66, 0.35);
  box-shadow: 0 24px 64px rgba(0, 0, 0, 0.65);
  color: #f4f4f5;
}
.admin-badge {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #ff4d67;
  background: rgba(255, 36, 66, 0.14);
  padding: 4px 10px;
  border-radius: 999px;
  margin-bottom: 14px;
}
.admin-card h1 { font-size: 21px; font-weight: 800; }
.admin-desc { font-size: 12px; color: #a1a1aa; margin-top: 8px; line-height: 1.6; }
.demo-row {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #8e8e93;
}
.admin-footer {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}
.admin-footer a { color: #a1a1aa; text-decoration: none; }
.admin-footer a:hover { color: #ff4d67; }
</style>
