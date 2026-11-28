import { describe, it, expect, beforeEach, beforeAll, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BrowserTestingModule, platformBrowserTesting } from '@angular/platform-browser/testing';
import { of } from 'rxjs';
import { Router } from '@angular/router';
import { CheckStatusComponent } from './check-status.component';
import { ApplicationService } from '../../services/application.service';
import { DocumentService } from '../../services/document.service';
import { Application } from '../../models/application.model';

beforeAll(() => {
  try {
    TestBed.initTestEnvironment(BrowserTestingModule, platformBrowserTesting());
  } catch {}
});

describe('CheckStatusComponent', () => {
  let component: CheckStatusComponent;
  let fixture: ComponentFixture<CheckStatusComponent>;
  let mockAppService: any;
  let mockDocService: any;
  let mockRouter: any;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    mockAppService = {
      getMyLatest: vi.fn()
    };
    mockDocService = {
      viewDocument: vi.fn()
    };
    mockRouter = {
      navigate: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [CheckStatusComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ApplicationService, useValue: mockAppService },
        { provide: DocumentService, useValue: mockDocService },
        { provide: Router, useValue: mockRouter }
      ]
    }).compileComponents();

    httpTesting = TestBed.inject(HttpTestingController);
  });

  it('should create the component', () => {
    mockAppService.getMyLatest.mockReturnValue(of(null));
    fixture = TestBed.createComponent(CheckStatusComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  it('should show empty state message "You can check application status once you applied it" when no applications', () => {
    mockAppService.getMyLatest.mockReturnValue(of(null));
    fixture = TestBed.createComponent(CheckStatusComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(component.application).toBeNull();
    const emptyMsg = compiled.querySelector('#empty-state-message');
    expect(emptyMsg?.textContent?.trim()).toBe('You can check application status once you applied it');
    expect(compiled.querySelector('#btn-fill-application-empty')).toBeTruthy();
  });

  it('should display application details and 4-step tracker when an application exists', () => {
    const mockApp: Application = {
      id: 99,
      status: 'PENDING_SCHOOL_APPROVAL',
      projectTitle: 'Consultancy IoT Project',
      externalWorkLocation: 'Telekom Malaysia',
      appointedPosition: 'Technical Lead',
      createdAt: '2026-10-18T10:00:00Z',
      duration: '12 Bulan',
      remunerationAmount: 4500
    };

    mockAppService.getMyLatest.mockReturnValue(of(mockApp));
    fixture = TestBed.createComponent(CheckStatusComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(component.application).toEqual(mockApp);
    expect(compiled.querySelector('#status-project-title')?.textContent?.trim()).toBe('Consultancy IoT Project');
    expect(compiled.querySelector('#application-ref-id')?.textContent).toContain('#ODIS-APP-99');

    // Verify 4-step progress tracker
    expect(component.trackerSteps.length).toBe(4);
    expect(component.trackerSteps[0].status).toBe('completed');
    expect(component.trackerSteps[1].status).toBe('current');
    expect(component.trackerSteps[2].status).toBe('upcoming');
    expect(component.trackerSteps[3].status).toBe('upcoming');
  });

  it('should navigate to /apply when fill application button is clicked', () => {
    mockAppService.getMyLatest.mockReturnValue(of(null));
    fixture = TestBed.createComponent(CheckStatusComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component.navigateToApply();
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/apply']);
  });

  it('should display reviewer audit remarks when workflow logs are loaded', () => {
    const mockApp: Application = {
      id: 99,
      status: 'PENDING_INTEGRITY_UNIT',
      projectTitle: 'Consultancy IoT Project',
      externalWorkLocation: 'Telekom Malaysia',
      appointedPosition: 'Technical Lead',
      createdAt: '2026-10-18T10:00:00Z'
    };

    mockAppService.getMyLatest.mockReturnValue(of(mockApp));
    fixture = TestBed.createComponent(CheckStatusComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const req = httpTesting.expectOne('http://localhost:8080/api/workflow/logs/99');
    expect(req.request.method).toBe('GET');
    req.flush([
      {
        id: 1,
        applicationId: 99,
        reviewerName: 'Prof. Ts. Dr. Osman Ghazali',
        reviewerEmail: 'dean@uum.edu.my',
        reviewerRole: 'SCHOOL_DEAN',
        action: 'APPROVE',
        remarks: 'Disokong di peringkat Pusat Pengajian.',
        decidedAt: '2026-11-27T10:30:00'
      }
    ]);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const auditText = compiled.querySelector('#reviewer-audit-history-card')?.textContent || '';
    expect(auditText).toContain('Prof. Ts. Dr. Osman Ghazali');
    expect(auditText).toContain('Disokong di peringkat Pusat Pengajian.');
  });
});
