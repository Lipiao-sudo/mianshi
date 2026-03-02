import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Company, CompanyRequest } from '@/types'
import { companyService } from '@/services/companyService'

export const useCompanyStore = defineStore('company', () => {
  const companies = ref<Company[]>([])
  const loading = ref(false)

  async function fetchCompanies() {
    loading.value = true
    try {
      const res = await companyService.getList()
      companies.value = res.data.data
    } finally {
      loading.value = false
    }
  }

  async function createCompany(data: CompanyRequest) {
    const res = await companyService.create(data)
    companies.value.unshift(res.data.data)
    return res.data.data
  }

  async function updateCompany(id: number, data: CompanyRequest) {
    const res = await companyService.update(id, data)
    const idx = companies.value.findIndex((c) => c.id === id)
    if (idx !== -1) {
      companies.value[idx] = res.data.data
    }
    return res.data.data
  }

  async function deleteCompany(id: number) {
    await companyService.delete(id)
    companies.value = companies.value.filter((c) => c.id !== id)
  }

  return {
    companies,
    loading,
    fetchCompanies,
    createCompany,
    updateCompany,
    deleteCompany,
  }
})
