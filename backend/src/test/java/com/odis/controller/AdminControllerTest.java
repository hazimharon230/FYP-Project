package com.odis.controller;

import com.odis.dto.ApiResponse;
import com.odis.dto.UpdateRoleRequest;
import com.odis.dto.UserResponse;
import com.odis.enums.RoleEnum;
import com.odis.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AdminController adminController;

    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        userResponse = UserResponse.builder()
                .id(1L)
                .email("admin@odis.edu.my")
                .fullName("System Administrator")
                .role(RoleEnum.ADMIN)
                .staffId("ADM001")
                .department("Information Technology")
                .build();
    }

    @Test
    void testGetAllUsers() {
        when(userService.getAllUsers()).thenReturn(List.of(userResponse));

        ResponseEntity<List<UserResponse>> response = adminController.getAllUsers();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(userService).getAllUsers();
    }

    @Test
    void testUpdateUserRole() {
        UpdateRoleRequest request = new UpdateRoleRequest(RoleEnum.ADMIN);
        when(userService.updateUserRole(1L, RoleEnum.ADMIN)).thenReturn(userResponse);

        ResponseEntity<ApiResponse<UserResponse>> response = adminController.updateUserRole(1L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertEquals("User role updated successfully to ADMIN", response.getBody().getMessage());
        assertEquals(RoleEnum.ADMIN, response.getBody().getData().getRole());
        verify(userService).updateUserRole(1L, RoleEnum.ADMIN);
    }

    @Test
    void testDeleteUser() {
        doNothing().when(userService).deleteUser(1L);

        ResponseEntity<ApiResponse<Void>> response = adminController.deleteUser(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        verify(userService).deleteUser(1L);
    }
}

