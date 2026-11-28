import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { BehaviorSubject, of } from 'rxjs';
import { ReviewerDashboardComponent } from './reviewer-dashboard';
import { WorkflowService } from '../../services/workflow.service';
import { DocumentService } from '../../services/document.service';
import { AuthService } from '../../services/auth';
import { Application, ApprovalWorkflowLog } from '../../models/application.model';

describe('ReviewerDashboardComponent', () => {
  let component: ReviewerDashboardComponent;
  let fixture: ComponentFixture<ReviewerDashboardComponent>;
  let workflowServiceSpy: any;
  let documentServiceSpy: any;
  let authService: AuthService;
  let queryParams$: BehaviorSubject<Map<string, string>>;

  const mockPendingApp: Application = {
    id: 3,
    status: 'PENDING_SCHOOL_APPROVAL',
    fullName: 'Dr. Abu Bin Ali',
    staffId: 'UUM04501',
    department: 'School of Computing',
    positionGrade: 'DS52',
    projectTitle: 'Consultancy IoT Analytics',
    externalWorkLocation: 'Telekom Malaysia',
    appointedPosition: 'Technical Consultant',
    remunerationAmount: 5000,
    declaredTruth: true,
    noConflictDuty: true,
    validTwelveMonths: true,
    universityRightToRevoke: true,
    attachments: [
      { id: 10, fileName: 'phd-cert.pdf', fileSize: 102400, documentCategory: 'ACADEMIC_QUALIFICATION' },
      { id: 11, fileName: 'offer-letter.pdf', fileSize: 204800, documentCategory: 'SUPPORTING_DOCUMENT' }
    ]
  };

  const mockHistoryApp: Application = {
    id: 2,
    status: 'APPROVED',
    fullName: 'Dr. Siti Aminah',
    staffId: 'UUM04999',
    department: 'School of Business',
    projectTitle: 'Financial Audit Advisory',
    externalWorkLocation: 'Bank Negara Malaysia',
    remunerationAmount: 3000
  };

  const mockLogs: ApprovalWorkflowLog[] = [
    {
      id: 1,
      applicationId: 3,
      reviewerName: 'Prof. Ts. Dr. Osman Ghazali',
      reviewerEmail: 'dean@uum.edu.my',
      reviewerRole: 'SCHOOL_DEAN',
      action: 'APPROVE',
      remarks: 'Disokong penuh.',
      decidedAt: '2026-11-27T10:00:00'
    }
  ];

  beforeEach(async () => {
    localStorage.clear();
    queryParams$ = new BehaviorSubject<Map<string, string>>(new Map());

    workflowServiceSpy = {
      getPending: vi.fn().mockReturnValue(of([mockPendingApp])),
      getHistory: vi.fn().mockReturnValue(of([mockHistoryApp])),
      getLogs: vi.fn().mockReturnValue(of(mockLogs)),
      submitDecision: vi.fn().mockReturnValue(of({ ...mockPendingApp, status: 'PENDING_INTEGRITY_UNIT' })),
      triggerSummarization: vi.fn().mockReturnValue(of({ message: 'triggered', applicationId: 3 })),
      getApplicationById: vi.fn().mockReturnValue(of(mockPendingApp))
    };

    documentServiceSpy = {
      viewDocument: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [ReviewerDashboardComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: WorkflowService, useValue: workflowServiceSpy },
        { provide: DocumentService, useValue: documentServiceSpy },
        {
          provide: ActivatedRoute,
          useValue: {
            queryParamMap: queryParams$.asObservable()
          }
        }
      ]
    }).compileComponents();

    authService = TestBed.inject(AuthService);
    authService.currentUser.set({
      id: 10,
      fullName: 'Prof. Ts. Dr. Osman Ghazali',
      email: 'dean@uum.edu.my',
      role: 'SCHOOL_DEAN',
      department: 'School of Computing'
    });

    fixture = TestBed.createComponent(ReviewerDashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('should create and show correct portal header title per reviewer role', () => {
    expect(component).toBeTruthy();
    expect(component.portalTitle).toBe('Portal Semakan Dekan Pusat Pengajian');

    authService.currentUser.set({
      id: 11,
      fullName: 'Roslee Bin Mardan',
      email: 'integrity@uum.edu.my',
      role: 'INTEGRITY_UNIT'
    });
    expect(component.portalTitle).toBe('Portal Semakan Unit Integriti');

    authService.currentUser.set({
      id: 12,
      fullName: 'Prof. Dr. Ahmad Martadha Mohamed',
      email: 'vc@uum.edu.my',
      role: 'VC_OFFICE'
    });
    expect(component.portalTitle).toBe('Portal Kelulusan Pejabat Naib Canselor');
  });

  it('should render pending queue with Reference ID #ODIS-APP-3 and allow inspecting details and logs', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const pendingTableText = compiled.querySelector('#pending-applications-table')?.textContent || '';
    expect(pendingTableText).toContain('#ODIS-APP-3');
    expect(pendingTableText).toContain('Dr. Abu Bin Ali');
    expect(pendingTableText).toContain('Consultancy IoT Analytics');

    component.openInspection(mockPendingApp, true);
    fixture.detectChanges();

    expect(workflowServiceSpy.getLogs).toHaveBeenCalledWith(3);
    expect(compiled.querySelector('#inspection-modal')).toBeTruthy();
    expect(compiled.querySelector('#reviewer-decision-box')).toBeTruthy();
    expect(compiled.querySelector('#modal-workflow-logs')?.textContent).toContain('Disokong penuh.');

    // Verify Papar button invokes DocumentService.viewDocument
    component.viewDocument(mockPendingApp.attachments![0]);
    expect(documentServiceSpy.viewDocument).toHaveBeenCalledWith(10);
  });

  it('should submit APPROVE decision and refresh queues', () => {
    component.openInspection(mockPendingApp, true);
    component.decisionRemarks = 'Diluluskan untuk semakan Unit Integriti.';
    component.submitDecision('APPROVE');

    expect(workflowServiceSpy.submitDecision).toHaveBeenCalledWith({
      applicationId: 3,
      action: 'APPROVE',
      remarks: 'Diluluskan untuk semakan Unit Integriti.',
      reviewerRole: 'SCHOOL_DEAN',
      reviewerName: 'Prof. Ts. Dr. Osman Ghazali',
      reviewerEmail: 'dean@uum.edu.my'
    });
    expect(component.selectedApplication).toBeNull();
    expect(workflowServiceSpy.getPending).toHaveBeenCalledTimes(2);
  });

  it('should switch to history tab when queryParam tab=history is present', () => {
    queryParams$.next(new Map([['tab', 'history']]));
    fixture.detectChanges();

    expect(component.activeTab).toBe('history');
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#history-applications-table')?.textContent).toContain('#ODIS-APP-2');
  });

  it('should render all AI Document Summary states and trigger on-demand summarization', () => {
    const appWithSummaryStates: Application = {
      ...mockPendingApp,
      attachments: [
        { id: 101, fileName: 'generating.pdf', documentCategory: 'SUPPORTING_DOCUMENT', aiSummary: 'GENERATING' },
        { id: 102, fileName: 'ready.pdf', documentCategory: 'SUPPORTING_DOCUMENT', aiSummary: '- Organization: TM\n- Remuneration: RM5000' },
        { id: 103, fileName: 'failed.pdf', documentCategory: 'SUPPORTING_DOCUMENT', aiSummary: 'Summary temporarily unavailable' },
        { id: 104, fileName: 'unprocessed.pdf', documentCategory: 'SUPPORTING_DOCUMENT', aiSummary: undefined }
      ]
    };

    component.openInspection(appWithSummaryStates, true);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const aiSectionText = compiled.querySelector('#modal-ai-summary-section')?.textContent || '';

    expect(aiSectionText).toContain('Ringkasan Dokumen Sokongan (AI Document Summary)');
    expect(aiSectionText).toContain('Generating Summary...');
    expect(aiSectionText).toContain('- Organization: TM');
    expect(aiSectionText).toContain('Summary temporarily unavailable');
    expect(aiSectionText).toContain('Ringkasan AI belum dijana.');

    // Trigger manual regeneration
    component.generateAiSummary();
    fixture.detectChanges();

    expect(workflowServiceSpy.triggerSummarization).toHaveBeenCalledWith(3);
    expect(appWithSummaryStates.attachments?.every((d) => d.aiSummary === 'GENERATING')).toBe(true);
  });
});
