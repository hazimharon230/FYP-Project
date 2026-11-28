import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth';
import { Role } from '../../models/user.model';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css'
})
export class SidebarComponent {
  constructor(
    public authService: AuthService,
    public router: Router
  ) {}

  get currentUser() {
    return this.authService.currentUser() || this.authService.getUserFromStorage();
  }

  get role(): string {
    return this.currentUser?.role || localStorage.getItem('role') || '';
  }

  get isAdmin(): boolean {
    return this.currentUser?.role === 'ADMIN' || this.role === 'ADMIN';
  }

  get isApplicant(): boolean {
    return this.currentUser?.role === 'APPLICANT' || this.role === 'APPLICANT';
  }

  get isReviewer(): boolean {
    return ['SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'].includes(this.currentUser?.role || (this.role as Role));
  }

  get isReviewPendingActive(): boolean {
    return this.router.url.startsWith('/review') && !this.router.url.includes('tab=history');
  }

  get isReviewHistoryActive(): boolean {
    return this.router.url.startsWith('/review') && this.router.url.includes('tab=history');
  }

  get showRegisterUser(): boolean {
    return this.isAdmin;
  }

  logout(): void {
    this.authService.logout();
  }

  getUserInitials(): string {
    const user = this.currentUser;
    if (!user || !user.fullName) return 'U';
    const parts = user.fullName.trim().split(/\s+/);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return user.fullName.substring(0, 2).toUpperCase();
  }

  formatRole(role?: string): string {
    const r = role || this.role;
    if (!r) return 'Applicant';
    return r.replace(/_/g, ' ');
  }
}

// Backward compatibility alias for generated 'Sidebar' class name
export const Sidebar = SidebarComponent;
export type Sidebar = SidebarComponent;
