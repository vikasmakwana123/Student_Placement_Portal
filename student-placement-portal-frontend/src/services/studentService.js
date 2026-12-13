import apiClient from './apiClient'

async function getData(request) {
  const { data } = await request
  return data.data
}

export function getStudentProfile() {
  return getData(apiClient.get('/student/profile'))
}

export function updateStudentProfile(details) {
  return getData(apiClient.put('/student/profile', details))
}

export function uploadStudentResume(file) {
  const formData = new FormData()
  formData.append('file', file)
  return getData(apiClient.post('/student/resume', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }))
}

export async function downloadStudentResume(resumeUrl) {
  const apiPath = resumeUrl.replace(/^\/api\/v1/, '')
  const { data } = await apiClient.get(apiPath, { responseType: 'blob' })
  return data
}

export function saveStudentSkill(details) {
  return getData(apiClient.post('/student/skills', details))
}

export function deleteStudentSkill(skillId) {
  return getData(apiClient.delete('/student/skills', {
    data: { skill_id: skillId },
  }))
}

export function getStudentJobs(filters = {}) {
  const params = {}
  if (filters.job_type) params.job_type = filters.job_type
  if (filters.location) params.location = filters.location
  if (filters.min_salary) params.min_salary = filters.min_salary
  if (filters.search) params.search = filters.search
  return getData(apiClient.get('/student/jobs', { params }))
}

export function getStudentSkillGap(jobId) {
  return getData(apiClient.post('/student/jobs/skill-gap', { job_id: jobId }))
}

export function applyToStudentJob(jobId) {
  return getData(apiClient.post('/student/applications', { job_id: jobId }))
}

export function getStudentApplications() {
  return getData(apiClient.get('/student/applications'))
}
