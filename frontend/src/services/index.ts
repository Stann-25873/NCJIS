import api, { cleanParams } from './api';
import type {
  AppNotification,
  AuditLog,
  AuditQuery,
  AuthResponse,
  ChangePasswordRequest,
  CourtDecision,
  CourtHearing,
  CreateDecisionRequest,
  CreateHearingRequest,
  CreateInvestigationRequest,
  CreateMovementRequest,
  CreatePrisonerRequest,
  CreateReportRequest,
  CreateUserRequest,
  Dashboard,
  Evidence,
  Interrogation,
  Investigation,
  InvestigationStatus,
  JudicialCase,
  CaseStatus,
  LoginRequest,
  PageQuery,
  PageResponse,
  Participant,
  Person,
  Prisoner,
  PrisonerMovement,
  PrisonerQuery,
  RegisterRequest,
  Report,
  ReportQuery,
  RoleCode,
  TransferRequest,
  UpdateCaseRequest,
  UpdateInvestigationRequest,
  UpdatePrisonerRequest,
  UpdateReportStatusRequest,
  UpdateUserRequest,
  User,
} from '@/types';

/**
 * One thin function per endpoint. Everything here returns the parsed body and lets
 * the error bubble: callers decide how to present a failure, and `errorMessage`
 * turns it into text.
 */

// --- auth -------------------------------------------------------------

export const authService = {
  login: (body: LoginRequest) => api.post<AuthResponse>('/auth/login', body).then((r) => r.data),

  register: (body: RegisterRequest) =>
    api.post<AuthResponse>('/auth/register', body).then((r) => r.data),

  me: () => api.get<User>('/auth/me').then((r) => r.data),

  logout: () => api.post('/auth/logout').then(() => undefined),

  changePassword: (body: ChangePasswordRequest) =>
    api.put('/auth/change-password', body).then(() => undefined),
};

// --- users ------------------------------------------------------------

export const userService = {
  list: (params: PageQuery & { search?: string }) =>
    api.get<PageResponse<User>>('/users', { params: cleanParams(params) }).then((r) => r.data),

  byRole: (role: RoleCode) =>
    api.get<User[]>('/users/by-role', { params: { role } }).then((r) => r.data),

  get: (id: string) => api.get<User>(`/users/${id}`).then((r) => r.data),

  create: (body: CreateUserRequest) => api.post<User>('/users', body).then((r) => r.data),

  update: (id: string, body: UpdateUserRequest) =>
    api.put<User>(`/users/${id}`, body).then((r) => r.data),

  updateRoles: (id: string, roles: RoleCode[]) =>
    api.put<User>(`/users/${id}/roles`, { roles }).then((r) => r.data),

  deactivate: (id: string) => api.delete(`/users/${id}`).then(() => undefined),
};

// --- reports ----------------------------------------------------------

export const reportService = {
  list: (params: PageQuery) =>
    api.get<PageResponse<Report>>('/reports', { params: cleanParams(params) }).then((r) => r.data),

  search: (params: ReportQuery) =>
    api
      .get<PageResponse<Report>>('/reports/search', { params: cleanParams(params) })
      .then((r) => r.data),

  get: (id: string) => api.get<Report>(`/reports/${id}`).then((r) => r.data),

  create: (body: CreateReportRequest) => api.post<Report>('/reports', body).then((r) => r.data),

  update: (id: string, body: CreateReportRequest) =>
    api.put<Report>(`/reports/${id}`, body).then((r) => r.data),

  updateStatus: (id: string, body: UpdateReportStatusRequest) =>
    api.put<Report>(`/reports/${id}/status`, body).then((r) => r.data),
};

// --- investigations ---------------------------------------------------

