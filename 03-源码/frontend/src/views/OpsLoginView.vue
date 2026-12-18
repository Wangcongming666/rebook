<template>
  <div class="ops-portal">
    <div class="ops-container">
      <div class="ops-left">
        <div class="ops-brand">
          <span class="shield-icon">🛡️</span>
          <div>
            <div class="ops-title">内容风控与审核运营中心</div>
            <div class="ops-en">REDNOTE CONTENT MODERATION &amp; OPS</div>
          </div>
        </div>
        <ul class="ops-rules">
          <li>• 仅限平台授权的 <b>内容审核员（REVIEWER）</b> 登录使用</li>
          <li>• 职责范围：图文笔记初审、驳回申诉复审、社区违规举报下架处置</li>
          <li>• 不开放外部自助注册，审核操作全程留痕至 <code>t_review_record</code></li>
        </ul>
        <div class="ops-back">
          <router-link to="/login">← 返回社区用户登录</router-link>
          <router-link to="/admin/login">超级管理员入口 →</router-link>
        </div>
      </div>

      <div class="ops-right">
        <h3>运营审核专员登录</h3>
        <p class="sub">请使用内部审核工号验证身份</p>
        <el-form label-position="top" style="margin-top: 20px">
          <el-form-item label="审核工号 / 用户名">
            <el-input v-model="form.username" placeholder="请输入审核员账号" />
          </el-form-item>
          <el-form-item label="安全密码">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" @keyup.enter="doLogin" />
          </el-form-item>
          <el-button type="warning" round style="width: 100%; height: 42px; font-weight: 600" @click="doLogin">
            进入审核工作台
          </el-button>
        </el-form>
        <div class="demo-row">
          <span>答辩演示审核账号：</span>
          <el-button size="small" round @click="fillDemo">填充 reviewer / RedNote@123</el-button>
        </div>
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
const form = reactive({ username: 'reviewer', password: 'RedNote@123' })

function fillDemo() {
  form.username = 'reviewer'
  form.password = 'RedNote@123'
}

async function doLogin() {
  const res: any = await http.post('/auth/login', { ...form, portal: 'OPS' })
  auth.setAuth(res)
  ElMessage.success(`身份验证通过，欢迎进入审核工作台（${res.user.nickname}）`)
  router.push('/reviewer/queue')
}
</script>

<style scoped>
.ops-portal {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at top left, #2a2113 0%, #141416 55%, #0d0d0f 100%);
  padding: 24px;
}
.ops-container {
  width: 860px;
  max-width: 100%;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid rgba(245, 158, 11, 0.25);
  background: #1b1b1e;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.55);
}
.ops-left {
  padding: 40px 34px;
  background: linear-gradient(155deg, rgba(245, 158, 11, 0.14), rgba(17, 17, 19, 0.95));
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.ops-brand { display: flex; align-items: center; gap: 14px; }
.shield-icon { font-size: 36px; }
.ops-title { font-size: 20px; font-weight: 800; color: #fde68a; }
.ops-en { font-size: 11px; letter-spacing: 1px; color: #a1a1aa; margin-top: 2px; }
.ops-rules { list-style: none; display: flex; flex-direction: column; gap: 14px; font-size: 13px; color: #d4d4d8; line-height: 1.6; }
.ops-rules code { color: #fbbf24; }
.ops-back { display: flex; justify-content: space-between; font-size: 12px; }
.ops-back a { color: #a1a1aa; text-decoration: none; }
.ops-back a:hover { color: #fbbf24; }
.ops-right { padding: 40px 36px; color: #f4f4f5; }
.ops-right h3 { font-size: 20px; font-weight: 700; }
.sub { font-size: 12px; color: #8e8e93; margin-top: 4px; }
.demo-row { margin-top: 18px; padding-top: 14px; border-top: 1px dashed rgba(255, 255, 255, 0.1); display: flex; align-items: center; justify-content: space-between; font-size: 12px; color: #8e8e93; }
</style>
