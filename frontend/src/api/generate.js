import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 120000
})

export function generateSnapshot(company, format, language) {
  return api.post('/generate', { company, format, language }, {
    responseType: 'blob'
  })
}
