<template>
  <div class="snapshot-form">
    <el-card class="form-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <h2>Company Snapshot Generator</h2>
          <ThemeToggle />
        </div>
      </template>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handleGenerate"
      >
        <el-form-item label="Company Name / Ticker" prop="company">
          <el-input
            v-model="form.company"
            placeholder="e.g. NVIDIA, Intel, 腾讯"
            :disabled="loading"
            clearable
            @keyup.enter="handleGenerate"
          />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="Format" class="form-row-item">
            <el-select v-model="form.format" :disabled="loading">
              <el-option label="PDF" value="pdf" />
              <el-option label="DOCX" value="docx" />
              <el-option label="PPTX" value="pptx" />
            </el-select>
          </el-form-item>

          <el-form-item label="Language" class="form-row-item">
            <el-select v-model="form.language" :disabled="loading">
              <el-option label="English" value="en" />
              <el-option label="中文" value="zh" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            :disabled="!form.company.trim()"
            class="generate-btn"
            @click="handleGenerate"
          >
            {{ loading ? 'Generating...' : 'Generate Snapshot' }}
          </el-button>
        </el-form-item>
      </el-form>

      <p class="disclaimer">
        Data is AI-generated and may not reflect the latest information.
      </p>
    </el-card>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import { generateSnapshot } from '@/api/generate'
import ThemeToggle from './ThemeToggle.vue'

export default {
  name: 'SnapshotForm',
  components: {
    ThemeToggle
  },
  data() {
    return {
      form: {
        company: '',
        format: 'pdf',
        language: 'en'
      },
      loading: false,
      rules: {
        company: [
          { required: true, message: 'Company name is required', trigger: 'blur' }
        ]
      }
    }
  },
  methods: {
    async handleGenerate() {
      if (!this.form.company.trim()) {
        return
      }

      this.loading = true
      try {
        const response = await generateSnapshot(
          this.form.company.trim(),
          this.form.format,
          this.form.language
        )
        this.downloadFile(response)
        ElMessage.success('File generated successfully!')
      } catch (err) {
        this.handleError(err)
      } finally {
        this.loading = false
      }
    },

    downloadFile(response) {
      const disposition = response.headers['content-disposition'] || ''
      const filenameMatch = disposition.match(/filename="?([^";\n]+)"?/)
      const filename = filenameMatch
        ? filenameMatch[1]
        : `CompanySnapshot.${this.form.format}`

      const blob = new Blob([response.data])
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = filename
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
    },

    async handleError(err) {
      let message = 'An unexpected error occurred'

      if (err.response && err.response.data) {
        try {
          // Error response is a Blob since we set responseType: 'blob'
          const text = await err.response.data.text()
          const data = JSON.parse(text)
          message = data.message || message
        } catch {
          // ignore parse errors
        }
      } else if (err.message) {
        message = err.message
      }

      ElMessage.error(message)
    }
  }
}
</script>

<style lang="scss" scoped>
.snapshot-form {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
  padding: 24px;
}

.form-card {
  width: 100%;
  max-width: 520px;
  background-color: var(--ciai-color-bg-card);
  border-color: var(--ciai-color-border);
  box-shadow: 0 2px 12px var(--ciai-color-shadow);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  h2 {
    margin: 0;
    font-size: 20px;
    font-weight: 600;
    color: var(--ciai-color-text);
  }
}

.form-row {
  display: flex;
  gap: 16px;

  @media (max-width: 768px) {
    flex-direction: column;
    gap: 0;
  }
}

.form-row-item {
  flex: 1;
}

.generate-btn {
  width: 100%;
  height: 40px;
  font-size: 16px;
}

.disclaimer {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  text-align: center;
  margin: 8px 0 0;
}
</style>
