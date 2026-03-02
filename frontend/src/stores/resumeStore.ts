import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Resume } from '@/types'
import { resumeService } from '@/services/resumeService'

export const useResumeStore = defineStore('resume', () => {
  const resumes = ref<Resume[]>([])
  const loading = ref(false)

  async function fetchResumes() {
    loading.value = true
    try {
      const res = await resumeService.getList()
      resumes.value = res.data.data
    } finally {
      loading.value = false
    }
  }

  async function uploadResume(file: File, isDefault = false) {
    const res = await resumeService.upload(file, isDefault)
    resumes.value.unshift(res.data.data)
    return res.data.data
  }

  async function setDefault(id: number) {
    await resumeService.setDefault(id)
    resumes.value.forEach((r) => {
      r.isDefault = r.id === id
    })
  }

  async function deleteResume(id: number) {
    await resumeService.delete(id)
    resumes.value = resumes.value.filter((r) => r.id !== id)
  }

  function getDefaultResume() {
    return resumes.value.find((r) => r.isDefault) || resumes.value[0] || null
  }

  return {
    resumes,
    loading,
    fetchResumes,
    uploadResume,
    setDefault,
    deleteResume,
    getDefaultResume,
  }
})
