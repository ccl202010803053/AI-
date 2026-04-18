import http from './http'

export const getDocumentsApi = (params) => http.get('/api/documents', { params })
export const getDocumentByIdApi = (id) => http.get(`/api/documents/${id}`)

export function uploadDocumentApi(payload) {
  const formData = new FormData()
  Object.entries(payload).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      formData.append(key, value)
    }
  })
  return http.post('/api/documents/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export const removeDocumentApi = (id) => http.delete(`/api/documents/${id}`)
export const rebuildDocumentApi = (id) => http.post(`/api/documents/${id}/rebuild`)
export const updateDocumentEnabledApi = (id, enabled) => http.put(`/api/documents/${id}/enabled`, { enabled })
