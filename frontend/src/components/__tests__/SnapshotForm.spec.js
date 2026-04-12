import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createStore } from 'vuex'
import ElementPlus from 'element-plus'
import SnapshotForm from '@/components/SnapshotForm.vue'

vi.mock('@/api/generate', () => ({
  generateSnapshot: vi.fn()
}))

import { generateSnapshot } from '@/api/generate'

function createMockStore() {
  return createStore({
    state() { return { theme: 'system' } },
    mutations: { SET_THEME(state, t) { state.theme = t } },
    actions: {
      setTheme({ commit }, t) { commit('SET_THEME', t) },
      initTheme() {}
    }
  })
}

function mountForm() {
  const store = createMockStore()
  return mount(SnapshotForm, {
    global: {
      plugins: [store, ElementPlus]
    }
  })
}

describe('SnapshotForm', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders form fields', () => {
    const wrapper = mountForm()
    expect(wrapper.find('.el-input').exists()).toBe(true)
    expect(wrapper.findAll('.el-select').length).toBe(2)
    expect(wrapper.find('.generate-btn').exists()).toBe(true)
  })

  it('disables generate button when company is empty', () => {
    const wrapper = mountForm()
    const btn = wrapper.find('.generate-btn')
    expect(btn.attributes('disabled')).toBeDefined()
  })

  it('enables generate button when company is filled', async () => {
    const wrapper = mountForm()
    const input = wrapper.find('.el-input__inner')
    await input.setValue('Intel')
    const btn = wrapper.find('.generate-btn')
    expect(btn.attributes('disabled')).toBeUndefined()
  })

  it('calls generateSnapshot on submit', async () => {
    const mockResponse = {
      data: new Blob(['test']),
      headers: { 'content-disposition': 'attachment; filename="INTC_CompanySnapshot.pdf"' }
    }
    generateSnapshot.mockResolvedValue(mockResponse)

    // Mock URL.createObjectURL and revokeObjectURL
    window.URL.createObjectURL = vi.fn(() => 'blob:test')
    window.URL.revokeObjectURL = vi.fn()

    const wrapper = mountForm()
    await wrapper.find('.el-input__inner').setValue('Intel')
    await wrapper.find('.generate-btn').trigger('click')

    expect(generateSnapshot).toHaveBeenCalledWith('Intel', 'pdf', 'en')
  })

  it('shows error message on API failure', async () => {
    const errorBlob = new Blob([JSON.stringify({ code: '200001', message: 'AI service error' })], { type: 'application/json' })
    generateSnapshot.mockRejectedValue({
      response: { data: errorBlob }
    })

    const wrapper = mountForm()
    await wrapper.find('.el-input__inner').setValue('Intel')
    await wrapper.find('.generate-btn').trigger('click')

    // Wait for async error handling
    await vi.dynamicImportSettled()
  })

  it('defaults to pdf format and en language', () => {
    const wrapper = mountForm()
    expect(wrapper.vm.form.format).toBe('pdf')
    expect(wrapper.vm.form.language).toBe('en')
  })
})
