
import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { AdminService } from '../../services/admin';
import { AuthService } from '../../services/auth';
import { User, Role } from '../../models/user.model';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin-users.html',
  styleUrl: './admin-users.css'
})
export class AdminUsersComponent implements OnInit {
  users: any[] = [];
  filteredUsers: any[] = [];
  loading = false;
  errorMessage = '';
  notificationMessage = '';
  searchTerm = '';
  selectedRoleFilter = 'ALL';

  // Target full Spring Boot backend URL (do NOT use relative paths like '/admin/users')
  readonly apiUrl = 'http://localhost:8080/api/admin/users';

  // Available roles matching backend RoleEnum
  readonly availableRoles: Role[] = ['ADMIN', 'APPLICANT', 'SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'];

  // User pending deletion for modal confirmation
  userToDelete: any = null;
  isDeleting = false;

  constructor(
    private adminService: AdminService,
    private http: HttpClient,
    private authService: AuthService,
    private cdr: ChangeDetectorRef
  ) { }

  ngOnInit(): void {
    this.loadUsers();
  }

  fetchUsers(): void {
    this.loadUsers();
  }

  /**
   * Load all users via AdminService (GET http://localhost:8080/api/admin/users)
   */
  loadUsers(): void {
    this.loading = true;
    this.errorMessage = '';

    this.adminService.getAllUsers().subscribe({
      next: (res: any) => {
        const data = Array.isArray(res) ? res : (res?.data || res?.users || []);
        this.users = data;
        this.filteredUsers = data;
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load users', err);
        this.loading = false;
      }
    });
  }

  /**
   * Modify user role: PUT http://localhost:8080/api/admin/users/{id}/role
   */
  onRoleChange(user: any, newRole: Role): void {
    if (!newRole) return;

    const previousRole = user.role;
    user.role = newRole;

    const token = localStorage.getItem('token') || (this.authService ? this.authService.getToken() : null) || '';
    const headers = new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': token.startsWith('Bearer ') ? token : `Bearer ${token}`
    });

    this.http.put<any>(`http://localhost:8080/api/admin/users/${user.id}/role`, { role: newRole }, {
      headers,
      withCredentials: true
    }).subscribe({
      next: (res: any) => {
        user.role = newRole;
        this.showNotification(`Role for "${user.fullName}" updated to ${newRole} successfully.`);

        // Update localStorage if the edited user is the currently logged-in user
        const storedUserJson = localStorage.getItem('currentUser') || localStorage.getItem('user');
        let currentUserId: any = null;
        let currentUserEmail: any = null;
        if (storedUserJson) {
          try {
            const parsed = JSON.parse(storedUserJson);
            currentUserId = parsed?.id;
            currentUserEmail = parsed?.email;
          } catch { }
        }
        const authUser = this.authService?.currentUser ? this.authService.currentUser() : null;
        const isCurrentLoggedIn =
          (authUser && (authUser.id === user.id || authUser.email === user.email)) ||
          (currentUserId && currentUserId === user.id) ||
          (currentUserEmail && currentUserEmail === user.email);

        if (isCurrentLoggedIn) {
          if (storedUserJson) {
            try {
              const parsed = JSON.parse(storedUserJson);
              parsed.role = newRole;
              localStorage.setItem('currentUser', JSON.stringify(parsed));
              localStorage.setItem('user', JSON.stringify(parsed));
            } catch { }
          }
          localStorage.setItem('role', newRole);
          if (this.authService?.currentUser && typeof this.authService.currentUser.set === 'function') {
            this.authService.currentUser.set({
              ...(authUser || (storedUserJson ? JSON.parse(storedUserJson) : {})),
              role: newRole
            });
          }
        }

        this.cdr.detectChanges();
      },
      error: (err) => {
        // Revert on error
        user.role = previousRole;
        this.errorMessage = err.error?.message || `Failed to update role for "${user.fullName}".`;
        this.cdr.detectChanges();
      }
    });
  }

  /**
   * Prompt confirmation to delete user
   */
  confirmDelete(user: any): void {
    this.userToDelete = user;
  }

  cancelDelete(): void {
    this.userToDelete = null;
  }

  /**
   * Delete user: DELETE http://localhost:8080/api/admin/users/{id}
   */
  executeDelete(): void {
    if (!this.userToDelete) return;

    const id = this.userToDelete.id;
    const name = this.userToDelete.fullName;
    this.isDeleting = true;

    this.adminService.deleteUser(id).subscribe({
      next: () => {
        this.isDeleting = false;
        this.users = this.users.filter((u) => u.id !== id);
        this.filteredUsers = this.filteredUsers.filter((u) => u.id !== id);
        this.userToDelete = null;
        this.showNotification(`User "${name}" has been successfully deleted.`);
      },
      error: (err) => {
        this.isDeleting = false;
        this.userToDelete = null;
        this.errorMessage = err.error?.message || `Failed to delete user "${name}".`;
      }
    });
  }

  applyFilter(): void {
    const source = this.users;
    let result = [...source];

    // Filter by role
    if (this.selectedRoleFilter !== 'ALL') {
      result = result.filter((u) => u.role === this.selectedRoleFilter);
    }

    // Filter by search query
    if (this.searchTerm && this.searchTerm.trim()) {
      const term = this.searchTerm.toLowerCase().trim();
      result = result.filter(
        (u) =>
          (u.fullName && u.fullName.toLowerCase().includes(term)) ||
          (u.email && u.email.toLowerCase().includes(term)) ||
          (u.staffId && u.staffId.toLowerCase().includes(term)) ||
          (u.department && u.department.toLowerCase().includes(term))
      );
    }

    this.filteredUsers = result;
  }

  onSearchChange(): void {
    this.applyFilter();
  }

  onFilterRoleChange(): void {
    this.applyFilter();
  }

  showNotification(msg: string): void {
    this.notificationMessage = msg;
    this.errorMessage = '';
    setTimeout(() => {
      if (this.notificationMessage === msg) {
        this.notificationMessage = '';
      }
    }, 4500);
  }

  getRoleBadgeClass(role?: Role | string): string {
    switch (role) {
      case 'ADMIN':
        return 'badge-admin';
      case 'APPLICANT':
        return 'badge-applicant';
      case 'SCHOOL_DEAN':
        return 'badge-dean';
      case 'INTEGRITY_UNIT':
        return 'badge-integrity';
      case 'VC_OFFICE':
        return 'badge-vc';
      default:
        return 'badge-applicant';
    }
  }

  formatRole(role?: string): string {
    if (!role) return '';
    return role.replace(/_/g, ' ');
  }
}

// Backward compatibility alias for generated 'AdminUsers' class name
export const AdminUsers = AdminUsersComponent;
export type AdminUsers = AdminUsersComponent;
