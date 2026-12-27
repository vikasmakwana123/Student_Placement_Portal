import apiClient from './apiClient'

async function getData(request) {
  const { data } = await request
  return data.data
}

export function getCompanyProfile() {
  return getData(apiClient.get('/company/profile'))
}

export function updateCompanyProfile(details) {
  return getData(apiClient.put('/company/profile', details))
}

export function getCompanyCollegeRequests() {
  return getData(apiClient.get('/company/college-requests'))
}

export function requestCollegeAccess(collegeId) {
  return getData(apiClient.post('/company/college-requests', { college_id: Number(collegeId) }))
}

export function getVisibilityColleges() {
  return getData(apiClient.get('/company/job-visibility/colleges'))
}

export function getCompanyJobs() {
  return getData(apiClient.get('/company/jobs'))
}

export function createCompanyJob(details) {
  return getData(apiClient.post('/company/jobs', details))
}

export function updateCompanyJob(details) {
  return getData(apiClient.put('/company/jobs', details))
}

export function closeCompanyJob(jobId) {
  return getData(apiClient.delete('/company/jobs', { data: { job_id: jobId } }))
}

export function getCompanyApplicants(jobId) {
  return getData(apiClient.post('/company/jobs/applicants', { job_id: jobId }))
}

export function updateApplicationStatus(details) {
  return getData(apiClient.put('/company/applications/status', details))
}

export function scheduleCompanyInterview(details) {
  return getData(apiClient.post('/company/interviews', details))
}

export function updateCompanyInterview(details) {
  return getData(apiClient.put('/company/interviews', details))
}

export async function downloadApplicantResume(applicationId) {
  const { data } = await apiClient.get(
    `/company/applications/${applicationId}/resume`,
    { responseType: 'blob' },
  )
  return data
}
