/**
 * The API contract, as TypeScript.
 *
 * Every type here mirrors a record in the backend's `com.ncjis.dto` package. Enum
 * members are string unions rather than TypeScript `enum`s: the values on the wire
 * are the PostgreSQL enum labels, and a union keeps them literally identical to
 * what the server sends instead of introducing a parallel numbering.
 */

// --- enumerations -----------------------------------------------------

export const ROLES = [
  'SUPER_ADMIN',
  'CITIZEN',
  'POLICE_OFFICER',
  'INVESTIGATOR',
  'JUDGE',
  'PROSECUTOR',
  'PRISON_ADMIN',
  'PRISON_OFFICER',
] as const;
export type RoleCode = (typeof ROLES)[number];

export const REPORT_CATEGORIES = [
  'THEFT',
  'ASSAULT',
  'HOMICIDE',
  'FRAUD',
  'CYBERCRIME',
  'DRUG_OFFENSE',
  'TRAFFIC_OFFENSE',
  'VANDALISM',
  'DOMESTIC_VIOLENCE',
  'KIDNAPPING',
  'CORRUPTION',
  'OTHER',
] as const;
export type ReportCategory = (typeof REPORT_CATEGORIES)[number];

export const REPORT_STATUSES = [
  'SUBMITTED',
  'UNDER_REVIEW',
  'ACCEPTED',
  'REJECTED',
  'IN_INVESTIGATION',
  'CLOSED',
] as const;
export type ReportStatus = (typeof REPORT_STATUSES)[number];

export const INVESTIGATION_STATUSES = [
  'OPEN',
  'IN_PROGRESS',
  'PENDING_REVIEW',
  'SUSPENDED',
  'TRANSFERRED',
  'CLOSED',
] as const;
export type InvestigationStatus = (typeof INVESTIGATION_STATUSES)[number];

export const PARTICIPANT_ROLES = [
  'LEAD_INVESTIGATOR',
  'INVESTIGATOR',
  'FORENSIC_ANALYST',
  'SUPPORT_OFFICER',
  'OBSERVER',
] as const;
export type ParticipantRole = (typeof PARTICIPANT_ROLES)[number];

export const EVIDENCE_TYPES = [
  'PHYSICAL',
  'DIGITAL',
  'DOCUMENT',
  'PHOTO',
  'VIDEO',
  'AUDIO',
  'BIOLOGICAL',
  'TESTIMONY',
  'OTHER',
] as const;
export type EvidenceType = (typeof EVIDENCE_TYPES)[number];

export const CASE_STATUSES = [
  'FILED',
  'UNDER_REVIEW',
  'SCHEDULED',
  'IN_TRIAL',
  'DECIDED',
  'APPEALED',
  'DISMISSED',
  'CLOSED',
] as const;
export type CaseStatus = (typeof CASE_STATUSES)[number];

export const SENTENCE_TYPES = [
  'ACQUITTAL',
  'DISMISSAL',
  'FINE',
  'PROBATION',
  'COMMUNITY_SERVICE',
  'SUSPENDED_SENTENCE',
  'IMPRISONMENT',
  'LIFE_IMPRISONMENT',
] as const;
export type SentenceType = (typeof SENTENCE_TYPES)[number];

export const HEARING_TYPES = [
  'ARRAIGNMENT',
  'PRELIMINARY',
  'TRIAL',
  'SENTENCING',
  'APPEAL',
  'MOTION',
] as const;
export type HearingType = (typeof HEARING_TYPES)[number];

export const HEARING_STATUSES = ['SCHEDULED', 'HELD', 'ADJOURNED', 'CANCELLED'] as const;
export type HearingStatus = (typeof HEARING_STATUSES)[number];

export const PRISONER_STATUSES = [
  'INCARCERATED',
  'ON_PAROLE',
  'TRANSFERRED',
  'RELEASED',
  'DECEASED',
  'ESCAPED',
] as const;
export type PrisonerStatus = (typeof PRISONER_STATUSES)[number];

