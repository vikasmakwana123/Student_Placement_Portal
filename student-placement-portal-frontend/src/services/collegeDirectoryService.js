import apiClient from './apiClient'

export async function verifyCollege(collegeId) {
  const { data } = await apiClient.get('/colleges/verify', {
    params: { college_id: collegeId },
  })
  return data.data
}
