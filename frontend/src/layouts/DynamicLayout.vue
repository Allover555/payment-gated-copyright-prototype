<template>
  <component :is="layoutComponent">
    <router-view v-slot="{ Component }">
      <transition :name="transitionName" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </component>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useUserStore } from '../stores/user'
import MainLayout from './MainLayout.vue'
import ConsumerLayout from './ConsumerLayout.vue'

const userStore = useUserStore()

const layoutComponent = computed(() => {
  return userStore.role === 1 ? ConsumerLayout : MainLayout
})

const transitionName = computed(() => {
  return userStore.role === 1 ? 'fade-slide' : 'fade-slide'
})
</script>

<style>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.fade-slide-enter-active {
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
}
.fade-slide-leave-active {
  transition: all 0.2s ease-in;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
</style>
