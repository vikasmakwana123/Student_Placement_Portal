import apiClient from './apiClient'

async function getData(request) {
  const { data } = await request
  return data.data
}

export function getCollegeProfile() {
  return getData(apiClient.get('/college/profile'))
}

export function getCollegeAnalytics() {
  return getData(apiClient.get('/college/analytics'))
}

export function getDepartments() {
  return getData(apiClient.get('/college/departments'))
}

export function createDepartment(details) {
  return getData(apiClient.post('/college/departments', details))
}

export function deleteDepartment(departmentId) {
  return getData(apiClient.delete('/college/departments', {
    data: { dept_id: departmentId },
  }))
}

export function getCompanyRequests() {
  return getData(apiClient.get('/college/companies'))
}

export function decideCompany(details) {
  return getData(apiClient.put('/college/companies/decision', details))
}

export function decideStudent(details) {
  return getData(apiClient.put('/college/students/decision', details))
}

export function getCollegeStudents(filters) {
  const params = {}
  if (filters.dept_id) params.dept_id = filters.dept_id
  if (filters.placement_status) params.placement_status = filters.placement_status
  return getData(apiClient.get('/college/students', { params }))
}
