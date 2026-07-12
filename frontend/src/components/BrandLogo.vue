<template>
  <span class="brand-logo" :class="{ 'brand-logo--light': light }">
    <svg
      class="brand-logo__mark"
      :width="size"
      :height="size"
      viewBox="0 0 64 64"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <defs>
        <linearGradient :id="`${uid}-frame`" x1="6" y1="58" x2="58" y2="6" gradientUnits="userSpaceOnUse">
          <stop offset="0" stop-color="#00b894" />
          <stop offset="0.55" stop-color="#2ee8b5" />
          <stop offset="1" stop-color="#7fd8ff" />
        </linearGradient>
        <linearGradient :id="`${uid}-gold`" x1="24" y1="40" x2="40" y2="24" gradientUnits="userSpaceOnUse">
          <stop offset="0" stop-color="#d9a73e" />
          <stop offset="1" stop-color="#f6d188" />
        </linearGradient>
      </defs>

      <!-- 印框：玉质圆角方印 -->
      <rect x="4.5" y="4.5" width="55" height="55" rx="13.5" :stroke="`url(#${uid}-frame)`" stroke-width="3.2" />

      <!-- 升链三玺：左下与右上为玉石块，中央为鎏金确权块 -->
      <path d="M20.7 36.8 L27.2 43.3 L20.7 49.8 L14.2 43.3 Z" stroke="#2ee8b5" stroke-width="2.6" stroke-linejoin="round" />
      <path d="M43.3 14.2 L49.8 20.7 L43.3 27.2 L36.8 20.7 Z" stroke="#7fd8ff" stroke-width="2.6" stroke-linejoin="round" />
      <path d="M32 24 L40 32 L32 40 L24 32 Z" :fill="`url(#${uid}-gold)`" stroke="#f6d188" stroke-width="1.4" stroke-linejoin="round" />

      <!-- 链节金点 -->
      <circle cx="26.1" cy="37.9" r="1.6" fill="#f6c66b" />
      <circle cx="37.9" cy="26.1" r="1.6" fill="#f6c66b" />
    </svg>

    <span v-if="withText" class="brand-logo__text">
      <span class="brand-logo__cn">版权链</span>
      <span class="brand-logo__en">COPYRIGHT CHAIN</span>
    </span>
  </span>
</template>

<script setup lang="ts">
let counter = 0
const uid = `bl${++counter}-${Math.random().toString(36).slice(2, 7)}`

withDefaults(
  defineProps<{
    size?: number
    withText?: boolean
    light?: boolean
  }>(),
  { size: 34, withText: true, light: true },
)
</script>

<style scoped>
.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  user-select: none;
}
.brand-logo__mark {
  display: block;
  flex-shrink: 0;
}
.brand-logo__text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}
.brand-logo__cn {
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'STZhongsong', 'SimSun', serif;
  font-weight: 700;
  font-size: 20px;
  letter-spacing: 4px;
  color: var(--text-primary);
}
.brand-logo--light .brand-logo__cn {
  color: #eef6f3;
}
.brand-logo__en {
  margin-top: 3px;
  font-size: 9px;
  letter-spacing: 3.4px;
  font-weight: 500;
  color: var(--text-tertiary);
}
.brand-logo--light .brand-logo__en {
  color: rgba(238, 246, 243, 0.45);
}
</style>
