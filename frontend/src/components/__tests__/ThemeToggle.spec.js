import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createStore } from 'vuex'
import ElementPlus from 'element-plus'
import ThemeToggle from '@/components/ThemeToggle.vue'

function createMockStore(theme = 'system') {
  return createStore({
    state() {
      return { theme }
    },
    mutations: {
      SET_THEME(state, t) { state.theme = t }
    },
    actions: {
      setTheme({ commit }, t) { commit('SET_THEME', t) }
    }
  })
}

describe('ThemeToggle', () => {
  beforeEach(() => {
    document.documentElement.className = ''
    document.documentElement.removeAttribute('data-theme')
  })

  it('renders three theme options', () => {
    const store = createMockStore()
    const wrapper = mount(ThemeToggle, {
      global: {
        plugins: [store, ElementPlus]
      }
    })
    const buttons = wrapper.findAll('.el-segmented__item')
    expect(buttons.length).toBe(3)
  })

  it('dispatches setTheme when option changes', async () => {
    const store = createMockStore('system')
    store.dispatch = vi.fn()
    const wrapper = mount(ThemeToggle, {
      global: {
        plugins: [store, ElementPlus]
      }
    })
    // Trigger change via component method directly (el-segmented click doesn't fire @change in jsdom)
    wrapper.vm.onThemeChange('light')
    expect(store.dispatch).toHaveBeenCalledWith('setTheme', 'light')
  })

  it('reflects current store theme', () => {
    const store = createMockStore('dark')
    const wrapper = mount(ThemeToggle, {
      global: {
        plugins: [store, ElementPlus]
      }
    })
    expect(wrapper.vm.currentTheme).toBe('dark')
  })
})
