import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { WorkflowService } from '../../services/workflow.service';
import { DocumentService } from '../../services/document.service';
import { AuthService } from '../../services/auth';
import {
  Application,
  ApprovalWorkflowLog,
  DocumentAttachment,
  WorkflowDecisionPayload
} from '../../models/application.model';

@Component({
  selector: 'app-reviewer-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './reviewer-dashboard.html',
  styleUrl: './reviewer-dashboard.css'
})
export class ReviewerDashboardComponent implements OnInit, OnDestroy {
  activeTab: 'pending' | 'history' = 'pending';

  pendingApplications: Application[] = [];
  historyApplications: Application[] = [];

  loadingPending = false;
  loadingHistory = false;
  errorMessage = '';
  notificationMessage = '';

  // Inspection & Decision Modal State
  selectedApplication: Application | null = null;
  canDecide = false;
  workflowLogs: ApprovalWorkflowLog[] = [];
  loadingLogs = false;
  decisionRemarks = '';
  isSubmittingDecision = false;
  decisionError = '';

  private querySub?: Subscription;

  constructor(
    private workflowService: WorkflowService,
    private documentService: DocumentService,
    private authService: AuthService,
    private route: ActivatedRoute,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.querySub = this.route.queryParamMap.subscribe((params) => {
      const tab = params.get('tab');
      this.activeTab = tab === 'history' ? 'history' : 'pending';
      this.loadAllQueues();
      this.cdr.detectChanges();
    });
  }

  ngOnDestroy(): void {
    this.querySub?.unsubscribe();
  }

  get currentUser() {
    return this.authService.currentUser() || this.authService.getUserFromStorage();
  }

  get currentRole(): string {
    return this.currentUser?.role || localStorage.getItem('role') || '';
  }

  get portalTitle(): string {
    switch (this.currentRole) {
      case 'SCHOOL_DEAN':
        return 'Portal Semakan Dekan Pusat Pengajian';
      case 'INTEGRITY_UNIT':
        return 'Portal Semakan Unit Integriti';
      case 'VC_OFFICE':
        return 'Portal Kelulusan Pejabat Naib Canselor';
      default:
        return 'Portal Semakan Pegawai Penilai';
    }
  }

  get roleBadgeClass(): string {
    switch (this.currentRole) {
      case 'SCHOOL_DEAN':
        return 'role-badge-dean';
      case 'INTEGRITY_UNIT':
        return 'role-badge-integrity';
      case 'VC_OFFICE':
        return 'role-badge-vc';
      default:
        return 'role-badge-default';
    }
  }

  get academicDocuments(): DocumentAttachment[] {
    return (this.selectedApplication?.attachments || []).filter(
      (doc) => doc.documentCategory === 'ACADEMIC_QUALIFICATION'
    );
  }

  get supportingDocuments(): DocumentAttachment[] {
    return (this.selectedApplication?.attachments || []).filter(
      (doc) => doc.documentCategory === 'SUPPORTING_DOCUMENT'
    );
  }

  loadAllQueues(): void {
    this.loadPending();
    this.loadHistory();
  }

  loadPending(): void {
    this.loadingPending = true;
    this.errorMessage = '';

    this.workflowService.getPending(this.currentRole).subscribe({
      next: (apps) => {
        this.pendingApplications = Array.isArray(apps) ? apps : [];
        this.loadingPending = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Failed to fetch pending applications:', err);
        this.pendingApplications = [];
        this.errorMessage = err?.error?.message || 'Gagal memuat senarai permohonan menunggu semakan.';
        this.loadingPending = false;
        this.cdr.detectChanges();
      }
    });
  }

  loadHistory(): void {
    this.loadingHistory = true;

    this.workflowService.getHistory(this.currentRole).subscribe({
      next: (apps) => {
        this.historyApplications = Array.isArray(apps) ? apps : [];
        this.loadingHistory = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Failed to fetch reviewed history applications:', err);
        this.historyApplications = [];
        this.loadingHistory = false;
        this.cdr.detectChanges();
      }
    });
  }

  switchTab(tab: 'pending' | 'history'): void {
    this.activeTab = tab;
    this.router.navigate(['/review'], {
      queryParams: tab === 'history' ? { tab: 'history' } : {}
    });
    this.loadAllQueues();
    this.cdr.detectChanges();
  }

  openInspection(app: Application, fromPendingTab: boolean): void {
    this.selectedApplication = app;
    this.canDecide = fromPendingTab;
    this.decisionRemarks = '';
    this.decisionError = '';
    this.workflowLogs = [];

    if (!app?.id) {
      this.loadingLogs = false;
      this.cdr.detectChanges();
      return;
    }

    this.loadingLogs = true;
    this.workflowService.getLogs(app.id).subscribe({
      next: (logs) => {
        this.workflowLogs = Array.isArray(logs) ? logs : [];
        this.loadingLogs = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Failed to fetch workflow logs:', err);
        this.workflowLogs = [];
        this.loadingLogs = false;
        this.cdr.detectChanges();
      }
    });
  }

  closeInspection(): void {
    if (this.isSubmittingDecision) return;
    this.selectedApplication = null;
    this.workflowLogs = [];
    this.decisionRemarks = '';
    this.decisionError = '';
    this.cdr.detectChanges();
  }

