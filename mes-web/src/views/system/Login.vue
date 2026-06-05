<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <div class="login-logo">
          <svg class="logo-svg" viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
            <defs>
              <linearGradient id="loginBg" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0" stop-color="#1e3a8a"/>
                <stop offset="1" stop-color="#0f172a"/>
              </linearGradient>
              <linearGradient id="loginSteel" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0" stop-color="#60a5fa"/>
                <stop offset="1" stop-color="#2563eb"/>
              </linearGradient>
              <linearGradient id="loginAmber" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0" stop-color="#fbbf24"/>
                <stop offset="1" stop-color="#f59e0b"/>
              </linearGradient>
            </defs>
            <path d="M32 3 L57 17 L57 47 L32 61 L7 47 L7 17 Z" fill="url(#loginBg)" stroke="url(#loginSteel)" stroke-width="2"/>
            <g transform="translate(32 32)">
              <g fill="url(#loginSteel)">
                <rect x="-2" y="-15" width="4" height="5" rx="0.6"/>
                <rect x="-2" y="10" width="4" height="5" rx="0.6"/>
                <rect x="-15" y="-2" width="5" height="4" rx="0.6"/>
                <rect x="10" y="-2" width="5" height="4" rx="0.6"/>
                <rect transform="rotate(45)" x="-2" y="-15" width="4" height="5" rx="0.6"/>
                <rect transform="rotate(45)" x="-2" y="10" width="4" height="5" rx="0.6"/>
                <rect transform="rotate(45)" x="-15" y="-2" width="5" height="4" rx="0.6"/>
                <rect transform="rotate(45)" x="10" y="-2" width="5" height="4" rx="0.6"/>
              </g>
              <circle r="10" fill="#0f172a" stroke="url(#loginAmber)" stroke-width="1.6"/>
              <path d="M-6 4 V-4 L-3 1 L0 -4 V4" stroke="url(#loginAmber)" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
            </g>
          </svg>
        </div>
        <h2 class="login-title">MES 智造平台</h2>
        <p class="login-subtitle">Manufacturing Execution System · 离散制造执行系统</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" class="login-btn" @click="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-tips">
        <p>测试账号: admin / admin123</p>
      </div>
      <div class="login-footer">
        <p>© 2026 liyijia · MES 智造平台 v1.0</p>
        <p class="en-line">© 2026 liyijia · Manufacturing Execution System</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { userStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/**
 * 按角色匹配默认落地页：
 *  管理员/生产主管/计划员 → 看板
 *  班组长 → 看板（本班视角）
 *  操作工 → 我的工作台（首屏即个人任务）
 *  质检员 → 质量管理
 *  维修员 → 异常管理
 */
function landingForRole(roleCode?: string): string {
  switch (roleCode) {
    case 'PROD_OPERATOR': return '/my'
    case 'QC_INSPECTOR':  return '/quality'
    case 'MAINTAINER':    return '/exceptions'
    case 'SHIFT_LEADER':  return '/dashboard'
    case 'PLANNER':       return '/work-orders'
    case 'PROD_MGR':      return '/dashboard'
    case 'SYS_ADMIN':     return '/dashboard'
    default:              return '/dashboard'
  }
}

const handleLogin = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    // 走 userStore.login：内部完成 authApi.login + 写 store + 写 localStorage
    const data = await userStore.login(form.username, form.password)
    ElMessage.success(`欢迎回来，${data.realName || data.username}！`)

    // 优先用 ?redirect=xxx 回到原页面；否则按角色跳默认页
    const redirect = (route.query.redirect as string) || ''
    const target = redirect && redirect.startsWith('/') ? redirect : landingForRole(data.roleCode)
    await router.push(target).catch((err) => {
      console.warn('router.push 失败，降级用 location.href:', err)
      window.location.href = target
    })
  } catch {
    // error handled by interceptor
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1d1e2c 0%, #2d3a4a 50%, #1d1e2c 100%);
  position: relative;
  overflow: hidden;
}
.login-container::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle at 30% 40%, rgba(64, 158, 255, 0.06) 0%, transparent 60%),
              radial-gradient(circle at 70% 60%, rgba(103, 194, 58, 0.04) 0%, transparent 50%);
  animation: bgShift 20s ease-in-out infinite alternate;
}
@keyframes bgShift {
  0% { transform: translate(0, 0); }
  100% { transform: translate(2%, 2%); }
}
.login-card {
  width: 420px;
  padding: 40px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.2);
  position: relative;
  z-index: 1;
}
.login-header {
  text-align: center;
  margin-bottom: 32px;
}
.login-logo {
  width: 64px;
  height: 64px;
  margin: 0 auto 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  filter: drop-shadow(0 4px 12px rgba(37, 99, 235, 0.3));
  animation: logoSpin 18s linear infinite;
}
.logo-svg { width: 64px; height: 64px; display: block; }
@keyframes logoSpin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
.login-title { text-align: center; font-size: 24px; color: #1d1e2c; margin: 0 0 8px; font-weight: 700; }
.login-subtitle { text-align: center; font-size: 12px; color: #909399; margin: 0; letter-spacing: 0.5px; }
.login-btn { width: 100%; height: 44px; font-size: 16px; }
.login-tips { text-align: center; margin-top: 16px; }
.login-tips p { font-size: 12px; color: #c0c4cc; margin: 0; }
.login-footer { text-align: center; margin-top: 16px; border-top: 1px solid #f0f0f0; padding-top: 16px; }
.login-footer p { font-size: 11px; color: #dcdfe6; margin: 0; }
.login-footer p.en-line { font-size: 10px; color: #c0c4cc; margin-top: 4px; letter-spacing: 0.3px; }
</style>