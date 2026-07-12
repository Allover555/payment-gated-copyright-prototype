<template>
  <div class="register-page">
    <!-- 左侧 - 角色引导动画区 -->
    <aside class="brand-side">
      <!-- 浮动节点 -->
      <div class="floating-nodes">
        <div class="node node-1"></div>
        <div class="node node-2"></div>
        <div class="node node-3"></div>
        <div class="node node-4"></div>
        <div class="node node-5"></div>
        <svg class="node-lines" viewBox="0 0 600 800" preserveAspectRatio="none">
          <line x1="100" y1="120" x2="380" y2="280" stroke="rgba(0,184,148,0.18)" stroke-width="1" stroke-dasharray="3 6">
            <animate attributeName="stroke-dashoffset" from="0" to="-18" dur="4s" repeatCount="indefinite"/>
          </line>
          <line x1="380" y1="280" x2="200" y2="500" stroke="rgba(0,184,148,0.18)" stroke-width="1" stroke-dasharray="3 6">
            <animate attributeName="stroke-dashoffset" from="0" to="-18" dur="5s" repeatCount="indefinite"/>
          </line>
          <line x1="200" y1="500" x2="450" y2="640" stroke="rgba(0,184,148,0.18)" stroke-width="1" stroke-dasharray="3 6">
            <animate attributeName="stroke-dashoffset" from="0" to="-18" dur="6s" repeatCount="indefinite"/>
          </line>
        </svg>
      </div>

      <!-- 顶部 Logo -->
      <div class="top-bar">
        <router-link to="/" class="logo-row">
          <BrandLogo :size="36" />
        </router-link>
      </div>

      <!-- 角色动画舊 -->
      <div class="role-stage">
        <div class="role-illust" :class="{ 'is-creator': form.role === 0, 'is-consumer': form.role === 1 }">
          <!-- 创作者 SVG -->
          <svg class="creator-svg" viewBox="0 0 240 240">
            <circle class="halo" cx="120" cy="120" r="100" />
            <!-- 画板 -->
            <rect x="60" y="70" width="120" height="90" rx="6" fill="#fff" stroke="#00b894" stroke-width="2"/>
            <line x1="75" y1="95" x2="165" y2="95" stroke="#cbd5e1" stroke-width="1.5"/>
            <line x1="75" y1="115" x2="145" y2="115" stroke="#cbd5e1" stroke-width="1.5"/>
            <line x1="75" y1="135" x2="155" y2="135" stroke="#cbd5e1" stroke-width="1.5"/>
            <!-- 画笔 -->
            <g class="pen">
              <rect x="154" y="40" width="8" height="50" rx="2" fill="#00b894" transform="rotate(30 158 65)"/>
              <polygon points="180,80 188,75 184,90" fill="#1a1f36"/>
            </g>
            <!-- 上传箭头 -->
            <g class="upload-arrow">
              <circle cx="195" cy="190" r="22" fill="#00b894" opacity="0.85"/>
              <path d="M195 178 L195 202 M187 186 L195 178 L203 186" stroke="#fff" stroke-width="2.5" stroke-linecap="round" fill="none"/>
            </g>
          </svg>

          <!-- 使用者 SVG -->
          <svg class="consumer-svg" viewBox="0 0 240 240">
            <circle class="halo" cx="120" cy="120" r="100" />
            <!-- 购物裋 -->
            <path d="M75 80 L165 80 L155 180 Q155 195 140 195 L100 195 Q85 195 85 180 Z"
                  fill="#fff" stroke="#00b894" stroke-width="2"/>
            <path d="M95 80 Q95 60 120 60 Q145 60 145 80" stroke="#00b894" stroke-width="2" fill="none"/>
            <!-- 证书图标 -->
            <g class="cert">
              <rect x="100" y="120" width="40" height="50" rx="3" fill="#1a1f36"/>
              <circle cx="120" cy="140" r="7" fill="#00b894"/>
              <path d="M117 140 L119 142 L123 138" stroke="#fff" stroke-width="1.5" stroke-linecap="round" fill="none"/>
              <line x1="108" y1="155" x2="132" y2="155" stroke="#00b894" stroke-width="1"/>
              <line x1="112" y1="160" x2="128" y2="160" stroke="#00b894" stroke-width="1"/>
            </g>
            <!-- 搼索镜 -->
            <g class="search">
              <circle cx="180" cy="55" r="14" fill="none" stroke="#00b894" stroke-width="2.5"/>
              <line x1="190" y1="65" x2="200" y2="75" stroke="#00b894" stroke-width="2.5" stroke-linecap="round"/>
            </g>
          </svg>
        </div>

        <div class="role-text">
          <h3>{{ form.role === 1 ? '📜 获取正版授权' : '✍️ 守护每一份创意' }}</h3>
          <p>{{ form.role === 1 ? '浏览优质作品・一键申请授权・链上存证' : '上传即上链・哈希指纹不可篡改・授权变现' }}</p>
        </div>
      </div>

      <!-- 底部特性 -->
      <div class="bottom-bar">
        <div class="feature">
          <span class="feature-num">01</span>
          <span>链上确权</span>
        </div>
        <div class="feature">
          <span class="feature-num">02</span>
          <span>智能授权</span>
        </div>
        <div class="feature">
          <span class="feature-num">03</span>
          <span>侵权取证</span>
        </div>
      </div>
    </aside>

    <!-- 右侧 - 注册表单 -->
    <main class="form-side">
      <transition name="form-enter" appear>
        <div class="form-wrapper">
          <div class="form-header">
            <h2>创建账号</h2>
            <p>加入数字版权保护平台，开启链上确权之旅</p>
          </div>

          <el-form ref="formRef" :model="form" :rules="rules" size="large">
            <el-form-item prop="role">
              <label class="field-label">选择角色</label>
              <div class="role-grid">
                <div class="role-card" :class="{ active: form.role === 0 }" @click="form.role = 0">
                  <el-icon :size="20"><EditPen /></el-icon>
                  <div class="role-name">创作者</div>
                  <div class="role-desc">上传作品、管理版权</div>
                </div>
                <div class="role-card" :class="{ active: form.role === 1 }" @click="form.role = 1">
                  <el-icon :size="20"><Search /></el-icon>
                  <div class="role-name">使用者</div>
                  <div class="role-desc">浏览作品、申请授权</div>
                </div>
              </div>
            </el-form-item>

            <el-form-item prop="username">
              <label class="field-label">用户名</label>
              <el-input v-model="form.username" placeholder="请输入登录账号">
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <label class="field-label">密码</label>
              <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位字符">
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="nickname">
              <label class="field-label">昵称 <span class="optional">(可选)</span></label>
              <el-input v-model="form.nickname" placeholder="用于平台显示">
                <template #prefix><el-icon><UserFilled /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button class="submit-btn" type="primary" :loading="loading" @click="handleRegister">
                创建账号 →
              </el-button>
            </el-form-item>
          </el-form>

          <div class="form-footer">
            <span>已有账号？</span>
            <router-link to="/login">返回登录 →</router-link>
          </div>
        </div>
      </transition>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { registerApi } from '../api/auth'
