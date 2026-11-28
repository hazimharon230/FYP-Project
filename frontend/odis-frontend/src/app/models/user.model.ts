export type Role = 'APPLICANT' | 'SCHOOL_DEAN' | 'INTEGRITY_UNIT' | 'VC_OFFICE' | 'ADMIN';

export interface User {
  id: number;
  fullName: string;
  email: string;
  dateOfBirth?: string;
  tarikhLantikan?: string;
  staffId?: string;
  department?: string;
  role: Role;
  createdAt?: string;
  updatedAt?: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  message?: string;
  id: number;
  fullName: string;
  email: string;
  role: Role;
  staffId?: string;
  department?: string;
  dateOfBirth?: string;
  tarikhLantikan?: string;
  token?: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
  dateOfBirth?: string;
  tarikhLantikan?: string;
  dob?: string;
  staffId?: string;
  department?: string;
}

export interface UpdateRoleRequest {
  role: Role;
}

export interface ApiResponse<T = any> {
  success: boolean;
  message: string;
  data?: T;
  timestamp?: string;
}
