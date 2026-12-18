<template>
  <div class="user-login-wrap">
    <el-card class="login-card" shadow="hover">
      <div class="logo-line">
        <span class="badge">小红书</span>
        <span>红书社区 RedNote</span>
      </div>
      <p class="tagline">标记我的生活 · 社区用户登录与注册</p>

      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="用户登录" name="login">
          <el-form label-position="top">
            <el-form-item label="用户名">
              <el-input v-model="loginForm.username" placeholder="输入社区用户名" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="loginForm.password" type="password" show-password placeholder="输入密码" @keyup.enter="doLogin" />
            </el-form-item>
            <el-button type="danger" round style="width: 100%; height: 40px" @click="doLogin">登录社区</el-button>
          </el-form>

          <div class="quick-demo">
            <span class="demo-title">演示社区账号：</span>
            <el-button size="small" round @click="fillDemo">填充 user / RedNote@123</el-button>
          </div>
        </el-tab-pane>

        <el-tab-pane label="新用户注册" name="register">
          <el-form label-position="top">
            <el-form-item label="用户名">
              <el-input v-model="regForm.username" placeholder="3~24 位字母或数字" />
            </el-form-item>
            <el-form-item label="社区昵称">
              <el-input v-model="regForm.nickname" placeholder="展示在笔记上的昵称" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="regForm.password" type="password" show-password placeholder="至少 6 位" />
            </el-form-item>
            <el-button type="danger" round style="width: 100%; height: 40px" @click="doRegister">注册并加入社区</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="portal-links">
        <span>内部工作台入口：</span>
        <router-link to="/ops/login">内容审核 / 运营中心 →</router-link>
        <span class="sep">|</span>
        <router-link to="/admin/login">超级管理员控制台 →</router-link>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const tab = ref('login')
const loginForm = reactive({ username: 'user', password: 'RedNote@123' })
const regForm = reactive({ username: '', nickname: '', password: '' })

function fillDemo() {
  loginForm.username = 'user'
  loginForm.password = 'RedNote@123'
}

async function doLogin() {
  const res: any = await http.post('/auth/login', { ...loginForm, portal: 'USER' })
  auth.setAuth(res)
  auth.refreshUnread()
  ElMessage.success(`欢迎回来，${res.user.nickname}`)
  router.push('/')
}

async function doRegister() {
  const res: any = await http.post('/auth/register', regForm)
  auth.setAuth(res)
  ElMessage.success('注册成功，欢迎来到红书社区！')
  router.push('/')
}
</script>

<style scoped>
.user-login-wrap { display: flex; justify-content: center; padding-top: 44px; }
.login-card { width: min(430px, 100%); border-radius: 20px; }
@media (max-width: 768px) {
  .user-login-wrap { padding: 16px 4px 24px; }
  .quick-demo { flex-wrap: wrap; gap: 8px; }
}
.logo-line { display: flex; align-items: center; justify-content: center; gap: 10px; font-size: 19px; font-weight: 700; }
.badge { background: var(--xhs-red); color: #fff; padding: 4px 12px; border-radius: 999px; font-size: 15px; }
.tagline { text-align: center; font-size: 12px; color: var(--xhs-muted); margin: 8px 0 18px; }
.quick-demo { margin-top: 16px; display: flex; align-items: center; justify-content: space-between; font-size: 12px; color: var(--xhs-muted); }
.portal-links {
  margin-top: 20px;
  padding-top: 14px;
  border-top: 1px dashed var(--xhs-border);
  font-size: 12px;
  color: var(--xhs-muted);
  text-align: center;
}
.portal-links a { color: var(--xhs-text-secondary); text-decoration: none; }
.portal-links a:hover { color: var(--xhs-red); }
.sep { margin: 0 6px; opacity: 0.4; }
</style>
