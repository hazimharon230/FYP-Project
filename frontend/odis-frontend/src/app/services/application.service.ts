import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth';
import { Application } from '../models/application.model';

@Injectable({
  providedIn: 'root'
})
export class ApplicationService {
  private readonly baseUrl = 'http://localhost:8080/api/applications';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  /**
   * Fetches the current logged-in user's active draft or latest application.
   */
  getMyLatest(): Observable<Application | null> {
    return this.http.get<Application | null>(`${this.baseUrl}/my-latest`, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }

  /**
   * Fetches all applications for the current logged-in user ordered by createdAt DESC.
   */
  getMyApplications(): Observable<Application[]> {
    return this.http.get<Application[]>(`${this.baseUrl}/my-applications`, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }

  /**
   * Saves or updates application with status 'DRAFT'.
   */
  saveDraft(application: Partial<Application>): Observable<Application> {
    return this.http.post<Application>(`${this.baseUrl}/draft`, application, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }

  /**
   * Validates Section C declarations and submits application (status -> 'PENDING_SCHOOL_APPROVAL').
   */
  submitApplication(application: Partial<Application>): Observable<Application> {
    return this.http.post<Application>(`${this.baseUrl}/submit`, application, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }

  /**
   * Retrieves an application by ID.
   */
  getApplicationById(id: number): Observable<Application> {
    return this.http.get<Application>(`${this.baseUrl}/${id}`, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }
}
