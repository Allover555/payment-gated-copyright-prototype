<template>
  <div class="login-page" ref="pageRoot">
    <!-- 左侧 - 守护者动画区 -->
    <aside class="brand-side">
      <!-- 浮动的区块链节点装饰 -->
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

      <!-- 守护者角色 SVG -->
      <div class="guardian-stage">
        <div class="stage-copy">
          <span class="stage-kicker">COPYRIGHT TRUST CENTER</span>
          <strong>可信版权身份入口</strong>
        </div>

        <div class="guardian-visual">
          <div class="proof-tag proof-hash">
            <span>HASH</span>
            <strong>文件指纹</strong>
          </div>
          <div class="proof-tag proof-did">
            <span>DID</span>
            <strong>身份凭证</strong>
          </div>
          <div class="proof-tag proof-time">
            <span>TIME</span>
            <strong>可信时间戳</strong>
          </div>

          <svg class="guardian" viewBox="0 0 280 280" :class="{ 'is-covered': covering, 'is-listening': listening }">
          <!-- 光晕背景 -->
          <circle class="halo" cx="140" cy="140" r="120" />
          <!-- 盾牌主体 -->
          <path class="shield-body" d="M140 40 L220 78 L220 160 Q220 220 140 248 Q60 220 60 160 L60 78 Z"
                fill="url(#shieldGrad)" stroke="#00b894" stroke-width="2"/>
          <!-- 盾牌内部装饰 -->
          <path class="shield-inner" d="M140 70 L195 95 L195 158 Q195 205 140 226 Q85 205 85 158 L85 95 Z"
                fill="rgba(255,255,255,0.04)" stroke="rgba(0,184,148,0.4)" stroke-width="1" stroke-dasharray="4 4"/>

          <!-- 区块链装饰 - 中央六边形 -->
          <g class="hex-deco" transform="translate(140, 150)">
            <polygon points="0,-22 19,-11 19,11 0,22 -19,11 -19,-11" fill="none" stroke="#00b894" stroke-width="1.5" opacity="0.6"/>
            <polygon points="0,-12 10,-6 10,6 0,12 -10,6 -10,-6" fill="rgba(0,184,148,0.15)" stroke="#00b894" stroke-width="1"/>
          </g>

          <!-- 渐变定义 -->
          <defs>
            <radialGradient id="shieldGrad" cx="50%" cy="35%" r="60%">
              <stop offset="0%" stop-color="#2d3458"/>
              <stop offset="100%" stop-color="#1a1f36"/>
            </radialGradient>
          </defs>

          <!-- 眼睛 - 双眼随输入移动 -->
          <g class="eyes" :transform="`translate(${eyeOffsetX}, ${eyeOffsetY})`">
            <!-- 左眼 -->
            <g class="eye eye-left">
              <ellipse cx="115" cy="120" rx="11" ry="13" fill="#fff"/>
              <circle cx="115" cy="120" r="5.5" fill="#1a1f36"/>
              <circle cx="116.5" cy="118.5" r="1.8" fill="#fff" opacity="0.9"/>
              <!-- 眨眼上眼皮 -->
              <rect class="lid lid-top" x="103" y="105" width="24" height="0" fill="#1a1f36"/>
            </g>
            <!-- 右眼 -->
            <g class="eye eye-right">
              <ellipse cx="165" cy="120" rx="11" ry="13" fill="#fff"/>
              <circle cx="165" cy="120" r="5.5" fill="#1a1f36"/>
              <circle cx="166.5" cy="118.5" r="1.8" fill="#fff" opacity="0.9"/>
              <rect class="lid lid-top" x="153" y="105" width="24" height="0" fill="#1a1f36"/>
            </g>
          </g>

          <!-- 微笑 -->
          <path class="mouth" d="M128 152 Q140 160 152 152" stroke="#fff" stroke-width="2" fill="none" stroke-linecap="round"/>

          <!-- 双手（密码输入时上来捂眼） -->
          <!-- 用 path 而不是 g+ellipse，避免 transform-origin 问题 -->
          <path class="hand hand-left"
                d="M 78 232 Q 78 218 92 218 L 122 218 Q 136 218 136 232 Q 136 246 122 246 L 92 246 Q 78 246 78 232 Z"
                fill="#00b894" stroke="#1a1f36" stroke-width="1.8" stroke-linejoin="round"/>
          <path class="hand hand-right"
                d="M 144 232 Q 144 218 158 218 L 188 218 Q 202 218 202 232 Q 202 246 188 246 L 158 246 Q 144 246 144 232 Z"
                fill="#00b894" stroke="#1a1f36" stroke-width="1.8" stroke-linejoin="round"/>
          <!-- 手指节装饰 -->
          <g class="hand-deco hand-deco-left">
            <circle cx="92" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
            <circle cx="107" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
            <circle cx="122" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
          </g>
          <g class="hand-deco hand-deco-right">
            <circle cx="158" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
            <circle cx="173" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
            <circle cx="188" cy="232" r="2.5" fill="#fff" opacity="0.5"/>
          </g>
          </svg>
        </div>

        <!-- 提示文字 -->
        <div class="guardian-text">
          <h3>{{ guardianTitle }}</h3>
          <p>{{ guardianMessage }}</p>
        </div>

        <div class="proof-strip">
          <span>链上存证</span>
          <span>授权追踪</span>
          <span>证据保全</span>
        </div>
      </div>

      <!-- 底部特性 -->
      <div class="bottom-bar">
        <div class="feature">
          <span class="feature-num">HASH</span>
          <span>链上确权</span>
        </div>
        <div class="feature">
          <span class="feature-num">DID</span>
          <span>智能授权</span>
        </div>
        <div class="feature">
          <span class="feature-num">TIME</span>
          <span>侵权取证</span>
        </div>
      </div>
    </aside>

    <!-- 右侧 - 登录表单 -->
    <main class="form-side">
      <transition name="form-enter" appear>
        <div class="form-wrapper">
          <div class="form-header">
            <h2>登录账号</h2>
            <p>欢迎回来，请输入您的登录信息</p>
          </div>

          <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
            <el-form-item prop="username" :class="{ 'item-shake': shakeField === 'username' }">
              <label class="field-label">用户名</label>
              <el-input
                v-model="form.username"
                placeholder="请输入用户名"
                @input="onUsernameInput"
                @focus="onFieldFocus('username')"
                @blur="onFieldBlur"
              >
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item prop="password" :class="{ 'item-shake': shakeField === 'password' }">
              <label class="field-label">密码</label>
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="请输入密码"
                @focus="onFieldFocus('password')"
                @blur="onFieldBlur"
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item>
              <el-button class="submit-btn" type="primary" :loading="loading" @click="handleLogin">
                <span class="btn-content">
                  <span>登 录</span>
                  <el-icon><Right /></el-icon>
                </span>
              </el-button>
            </el-form-item>
          </el-form>

          <div class="form-footer">
            <span>还没有账号？</span>
            <router-link to="/register" class="link">创建账号 →</router-link>
          </div>
        </div>
      </transition>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { loginApi } from '../api/auth'