export const MOVEMENT_TYPES = [
  'ADMISSION',
  'TRANSFER',
  'COURT_APPEARANCE',
  'MEDICAL',
  'PAROLE',
  'RELEASE',
  'RETURN',
] as const;
export type MovementType = (typeof MOVEMENT_TYPES)[number];

export type NotificationType = 'INFO' | 'ASSIGNMENT' | 'STATUS_CHANGE' | 'DECISION' | 'ALERT';

// --- envelopes --------------------------------------------------------

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface FieldViolation {
  field: string;
  message: string;
}

/** The single error shape every failing endpoint returns. */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  details?: FieldViolation[];
}

// --- authentication and users -----------------------------------------

export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone?: string;
  badgeNumber?: string;
  enabled: boolean;
  roles: RoleCode[];
  createdAt: string;
  updatedAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  /** Token lifetime in seconds. */
  expiresIn: number;
  user: User;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phone?: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface CreateUserRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phone?: string;
  badgeNumber?: string;
  roles: RoleCode[];
}

export interface UpdateUserRequest {
  firstName: string;
  lastName: string;
  phone?: string;
  badgeNumber?: string;
  enabled?: boolean;
}

// --- reports ----------------------------------------------------------

export interface Report {
  id: string;
  reference: string;
  citizenId: string;
  citizenName?: string;
  category: ReportCategory;
  title: string;
  description: string;
  location: string;
  dateIncident: string;
  status: ReportStatus;
  reviewNote?: string;
  reviewedById?: string;
  /** Set once the police open an investigation on this report. */
  investigationId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateReportRequest {
  category: ReportCategory;
  title: string;
  description: string;
  location: string;
  dateIncident: string;
}

export interface UpdateReportStatusRequest {
  status: ReportStatus;
  reviewNote?: string;
}

// --- investigations ---------------------------------------------------

export interface Investigation {
  id: string;
  reference: string;
  reportId: string;
  reportReference?: string;
  leadInvestigatorId?: string;
  leadInvestigatorName?: string;
  openedById: string;
  title: string;
  summary?: string;
  status: InvestigationStatus;
  openedAt: string;
  closedAt?: string;
  /** Set once the file has been transferred to the judiciary. */
  caseId?: string;
  participantCount: number;
  suspectCount: number;
  evidenceCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateInvestigationRequest {
  reportId: string;
  title: string;
  summary?: string;
  leadInvestigatorId?: string;
}

export interface UpdateInvestigationRequest {
  title: string;
  summary?: string;
  status: InvestigationStatus;
}

export interface Participant {
  id: string;
  investigationId: string;
  userId: string;
  userName?: string;
  userEmail?: string;
  role: ParticipantRole;
  assignedAt: string;
}

/** One read model serves suspects, victims and witnesses; each fills a different subset. */
export interface Person {
  id: string;
  investigationId: string;
  firstName: string;
  lastName: string;
  age?: number;
  contact?: string;
  nationalId?: string;
  description?: string;
  statement?: string;
  notes?: string;
  inCustody?: boolean;
  createdAt: string;
}

export interface Evidence {
  id: string;
  investigationId: string;
  collectedById?: string;
  collectedByName?: string;
  label: string;
  description?: string;
  type: EvidenceType;
  filePath?: string;
  collectedAt: string;
  createdAt: string;
}

export interface Interrogation {
  id: string;
  investigationId: string;
  suspectId: string;
  suspectName?: string;
  interviewerId: string;
  interviewerName?: string;
  conductedAt: string;
  durationMinutes: number;
  notes?: string;
}

export interface TransferRequest {
  caseTitle?: string;
  summary?: string;
  prosecutorId?: string;
  judgeId?: string;
}

// --- judicial ---------------------------------------------------------

export interface JudicialCase {
  id: string;
  reference: string;
  investigationId: string;
  investigationReference?: string;
  prosecutorId?: string;
  prosecutorName?: string;
  judgeId?: string;
  judgeName?: string;
  title: string;
  summary?: string;
  status: CaseStatus;
  filedAt: string;
  closedAt?: string;
  decisionCount: number;
  hearingCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface UpdateCaseRequest {
  title: string;
  summary?: string;
  status: CaseStatus;
  prosecutorId?: string;
  judgeId?: string;
}

export interface CourtDecision {
  id: string;
  caseId: string;
  judgeId?: string;
  judgeName?: string;
  decisionDate: string;
  sentenceType: SentenceType;
  sentenceLengthMonths?: number;
  fineAmount?: number;
  notes?: string;
  createdAt: string;
}

export interface CreateDecisionRequest {
  sentenceType: SentenceType;
  sentenceLengthMonths?: number;
  fineAmount?: number;
  decisionDate?: string;
  notes?: string;
}

export interface CourtHearing {
  id: string;
  caseId: string;
  judgeId?: string;
  judgeName?: string;
  type: HearingType;
  status: HearingStatus;
  scheduledAt: string;
  courtroom?: string;
  minutes?: string;
  createdAt: string;
}

export interface CreateHearingRequest {
  type: HearingType;
  scheduledAt: string;
  courtroom?: string;
  status?: HearingStatus;
  minutes?: string;
}

// --- prison -----------------------------------------------------------

export interface Prisoner {
  id: string;
  reference: string;
  caseId?: string;
  caseReference?: string;
  firstName: string;
  lastName: string;
  dateOfBirth?: string;
  sentenceStart: string;
  sentenceEnd?: string;
  facility: string;
  cell?: string;
  status: PrisonerStatus;
  releasedAt?: string;
  notes?: string;
  movementCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreatePrisonerRequest {
  caseId?: string;
  firstName: string;
  lastName: string;
  dateOfBirth?: string;
  sentenceStart: string;
  sentenceEnd?: string;
  facility: string;
  cell?: string;
  notes?: string;
}

export interface UpdatePrisonerRequest {
  firstName: string;
  lastName: string;
  sentenceEnd?: string;
  facility: string;
  cell?: string;
  status: PrisonerStatus;
  notes?: string;
}

export interface PrisonerMovement {
  id: string;
  prisonerId: string;
  recordedById?: string;
  recordedByName?: string;
  movementType: MovementType;
  fromFacility?: string;
  toFacility?: string;
  occurredAt: string;
  notes?: string;
}

export interface CreateMovementRequest {
  movementType: MovementType;
  toFacility?: string;
  occurredAt?: string;
  notes?: string;
}

// --- cross-cutting ----------------------------------------------------

export interface AppNotification {
  id: string;
  userId: string;
  type: NotificationType;
  entityType?: string;
  entityId?: string;
  message: string;
  read: boolean;
  readAt?: string;
  createdAt: string;
}

export interface AuditLog {
  id: number;
  userId?: string;
  userEmail?: string;
  action: string;
  entityType: string;
  entityId?: string;
  description?: string;
  oldValue?: string;
  newValue?: string;
  ipAddress?: string;
  occurredAt: string;
}

/**
 * Dashboard payloads are intentionally open-ended: `counters` holds the headline
 * numbers and `breakdowns` the per-enum distributions, so the backend can add a
 * statistic without a new endpoint or a change here.
 */
export interface Dashboard {
  scope: string;
  generatedAt: string;
  counters: Record<string, number>;
  breakdowns: Record<string, Record<string, number>>;
}

// --- query parameters -------------------------------------------------

export interface PageQuery {
  page?: number;
  size?: number;
  sort?: string;
}

export interface ReportQuery extends PageQuery {
  q?: string;
  status?: ReportStatus | '';
  category?: ReportCategory | '';
}

export interface PrisonerQuery extends PageQuery {
  q?: string;
  status?: PrisonerStatus | '';
  facility?: string;
}

export interface AuditQuery extends PageQuery {
  userId?: string;
  action?: string;
  entityType?: string;
  from?: string;
  to?: string;
}
