export type DocumentCategory = 'ACADEMIC_QUALIFICATION' | 'SUPPORTING_DOCUMENT';

export type ApplicationStatus =
  | 'DRAFT'
  | 'PENDING_SCHOOL_APPROVAL'
  | 'PENDING_INTEGRITY_UNIT'
  | 'PENDING_VC_OFFICE'
  | 'APPROVED'
  | 'REJECTED';

export type ServiceStatus = 'PERCUBAAN' | 'TELAH_DISAHKAN';

export type JobType =
  | 'KOMERSIAL'
  | 'PERTANIAN'
  | 'PROFESSIONAL'
  | 'SENDIRI_KELUARGA'
  | 'LAIN_LAIN';

export interface DocumentAttachment {
  id?: number;
  fileName: string;
  filePath?: string;
  fileType?: string;
  fileSize?: number;
  documentCategory: DocumentCategory;
  aiSummary?: string;
  uploadedAt?: string;
  applicationId?: number;
}

export interface ApplicationApplicant {
  id?: number;
  fullName?: string;
  email?: string;
  staffId?: string;
  department?: string;
  role?: string;
}

export interface ApprovalWorkflowLog {
  id?: number;
  applicationId: number;
  reviewerName: string;
  reviewerEmail: string;
  reviewerRole: string;
  action: 'APPROVE' | 'REJECT' | string;
  remarks?: string;
  decidedAt?: string;
}

export interface WorkflowDecisionPayload {
  applicationId: number;
  action: 'APPROVE' | 'REJECT';
  remarks: string;
  reviewerRole: string;
  reviewerName: string;
  reviewerEmail: string;
}

export interface Application {
  id?: number;
  status?: ApplicationStatus;
  applicant?: ApplicationApplicant;

  // Section A: Maklumat Pemohon
  fullName?: string;
  staffId?: string;
  department?: string;
  positionGrade?: string;
  appointmentDate?: string;
  serviceStatus?: ServiceStatus;
  residentialAddress?: string;
  mailingAddress?: string;
  mobilePhone?: string;

  // Section B: Maklumat Pekerjaan Luar
  jobType?: JobType;
  otherJobTypeDescription?: string;
  projectTitle?: string;
  externalWorkLocation?: string;
  appointedPosition?: string;
  equityShares?: string;
  startDate?: string;
  endDate?: string;
  duration?: string;
  involvesAbsence?: boolean;
  absenceDays?: number;
  remunerationAmount?: number;
  involvesUniversityEntity?: boolean;
  academicRelevanceStatement?: string;

  // Section C: Perakuan
  declaredTruth?: boolean;
  noConflictDuty?: boolean;
  validTwelveMonths?: boolean;
  universityRightToRevoke?: boolean;

  // Attachments
  attachments?: DocumentAttachment[];
  attachmentIds?: number[];

  createdAt?: string;
  updatedAt?: string;
}