import { useUserStore } from '../stores/user'
import { usePageIntro } from '../composables/usePageMotion'
import BrandLogo from '../components/BrandLogo.vue'
import '@fontsource/noto-serif-sc/700.css'

const router = useRouter()
const userStore = useUserStore()
const pageRoot = ref<HTMLElement | null>(null)

usePageIntro(pageRoot, [
  { selector: '.top-bar, .stage-copy', y: 14, stagger: 0.05 },
  { selector: '.guardian-visual, .proof-tag, .guardian-text, .proof-strip', y: 18, stagger: 0.055, delay: 0.08 },
  { selector: '.bottom-bar .feature', y: 14, stagger: 0.04, delay: 0.16 },
  { selector: '.form-wrapper', x: 18, y: 0, delay: 0.12, duration: 0.52 },
])
const formRef = ref<FormInstance>()
const loading = ref(false)
const shakeField = ref('')

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

// 守护者交互状态
const focusedField = ref<'username' | 'password' | ''>('')
const eyeOffsetX = ref(0)
const eyeOffsetY = ref(0)

const covering = computed(() => focusedField.value === 'password')
const listening = computed(() => focusedField.value === 'username')

const guardianTitle = computed(() => {
  if (focusedField.value === 'password') return '密码输入已保护'
  if (focusedField.value === 'username') return '身份正在校验'
  return '安全确权守护中'
})

