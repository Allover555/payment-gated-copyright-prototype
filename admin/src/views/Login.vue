<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <aside class="brand-side">
      <div class="grid-overlay"></div>
      <div class="brand-content">
        <div class="logo-row">
          <div class="logo-mark">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
              <path d="M12 2L3 7v10l9 5 9-5V7l-9-5z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>
              <path d="M12 7v10M7 9.5l5 2.5 5-2.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <span class="brand-name">CopyChain</span>
        </div>

        <div class="hero">
          <div class="badge">ADMIN&nbsp;CONSOLE</div>
          <h1>版权保护平台<br/>管理后台</h1>
          <p>面向超级管理员，统一管理用户、作品审核、授权、转让与侵权处理</p>
        </div>

        <div class="metric-row">
          <div class="metric">
            <div class="metric-num">7</div>
            <div class="metric-label">业务模块</div>
          </div>
          <div class="metric">
            <div class="metric-num">4</div>
            <div class="metric-label">链上合约</div>
          </div>
          <div class="metric">
            <div class="metric-num">100%</div>
            <div class="metric-label">链上确权</div>
          </div>
        </div>

        <div class="brand-footer">© 2025 CopyChain · 基于 FISCO-BCOS 联盟链</div>
      </div>
    </aside>

    <!-- 右侧表单 -->
    <main class="form-side">
      <div class="form-wrapper">
        <div class="form-header">
          <h2>管理员登录</h2>
          <p>请使用管理员账号登录后台系统</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
          <el-form-item prop="username" :class="{ 'shake': shakeField === 'username' }">
            <label class="field-label">账号</label>
            <el-input v-model="form.username" placeholder="请输入管理员账号">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password" :class="{ 'shake': shakeField === 'password' }">
            <label class="field-label">密码</label>
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-button class="submit-btn" type="primary" :loading="loading" @click="handleLogin">
              进入后台
            </el-button>
          </el-form-item>
        </el-form>

        <div class="tip">
          <el-icon><InfoFilled /></el-icon>
          <span>仅 <b>超级管理员</b>（role=2）可登录本系统</span>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { loginApi } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const shakeField = ref('')

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleLogin() {
  try {
    await formRef.value?.validate()
  } catch {
    if (!form.username) shakeField.value = 'username'
    else if (!form.password) shakeField.value = 'password'
    setTimeout(() => (shakeField.value = ''), 500)
    return
  }

  loading.value = true
  try {
    const res = await loginApi(form)
    if (res.data.role !== 2) {
      ElMessage.error('非管理员账号，禁止登录后台')
      shakeField.value = 'password'
      setTimeout(() => (shakeField.value = ''), 500)
      return
    }
    userStore.setLogin(res.data)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (e) {
    shakeField.value = 'password'
    setTimeout(() => (shakeField.value = ''), 500)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: #fff;
}

/* 左侧 */
.brand-side {
  flex: 1.1;
  background: linear-gradient(160deg, #1a1f36 0%, #0f1224 100%);
  color: #fff;
  padding: 48px 56px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.grid-overlay {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255,255,255,0.025) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255,255,255,0.025) 1px, transparent 1px);
  background-size: 36px 36px;
  pointer-events: none;
}

.brand-side::after {
  content: '';
  position: absolute;
  bottom: -250px;
  right: -200px;
  width: 600px;
  height: 600px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(0,184,148,0.22), transparent 60%);
  pointer-events: none;
}

.brand-content {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.logo-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 80px;
}

.logo-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: var(--accent-color);
  color: #fff;
  box-shadow: 0 4px 12px rgba(0, 184, 148, 0.35);
}

.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.hero {
  flex: 1;
}

.badge {
  display: inline-block;
  padding: 5px 12px;
  border: 1px solid var(--accent-color);
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2px;
  color: var(--accent-color);
  margin-bottom: 24px;
}

.hero h1 {
  font-size: 44px;
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -1px;
  margin-bottom: 20px;
}

.hero p {
  font-size: 15px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.6);
  max-width: 420px;
}

.metric-row {
  display: flex;
  gap: 48px;
  padding: 24px 0;
  margin-bottom: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.metric-num {
  font-size: 28px;
  font-weight: 700;
  color: var(--accent-color);
  letter-spacing: -0.5px;
  line-height: 1;
  margin-bottom: 6px;
}

.metric-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  letter-spacing: 0.5px;
}

.brand-footer {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.35);
  letter-spacing: 0.5px;
}

/* 右侧 */
.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.form-wrapper {
  width: 100%;
  max-width: 400px;
}

.form-header {
  margin-bottom: 32px;
}

.form-header h2 {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.5px;
  margin-bottom: 8px;
}

.form-header p {
  color: var(--text-secondary);
  font-size: 14px;
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

:deep(.el-form-item) {
  margin-bottom: 20px;
}

.shake {
  animation: shake 0.5s cubic-bezier(0.36, 0.07, 0.19, 0.97);
}

@keyframes shake {
  10%, 90% { transform: translateX(-2px); }
  20%, 80% { transform: translateX(3px); }
  30%, 50%, 70% { transform: translateX(-5px); }
  40%, 60% { transform: translateX(5px); }
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 1px;
  border-radius: 6px;
  margin-top: 8px;
}

.tip {
  margin-top: 24px;
  padding: 12px 14px;
  background: #f1f4f9;
  border-left: 3px solid var(--accent-color);
  border-radius: 4px;
  font-size: 13px;
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.tip b {
  color: var(--primary-color);
  font-weight: 600;
}

@media (max-width: 960px) {
  .brand-side { display: none; }
}
</style>
