<template>
  <div class="theme-toggle">
    <div class="toggle-track">
      <div class="toggle-slider" :style="sliderStyle" />
      <button
        v-for="opt in options"
        :key="opt.value"
        :class="['toggle-btn', { active: theme === opt.value }]"
        :title="opt.title"
        @click="onThemeChange(opt.value)"
      >
        <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" v-html="opt.icon" />
      </button>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'

const SUN_ICON = '<circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/>'
const MONITOR_ICON = '<rect x="2" y="3" width="20" height="14" rx="2"/><path d="M8 21h8"/><path d="M12 17v4"/>'
const MOON_ICON = '<path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/>'

export default {
  name: 'ThemeToggle',
  computed: {
    ...mapState(['theme']),
    sliderStyle() {
      const index = this.options.findIndex(o => o.value === this.theme)
      return { transform: `translateX(${index * 100}%)` }
    }
  },
  data() {
    return {
      options: [
        { value: 'light', title: 'Light', icon: SUN_ICON },
        { value: 'system', title: 'System', icon: MONITOR_ICON },
        { value: 'dark', title: 'Dark', icon: MOON_ICON }
      ]
    }
  },
  methods: {
    onThemeChange(value) {
      this.$store.dispatch('setTheme', value)
    }
  }
}
</script>

<style lang="scss" scoped>
.theme-toggle {
  display: flex;
  align-items: center;
}

.toggle-track {
  display: flex;
  position: relative;
  background: var(--el-fill-color-light, #f0f0f0);
  border-radius: 8px;
  padding: 2px;
}

.toggle-slider {
  position: absolute;
  top: 2px;
  left: 2px;
  width: calc(100% / 3 - 1px);
  height: calc(100% - 4px);
  background: var(--el-bg-color, #fff);
  border-radius: 6px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  transition: transform 0.25s ease;
}

.toggle-btn {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 28px;
  border: none;
  background: none;
  cursor: pointer;
  color: var(--el-text-color-secondary, #909399);
  transition: color 0.2s ease;
  padding: 0;

  &.active {
    color: var(--el-color-primary, #409eff);
  }

  &:hover:not(.active) {
    color: var(--el-text-color-primary, #303133);
  }
}
</style>
