import { defineStore } from 'pinia'
import {
  getDocumentByIdApi,
  getDocumentsApi,
  rebuildDocumentApi,
  removeDocumentApi,
  updateDocumentEnabledApi,
  uploadDocumentApi
} from '@/api/kb'

export const useKbStore = defineStore('kb', {
  state: () => ({
    list: [],
    total: 0,
    categories: [],
    loading: false,
    filters: { keyword: '', category: '', status: '', page: 1, pageSize: 8 },
    activeDocument: null
  }),
  actions: {
    async fetchDocuments(extra = {}) {
      this.loading = true
      this.filters = { ...this.filters, ...extra }
      try {
        const result = await getDocumentsApi(this.filters)
        this.list = result.list
        this.total = result.total
        this.categories = result.categories
      } finally {
        this.loading = false
      }
    },
    async fetchDocumentDetail(id) {
      this.activeDocument = await getDocumentByIdApi(id)
      return this.activeDocument
    },
    async uploadDocument(payload) {
      const result = await uploadDocumentApi(payload)
      await this.fetchDocuments({ page: 1 })
      return result
    },
    async removeDocument(id) {
      await removeDocumentApi(id)
      await this.fetchDocuments()
    },
    async rebuildDocument(id) {
      const result = await rebuildDocumentApi(id)
      if (this.activeDocument && String(this.activeDocument.id) === String(id)) {
        this.activeDocument = result
      }
      await this.fetchDocuments()
      return result
    },
    async updateDocumentEnabled(id, enabled) {
      const result = await updateDocumentEnabledApi(id, enabled)
      if (this.activeDocument && String(this.activeDocument.id) === String(id)) {
        this.activeDocument = { ...this.activeDocument, ...result }
      }
      await this.fetchDocuments()
      return result
    }
  }
})
