import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { LoginRequest, LoginResponse, RegisterRequest, ApiResponse, User, Role } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly baseUrl = 'http://localhost:8080/api/auth';
  
  // Reactive signal tracking the currently logged-in user
  currentUser = signal<User | null>(this.getUserFromStorage());

  constructor(
    private http: HttpClient,
    private router: Router
  ) {}

  /**
   * Corporate login connecting to POST http://localhost:8080/api/auth/login.
   * Saves token and user info to localStorage.
   */
  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.baseUrl}/login`, request, {
      withCredentials: true
    }).pipe(
      tap((response: LoginResponse) => {
        // Construct basic auth token string
        const token = btoa(`${request.email}:${request.password}`);
        
        const userObj: User = {
          id: response.id,
          fullName: response.fullName,
          email: response.email,
          role: response.role,
          staffId: response.staffId,
          department: response.department,
          dateOfBirth: response.dateOfBirth,
          tarikhLantikan: response.tarikhLantikan
        };

        // Persist session and user details to localStorage
        localStorage.setItem('token', token);
        localStorage.setItem('currentUser', JSON.stringify(userObj));
        localStorage.setItem('role', userObj.role);
        localStorage.setItem('user', JSON.stringify(userObj));

        // Update reactive state
        this.currentUser.set(userObj);
      })
    );
  }

  /**
   * Register a new user connecting to POST http://localhost:8080/api/auth/register.
   * Backend assigns role = APPLICANT by default.
   */
  register(request: RegisterRequest): Observable<ApiResponse<User>> {
    const payload = {
      fullName: request.fullName,
      email: request.email,
      password: request.password,
      dateOfBirth: request.dateOfBirth || request.dob,
      tarikhLantikan: request.tarikhLantikan,
      staffId: request.staffId || null,
      department: request.department || null
    };

    return this.http.post<ApiResponse<User>>(`${this.baseUrl}/register`, payload, {
      withCredentials: true
    });
  }

  /**
   * Log out user: clears localStorage and navigates to /login
   */
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('currentUser');
    localStorage.removeItem('role');
    localStorage.removeItem('user');
    this.currentUser.set(null);
    this.router.navigate(['/login']);
  }

  /**
   * Retrieves user object from localStorage
   */
  getUserFromStorage(): User | null {
    try {
      const stored = localStorage.getItem('currentUser') || localStorage.getItem('user');
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  }

  getCurrentUser(): User | null {
    return this.currentUser();
  }

  isLoggedIn(): boolean {
    return !!this.currentUser();
  }

  isAdmin(): boolean {
    return this.currentUser()?.role === 'ADMIN';
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  getAuthHeaders(): HttpHeaders {
    let headers = new HttpHeaders({
      'Content-Type': 'application/json'
    });
    const token = this.getToken();
    if (token) {
      headers = headers.set('Authorization', `Basic ${token}`);
    }
    return headers;
  }
}

// Backward compatibility alias for generated 'Auth' class name
export const Auth = AuthService;
export type Auth = AuthService;