import BrandLogo from '../components/BrandLogo.vue'
import '@fontsource/noto-serif-sc/700.css'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({ username: '', password: '', nickname: '', role: 0 })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
}

async function handleRegister() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await registerApi(form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  display: flex;
  min-height: 100vh;
  background: #070d18;
}

/* ============ 左侧品牌区 ============ */
.brand-side {
  flex: 1.1;
  background:
    radial-gradient(56% 42% at 70% 12%, rgba(0, 184, 148, 0.14), transparent 70%),
    radial-gradient(46% 38% at 18% 86%, rgba(108, 92, 231, 0.1), transparent 72%),
    linear-gradient(160deg, #0c1526 0%, #05080f 100%);
  color: #fff;
  padding: 36px 48px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  border-right: 1px solid rgba(127, 216, 255, 0.07);
}

/* 浮动节点 */
.floating-nodes {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.node {
  position: absolute;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-color);
  box-shadow: 0 0 12px rgba(0, 184, 148, 0.6);
  animation: float 8s ease-in-out infinite;
}

.node-1 { top: 12%; left: 15%; animation-delay: 0s; }
.node-2 { top: 30%; left: 70%; animation-delay: 1.5s; }
.node-3 { top: 55%; left: 25%; animation-delay: 3s; }
.node-4 { top: 70%; left: 65%; animation-delay: 4.5s; }
.node-5 { top: 85%; left: 35%; animation-delay: 6s; }

@keyframes float {
  0%, 100% { transform: translate(0, 0); opacity: 0.6; }
  50% { transform: translate(8px, -12px); opacity: 1; }
}

.node-lines {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

/* 顶部 Logo */
.top-bar {
  position: relative;
  z-index: 2;
  margin-bottom: 30px;
}

.logo-row {
  display: inline-flex;
  align-items: center;
  text-decoration: none;
}

/* 中间动画舊 */
.role-stage {
  flex: 1;
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}

.role-illust {
  position: relative;
  width: 280px;
  height: 280px;
}

.creator-svg,
.consumer-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  transition: opacity 0.5s ease, transform 0.5s ease;
}

.role-illust.is-creator .creator-svg {
  opacity: 1;
  transform: scale(1);
}

.role-illust.is-creator .consumer-svg {
  opacity: 0;
  transform: scale(0.85);
}

.role-illust.is-consumer .creator-svg {
  opacity: 0;
  transform: scale(0.85);
}

.role-illust.is-consumer .consumer-svg {
  opacity: 1;
  transform: scale(1);
}

.halo {
  fill: rgba(0, 184, 148, 0.08);
  animation: halo-pulse 4s ease-in-out infinite;
}

@keyframes halo-pulse {
  0%, 100% { opacity: 0.6; transform-origin: center; }
  50% { opacity: 1; }
}

.creator-svg .pen {
  transform-origin: 158px 65px;
  animation: pen-write 3s ease-in-out infinite;
}

@keyframes pen-write {
  0%, 100% { transform: rotate(-3deg); }
  50% { transform: rotate(3deg); }
}

.creator-svg .upload-arrow {
  animation: arrow-bounce 2s ease-in-out infinite;
}

@keyframes arrow-bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-6px); }
}

