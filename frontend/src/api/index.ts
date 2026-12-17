import http from './http'
import type {
  AnnouncementItem,
  ApiResponse,
  AuthResponse,
  BannerItem,
  Category,
  CreditLevelInfo,
  CreditLogItem,
  CreditOverview,
  DashboardStats,
  ExchangeDetail,
  ExchangeMessage,
  ExchangeOrder,
  ItemDetail,
  ItemSummary,
  MatchRecommendationResponse,
  NotificationItem,
  PageResult,
  PublicUser,
  ReportItem,
  ReviewItem,
  SystemConfigItem,
  Tag,
  UserProfile
} from '@/types'

export const authApi = {
  register: (data: {
    studentNo: string
    nickname: string
    password: string
    phone?: string
    contactInfo?: string
    campus?: string
  }) => http.post<any, ApiResponse<AuthResponse>>('/auth/register', data),
  login: (data: { studentNo: string; password: string }) =>
    http.post<any, ApiResponse<AuthResponse>>('/auth/login', data),
  logout: (refreshToken?: string | null) =>
    http.post<any, ApiResponse<void>>('/auth/logout', { refreshToken: refreshToken || '' }),
  me: () => http.get<any, ApiResponse<UserProfile>>('/auth/me')
}

export const userApi = {
  getMe: () => http.get<any, ApiResponse<UserProfile>>('/users/me'),
  updateMe: (data: {
    nickname: string
    avatar?: string
    phone?: string
    contactInfo?: string
    campus?: string
    bio?: string
  }) => http.put<any, ApiResponse<UserProfile>>('/users/me', data),
  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    http.put<any, ApiResponse<void>>('/users/me/password', data),
  submitCert: (data: { realName: string; college: string; certImage: string }) =>
    http.post<any, ApiResponse<UserProfile>>('/users/me/certification', data),
  getPublic: (id: number) => http.get<any, ApiResponse<PublicUser>>(`/users/${id}/public`),
  getReviews: (id: number, page = 1, size = 10) =>
    http.get<any, ApiResponse<PageResult<ReviewItem>>>(`/users/${id}/reviews`, { params: { page, size } })
}

