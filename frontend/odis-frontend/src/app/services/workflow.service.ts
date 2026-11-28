import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth';
import {
  Application,
  ApprovalWorkflowLog,
  WorkflowDecisionPayload
} from '../models/application.model';

@Injectable({
  providedIn: 'root'
})
export class WorkflowService {
  private readonly baseUrl = 'http://localhost:8080/api/workflow';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) { }

  private buildHeaders(): HttpHeaders {
    let headers = new HttpHeaders({
      'Content-Type': 'application/json'
    });
    const token = localStorage.getItem('token') || this.authService.getToken();
    if (token) {
      const authHeader = token.startsWith('Bearer ') || token.startsWith('Basic ')
        ? token
        : `Bearer ${token}`;
      headers = headers.set('Authorization', authHeader);
    }
    return headers;
  }

  getPending(role?: string): Observable<Application[]> {
    let params = new HttpParams();
    if (role) {
      params = params.set('role', role);
    }
    return this.http.get<Application[]>(`${this.baseUrl}/pending`, {
      headers: this.buildHeaders(),
      params,
      withCredentials: true
    });
  }

  getHistory(role?: string): Observable<Application[]> {
    let params = new HttpParams();
    if (role) {
      params = params.set('role', role);
    }
    return this.http.get<Application[]>(`${this.baseUrl}/history`, {
      headers: this.buildHeaders(),
      params,
      withCredentials: true
    });
  }

  getLogs(applicationId: number): Observable<ApprovalWorkflowLog[]> {
    return this.http.get<ApprovalWorkflowLog[]>(`${this.baseUrl}/logs/${applicationId}`, {
      headers: this.buildHeaders(),
      withCredentials: true
    });
  }

  submitDecision(payload: WorkflowDecisionPayload): Observable<Application> {
    return this.http.post<Application>(`${this.baseUrl}/decision`, payload, {
      headers: this.buildHeaders(),
      withCredentials: true
    });
  }

  triggerSummarization(applicationId: number): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/summarize/${applicationId}`, {}, {
      headers: this.buildHeaders(),
      withCredentials: true
    });
  }

  getApplicationById(applicationId: number): Observable<Application> {
    return this.http.get<Application>(`http://localhost:8080/api/applications/${applicationId}`, {
      headers: this.buildHeaders(),
      withCredentials: true
    });
  }
}
