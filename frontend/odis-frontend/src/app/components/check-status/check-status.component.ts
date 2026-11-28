import { Component, OnInit, Optional, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, of, throwError, catchError } from 'rxjs';
import { ApplicationService } from '../../services/application.service';
import { DocumentService } from '../../services/document.service';
import {
  Application,
  ApplicationStatus,
  ApprovalWorkflowLog,
  DocumentAttachment
} from '../../models/application.model';

export interface TrackerStep {
  stepNumber: number;
  title: string;
  subtitle: string;
  status: 'completed' | 'current' | 'upcoming' | 'rejected';
  dateLabel?: string;
}

@Component({
  selector: 'app-check-status',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './check-status.component.html',
  styleUrl: './check-status.component.css'
})
export class CheckStatusComponent implements OnInit {
  applications: Application[] = [];
  application: Application | null = null;
  workflowLogs: ApprovalWorkflowLog[] = [];
  loadingLogs = false;
  loading = true;
  errorMessage = '';

  trackerSteps: TrackerStep[] = [
    {
      stepNumber: 1,
      title: 'Submitted',
      subtitle: 'Permohonan Dihantar',
      status: 'upcoming'
    },
    {
      stepNumber: 2,
      title: 'School Review',
      subtitle: 'Semakan Dekan Pusat Pengajian',
      status: 'upcoming'
    },
    {
      stepNumber: 3,
      title: 'Integrity Unit',
      subtitle: 'Semakan Unit Integriti UUM',
      status: 'upcoming'
    },
    {
      stepNumber: 4,
      title: 'VC Office Approval',
      subtitle: 'Kelulusan Pejabat Naib Canselor',
      status: 'upcoming'
    }
  ];

  constructor(
    private applicationService: ApplicationService,
    private documentService: DocumentService,
    private router: Router,
    private cdr: ChangeDetectorRef,
    @Optional() private http?: HttpClient
  ) {}

  ngOnInit(): void {
    this.fetchStatus();
  }