export const fileApi = {
  upload: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return http.post<any, ApiResponse<{ url: string }>>('/files/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export const publicApi = {
  categories: () => http.get<any, ApiResponse<Category[]>>('/categories'),
  tags: (categoryId?: number) => http.get<any, ApiResponse<Tag[]>>('/tags', { params: { categoryId } }),
  banners: () => http.get<any, ApiResponse<BannerItem[]>>('/public/banners'),
  announcements: () => http.get<any, ApiResponse<AnnouncementItem[]>>('/public/announcements'),
  creditLevels: () => http.get<any, ApiResponse<CreditLevelInfo[]>>('/credit/levels')
}

export const itemApi = {
  plaza: (params: {
    categoryId?: number | null
    conditionLevel?: string | null
    tagId?: number | null
    keyword?: string
    sort?: string
    page?: number
    size?: number
  }) => http.get<any, ApiResponse<PageResult<ItemSummary>>>('/items', { params }),
  detail: (id: number) => http.get<any, ApiResponse<ItemDetail>>(`/items/${id}`),
  publish: (data: {
    title: string
    categoryId: number
    conditionLevel: string
    description: string
    desiredDesc: string
    images: string[]
    ownTagIds?: number[]
    desiredTagIds?: number[]
    customOwnTags?: string[]
    customDesiredTags?: string[]
  }) => http.post<any, ApiResponse<ItemDetail>>('/items', data),
  update: (id: number, data: any) => http.put<any, ApiResponse<ItemDetail>>(`/items/${id}`, data),
  toggleShelf: (id: number, onShelf: boolean) =>
    http.patch<any, ApiResponse<ItemSummary>>(`/items/${id}/shelf`, { onShelf }),
  remove: (id: number) => http.delete<any, ApiResponse<void>>(`/items/${id}`),
  myItems: (params: { status?: string | null; page?: number; size?: number }) =>
    http.get<any, ApiResponse<PageResult<ItemSummary>>>('/items/my', { params }),
  myTradable: () => http.get<any, ApiResponse<ItemSummary[]>>('/items/my/tradable'),
  favorite: (id: number) => http.post<any, ApiResponse<void>>(`/items/${id}/favorite`),
  unfavorite: (id: number) => http.delete<any, ApiResponse<void>>(`/items/${id}/favorite`),
  myFavorites: (page = 1, size = 12) =>
    http.get<any, ApiResponse<PageResult<ItemSummary>>>('/items/favorites', { params: { page, size } }),
  recommendations: (limit = 12) =>
    http.get<any, ApiResponse<MatchRecommendationResponse>>('/items/recommendations', { params: { limit } })
}

export const exchangeApi = {
  create: (data: { targetItemId: number; offerItemId: number; message?: string }) =>
    http.post<any, ApiResponse<ExchangeDetail>>('/exchanges', data),
  myList: (params: { role?: string; status?: string | null; page?: number; size?: number }) =>
    http.get<any, ApiResponse<PageResult<ExchangeOrder>>>('/exchanges/my', { params }),
  detail: (id: number) => http.get<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}`),
  sendMessage: (id: number, content: string) =>
    http.post<any, ApiResponse<ExchangeMessage>>(`/exchanges/${id}/messages`, { content }),
  accept: (id: number, reason?: string) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/accept`, { reason }),
  reject: (id: number, reason?: string) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/reject`, { reason }),
  cancel: (id: number, reason?: string) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/cancel`, { reason }),
  confirm: (id: number) => http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/confirm`),
  meetup: (id: number, data: { meetupTime: string; meetupLocation: string; meetupNote?: string }) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/meetup`, data),
  verifyCode: (id: number, verifyCode: string) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/verify-code`, { verifyCode }),
  complete: (id: number) => http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/complete`),
  dispute: (id: number, reason: string) =>
    http.post<any, ApiResponse<ExchangeDetail>>(`/exchanges/${id}/dispute`, { reason }),
  submitReview: (id: number, data: { rating: number; conditionMatch: number; comment?: string }) =>
    http.post<any, ApiResponse<ReviewItem>>(`/exchanges/${id}/reviews`, data)
}

export const creditApi = {
  overview: () => http.get<any, ApiResponse<CreditOverview>>('/credit/overview'),
  logs: (page = 1, size = 15) =>
    http.get<any, ApiResponse<PageResult<CreditLogItem>>>('/credit/logs', { params: { page, size } })
}

export const notificationApi = {
  list: (params: { unreadOnly?: boolean; page?: number; size?: number }) =>
    http.get<any, ApiResponse<PageResult<NotificationItem>>>('/notifications', { params }),
  unreadCount: () => http.get<any, ApiResponse<{ count: number }>>('/notifications/unread-count'),
  markRead: (id: number) => http.put<any, ApiResponse<void>>(`/notifications/${id}/read`),
  markAllRead: () => http.put<any, ApiResponse<{ updated: number }>>('/notifications/read-all')
}

export const reportApi = {
  create: (data: {
    targetType: 'ITEM' | 'USER' | 'REVIEW'
    targetId: number
    reasonCategory: string
    description: string
    evidenceImage?: string
  }) => http.post<any, ApiResponse<ReportItem>>('/reports', data),
  myList: (page = 1, size = 10) =>
    http.get<any, ApiResponse<PageResult<ReportItem>>>('/reports/my', { params: { page, size } })
}