.consumer-svg .search {
  animation: search-move 3s ease-in-out infinite;
}

@keyframes search-move {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(-8px, 4px); }
}

.consumer-svg .cert {
  animation: cert-glow 2.5s ease-in-out infinite;
  transform-origin: center;
}

@keyframes cert-glow {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.85; }
}

.role-text {
  margin-top: 30px;
  max-width: 320px;
  animation: text-fade 0.5s ease;
}

.role-text h3 {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: 21px;
  font-weight: 700;
  letter-spacing: 0.1em;
  background: linear-gradient(180deg, #ffffff 35%, #c8efe4 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  margin-bottom: 8px;
}

.role-text p {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.5);
  line-height: 1.6;
}

@keyframes text-fade {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 底部特性 */
.bottom-bar {
  position: relative;
  z-index: 2;
  display: flex;
  gap: 12px;
  margin-top: 24px;
}

.feature {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 6px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.65);
}

.feature-num {
  color: var(--accent-color);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.5px;
}

/* ============ 右侧表单区 ============ */
.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  overflow-y: auto;
  background:
    radial-gradient(50% 36% at 82% 8%, rgba(0, 184, 148, 0.08), transparent 70%),
    radial-gradient(44% 34% at 14% 92%, rgba(127, 216, 255, 0.06), transparent 72%),
    #070d18;
}

.form-wrapper {
  width: 100%;
  max-width: 450px;
  padding: 36px 36px 30px;
  border-radius: 20px;
  background: linear-gradient(165deg, rgba(15, 26, 44, 0.82), rgba(9, 15, 27, 0.72));
  border: 1px solid rgba(127, 216, 255, 0.12);
  backdrop-filter: blur(14px);
  box-shadow:
    0 28px 70px rgba(0, 0, 0, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.05);
}

