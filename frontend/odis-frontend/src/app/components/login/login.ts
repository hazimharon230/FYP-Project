import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class LoginComponent {
  loginForm: FormGroup;
  isLoading = false;
  errorMessage = '';
  showPassword = false;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  fillAdminCredentials(): void {
    this.loginForm.patchValue({
      email: 'admin@odis.edu.my',
      password: 'admin123'
    });
  }

  onSubmit(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    const { email, password } = this.loginForm.value;

    this.authService.login({ email, password }).subscribe({
      next: (response) => {
        this.isLoading = false;
        // Route user to appropriate dashboard based on role
        if (response.role === 'ADMIN') {
          this.router.navigate(['/admin/users']);
        } else if (['SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'].includes(response.role)) {
          this.router.navigate(['/review']);
        } else {
          this.router.navigate(['/apply']);
        }
      },
      error: (err) => {
        this.isLoading = false;
        if (err.status === 401 || err.status === 400) {
          this.errorMessage = err.error?.message || 'Invalid email or password. Please try again.';
        } else if (err.status === 0) {
          this.errorMessage = 'Unable to connect to the ODIS server. Please verify backend is running on http://localhost:8080.';
        } else {
          this.errorMessage = err.error?.message || 'An unexpected error occurred during login.';
        }
      }
    });
  }
}

// Backward compatibility alias for generated 'Login' class name
export const Login = LoginComponent;
export type Login = LoginComponent;