const guardianMessage = computed(() => {
  if (focusedField.value === 'password') return '输入过程保持本地遮蔽与安全校验'
  if (focusedField.value === 'username') return '正在识别账号身份与访问角色'
  return '哈希指纹、可信时间戳与 DID 身份凭证协同保护'
})

function onFieldFocus(field: 'username' | 'password') {
  focusedField.value = field
}

function onFieldBlur() {
  focusedField.value = ''
  eyeOffsetX.value = 0
  eyeOffsetY.value = 0
}

function onUsernameInput() {
  // 输入用户名时眼睛随长度横向移动
  const len = form.username.length
  const max = 8
  eyeOffsetX.value = Math.min(len, max) * 0.5
  eyeOffsetY.value = -1
}

// 自动眨眼动画
let blinkTimer: ReturnType<typeof setInterval> | null = null
const isBlinking = ref(false)

onMounted(() => {
  blinkTimer = setInterval(() => {
    if (covering.value) return
    isBlinking.value = true
    document.querySelectorAll('.lid-top').forEach((el) => {
      ;(el as SVGRectElement).animate([{ height: '0px' }, { height: '15px' }, { height: '0px' }], {
        duration: 280,
        easing: 'ease-in-out',
      })
    })
    setTimeout(() => (isBlinking.value = false), 280)
  }, 4500)
})

onUnmounted(() => {
  if (blinkTimer) clearInterval(blinkTimer)
})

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
    const res: any = await loginApi(form)
    userStore.setLogin(res.data)
    ElMessage.success('登录成功')
    router.push(res.data.role === 1 ? '/explore' : '/dashboard')
  } catch (e: any) {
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
  background: #070d18;
}