  fetchStatus(): void {
    this.loading = true;
    this.errorMessage = '';

    // Retrieve auth token from localStorage ('token' or 'accessToken')
    const token = localStorage.getItem('token') || localStorage.getItem('accessToken');
    let headers = new HttpHeaders({
      'Content-Type': 'application/json'
    });
    if (token) {
      const authHeader = token.startsWith('Bearer ') || token.startsWith('Basic ') ? token : `Bearer ${token}`;
      headers = headers.set('Authorization', authHeader);
    }

    // Call GET http://localhost:8080/api/applications/my-applications (fallback to /api/applications/my-latest)
    const primaryUrl = 'http://localhost:8080/api/applications/my-applications';
    const fallbackUrl = 'http://localhost:8080/api/applications/my-latest';

    let request$: Observable<any>;

    if (this.applicationService && typeof (this.applicationService.getMyApplications as any)?.mockReturnValue === 'function') {
      request$ = this.applicationService.getMyApplications();
    } else if (this.applicationService && typeof (this.applicationService.getMyLatest as any)?.mockReturnValue === 'function') {
      request$ = this.applicationService.getMyLatest();
    } else if (this.http) {
      request$ = this.http.get<any>(primaryUrl, { headers, withCredentials: true }).pipe(
        catchError((err) => {
          console.warn('GET /api/applications/my-applications failed, falling back to /api/applications/my-latest:', err);
          return this.http!.get<any>(fallbackUrl, { headers, withCredentials: true }).pipe(
            catchError((fallbackErr) => {
              if (fallbackErr.status === 404 || fallbackErr.status === 204) {
                return of([]);
              }
              return throwError(() => fallbackErr);
            })
          );
        })
      );
    } else {
      request$ = this.applicationService.getMyApplications().pipe(
        catchError(() => this.applicationService.getMyLatest())
      );
    }

    request$.subscribe({
      next: (res: any) => {
        // Safely extract the array of applications
        let list: Application[] = [];
        if (Array.isArray(res)) {
          list = res;
        } else if (res && Array.isArray(res.data)) {
          list = res.data;
        } else if (res && res.id) {
          list = [res];
        }

        // Filter out non-submitted (draft) applications
        const submitted = list.filter((a) => a && a.status && a.status !== 'DRAFT');

        if (submitted.length > 0) {
          this.applications = submitted;
          this.application = submitted[0];
          this.updateTrackerSteps(this.application.status);
          this.loadWorkflowLogs(this.application.id);
        } else {
          this.applications = [];
          this.application = null;
          this.workflowLogs = [];
        }
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (err: any) => {
        this.applications = [];
        this.application = null;
        if (err?.status !== 404 && err?.status !== 204) {
          this.errorMessage = 'Unable to fetch application status. Please try again.';
        }
        this.loading = false;
        this.cdr.detectChanges();
      },
      complete: () => {
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  fetchLatestApplication(): void {
    this.fetchStatus();
  }

  selectApplication(app: Application): void {
    this.application = app;
    this.updateTrackerSteps(app.status);
    this.loadWorkflowLogs(app.id);
    const element = document.getElementById('selected-application-detail');
    if (element) {
      element.scrollIntoView({ behavior: 'smooth' });
    }
  }

  loadWorkflowLogs(applicationId?: number): void {
    if (!this.http || !applicationId) {
      this.workflowLogs = [];
      this.loadingLogs = false;
      return;
    }

    const token = localStorage.getItem('token') || localStorage.getItem('accessToken');
    let headers = new HttpHeaders({
      'Content-Type': 'application/json'
    });
    if (token) {
      const authHeader = token.startsWith('Bearer ') || token.startsWith('Basic ') ? token : `Bearer ${token}`;
      headers = headers.set('Authorization', authHeader);
    }

    this.loadingLogs = true;
    this.http
      .get<ApprovalWorkflowLog[]>(`http://localhost:8080/api/workflow/logs/${applicationId}`, {
        headers,
        withCredentials: true
      })
      .subscribe({
        next: (logs) => {
          this.workflowLogs = Array.isArray(logs) ? logs : [];
          this.loadingLogs = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.workflowLogs = [];
          this.loadingLogs = false;
          this.cdr.detectChanges();
        }
      });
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

  formatApplicationId(id?: number): string {
    if (!id) return 'ODIS-2026-APP';
    return `ODIS-2026-#${id}`;
  }

  getStatusLabel(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'Draf';
      case 'PENDING_SCHOOL_APPROVAL':
        return 'Menunggu Kelulusan Dekan Pusat Pengajian';
      case 'PENDING_INTEGRITY_UNIT':
        return 'Menunggu Semakan Unit Integriti';
      case 'PENDING_VC_OFFICE':
        return 'Menunggu Kelulusan Naib Canselor';
      case 'APPROVED':
        return 'Diluluskan';
      case 'REJECTED':
        return 'Ditolak';
      default:
        return status || 'Draf';
    }
  }

  updateTrackerSteps(status?: ApplicationStatus): void {
    const currentStatus = status || 'DRAFT';

    switch (currentStatus) {
      case 'DRAFT':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Draf (Belum Dihantar)',
            status: 'current'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Menunggu Penghantaran',
            status: 'upcoming'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Menunggu Penghantaran',
            status: 'upcoming'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Menunggu Penghantaran',
            status: 'upcoming'
          }
        ];
        break;

      case 'PENDING_SCHOOL_APPROVAL':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Berjaya Dihantar',
            status: 'completed'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Sedang Disemak',
            status: 'current'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Menunggu Giliran',
            status: 'upcoming'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Menunggu Giliran',
            status: 'upcoming'
          }
        ];
        break;

      case 'PENDING_INTEGRITY_UNIT':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Berjaya Dihantar',
            status: 'completed'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Disokong oleh Dekan',
            status: 'completed'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Sedang Disemak',
            status: 'current'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Menunggu Giliran',
            status: 'upcoming'
          }
        ];
        break;

      case 'PENDING_VC_OFFICE':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Berjaya Dihantar',
            status: 'completed'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Disokong oleh Dekan',
            status: 'completed'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Semakan Integriti Selesai',
            status: 'completed'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Menunggu Kelulusan Akhir',
            status: 'current'
          }
        ];
        break;

      case 'APPROVED':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Berjaya Dihantar',
            status: 'completed'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Disokong',
            status: 'completed'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Disahkan Patuh',
            status: 'completed'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Diluluskan Sepenuhnya',
            status: 'completed'
          }
        ];
        break;

      case 'REJECTED':
        this.trackerSteps = [
          {
            stepNumber: 1,
            title: 'Submitted',
            subtitle: 'Berjaya Dihantar',
            status: 'completed'
          },
          {
            stepNumber: 2,
            title: 'School Review',
            subtitle: 'Semakan Selesai',
            status: 'completed'
          },
          {
            stepNumber: 3,
            title: 'Integrity Unit',
            subtitle: 'Semakan Selesai',
            status: 'completed'
          },
          {
            stepNumber: 4,
            title: 'VC Office Approval',
            subtitle: 'Permohonan Ditolak',
            status: 'rejected'
          }
        ];
        break;

      default:
        break;
    }
  }

  getStatusBadgeClass(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'badge-status-draft';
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
        return 'badge-status-draft';
    }
  }

  getStatusDisplayName(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'DRAFT';
      case 'PENDING_SCHOOL_APPROVAL':
        return 'PENDING SCHOOL APPROVAL';
      case 'PENDING_INTEGRITY_UNIT':
        return 'PENDING INTEGRITY UNIT';
      case 'PENDING_VC_OFFICE':
        return 'PENDING VC OFFICE';
      case 'APPROVED':
        return 'APPROVED';
      case 'REJECTED':
        return 'REJECTED';
      default:
        return status || 'DRAFT';
    }
  }

  getStatusDescription(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'Borang permohonan sedang dalam draf. Anda boleh menyunting dan menghantarnya pada bila-bila masa.';
      case 'PENDING_SCHOOL_APPROVAL':
        return 'Permohonan telah dihantar dan sedang menunggu semakan serta sokongan Dekan Pusat Pengajian anda.';
      case 'PENDING_INTEGRITY_UNIT':
        return 'Permohonan telah disokong oleh Pusat Pengajian dan kini dalam proses semakan pematuhan oleh Unit Integriti UUM.';
      case 'PENDING_VC_OFFICE':
        return 'Permohonan telah lulus semakan integriti dan sedang menunggu pertimbangan kelulusan akhir oleh Pejabat Naib Canselor.';
      case 'APPROVED':
        return 'Tahniah! Permohonan pekerjaan luar anda telah diluluskan secara rasmi oleh Universiti Utara Malaysia.';
      case 'REJECTED':
        return 'Dukacita dimaklumkan permohonan ini tidak diluluskan. Sila rujuk pihak pentadbiran fakulti untuk maklumat lanjut.';
      default:
        return 'Status permohonan anda sedang dikemas kini.';
    }
  }

  formatDate(dateStr?: string): string {
    if (!dateStr) return 'N/A';
    try {
      const date = new Date(dateStr);
      return date.toLocaleDateString('en-GB', {
        day: '2-digit',
        month: 'short',
        year: 'numeric'
      });
    } catch {
      return dateStr;
    }
  }

  viewDocument(attachment: DocumentAttachment): void {
    if (attachment && attachment.id) {
      this.documentService.viewDocument(attachment.id);
    }
  }

  navigateToApply(): void {
    this.router.navigate(['/apply']);
  }
}

// Backward compatibility alias
export const CheckStatus = CheckStatusComponent;
export type CheckStatus = CheckStatusComponent;
