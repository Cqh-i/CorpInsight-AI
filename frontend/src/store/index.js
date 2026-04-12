import { createStore } from 'vuex'
import { THEME_KEY } from '@/constants/localStorageKeys'

function getSystemTheme() {
  if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
    return 'dark'
  }
  return 'light'
}

function applyTheme(theme) {
  const resolved = theme === 'system' ? getSystemTheme() : theme
  const html = document.documentElement
  if (resolved === 'dark') {
    html.classList.add('dark')
    html.setAttribute('data-theme', 'dark')
  } else {
    html.classList.remove('dark')
    html.setAttribute('data-theme', 'light')
  }
}

export default createStore({
  state() {
    return {
      theme: localStorage.getItem(THEME_KEY) || 'system'
    }
  },
  mutations: {
    SET_THEME(state, theme) {
      state.theme = theme
      localStorage.setItem(THEME_KEY, theme)
      applyTheme(theme)
    }
  },
  actions: {
    initTheme({ state }) {
      applyTheme(state.theme)

      if (state.theme === 'system') {
        window.matchMedia('(prefers-color-scheme: dark)')
          .addEventListener('change', () => {
            applyTheme('system')
          })
      }
    },
    setTheme({ commit }, theme) {
      commit('SET_THEME', theme)
    }
  }
})
