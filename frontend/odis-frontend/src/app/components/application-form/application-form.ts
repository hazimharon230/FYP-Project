import { Component, OnInit, OnDestroy, ChangeDetectorRef, ViewChild, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, NavigationEnd } from '@angular/router';
import { Subscription, filter } from 'rxjs';
import { AuthService } from '../../services/auth';
import { ApplicationService } from '../../services/application.service';
import { DocumentService } from '../../services/document.service';
import {
  Application,
  DocumentAttachment,
  DocumentCategory,
  JobType,
  ServiceStatus
} from '../../models/application.model';

@Component({
  selector: 'app-application-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './application-form.html',
  styleUrl: './application-form.css'
})
export class ApplicationFormComponent implements OnInit, OnDestroy {
  @ViewChild('academicFileInput') academicFileInput?: ElementRef<HTMLInputElement>;
  @ViewChild('supportingFileInput') supportingFileInput?: ElementRef<HTMLInputElement>;

  currentStep = 1;
  applicationForm!: FormGroup;

  applicationId: number | null = null;
  applicationStatus: string = 'DRAFT';
  isSubmitted = false;
  isReadOnly = false;
  isSubmitting = false;
  isSavingDraft = false;
  isLoading = false;

  // Document attachments separated by category
  academicAttachments: DocumentAttachment[] = [];
  supportingAttachments: DocumentAttachment[] = [];

  get academicDocuments(): DocumentAttachment[] {
    return this.academicAttachments;
  }
  set academicDocuments(val: DocumentAttachment[]) {
    this.academicAttachments = val;
  }

  get supportingDocuments(): DocumentAttachment[] {
    return this.supportingAttachments;
  }
  set supportingDocuments(val: DocumentAttachment[]) {
    this.supportingAttachments = val;
  }

  isUploadingAcademic = false;
  isUploadingSupporting = false;

  private routerSub?: Subscription;

  // Toast notifications
  toast: { show: boolean; message: string; type: 'success' | 'error' | 'info' } = {
    show: false,
    message: '',
    type: 'info'
  };

  private toastTimeout: any;

  readonly jobTypes: { label: string; value: JobType }[] = [
    { label: 'Perusahaan Komersial', value: 'KOMERSIAL' },
    { label: 'Perusahaan Pertanian / Penternakan', value: 'PERTANIAN' },
    { label: 'Khidmat Professional / Pakar', value: 'PROFESSIONAL' },
    { label: 'Perniagaan Sendiri / Keluarga', value: 'SENDIRI_KELUARGA' },
    { label: 'Lain-lain', value: 'LAIN_LAIN' }
  ];

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private applicationService: ApplicationService,
    private documentService: DocumentService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.initForm();
    this.resetToFreshForm();

