import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { Login } from './login';
import { AuthService } from '../../services/auth';

describe('Login', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;
  let authService: AuthService;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideHttpClient(),
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    authService = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should navigate reviewer roles to /review after successful login', () => {
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    for (const role of ['SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'] as const) {
      vi.spyOn(authService, 'login').mockReturnValueOnce(
        of({
          id: 10,
          fullName: 'Reviewer User',
          email: 'dean@uum.edu.my',
          role
        })
      );

      component.loginForm.setValue({
        email: 'dean@uum.edu.my',
        password: 'password123'
      });
      component.onSubmit();

      expect(navigateSpy).toHaveBeenCalledWith(['/review']);
    }
  });

  it('should navigate ADMIN to /admin/users and APPLICANT to /apply after login', () => {
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    vi.spyOn(authService, 'login').mockReturnValueOnce(
      of({ id: 1, fullName: 'Admin', email: 'admin@odis.edu.my', role: 'ADMIN' })
    );
    component.loginForm.setValue({ email: 'admin@odis.edu.my', password: 'password123' });
    component.onSubmit();
    expect(navigateSpy).toHaveBeenCalledWith(['/admin/users']);

    vi.spyOn(authService, 'login').mockReturnValueOnce(
      of({ id: 2, fullName: 'Applicant', email: 'abu@uum.edu.my', role: 'APPLICANT' })
    );
    component.loginForm.setValue({ email: 'abu@uum.edu.my', password: 'password123' });
    component.onSubmit();
    expect(navigateSpy).toHaveBeenCalledWith(['/apply']);
  });
});
