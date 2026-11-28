package com.odis.dto;

import com.odis.enums.RoleEnum;
import jakarta.validation.constraints.NotNull;

public class UpdateRoleRequest {

    @NotNull(message = "Role is required")
    private RoleEnum role;

    public UpdateRoleRequest() {
    }

    public UpdateRoleRequest(RoleEnum role) {
        this.role = role;
    }

    public RoleEnum getRole() { return role; }
    public void setRole(RoleEnum role) { this.role = role; }
}
