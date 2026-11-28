import { describe, it, expect, beforeEach, beforeAll, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BrowserTestingModule, platformBrowserTesting } from '@angular/platform-browser/testing';
import { of } from 'rxjs';
import { Router } from '@angular/router';
import { ApplicationFormComponent } from './application-form';
import { ApplicationService } from '../../services/application.service';
import { DocumentService } from '../../services/document.service';
import { AuthService } from '../../services/auth';
import { Application } from '../../models/application.model';

beforeAll(() => {
  try {
    TestBed.initTestEnvironment(BrowserTestingModule, platformBrowserTesting());
  } catch {}
});

describe('ApplicationFormComponent', () => {
  let component: ApplicationFormComponent;
  let fixture: ComponentFixture<ApplicationFormComponent>;
  let mockAppService: any;
  let mockDocService: any;
  let mockAuthService: any;
  let mockRouter: any;

  const mockUser = {
    id: 1,
    fullName: 'Dr. Abu Bin Bakar',
    email: 'dr.abu@odis.edu.my',
    role: 'APPLICANT',
    staffId: 'STAF1234',
    department: 'School of Computing',
    tarikhLantikan: '2020-01-15'
  };

  const existingSubmittedApp: Application = {
    id: 3,
    status: 'PENDING_SCHOOL_APPROVAL',
    fullName: 'Dr. Abu Bin Bakar',
    staffId: 'STAF1234',
    department: 'School of Computing',
    positionGrade: 'Pensyarah Kanan DS52',
    appointmentDate: '2020-01-15',
    serviceStatus: 'TELAH_DISAHKAN',
    residentialAddress: 'No 1, UUM Sintok',
    mailingAddress: 'No 1, UUM Sintok',
    mobilePhone: '0123456789',
    jobType: 'PROFESSIONAL',
    projectTitle: 'AI Research Advisor',
    externalWorkLocation: 'MIMOS Berhad',
    appointedPosition: 'Technical Advisor',
    startDate: '2026-11-01',
    endDate: '2027-10-31',
    duration: '12 Bulan',
    involvesAbsence: false,
    remunerationAmount: 6000,
    involvesUniversityEntity: true,
    academicRelevanceStatement: 'AI research publication and consultancy.',
    declaredTruth: true,
    noConflictDuty: true,
    validTwelveMonths: true,
    universityRightToRevoke: true,
    attachments: [
      {
        id: 101,
        fileName: 'academic-cv.pdf',
        documentCategory: 'ACADEMIC_QUALIFICATION',
        fileSize: 2048
      }
    ]
  };

  beforeEach(async () => {
    mockAppService = {
      getMyLatest: vi.fn().mockReturnValue(of(existingSubmittedApp)),
      saveDraft: vi.fn(),
      submitApplication: vi.fn()
    };
    mockDocService = {
      uploadDocument: vi.fn(),
      viewDocument: vi.fn(),
      deleteDocument: vi.fn().mockReturnValue(of(void 0))
    };
    mockAuthService = {
      currentUser: vi.fn().mockReturnValue(mockUser)
    };
    mockRouter = {
      navigate: vi.fn(),
      events: of()
    };

    await TestBed.configureTestingModule({
      imports: [ApplicationFormComponent],
      providers: [
        { provide: ApplicationService, useValue: mockAppService },
        { provide: DocumentService, useValue: mockDocService },
        { provide: AuthService, useValue: mockAuthService },
        { provide: Router, useValue: mockRouter }
      ]
    }).compileComponents();
  });

  it('should always open a clean, fresh editable form at Step 1 when visiting /apply', () => {
    fixture = TestBed.createComponent(ApplicationFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    // 1. Always start at Step 1 with a fresh, editable form
    expect(component.currentStep).toBe(1);
    expect(component.applicationId).toBeNull();
    expect(component.applicationStatus).toBe('DRAFT');
    expect(component.isReadOnly).toBe(false);
    expect(component.isSubmitted).toBe(false);

    // 2. Pre-filled basic identity
    expect(component.applicationForm.get('fullName')?.value).toBe('Dr. Abu Bin Bakar');
    expect(component.applicationForm.get('staffId')?.value).toBe('STAF1234');
    expect(component.applicationForm.get('department')?.value).toBe('School of Computing');

    // 3. Clear Section B and C, clear document arrays
    expect(component.applicationForm.get('projectTitle')?.value).toBe('');
    expect(component.applicationForm.get('externalWorkLocation')?.value).toBe('');
    expect(component.applicationForm.get('appointedPosition')?.value).toBe('');
    expect(component.academicDocuments.length).toBe(0);
    expect(component.supportingDocuments.length).toBe(0);
    expect(component.applicationForm.get('declaredTruth')?.value).toBe(false);

    // 4. Banner readonly alert should NOT be shown
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#banner-readonly-alert')).toBeNull();
  });

  it('should remove uploaded file and call documentService.deleteDocument when deleted', () => {
    fixture = TestBed.createComponent(ApplicationFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const sampleDoc = {
      id: 55,
      fileName: 'degree-cert.pdf',
      fileSize: 1024,
      documentCategory: 'ACADEMIC_QUALIFICATION' as const
    };
    component.academicAttachments.push(sampleDoc);
    expect(component.academicDocuments.length).toBe(1);

    component.deleteFile(sampleDoc, 0, 'ACADEMIC_QUALIFICATION');

    expect(component.academicDocuments.length).toBe(0);
    expect(mockDocService.deleteDocument).toHaveBeenCalledWith(55);
  });

  it('should submit application and navigate to /status', () => {
    fixture = TestBed.createComponent(ApplicationFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    // Fill required Section A fields
    component.applicationForm.patchValue({
      positionGrade: 'Pensyarah Kanan DS52',
      appointmentDate: '2020-01-15',
      residentialAddress: 'UUM Sintok',
      mailingAddress: 'UUM Sintok',
      mobilePhone: '0123456789',

      // Fill Section B & C
      projectTitle: 'New Big Data Consultation',
      externalWorkLocation: 'Petronas Digital',
      appointedPosition: 'Chief Architect',
      startDate: '2026-12-01',
      endDate: '2027-11-30',
      academicRelevanceStatement: 'Enhance industry partnership and curriculum.',
      declaredTruth: true,
      noConflictDuty: true,
      validTwelveMonths: true,
      universityRightToRevoke: true
    });

    const newSubmittedApp: Application = {
      id: 4,
      status: 'PENDING_SCHOOL_APPROVAL',
      projectTitle: 'New Big Data Consultation'
    };
    mockAppService.submitApplication.mockReturnValue(of(newSubmittedApp));

    component.submitApplication();

    // Verify submitApplication was called
    expect(mockAppService.submitApplication).toHaveBeenCalledWith(
      expect.objectContaining({
        id: undefined,
        projectTitle: 'New Big Data Consultation',
        externalWorkLocation: 'Petronas Digital'
      })
    );
    expect(component.isSubmitted).toBe(true);
    expect(component.isReadOnly).toBe(true);
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/status']);
  });
});
