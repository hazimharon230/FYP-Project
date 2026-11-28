import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth';
import { User, Role, ApiResponse, UpdateRoleRequest } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly baseUrl = 'http://localhost:8080/api/admin';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  /**
   * Fetch all registered users from GET http://localhost:8080/api/admin/users
   */
  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>('http://localhost:8080/api/admin/users', {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }

  /**
   * Modify user role: PUT http://localhost:8080/api/admin/users/{id}/role
   */
  updateUserRole(id: number, role: Role): Observable<ApiResponse<User>> {
    const payload: UpdateRoleRequest = { role };
    const token = this.authService.getToken() || '';
    const headers = new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': token.startsWith('Bearer ') ? token : `Bearer ${token}`
    });
    return this.http.put<ApiResponse<User>>(`${this.baseUrl}/users/${id}/role`, payload, {
      headers,
      withCredentials: true
    });
  }

  /**
   * Delete user: DELETE http://localhost:8080/api/admin/users/{id}
   */
  deleteUser(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/users/${id}`, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }
}

// Backward compatibility alias for generated 'Admin' class name
export const Admin = AdminService;
export type Admin = AdminService;