/* ============ 左侧守护者区 ============ */
.brand-side {
  flex: 1.08;
  background:
    radial-gradient(56% 42% at 70% 12%, rgba(0, 184, 148, 0.14), transparent 70%),
    radial-gradient(46% 38% at 18% 86%, rgba(108, 92, 231, 0.1), transparent 72%),
    linear-gradient(160deg, #0c1526 0%, #05080f 100%);
  color: #fff;
  padding: 40px 56px 32px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  border-right: 1px solid rgba(127, 216, 255, 0.07);
}

/* 网格底纹 */
.brand-side::before {
  content: '';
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
  inset: auto 0 0;
  height: 36%;
  background:
    linear-gradient(180deg, transparent 0%, rgba(15, 18, 36, 0.68) 72%, rgba(15, 18, 36, 0.96) 100%);
  pointer-events: none;
}

/* 浮动节点 */
.floating-nodes {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.node {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--accent-color);
  box-shadow: 0 0 12px var(--accent-color);
  animation: float-node 8s ease-in-out infinite;
}

.node-1 { top: 12%; left: 15%; animation-delay: 0s; }
.node-2 { top: 32%; left: 65%; animation-delay: -2s; width: 6px; height: 6px; }
.node-3 { top: 58%; left: 30%; animation-delay: -4s; }
.node-4 { top: 78%; left: 75%; animation-delay: -1s; width: 5px; height: 5px; }
.node-5 { top: 22%; left: 80%; animation-delay: -3s; width: 4px; height: 4px; }

@keyframes float-node {
  0%, 100% { transform: translate(0, 0); opacity: 0.7; }
  25% { transform: translate(15px, -20px); opacity: 1; }
  50% { transform: translate(-10px, -10px); opacity: 0.5; }
  75% { transform: translate(8px, 12px); opacity: 0.8; }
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
}

.logo-row {
  display: inline-flex;
  align-items: center;
  text-decoration: none;
}

/* 守护者舞台 */
.guardian-stage {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  position: relative;
  z-index: 2;
  min-height: 0;
  padding: 26px 0 18px;
}

.stage-copy {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  text-align: center;
}

.stage-kicker {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 4px;
  color: rgba(46, 232, 181, 0.85);
}

.stage-copy strong {
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'STZhongsong', 'SimSun', serif;
  font-size: 29px;
  line-height: 1.2;
  font-weight: 700;
  letter-spacing: 0.12em;
  background: linear-gradient(180deg, #ffffff 35%, #c8efe4 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.guardian-visual {
  width: min(460px, 100%);
  min-height: 340px;
  margin-top: 16px;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.guardian-visual::before {
  content: '';
  position: absolute;
  inset: 34px 50px 26px;
  border: 1px solid rgba(0, 184, 148, 0.24);
  border-radius: 8px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.055), rgba(255, 255, 255, 0.018)),
    linear-gradient(135deg, rgba(0, 184, 148, 0.16), rgba(22, 119, 255, 0.06));
  box-shadow:
    0 22px 54px rgba(0, 0, 0, 0.22),
    inset 0 0 36px rgba(0, 184, 148, 0.08);
}

.guardian-visual::after {
  content: '';
  position: absolute;
  inset: 72px 96px 58px;
  border: 1px dashed rgba(0, 184, 148, 0.24);
  border-radius: 8px;
}

.proof-tag {
  position: absolute;
  z-index: 3;
  min-width: 112px;
  padding: 9px 12px;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 8px;
  background: rgba(15, 18, 36, 0.72);
  backdrop-filter: blur(10px);
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.16);
}

.proof-tag span {
  display: block;
  font-size: 10px;
  line-height: 1;
  font-weight: 800;
  color: #00cec9;
  letter-spacing: 0;
  margin-bottom: 5px;
}

.proof-tag strong {
  display: block;
  font-size: 12px;
  line-height: 1.25;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.86);
  letter-spacing: 0;
}

.proof-hash {
  left: 4px;
  top: 76px;
}

.proof-did {
  right: 0;
  top: 126px;
}

.proof-time {
  left: 28px;
  bottom: 56px;
}

.guardian {
  width: 254px;
  height: 254px;
  position: relative;
  z-index: 2;
  filter: drop-shadow(0 20px 40px rgba(0, 184, 148, 0.18));
  animation: gentle-bob 6s ease-in-out infinite;
}

@keyframes gentle-bob {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

/* 光晕 */
.halo {
  fill: rgba(0, 184, 148, 0.08);
  animation: halo-pulse 4s ease-in-out infinite;
}

@keyframes halo-pulse {
  0%, 100% { r: 120; opacity: 0.5; }
  50% { r: 130; opacity: 0.9; }
}

/* 盾牌主体 */
.shield-body {
  transition: filter 0.3s;
}

.guardian.is-listening .shield-body {
  filter: brightness(1.1);
}

/* 中心六边形旋转 */
.hex-deco {
  transform-origin: 140px 150px;
  animation: hex-rotate 12s linear infinite;
}

@keyframes hex-rotate {
  to { transform: translate(140px, 150px) rotate(360deg); }
}

/* 眼睛过渡 */
.eyes {
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 双手 - 默认在盾牌底部 */
.hand,
.hand-deco {
  transition: transform 0.55s cubic-bezier(0.34, 1.56, 0.64, 1);
  transform-origin: center;
  transform-box: fill-box;
}

/* 输入密码时 - 双手向上捂住眼睛 */
.guardian.is-covered .hand-left,
.guardian.is-covered .hand-deco-left {
  transform: translate(8px, -110px) rotate(-12deg);
}

.guardian.is-covered .hand-right,
.guardian.is-covered .hand-deco-right {
  transform: translate(-8px, -110px) rotate(12deg);
}

/* 嘴巴随状态变化 */
.mouth {
  transition: d 0.3s;
}

/* 守护者文字 */
.guardian-text {
  text-align: center;
  margin-top: 6px;
  min-height: 56px;
  max-width: 390px;
}

.guardian-text h3 {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0;
  margin-bottom: 8px;
  background: linear-gradient(135deg, #fff 0%, #00b894 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  transition: opacity 0.3s;
}

.guardian-text p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.55);
  line-height: 1.5;
}

.proof-strip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.proof-strip span {
  padding: 5px 10px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
  font-weight: 600;
}

/* 底部特性 */
.bottom-bar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-top: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  position: relative;
  z-index: 2;
}

