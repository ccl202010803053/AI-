import http from './http'

export const getDashboardDataApi = () => http.get('/api/dashboard/overview')
export const getAnnouncementsApi = () => http.get('/api/dashboard/announcements')
