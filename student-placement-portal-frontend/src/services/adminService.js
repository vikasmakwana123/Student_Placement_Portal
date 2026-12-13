import apiClient from './apiClient'

async function getData(request) {
  const { data } = await request
  return data.data
}

export function getAdminAnalytics() {
  return getData(apiClient.get('/admin/analytics'))
}

export function getColleges(approvalStatus) {
  return getData(apiClient.get('/admin/colleges', {
    params: approvalStatus ? { approval_status: approvalStatus } : {},
  }))
}

export function createCollege(details) {
  return getData(apiClient.post('/admin/colleges', details))
}

export function decideCollege(details) {
  return getData(apiClient.put('/admin/colleges/decision', details))
}

export function deleteCollege(collegeId) {
  return getData(apiClient.delete('/admin/colleges', {
    data: { college_id: collegeId },
  }))
}