.feature {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
  min-width: 0;
}

.feature-num {
  font-size: 11px;
  font-weight: 700;
  color: var(--accent-color);
  letter-spacing: 0;
  padding: 3px 8px;
  border: 1px solid var(--accent-color);
  border-radius: 4px;
}

/* ============ 右侧表单 ============ */
.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  position: relative;
  background:
    radial-gradient(50% 36% at 82% 8%, rgba(0, 184, 148, 0.08), transparent 70%),
    radial-gradient(44% 34% at 14% 92%, rgba(127, 216, 255, 0.06), transparent 72%),
    #070d18;
}

.form-wrapper {
  width: 100%;
  max-width: 430px;
  padding: 40px 38px 34px;
  border-radius: 20px;
  background: linear-gradient(165deg, rgba(15, 26, 44, 0.82), rgba(9, 15, 27, 0.72));
  border: 1px solid rgba(127, 216, 255, 0.12);
  backdrop-filter: blur(14px);
  box-shadow:
    0 28px 70px rgba(0, 0, 0, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.05);
}

/* 进入动画 */
.form-enter-enter-active {
  transition: all 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.form-enter-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.form-header {
  margin-bottom: 36px;
}

.form-header h2 {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: 27px;
  font-weight: 700;
  color: #eef6f3;
  letter-spacing: 0.12em;
  margin-bottom: 8px;
  animation: slideUp 0.5s ease-out;
}

.form-header p {
  color: rgba(238, 246, 243, 0.5);
  font-size: 13.5px;
  letter-spacing: 0.04em;
  animation: slideUp 0.5s 0.1s ease-out backwards;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: rgba(238, 246, 243, 0.58);
  letter-spacing: 1px;
  margin-bottom: 6px;
}

:deep(.el-form-item) {
  margin-bottom: 20px;
  animation: slideUp 0.5s ease-out backwards;
}

:deep(.el-form-item:nth-child(1)) { animation-delay: 0.15s; }
:deep(.el-form-item:nth-child(2)) { animation-delay: 0.25s; }
:deep(.el-form-item:nth-child(3)) { animation-delay: 0.35s; }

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

/* 错误抖动 */
.item-shake {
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
  height: 46px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 4px;
  border-radius: 999px;
  margin-top: 8px;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
  background: linear-gradient(120deg, #00b894, #2ee8b5 70%, #7fd8ff) !important;
  border: none !important;
  color: #04231b !important;
  box-shadow: 0 0 26px rgba(46, 232, 181, 0.3);
}

.submit-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 0 42px rgba(46, 232, 181, 0.5);
}

.submit-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.35), transparent);
  transition: left 0.5s;
}

.submit-btn:hover::before {
  left: 100%;
}

.btn-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.form-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 13.5px;
  color: rgba(238, 246, 243, 0.45);
  animation: slideUp 0.5s 0.4s ease-out backwards;
}

.link {
  color: #2ee8b5;
  font-weight: 500;
  margin-left: 6px;
  transition: all 0.2s;
}

.link:hover {
  color: #7fd8ff;
}

@media (max-width: 960px) {
  .brand-side { display: none; }
}
</style>