    this.routerSub = this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd)
    ).subscribe((event) => {
      if (event.urlAfterRedirects.startsWith('/apply')) {
        this.resetToFreshForm();
      }
    });
  }

  ngOnDestroy(): void {
    this.routerSub?.unsubscribe();
  }

  private initForm(): void {
    this.applicationForm = this.fb.group({
      // Section A: Maklumat Pemohon
      fullName: ['', [Validators.required]],
      staffId: ['', [Validators.required]],
      department: ['', [Validators.required]],
      positionGrade: ['', [Validators.required]],
      appointmentDate: ['', [Validators.required]],
      serviceStatus: ['TELAH_DISAHKAN', [Validators.required]],
      residentialAddress: ['', [Validators.required]],
      mailingAddress: ['', [Validators.required]],
      mobilePhone: ['', [Validators.required]],

      // Section B: Maklumat Pekerjaan Luar
      jobType: ['KOMERSIAL', [Validators.required]],
      otherJobTypeDescription: [''],
      projectTitle: ['', [Validators.required]],
      externalWorkLocation: ['', [Validators.required]],
      appointedPosition: ['', [Validators.required]],
      equityShares: ['Tiada'],
      startDate: ['', [Validators.required]],
      endDate: ['', [Validators.required]],
      duration: [''],
      involvesAbsence: [false, [Validators.required]],
      absenceDays: [null],
      remunerationAmount: [0, [Validators.required, Validators.min(0)]],
      involvesUniversityEntity: [false, [Validators.required]],
      academicRelevanceStatement: ['', [Validators.required]],

      // Section C: Perakuan
      declaredTruth: [false, [Validators.requiredTrue]],
      noConflictDuty: [false, [Validators.requiredTrue]],
      validTwelveMonths: [false, [Validators.requiredTrue]],
      universityRightToRevoke: [false, [Validators.requiredTrue]]
    });

    // Dynamic validation for 'Lain-lain' job type
    this.applicationForm.get('jobType')?.valueChanges.subscribe((val) => {
      const otherCtrl = this.applicationForm.get('otherJobTypeDescription');
      if (val === 'LAIN_LAIN') {
        otherCtrl?.setValidators([Validators.required]);
      } else {
        otherCtrl?.clearValidators();
      }
      otherCtrl?.updateValueAndValidity();
    });

    // Dynamic validation for absence days
    this.applicationForm.get('involvesAbsence')?.valueChanges.subscribe((involves) => {
      const daysCtrl = this.applicationForm.get('absenceDays');
      if (involves === true || involves === 'true') {
        daysCtrl?.setValidators([Validators.required, Validators.min(1)]);
      } else {
        daysCtrl?.clearValidators();
        daysCtrl?.setValue(null);
      }
      daysCtrl?.updateValueAndValidity();
    });

    // Auto calculate duration on date changes
    this.applicationForm.get('startDate')?.valueChanges.subscribe(() => this.calculateDuration());
    this.applicationForm.get('endDate')?.valueChanges.subscribe(() => this.calculateDuration());
  }

  resetToFreshForm(): void {
    this.currentStep = 1;
    this.isSubmitted = false;
    this.isReadOnly = false;
    this.applicationId = null;
    this.applicationStatus = 'DRAFT';
    this.isSubmitting = false;
    this.isSavingDraft = false;
    this.isLoading = false;

    this.academicAttachments = [];
    this.supportingAttachments = [];

    const user = this.authService.currentUser();
    this.applicationForm.reset({
      // Pre-fill basic user account identity (Full Name, Staff ID, Department, Tarikh Lantikan)
      fullName: user?.fullName || '',
      staffId: user?.staffId || '',
      department: user?.department || '',
      positionGrade: '',
      appointmentDate: user?.tarikhLantikan || '',
      serviceStatus: 'TELAH_DISAHKAN',
      residentialAddress: '',
      mailingAddress: '',
      mobilePhone: '',

      // Section B
      jobType: 'KOMERSIAL',
      otherJobTypeDescription: '',
      projectTitle: '',
      externalWorkLocation: '',
      appointedPosition: '',
      equityShares: 'Tiada',
      startDate: '',
      endDate: '',
      duration: '',
      involvesAbsence: false,
      absenceDays: null,
      remunerationAmount: 0,
      involvesUniversityEntity: false,
      academicRelevanceStatement: '',

      // Section C
      declaredTruth: false,
      noConflictDuty: false,
      validTwelveMonths: false,
      universityRightToRevoke: false
    });

    if (this.academicFileInput?.nativeElement) {
      this.academicFileInput.nativeElement.value = '';
    }
    if (this.supportingFileInput?.nativeElement) {
      this.supportingFileInput.nativeElement.value = '';
    }

    if (this.cdr) {
      this.cdr.detectChanges();
    }
  }

  private prefillUserSession(): void {
    const user = this.authService.currentUser();
    if (user) {
      this.applicationForm.patchValue({
        fullName: user.fullName || '',
        staffId: user.staffId || '',
        department: user.department || '',
        appointmentDate: user.tarikhLantikan || ''
      });
    }
  }

  // Stepper navigation
  goToStep(stepNumber: number): void {
    if (stepNumber < 1 || stepNumber > 3) return;
    this.currentStep = stepNumber;
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  nextStep(): void {
    if (this.currentStep === 1) {
      if (this.isSectionAInvalid()) {
        this.markSectionATouched();
        this.showToast('Sila lengkapkan semua medan wajib di Bahagian A.', 'error');
        return;
      }
      this.goToStep(2);
    } else if (this.currentStep === 2) {
      if (this.isSectionBInvalid()) {
        this.markSectionBTouched();
        this.showToast('Sila lengkapkan semua medan wajib di Bahagian B.', 'error');
        return;
      }
      this.goToStep(3);
    }
  }

  prevStep(): void {
    if (this.currentStep > 1) {
      this.goToStep(this.currentStep - 1);
    }
  }

  // Section Validation checks
  isSectionAInvalid(): boolean {
    const fields = [
      'fullName',
      'staffId',
      'department',
      'positionGrade',
      'appointmentDate',
      'serviceStatus',
      'residentialAddress',
      'mailingAddress',
      'mobilePhone'
    ];
    return fields.some((field) => this.applicationForm.get(field)?.invalid);
  }

  private markSectionATouched(): void {
    [
      'fullName',
      'staffId',
      'department',
      'positionGrade',
      'appointmentDate',
      'serviceStatus',
      'residentialAddress',
      'mailingAddress',
      'mobilePhone'
    ].forEach((field) => this.applicationForm.get(field)?.markAsTouched());
  }

  isSectionBInvalid(): boolean {
    const fields = [
      'jobType',
      'projectTitle',
      'externalWorkLocation',
      'appointedPosition',
      'startDate',
      'endDate',
      'academicRelevanceStatement'
    ];
    if (this.applicationForm.get('jobType')?.value === 'LAIN_LAIN') {
      fields.push('otherJobTypeDescription');
    }
    if (this.applicationForm.get('involvesAbsence')?.value) {
      fields.push('absenceDays');
    }
    return fields.some((field) => this.applicationForm.get(field)?.invalid);
  }

  private markSectionBTouched(): void {
    [
      'jobType',
      'otherJobTypeDescription',
      'projectTitle',
      'externalWorkLocation',
      'appointedPosition',
      'startDate',
      'endDate',
      'involvesAbsence',
      'absenceDays',
      'remunerationAmount',
      'involvesUniversityEntity',
      'academicRelevanceStatement'
    ].forEach((field) => this.applicationForm.get(field)?.markAsTouched());
  }

  get isSectionCValid(): boolean {
    return (
      !!this.applicationForm.get('declaredTruth')?.value &&
      !!this.applicationForm.get('noConflictDuty')?.value &&
      !!this.applicationForm.get('validTwelveMonths')?.value &&
      !!this.applicationForm.get('universityRightToRevoke')?.value
    );
  }

  // Address copy helper
  copyResidentialAddress(): void {
    const residential = this.applicationForm.get('residentialAddress')?.value;
    if (residential) {
      this.applicationForm.patchValue({ mailingAddress: residential });
      this.showToast('Alamat kediaman disalin ke alamat surat-menyurat.', 'info');
    }
  }

  // Duration auto-calculation
  private calculateDuration(): void {
    const startStr = this.applicationForm.get('startDate')?.value;
    const endStr = this.applicationForm.get('endDate')?.value;
    if (startStr && endStr) {
      const start = new Date(startStr);
      const end = new Date(endStr);
      if (end >= start) {
        const diffTime = Math.abs(end.getTime() - start.getTime());
        const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24)) + 1;
        const months = Math.floor(diffDays / 30);
        const days = diffDays % 30;

        let result = '';
        if (months > 0) {
          result += `${months} Bulan`;
        }
        if (days > 0) {
          result += months > 0 ? ` ${days} Hari` : `${days} Hari`;
        }
        if (!result) result = `${diffDays} Hari`;

        this.applicationForm.patchValue({ duration: result }, { emitEvent: false });
      }
    }
  }

  // File Upload Handlers
  onFileSelected(event: Event, category: DocumentCategory): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      const file = input.files[0];
      this.handleFileUpload(file, category);
      input.value = ''; // reset so same file can be selected again
    }
  }

  onFileDropped(event: DragEvent, category: DocumentCategory): void {
    event.preventDefault();
    event.stopPropagation();
    if (event.dataTransfer?.files && event.dataTransfer.files.length > 0) {
      const file = event.dataTransfer.files[0];
      this.handleFileUpload(file, category);
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
  }

  private handleFileUpload(file: File, category: DocumentCategory): void {
    if (this.isReadOnly) {
      this.showToast('Permohonan telah dihantar dan tidak boleh diubah suai.', 'error');
      return;
    }

    // Size limit check (25MB)
    const maxSize = 25 * 1024 * 1024;
    if (file.size > maxSize) {
      this.showToast('Saiz fail melebihi had maksimum 25MB.', 'error');
      return;
    }

    // Extension validation
    const name = file.name.toLowerCase();
    const isAcademic = category === 'ACADEMIC_QUALIFICATION';
    const isValidAcademic = /\.(pdf|docx|png|jpg|jpeg)$/i.test(name);
    const isValidSupporting = /\.(pdf|docx)$/i.test(name);

    if (isAcademic && !isValidAcademic) {
      this.showToast('Hanya format .pdf, .docx, .png, dan .jpg dibenarkan untuk Kelayakan Akademik.', 'error');
      return;
    }
    if (!isAcademic && !isValidSupporting) {
      this.showToast('Hanya format .pdf dan .docx dibenarkan untuk Dokumen Sokongan.', 'error');
      return;
    }

    if (isAcademic) {
      this.isUploadingAcademic = true;
    } else {
      this.isUploadingSupporting = true;
    }

    this.documentService.uploadDocument(file, category).subscribe({
      next: (attachment: DocumentAttachment) => {
        if (isAcademic) {
          this.isUploadingAcademic = false;
          this.academicAttachments.push(attachment);
        } else {
          this.isUploadingSupporting = false;
          this.supportingAttachments.push(attachment);
        }
        this.cdr.detectChanges();
        this.showToast(`Fail '${file.name}' berjaya dimuat naik.`, 'success');
        // Auto-save draft so attachment ID is associated
        this.saveDraft(true);
      },
      error: (err) => {
        if (isAcademic) {
          this.isUploadingAcademic = false;
        } else {
          this.isUploadingSupporting = false;
        }
        this.cdr.detectChanges();
        console.error('File upload failed:', err);
        this.showToast(err.error?.message || 'Gagal memuat naik fail. Sila cuba lagi.', 'error');
      }
    });
  }

  // Document inline viewing
  viewDocument(attachment: DocumentAttachment): void {
    if (attachment && attachment.id) {
      this.documentService.viewDocument(attachment.id);
    }
  }

  // Document removal & server deletion
  deleteFile(item: DocumentAttachment, index: number, category: DocumentCategory): void {
    // 1. Remove the file immediately from the component's document list array
    if (category === 'ACADEMIC_QUALIFICATION') {
      this.academicAttachments.splice(index, 1);
      if (this.academicFileInput?.nativeElement) {
        this.academicFileInput.nativeElement.value = '';
      }
    } else {
      this.supportingAttachments.splice(index, 1);
      if (this.supportingFileInput?.nativeElement) {
        this.supportingFileInput.nativeElement.value = '';
      }
    }

    // 2. Call DELETE http://localhost:8080/api/documents/{id} (if it has an id)
    if (item && item.id) {
      this.documentService.deleteDocument(item.id).subscribe({
        next: () => {
          console.log(`Document ID ${item.id} deleted successfully from server.`);
        },
        error: (err: any) => {
          console.warn(`Failed to delete document ${item.id} on server:`, err);
        }
      });
    }

    // 3. Reset the file <input> value so the user can re-upload the same or a different file, and call this.cdr.detectChanges()
    this.cdr.detectChanges();
    this.showToast('Dokumen telah dipadam.', 'info');
  }

  removeAttachment(index: number, category: DocumentCategory): void {
    const item = category === 'ACADEMIC_QUALIFICATION'
      ? this.academicAttachments[index]
      : this.supportingAttachments[index];
    if (item) {
      this.deleteFile(item, index, category);
    } else {
      if (category === 'ACADEMIC_QUALIFICATION') {
        this.academicAttachments.splice(index, 1);
      } else {
        this.supportingAttachments.splice(index, 1);
      }
      this.cdr.detectChanges();
    }
  }

  // Draft & Submission
  private buildPayload(): Partial<Application> {
    const formVal = this.applicationForm.getRawValue();
    const allAttachmentIds = [
      ...this.academicAttachments.map((a) => a.id).filter((id): id is number => id !== undefined),
      ...this.supportingAttachments.map((a) => a.id).filter((id): id is number => id !== undefined)
    ];

    return {
      id: this.applicationId || undefined,
      ...formVal,
      attachmentIds: allAttachmentIds
    };
  }

  saveDraft(silent = false): void {
    if (this.isReadOnly) return;
    this.isSavingDraft = true;

    const payload = this.buildPayload();

    this.applicationService.saveDraft(payload).subscribe({
      next: (saved: Application) => {
        this.isSavingDraft = false;
        this.applicationId = saved.id || null;
        this.applicationStatus = saved.status || 'DRAFT';
        if (!silent) {
          this.showToast('Draf permohonan berjaya disimpan.', 'success');
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.isSavingDraft = false;
        console.error('Save draft failed:', err);
        if (!silent) {
          this.showToast(err.error?.message || 'Gagal menyimpan draf.', 'error');
        }
        this.cdr.detectChanges();
      }
    });
  }

  submitApplication(): void {
    if (this.isReadOnly) return;

    if (this.applicationForm.invalid || !this.isSectionCValid) {
      this.applicationForm.markAllAsTouched();
      this.showToast('Sila pastikan semua maklumat lengkap dan semua perakuan Bahagian C telah ditandakan.', 'error');
      return;
    }

    this.isSubmitting = true;
    const payload = this.buildPayload();

    this.applicationService.submitApplication(payload).subscribe({
      next: (submitted: Application) => {
        this.isSubmitting = false;
        this.isSubmitted = true;
        this.applicationId = submitted.id || null;
        this.applicationStatus = submitted.status || 'PENDING_SCHOOL_APPROVAL';
        this.isReadOnly = true;
        this.showToast('Permohonan anda telah berjaya dihantar ke peringkat kelulusan Pusat Pengajian!', 'success');
        this.cdr.detectChanges();
        this.router.navigate(['/status']);
      },
      error: (err) => {
        this.isSubmitting = false;
        console.error('Submission failed:', err);
        this.showToast(err.error?.message || 'Gagal menghantar permohonan. Sila semak semua medan.', 'error');
        this.cdr.detectChanges();
      }
    });
  }

  /**
   * Starts a brand new application:
   * 1. Resets stepper back to Step 1 (Maklumat Pemohon).
   * 2. Retains pre-filled Section A profile (Nama, No Staf, PTJ, Tarikh Lantikan).
   * 3. Clears all Section B inputs & Section C checkboxes.
   * 4. Clears active applicationId, uploaded files, and submitted read-only lock.
   */
  startNewApplication(): void {
    this.resetToFreshForm();
    this.showToast('Borang permohonan baharu sedia untuk diisi. Sila lengkapkan maklumat permohonan.', 'info');
  }

  // Toast Helper
  showToast(message: string, type: 'success' | 'error' | 'info' = 'info'): void {
    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }
    this.toast = { show: true, message, type };
    this.toastTimeout = setTimeout(() => {
      this.toast.show = false;
    }, 4500);
  }

  closeToast(): void {
    this.toast.show = false;
    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }
  }

  formatFileSize(bytes?: number): string {
    if (!bytes || bytes === 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
  }

  getStatusBadgeClass(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'badge-draft';
      case 'PENDING_SCHOOL_APPROVAL':
        return 'badge-pending';
      case 'PENDING_INTEGRITY_UNIT':
        return 'badge-integrity';
      case 'PENDING_VC_OFFICE':
        return 'badge-vc';
      case 'APPROVED':
        return 'badge-approved';
      case 'REJECTED':
        return 'badge-rejected';
      default:
        return 'badge-draft';
    }
  }

  getStatusLabel(status?: string): string {
    switch (status) {
      case 'DRAFT':
        return 'Draf';
      case 'PENDING_SCHOOL_APPROVAL':
        return 'Menunggu Kelulusan Dekan Pusat Pengajian';
      case 'PENDING_INTEGRITY_UNIT':
        return 'Menunggu Semakan Unit Integriti';
      case 'PENDING_VC_OFFICE':
        return 'Menunggu Kelulusan Pejabat Naib Canselor';
      case 'APPROVED':
        return 'Diluluskan';
      case 'REJECTED':
        return 'Ditolak';
      default:
        return status || 'Draf';
    }
  }
}

// Backward compatibility aliases
export const ApplicationForm = ApplicationFormComponent;
export type ApplicationForm = ApplicationFormComponent;