export const investigationService = {
  list: (params: PageQuery & { status?: InvestigationStatus | '' }) =>
    api
      .get<PageResponse<Investigation>>('/investigations', { params: cleanParams(params) })
      .then((r) => r.data),

  get: (id: string) => api.get<Investigation>(`/investigations/${id}`).then((r) => r.data),

  create: (body: CreateInvestigationRequest) =>
    api.post<Investigation>('/investigations', body).then((r) => r.data),

  update: (id: string, body: UpdateInvestigationRequest) =>
    api.put<Investigation>(`/investigations/${id}`, body).then((r) => r.data),

  assign: (id: string, leadInvestigatorId: string) =>
    api
      .put<Investigation>(`/investigations/${id}/assign`, { leadInvestigatorId })
      .then((r) => r.data),

  transfer: (id: string, body: TransferRequest) =>
    api.put<JudicialCase>(`/investigations/${id}/transfer`, body).then((r) => r.data),

  participants: (id: string) =>
    api.get<Participant[]>(`/investigations/${id}/participants`).then((r) => r.data),

  addParticipant: (id: string, body: { userId: string; role: string }) =>
    api.post<Participant>(`/investigations/${id}/participants`, body).then((r) => r.data),

  suspects: (id: string) => api.get<Person[]>(`/investigations/${id}/suspects`).then((r) => r.data),

  addSuspect: (id: string, body: Record<string, unknown>) =>
    api.post<Person>(`/investigations/${id}/suspects`, body).then((r) => r.data),

  victims: (id: string) => api.get<Person[]>(`/investigations/${id}/victims`).then((r) => r.data),

  addVictim: (id: string, body: Record<string, unknown>) =>
    api.post<Person>(`/investigations/${id}/victims`, body).then((r) => r.data),

  witnesses: (id: string) =>
    api.get<Person[]>(`/investigations/${id}/witnesses`).then((r) => r.data),

  addWitness: (id: string, body: Record<string, unknown>) =>
    api.post<Person>(`/investigations/${id}/witnesses`, body).then((r) => r.data),

  evidence: (id: string) => api.get<Evidence[]>(`/investigations/${id}/evidence`).then((r) => r.data),

  addEvidence: (id: string, body: Record<string, unknown>) =>
    api.post<Evidence>(`/investigations/${id}/evidence`, body).then((r) => r.data),

  interrogations: (id: string) =>
    api.get<Interrogation[]>(`/investigations/${id}/interrogations`).then((r) => r.data),

  addInterrogation: (id: string, body: Record<string, unknown>) =>
    api.post<Interrogation>(`/investigations/${id}/interrogations`, body).then((r) => r.data),
};

// --- judicial ---------------------------------------------------------

export const caseService = {
  list: (params: PageQuery & { status?: CaseStatus | '' }) =>
    api
      .get<PageResponse<JudicialCase>>('/cases', { params: cleanParams(params) })
      .then((r) => r.data),

  get: (id: string) => api.get<JudicialCase>(`/cases/${id}`).then((r) => r.data),

  update: (id: string, body: UpdateCaseRequest) =>
    api.put<JudicialCase>(`/cases/${id}`, body).then((r) => r.data),

  hearings: (id: string) => api.get<CourtHearing[]>(`/cases/${id}/audiences`).then((r) => r.data),

  addHearing: (id: string, body: CreateHearingRequest) =>
    api.post<CourtHearing>(`/cases/${id}/audiences`, body).then((r) => r.data),

  decisions: (id: string) => api.get<CourtDecision[]>(`/cases/${id}/decisions`).then((r) => r.data),

  addDecision: (id: string, body: CreateDecisionRequest) =>
    api.post<CourtDecision>(`/cases/${id}/decisions`, body).then((r) => r.data),
};

// --- prison -----------------------------------------------------------

export const prisonerService = {
  list: (params: PrisonerQuery) =>
    api
      .get<PageResponse<Prisoner>>('/prisoners', { params: cleanParams(params) })
      .then((r) => r.data),

  get: (id: string) => api.get<Prisoner>(`/prisoners/${id}`).then((r) => r.data),

  create: (body: CreatePrisonerRequest) => api.post<Prisoner>('/prisoners', body).then((r) => r.data),

  update: (id: string, body: UpdatePrisonerRequest) =>
    api.put<Prisoner>(`/prisoners/${id}`, body).then((r) => r.data),

  movements: (id: string) =>
    api.get<PrisonerMovement[]>(`/prisoners/${id}/movements`).then((r) => r.data),

  addMovement: (id: string, body: CreateMovementRequest) =>
    api.post<PrisonerMovement>(`/prisoners/${id}/movements`, body).then((r) => r.data),

  release: (id: string, body: { releasedAt?: string; notes?: string }) =>
    api.put<Prisoner>(`/prisoners/${id}/release`, body).then((r) => r.data),
};

// --- notifications ----------------------------------------------------

export const notificationService = {
  list: (params: PageQuery & { unreadOnly?: boolean }) =>
    api
      .get<PageResponse<AppNotification>>('/notifications', { params: cleanParams(params) })
      .then((r) => r.data),

  unreadCount: () =>
    api.get<{ unread: number }>('/notifications/unread-count').then((r) => r.data.unread),

  markRead: (id: string) =>
    api.put<AppNotification>(`/notifications/${id}/read`).then((r) => r.data),

  markAllRead: () => api.put<{ message: string }>('/notifications/read-all').then((r) => r.data),
};

// --- audit ------------------------------------------------------------

export const auditService = {
  list: (params: AuditQuery) =>
    api.get<PageResponse<AuditLog>>('/audit-logs', { params: cleanParams(params) }).then((r) => r.data),
};

// --- dashboards -------------------------------------------------------

export const dashboardService = {
  superAdmin: () => api.get<Dashboard>('/dashboard/super-admin').then((r) => r.data),
  police: () => api.get<Dashboard>('/dashboard/police').then((r) => r.data),
  judicial: () => api.get<Dashboard>('/dashboard/judicial').then((r) => r.data),
  prison: () => api.get<Dashboard>('/dashboard/prison').then((r) => r.data),
};