  viewDocument(doc: DocumentAttachment): void {
    if (doc && doc.id) {
      this.documentService.viewDocument(doc.id);
    }
  }

  submitDecision(action: 'APPROVE' | 'REJECT'): void {
    if (!this.selectedApplication?.id || this.isSubmittingDecision) return;

    this.isSubmittingDecision = true;
    this.decisionError = '';

    const user = this.currentUser;
    const payload: WorkflowDecisionPayload = {
      applicationId: this.selectedApplication.id,
      action,
      remarks: (this.decisionRemarks || '').trim(),
      reviewerRole: this.currentRole,
      reviewerName: user?.fullName || 'Pegawai Penilai UUM',
      reviewerEmail: user?.email || ''
    };

    const appRef = `#ODIS-APP-${this.selectedApplication.id}`;

    this.workflowService.submitDecision(payload).subscribe({
      next: () => {
        this.isSubmittingDecision = false;
        this.selectedApplication = null;
        this.decisionRemarks = '';
        this.workflowLogs = [];
        this.showNotification(
          action === 'APPROVE'
            ? `Permohonan ${appRef} telah diluluskan / disokong ke peringkat seterusnya.`
            : `Permohonan ${appRef} telah ditolak.`
        );
        this.loadAllQueues();
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Failed to submit workflow decision:', err);
        this.isSubmittingDecision = false;
        this.decisionError = err?.error?.message || 'Gagal menghantar keputusan semakan. Sila cuba lagi.';
        this.cdr.detectChanges();
      }
    });
  }

  showNotification(message: string): void {
    this.notificationMessage = message;
    this.errorMessage = '';
    this.cdr.detectChanges();
    setTimeout(() => {
      if (this.notificationMessage === message) {
        this.notificationMessage = '';
        this.cdr.detectChanges();
      }
    }, 5000);
  }

  getApplicantName(app: Application): string {
    return app.fullName || app.applicant?.fullName || '-';
  }

  getStaffId(app: Application): string {
    return app.staffId || app.applicant?.staffId || '-';
  }

  getDepartment(app: Application): string {
    return app.department || app.applicant?.department || '-';
  }

  getStatusLabel(status?: string): string {
    switch (status) {
      case 'PENDING_SCHOOL_APPROVAL':
        return 'Menunggu Dekan Pusat Pengajian';
      case 'PENDING_INTEGRITY_UNIT':
        return 'Menunggu Unit Integriti';
      case 'PENDING_VC_OFFICE':
        return 'Menunggu Pejabat Naib Canselor';
      case 'APPROVED':
        return 'Diluluskan';
      case 'REJECTED':
        return 'Ditolak';
      default:
        return status || '-';
    }
  }

  getStatusBadgeClass(status?: string): string {
    switch (status) {
      case 'PENDING_SCHOOL_APPROVAL':
        return 'badge-status-school';
      case 'PENDING_INTEGRITY_UNIT':
        return 'badge-status-integrity';
      case 'PENDING_VC_OFFICE':
        return 'badge-status-vc';
      case 'APPROVED':
        return 'badge-status-approved';
      case 'REJECTED':
        return 'badge-status-rejected';
      default:
        return 'badge-status-default';
    }
  }

  formatJobType(jobType?: string, otherDesc?: string): string {
    switch (jobType) {
      case 'KOMERSIAL':
        return 'Perusahaan Komersial';
      case 'PERTANIAN':
        return 'Perusahaan Pertanian / Penternakan';
      case 'PROFESSIONAL':
        return 'Khidmat Professional / Pakar';
      case 'SENDIRI_KELUARGA':
        return 'Perniagaan Sendiri / Keluarga';
      case 'LAIN_LAIN':
        return otherDesc ? `Lain-lain (${otherDesc})` : 'Lain-lain';
      default:
        return jobType || '-';
    }
  }

  formatServiceStatus(status?: string): string {
    if (status === 'TELAH_DISAHKAN') return 'Telah Disahkan Dalam Jawatan';
    if (status === 'PERCUBAAN') return 'Dalam Tempoh Percubaan';
    return status || '-';
  }

  formatReviewerRole(role?: string): string {
    switch (role) {
      case 'SCHOOL_DEAN':
        return 'Dekan Pusat Pengajian';
      case 'INTEGRITY_UNIT':
        return 'Unit Integriti UUM';
      case 'VC_OFFICE':
        return 'Pejabat Naib Canselor';
      default:
        return role || 'Pegawai Penyemak';
    }
  }

  formatDate(dateStr?: string): string {
    if (!dateStr) return '-';
    try {
      return new Date(dateStr).toLocaleDateString('en-GB', {
        day: '2-digit',
        month: 'short',
        year: 'numeric'
      });
    } catch {
      return dateStr;
    }
  }

  formatDateTime(dateStr?: string): string {
    if (!dateStr) return '-';
    try {
      return new Date(dateStr).toLocaleString('en-GB', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      });
    } catch {
      return dateStr;
    }
  }

  formatFileSize(bytes?: number): string {
    if (!bytes || bytes === 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
  }
}

export const ReviewerDashboard = ReviewerDashboardComponent;
export type ReviewerDashboard = ReviewerDashboardComponent;
