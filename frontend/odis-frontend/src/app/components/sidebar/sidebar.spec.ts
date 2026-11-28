import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { Sidebar } from './sidebar';
import { AuthService } from '../../services/auth';

describe('Sidebar', () => {
  let component: Sidebar;
  let fixture: ComponentFixture<Sidebar>;
  let authService: AuthService;

  beforeEach(async () => {
    localStorage.clear();

    await TestBed.configureTestingModule({
      imports: [Sidebar],
      providers: [
        provideHttpClient(),
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Sidebar);
    component = fixture.componentInstance;
    authService = TestBed.inject(AuthService);
    await fixture.whenStable();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should correctly configure getters for ADMIN role', () => {
    authService.currentUser.set({
      id: 1,
      fullName: 'Admin User',
      email: 'admin@odis.edu.my',
      role: 'ADMIN'
    });

    expect(component.isAdmin).toBe(true);
    expect(component.isApplicant).toBe(false);
    expect(component.isReviewer).toBe(false);
  });

  it('should correctly configure getters for APPLICANT role', () => {
    authService.currentUser.set({
      id: 2,
      fullName: 'Applicant User',
      email: 'applicant@odis.edu.my',
      role: 'APPLICANT'
    });

    expect(component.isAdmin).toBe(false);
    expect(component.isApplicant).toBe(true);
    expect(component.isReviewer).toBe(false);
  });

  it('should correctly configure getters for reviewer roles', () => {
    for (const r of ['SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'] as const) {
      authService.currentUser.set({
        id: 3,
        fullName: 'Reviewer User',
        email: 'reviewer@odis.edu.my',
        role: r
      });

      expect(component.isReviewer).toBe(true);
      expect(component.isAdmin).toBe(false);
      expect(component.isApplicant).toBe(false);
    }
  });

  it('should display only Register User and Admin Panel when logged in as ADMIN', () => {
    authService.currentUser.set({
      id: 1,
      fullName: 'Admin User',
      email: 'admin@odis.edu.my',
      role: 'ADMIN'
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#nav-register-user')).toBeTruthy();
    expect(compiled.querySelector('#nav-admin-panel')).toBeTruthy();
    expect(compiled.querySelector('#nav-application-form')).toBeFalsy();
    expect(compiled.querySelector('#nav-check-status')).toBeFalsy();
    expect(compiled.querySelector('#sidebar-logout-btn')).toBeTruthy();
  });

  it('should display only Application Form and Check Status when logged in as APPLICANT', () => {
    authService.currentUser.set({
      id: 2,
      fullName: 'Applicant User',
      email: 'applicant@odis.edu.my',
      role: 'APPLICANT'
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#nav-application-form')).toBeTruthy();
    expect(compiled.querySelector('#nav-check-status')).toBeTruthy();
    expect(compiled.querySelector('#nav-register-user')).toBeFalsy();
    expect(compiled.querySelector('#nav-admin-panel')).toBeFalsy();
    expect(compiled.querySelector('#sidebar-logout-btn')).toBeTruthy();
  });

  it('should accurately detect role from localStorage fallback if signal is not set', () => {
    authService.currentUser.set(null);
    localStorage.setItem('role', 'ADMIN');

    expect(component.role).toBe('ADMIN');
    expect(component.isAdmin).toBe(true);
    expect(component.isApplicant).toBe(false);
  });

  it('should display Pending Applications and Approved & Reviewed History only for reviewers', () => {
    for (const r of ['SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'] as const) {
      authService.currentUser.set({
        id: 10,
        fullName: 'Reviewer User',
        email: 'dean@uum.edu.my',
        role: r
      });
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.querySelector('#nav-pending-applications')).toBeTruthy();
      expect(compiled.querySelector('#nav-reviewed-history')).toBeTruthy();
      expect(compiled.querySelector('#nav-application-form')).toBeFalsy();
      expect(compiled.querySelector('#nav-check-status')).toBeFalsy();
      expect(compiled.querySelector('#nav-register-user')).toBeFalsy();
      expect(compiled.querySelector('#nav-admin-panel')).toBeFalsy();
      expect(compiled.querySelector('#sidebar-logout-btn')).toBeTruthy();
    }
  });
});
