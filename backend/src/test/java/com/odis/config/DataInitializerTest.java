package com.odis.config;

import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DataInitializer dataInitializer;

    @Test
    void testRun_SeedsAdminAndThreeReviewersWhenMissing() {
        when(userRepository.existsByRole(RoleEnum.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "encoded_" + inv.getArgument(0));

        dataInitializer.run();

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository, times(4)).save(captor.capture());

        List<UserEntity> savedUsers = captor.getAllValues();
        assertEquals(4, savedUsers.size());

        UserEntity dean = savedUsers.stream()
                .filter(u -> "dean@uum.edu.my".equals(u.getEmail()))
                .findFirst()
                .orElseThrow();
        assertEquals("Prof. Ts. Dr. Osman Ghazali", dean.getFullName());
        assertEquals("encoded_dean123", dean.getPassword());
        assertEquals("UUM01024", dean.getStaffId());
        assertEquals("School of Computing", dean.getDepartment());
        assertEquals(LocalDate.of(1975, 4, 12), dean.getDateOfBirth());
        assertEquals(LocalDate.of(2005, 6, 1), dean.getTarikhLantikan());
        assertEquals(RoleEnum.SCHOOL_DEAN, dean.getRole());

        UserEntity integrity = savedUsers.stream()
                .filter(u -> "integrity@uum.edu.my".equals(u.getEmail()))
                .findFirst()
                .orElseThrow();
        assertEquals("Roslee Bin Mardan", integrity.getFullName());
        assertEquals("encoded_integrity123", integrity.getPassword());
        assertEquals("UUM02115", integrity.getStaffId());
        assertEquals("Unit Integriti (Pejabat Undang-Undang)", integrity.getDepartment());
        assertEquals(LocalDate.of(1982, 8, 22), integrity.getDateOfBirth());
        assertEquals(LocalDate.of(2010, 3, 15), integrity.getTarikhLantikan());
        assertEquals(RoleEnum.INTEGRITY_UNIT, integrity.getRole());

        UserEntity vc = savedUsers.stream()
                .filter(u -> "vc@uum.edu.my".equals(u.getEmail()))
                .findFirst()
                .orElseThrow();
        assertEquals("Prof. Dr. Ahmad Martadha Mohamed", vc.getFullName());
        assertEquals("encoded_vc1234", vc.getPassword());
        assertEquals("UUM00001", vc.getStaffId());
        assertEquals("Pejabat Naib Canselor", vc.getDepartment());
        assertEquals(LocalDate.of(1968, 11, 5), vc.getDateOfBirth());
        assertEquals(LocalDate.of(1998, 1, 10), vc.getTarikhLantikan());
        assertEquals(RoleEnum.VC_OFFICE, vc.getRole());
    }

    @Test
    void testRun_SkipsSeedingWhenAllAccountsAlreadyExist() {
        when(userRepository.existsByRole(RoleEnum.ADMIN)).thenReturn(true);
        when(userRepository.existsByEmail("dean@uum.edu.my")).thenReturn(true);
        when(userRepository.existsByEmail("integrity@uum.edu.my")).thenReturn(true);
        when(userRepository.existsByEmail("vc@uum.edu.my")).thenReturn(true);

        dataInitializer.run();

        verify(userRepository, never()).save(any());
    }
}