.form-header {
  margin-bottom: 24px;
}

.form-header h2 {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: 26px;
  font-weight: 700;
  color: #eef6f3;
  letter-spacing: 0.12em;
  margin-bottom: 8px;
}

.form-header p {
  color: rgba(238, 246, 243, 0.5);
  font-size: 13.5px;
  letter-spacing: 0.04em;
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: rgba(238, 246, 243, 0.58);
  letter-spacing: 1px;
  margin-bottom: 6px;
}

.optional {
  color: rgba(238, 246, 243, 0.32);
  font-weight: 400;
  font-size: 12px;
}

:deep(.el-form-item) {
  margin-bottom: 16px;
}

/* 暗色玻璃输入框 */
:deep(.el-input__wrapper) {
  background: rgba(10, 18, 32, 0.72) !important;
  box-shadow: 0 0 0 1px rgba(127, 216, 255, 0.16) inset !important;
  border-radius: 10px;
  transition: all 0.3s !important;
}

:deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(46, 232, 181, 0.4) inset !important;
}

:deep(.el-input__inner) {
  color: #eef6f3 !important;
  caret-color: #2ee8b5;
}

:deep(.el-input__inner::placeholder) {
  color: rgba(238, 246, 243, 0.3) !important;
}

:deep(.el-input__prefix),
:deep(.el-input__suffix) {
  color: rgba(46, 232, 181, 0.75) !important;
}

:deep(.el-input.is-focus .el-input__wrapper) {
  transform: translateY(-1px);
  box-shadow:
    0 0 0 1.5px rgba(46, 232, 181, 0.75) inset,
    0 6px 22px rgba(0, 184, 148, 0.18) !important;
}

.role-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  width: 100%;
}

.role-card {
  border: 1px solid rgba(127, 216, 255, 0.16);
  border-radius: 12px;
  padding: 12px 14px;
  cursor: pointer;
  transition: all 0.25s;
  background: rgba(10, 18, 32, 0.6);
}

.role-card:hover {
  border-color: rgba(46, 232, 181, 0.4);
  transform: translateY(-1px);
}

.role-card.active {
  border-color: #2ee8b5;
  background: rgba(0, 184, 148, 0.1);
  box-shadow: 0 0 0 3px rgba(46, 232, 181, 0.12), 0 0 22px rgba(0, 184, 148, 0.15);
}

.role-card .el-icon {
  color: rgba(238, 246, 243, 0.4);
  margin-bottom: 6px;
  transition: color 0.25s;
}

.role-card.active .el-icon {
  color: #2ee8b5;
}

.role-name {
  font-size: 14px;
  font-weight: 600;
  color: #eef6f3;
  margin-bottom: 2px;
}

.role-desc {
  font-size: 12px;
  color: rgba(238, 246, 243, 0.42);
  line-height: 1.4;
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 3px;
  border-radius: 999px;
  margin-top: 4px;
  background: linear-gradient(120deg, #00b894, #2ee8b5 70%, #7fd8ff) !important;
  border: none !important;
  color: #04231b !important;
  box-shadow: 0 0 26px rgba(46, 232, 181, 0.3);
  transition: all 0.3s;
}

.submit-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 0 42px rgba(46, 232, 181, 0.5);
}

.form-footer {
  text-align: center;
  margin-top: 16px;
  font-size: 13px;
  color: rgba(238, 246, 243, 0.45);
}

.form-footer a {
  color: #2ee8b5;
  font-weight: 500;
  margin-left: 4px;
  transition: color 0.2s;
}

.form-footer a:hover {
  color: #7fd8ff;
}

/* 表单入场动画 */
.form-enter-enter-active {
  transition: all 0.5s ease;
}

.form-enter-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

/* 响应式 */
@media (max-width: 960px) {
  .brand-side { display: none; }
}
</style>
