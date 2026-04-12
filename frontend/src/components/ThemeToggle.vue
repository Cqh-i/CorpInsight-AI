<template>
  <div class="theme-toggle">
    <el-segmented v-model="currentTheme" :options="themeOptions" @change="onThemeChange" />
  </div>
</template>

<script>
import { mapState } from 'vuex'

export default {
  name: 'ThemeToggle',
  computed: {
    ...mapState(['theme']),
    currentTheme: {
      get() {
        return this.theme
      },
      set() {
        // handled by onThemeChange
      }
    }
  },
  data() {
    return {
      themeOptions: [
        { label: '☀️', value: 'light' },
        { label: '💻', value: 'system' },
        { label: '🌙', value: 'dark' }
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
</style>
