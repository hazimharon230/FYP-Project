package com.odis.service;

import com.odis.dto.UserResponse;
import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = UserEntity.builder()
                .id(1L)
                .email("admin@odis.edu.my")
                .fullName("System Administrator")
                .role(RoleEnum.APPLICANT)
                .staffId("ADM001")
                .department("Information Technology")
                .build();
    }

    @Test
    void testUpdateUserRole_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateUserRole(1L, RoleEnum.ADMIN);

        assertNotNull(response);
        assertEquals(RoleEnum.ADMIN, response.getRole());
        assertEquals(RoleEnum.ADMIN, user.getRole());
        verify(userRepository).findById(1L);
        verify(userRepository).save(user);
    }

    @Test
    void testUpdateUserRole_NotFound() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.updateUserRole(999L, RoleEnum.ADMIN));
        verify(userRepository, never()).save(any());
    }

    @Test
    void testGetAllUsers() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<UserResponse> list = userService.getAllUsers();

        assertEquals(1, list.size());
        assertEquals("System Administrator", list.get(0).getFullName());
        verify(userRepository).findAll();
    }

    @Test
    void testDeleteUser_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteUser(1L);

        verify(userRepository).findById(1L);
        verify(userRepository).delete(user);
    }
}

