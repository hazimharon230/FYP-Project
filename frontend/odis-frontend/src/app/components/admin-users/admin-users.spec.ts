import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AdminUsers } from './admin-users';
import { AdminService } from '../../services/admin';
import { AuthService } from '../../services/auth';
import { User, Role } from '../../models/user.model';

describe('AdminUsers', () => {
  let component: AdminUsers;
  let fixture: ComponentFixture<AdminUsers>;
  let adminServiceSpy: any;
  let httpTesting: HttpTestingController;
  let authService: AuthService;

  const mockUsers: User[] = [
    {
      id: 1,
      fullName: 'System Administrator',
      email: 'admin@odis.edu.my',
      role: 'ADMIN',
      staffId: 'ADMIN001',
      department: 'Information Technology'
    },
    {
      id: 2,
      fullName: 'Dr. Abu Bin Ali',
      email: 'abu@odis.edu.my',
      role: 'SCHOOL_DEAN',
      staffId: 'DEAN001',
      department: 'School of Computing'
    }
  ];

  beforeEach(async () => {
    localStorage.clear();

    adminServiceSpy = {
      getAllUsers: vi.fn().mockReturnValue(of(mockUsers)),
      updateUserRole: vi.fn().mockReturnValue(of({ success: true, data: mockUsers[0] })),
      deleteUser: vi.fn().mockReturnValue(of({ success: true }))
    };

    await TestBed.configureTestingModule({
      imports: [AdminUsers],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AdminService, useValue: adminServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AdminUsers);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
    await fixture.whenStable();
  });

  afterEach(() => {
    httpTesting.verify();
    localStorage.clear();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should have availableRoles with all 5 roles including ADMIN first', () => {
    expect(component.availableRoles).toEqual([
      'ADMIN',
      'APPLICANT',
      'SCHOOL_DEAN',
      'INTEGRITY_UNIT',
      'VC_OFFICE'
    ]);
  });

  it('should call adminService.getAllUsers and populate users on init', () => {
    expect(adminServiceSpy.getAllUsers).toHaveBeenCalled();
    expect(component.users.length).toBe(2);
    expect(component.filteredUsers.length).toBe(2);
    expect(component.loading).toBe(false);
  });

  it('should render Dr. Abu Bin Ali and System Administrator in the table', () => {
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    const tableText = compiled.querySelector('#users-data-table')?.textContent || '';
    expect(tableText).toContain('System Administrator');
    expect(tableText).toContain('Dr. Abu Bin Ali');
  });

  it('should support response with res.data or res.users envelope', () => {
    adminServiceSpy.getAllUsers.mockReturnValue(of({ data: mockUsers }));
    component.loadUsers();
    expect(component.users.length).toBe(2);

    adminServiceSpy.getAllUsers.mockReturnValue(of({ users: mockUsers }));
    component.fetchUsers();
    expect(component.users.length).toBe(2);
  });

  it('should handle fetch errors gracefully', () => {
    adminServiceSpy.getAllUsers.mockReturnValue(throwError(() => new Error('Network error')));
    component.loadUsers();
    expect(component.loading).toBe(false);
  });

  it('should send PUT request with Bearer token on role change and update user role', () => {
    localStorage.setItem('token', 'sample-base64-token');
    const targetUser = { ...mockUsers[1] }; // Dr. Abu (SCHOOL_DEAN)

    component.onRoleChange(targetUser, 'VC_OFFICE');

    const req = httpTesting.expectOne('http://localhost:8080/api/admin/users/2/role');
    expect(req.request.method).toBe('PUT');
    expect(req.request.headers.get('Authorization')).toBe('Bearer sample-base64-token');
    expect(req.request.body).toEqual({ role: 'VC_OFFICE' });

    req.flush({
      success: true,
      message: 'User role updated successfully to VC_OFFICE',
      data: { ...targetUser, role: 'VC_OFFICE' }
    });

    expect(targetUser.role).toBe('VC_OFFICE');
  });

  it('should update localStorage and authService when current logged-in user role is changed', () => {
    const loggedInUser = { ...mockUsers[0] }; // System Administrator (ADMIN)
    authService.currentUser.set(loggedInUser);
    localStorage.setItem('currentUser', JSON.stringify(loggedInUser));
    localStorage.setItem('role', 'ADMIN');
    localStorage.setItem('token', 'test-token');

    const editedUser = { ...loggedInUser };
    component.onRoleChange(editedUser, 'SCHOOL_DEAN');

    const req = httpTesting.expectOne('http://localhost:8080/api/admin/users/1/role');
    expect(req.request.method).toBe('PUT');
    req.flush({
      success: true,
      message: 'Role updated',
      data: { ...editedUser, role: 'SCHOOL_DEAN' }
    });

    expect(editedUser.role).toBe('SCHOOL_DEAN');
    expect(localStorage.getItem('role')).toBe('SCHOOL_DEAN');
    const stored = JSON.parse(localStorage.getItem('currentUser') || '{}');
    expect(stored.role).toBe('SCHOOL_DEAN');
    expect(authService.currentUser()?.role).toBe('SCHOOL_DEAN');
  });
});
