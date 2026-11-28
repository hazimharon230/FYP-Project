package com.odis.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.odis.enums.RoleEnum;

import java.time.LocalDate;

public class LoginResponse {

    private String message;
    private Long id;
    private String fullName;
    private String email;
    private RoleEnum role;
    private String staffId;
    private String department;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate tarikhLantikan;

    public LoginResponse() {
    }

    public LoginResponse(String message, Long id, String fullName, String email, RoleEnum role,
                         String staffId, String department, LocalDate dateOfBirth, LocalDate tarikhLantikan) {
        this.message = message;
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.staffId = staffId;
        this.department = department;
        this.dateOfBirth = dateOfBirth;
        this.tarikhLantikan = tarikhLantikan;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String message;
        private Long id;
        private String fullName;
        private String email;
        private RoleEnum role;
        private String staffId;
        private String department;
        private LocalDate dateOfBirth;
        private LocalDate tarikhLantikan;

        public Builder message(String message) { this.message = message; return this; }
        public Builder id(Long id) { this.id = id; return this; }
        public Builder fullName(String fullName) { this.fullName = fullName; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder role(RoleEnum role) { this.role = role; return this; }
        public Builder staffId(String staffId) { this.staffId = staffId; return this; }
        public Builder department(String department) { this.department = department; return this; }
        public Builder dateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; return this; }
        public Builder tarikhLantikan(LocalDate tarikhLantikan) { this.tarikhLantikan = tarikhLantikan; return this; }

        public LoginResponse build() {
            return new LoginResponse(message, id, fullName, email, role, staffId, department, dateOfBirth, tarikhLantikan);
        }
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public RoleEnum getRole() { return role; }
    public void setRole(RoleEnum role) { this.role = role; }

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public LocalDate getTarikhLantikan() { return tarikhLantikan; }
    public void setTarikhLantikan(LocalDate tarikhLantikan) { this.tarikhLantikan = tarikhLantikan; }
}
