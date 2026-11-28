import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css'
})
export class RegisterComponent {
  registerForm: FormGroup;
  isLoading = false;
  successMessage = '';
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    public authService: AuthService,
    private router: Router
  ) {
    this.registerForm = this.fb.group({
      fullName: ['', [Validators.required, Validators.minLength(2)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      dob: ['', [Validators.required]],
      tarikhLantikan: ['', [Validators.required]],
      staffId: [''],
      department: ['']
    });
  }

  get isLoggedIn(): boolean {
    return this.authService.isLoggedIn();
  }

  onSubmit(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';
    this.successMessage = '';

    const formValue = this.registerForm.value;

    const request = {
      fullName: formValue.fullName.trim(),
      email: formValue.email.trim(),
      password: formValue.password,
      dateOfBirth: formValue.dob,
      dob: formValue.dob,
      tarikhLantikan: formValue.tarikhLantikan,
      staffId: formValue.staffId ? formValue.staffId.trim() : null,
      department: formValue.department ? formValue.department.trim() : null
    };

    this.authService.register(request).subscribe({
      next: (response) => {
        this.isLoading = false;
        this.successMessage = response.message || 'User registered successfully with role APPLICANT!';
        this.registerForm.reset();
      },
      error: (err) => {
        this.isLoading = false;
        if (err.status === 409 || err.status === 400) {
          this.errorMessage = err.error?.message || 'Email is already registered or registration data is invalid.';
        } else if (err.status === 0) {
          this.errorMessage = 'Unable to connect to the ODIS backend at http://localhost:8080.';
        } else {
          this.errorMessage = err.error?.message || 'An unexpected error occurred during user registration.';
        }
      }
    });
  }

  resetForm(): void {
    this.registerForm.reset();
    this.successMessage = '';
    this.errorMessage = '';
  }
}

// Backward compatibility alias for generated 'Register' class name
export const Register = RegisterComponent;
export type Register = RegisterComponent;
