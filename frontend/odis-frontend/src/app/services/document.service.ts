import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth';
import { DocumentAttachment, DocumentCategory } from '../models/application.model';

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private readonly baseUrl = 'http://localhost:8080/api/documents';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  /**
   * Uploads a file with its document category (ACADEMIC_QUALIFICATION or SUPPORTING_DOCUMENT).
   */
  uploadDocument(file: File, category: DocumentCategory): Observable<DocumentAttachment> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('category', category);

    // Let the browser generate multipart boundary automatically
    let headers = this.authService.getAuthHeaders();
    headers = headers.delete('Content-Type');

    return this.http.post<DocumentAttachment>(`${this.baseUrl}/upload`, formData, {
      headers: headers,
      withCredentials: true
    });
  }

  /**
   * Fetches the document file as a Blob and opens inline in a new browser tab.
   */
  viewDocument(id: number): void {
    let headers = this.authService.getAuthHeaders();
    headers = headers.delete('Content-Type');

    this.http.get(`${this.baseUrl}/${id}/view`, {
      headers: headers,
      responseType: 'blob',
      withCredentials: true
    }).subscribe({
      next: (blob: Blob) => {
        const blobUrl = window.URL.createObjectURL(blob);
        window.open(blobUrl, '_blank');
      },
      error: (err) => {
        console.error('Failed to fetch document for inline viewing:', err);
        // Fallback directly to the inline view URL
        window.open(`${this.baseUrl}/${id}/view`, '_blank');
      }
    });
  }

  /**
   * Deletes a document attachment by ID from the server.
   */
  deleteDocument(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`, {
      headers: this.authService.getAuthHeaders(),
      withCredentials: true
    });
  }
}
