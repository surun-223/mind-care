import request from '../utils/request'

export const authApi = {
  login: data => request.post('/auth/login', data),
  register: data => request.post('/auth/register', data),
  me: () => request.get('/auth/me'),
  updateProfile: data => request.put('/auth/profile', data)
}

export const userApi = {
  page: params => request.get('/user/page', { params }),
  update: data => request.put('/user', data),
  remove: id => request.delete(`/user/${id}`),
  certify: (id, certification) => request.put(`/user/certify/${id}`, null, { params: { certification } }),
  permissions: () => request.get('/user/permissions'),
  adminCode: () => request.get('/user/admin-code'),
  updateAdminCode: code => request.put('/user/admin-code', { code })
}

export const appointmentApi = {
  counselors: () => request.get('/appointment/counselors'),
  schedules: params => request.get('/appointment/schedules', { params }),
  saveSchedule: data => request.post('/appointment/schedule', data),
  deleteSchedule: id => request.delete(`/appointment/schedule/${id}`),
  book: data => request.post('/appointment/book', data),
  page: params => request.get('/appointment/page', { params }),
  audit: data => request.post('/appointment/audit', data),
  detail: id => request.get(`/appointment/${id}`),
  review: data => request.post('/appointment/review', data),
  reviews: counselorId => request.get(`/appointment/reviews/${counselorId}`)
}

export const assessmentApi = {
  scales: () => request.get('/assessment/scales'),
  scale: id => request.get(`/assessment/scale/${id}`),
  submit: data => request.post('/assessment/submit', data),
  reports: params => request.get('/assessment/reports', { params }),
  report: id => request.get(`/assessment/report/${id}`),
  exportReport: id => request.get(`/assessment/report/${id}/export`),
  answers: recordId => request.get(`/assessment/answers/${recordId}`),
  saveScale: data => request.post('/assessment/scale/save', data),
  setScaleStatus: (id, status) => request.post(`/assessment/scale/status/${id}`, null, { params: { status } })
}

export const articleApi = {
  categories: () => request.get('/article/categories'),
  list: params => request.get('/article/list', { params }),
  detail: id => request.get(`/article/${id}`),
  save: data => request.post('/article/save', data),
  offline: id => request.post(`/article/offline/${id}`)
}

export const confessionApi = {
  publish: data => request.post('/confession/publish', data),
  list: params => request.get('/confession/list', { params }),
  detail: id => request.get(`/confession/${id}`),
  reply: data => request.post('/confession/reply', data),
  remove: id => request.delete(`/confession/${id}`),
  risks: () => request.get('/confession/risks'),
  myRisk: () => request.get('/confession/my-risk'),
  handleRisk: id => request.post(`/confession/risk/${id}/handle`),
  hide: id => request.post(`/confession/hide/${id}`)
}

export const statisticsApi = {
  overview: params => request.get('/statistics/overview', { params })
}

export const fileApi = {
  upload: (file, businessType = 'COMMON') => {
    const form = new FormData()
    form.append('file', file)
    form.append('businessType', businessType)
    return request.post('/file/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}