export const adminApi = {
  dashboard: (days = 14) =>
    http.get<any, ApiResponse<DashboardStats>>('/admin/stats/dashboard', { params: { days } }),
  users: (params: any) => http.get<any, ApiResponse<PageResult<UserProfile>>>('/admin/users', { params }),
  updateUserStatus: (id: number, data: { status: 'ACTIVE' | 'DISABLED'; reason?: string }) =>
    http.patch<any, ApiResponse<UserProfile>>(`/admin/users/${id}/status`, data),
  auditCert: (id: number, data: { approved: boolean; rejectReason?: string }) =>
    http.post<any, ApiResponse<UserProfile>>(`/admin/users/${id}/certification/audit`, data),
  adjustCredit: (id: number, data: { delta: number; reason: string }) =>
    http.post<any, ApiResponse<UserProfile>>(`/admin/users/${id}/credit/adjust`, data),

  categories: () => http.get<any, ApiResponse<Category[]>>('/admin/categories'),
  createCategory: (data: any) => http.post<any, ApiResponse<Category>>('/admin/categories', data),
  updateCategory: (id: number, data: any) => http.put<any, ApiResponse<Category>>(`/admin/categories/${id}`, data),
  deleteCategory: (id: number) => http.delete<any, ApiResponse<void>>(`/admin/categories/${id}`),

  tags: () => http.get<any, ApiResponse<Tag[]>>('/admin/tags'),
  createTag: (data: any) => http.post<any, ApiResponse<Tag>>('/admin/tags', data),
  updateTag: (id: number, data: any) => http.put<any, ApiResponse<Tag>>(`/admin/tags/${id}`, data),
  deleteTag: (id: number) => http.delete<any, ApiResponse<void>>(`/admin/tags/${id}`),

  items: (params: any) => http.get<any, ApiResponse<PageResult<ItemSummary>>>('/admin/items', { params }),
  auditItem: (id: number, data: { approved: boolean; remark?: string }) =>
    http.post<any, ApiResponse<ItemSummary>>(`/admin/items/${id}/audit`, data),
  forceOffShelf: (id: number, reason: string) =>
    http.post<any, ApiResponse<ItemSummary>>(`/admin/items/${id}/force-off-shelf`, { reason }),

  orders: (params: any) => http.get<any, ApiResponse<PageResult<ExchangeOrder>>>('/admin/orders', { params }),
  orderDetail: (id: number) => http.get<any, ApiResponse<ExchangeDetail>>(`/admin/orders/${id}`),
  arbitrateOrder: (
    id: number,
    data: {
      liableParty: 'NONE' | 'INITIATOR' | 'RECIPIENT'
      creditPenalty?: number
      forceOffShelfLiableItem?: boolean
      arbitrationResult: string
    }
  ) => http.post<any, ApiResponse<ExchangeOrder>>(`/admin/orders/${id}/arbitrate`, data),

  reviews: (params: any) => http.get<any, ApiResponse<PageResult<ReviewItem>>>('/admin/reviews', { params }),
  auditReview: (id: number, data: { status: 'VISIBLE' | 'HIDDEN'; auditRemark?: string }) =>
    http.patch<any, ApiResponse<ReviewItem>>(`/admin/reviews/${id}/audit`, data),

  reports: (params: any) => http.get<any, ApiResponse<PageResult<ReportItem>>>('/admin/reports', { params }),
  handleReport: (
    id: number,
    data: {
      status: 'RESOLVED' | 'DISMISSED'
      handleAction?: string
      creditPenalty?: number
      handleResult: string
    }
  ) => http.post<any, ApiResponse<ReportItem>>(`/admin/reports/${id}/handle`, data),

  banners: () => http.get<any, ApiResponse<BannerItem[]>>('/admin/banners'),
  createBanner: (data: any) => http.post<any, ApiResponse<BannerItem>>('/admin/banners', data),
  updateBanner: (id: number, data: any) => http.put<any, ApiResponse<BannerItem>>(`/admin/banners/${id}`, data),
  deleteBanner: (id: number) => http.delete<any, ApiResponse<void>>(`/admin/banners/${id}`),

  announcements: () => http.get<any, ApiResponse<AnnouncementItem[]>>('/admin/announcements'),
  createAnnouncement: (data: any) => http.post<any, ApiResponse<AnnouncementItem>>('/admin/announcements', data),
  updateAnnouncement: (id: number, data: any) =>
    http.put<any, ApiResponse<AnnouncementItem>>(`/admin/announcements/${id}`, data),
  deleteAnnouncement: (id: number) => http.delete<any, ApiResponse<void>>(`/admin/announcements/${id}`),

  configs: () => http.get<any, ApiResponse<SystemConfigItem[]>>('/admin/configs'),
  updateConfigs: (configs: Record<string, string>) =>
    http.put<any, ApiResponse<SystemConfigItem[]>>('/admin/configs', { configs })
}
