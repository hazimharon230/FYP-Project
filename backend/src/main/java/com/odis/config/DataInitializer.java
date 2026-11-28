package com.odis.config;

import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String adminEmail = "admin@odis.edu.my";

        if (!userRepository.existsByRole(RoleEnum.ADMIN)) {
            UserEntity adminUser = UserEntity.builder()
                    .fullName("System Administrator")
                    .email(adminEmail)
                    .password(passwordEncoder.encode("admin123"))
                    .role(RoleEnum.ADMIN)
                    .staffId("ADMIN001")
                    .department("Information Technology")
                    .dateOfBirth(LocalDate.of(1985, 5, 20))
                    .tarikhLantikan(LocalDate.of(2015, 1, 1))
                    .build();

            userRepository.save(adminUser);
            log.info("Default Admin user created successfully: email = '{}' (password: admin123)", adminEmail);
        } else {
            log.info("Admin user already exists. Skipping default admin seeding.");
        }

        // Seed hierarchical reviewer accounts
        seedReviewerIfMissing(
                "Prof. Ts. Dr. Osman Ghazali",
                "dean@uum.edu.my",
                "dean123",
                "UUM01024",
                "School of Computing",
                LocalDate.of(1975, 4, 12),
                LocalDate.of(2005, 6, 1),
                RoleEnum.SCHOOL_DEAN);

        seedReviewerIfMissing(
                "Roslee Bin Mardan",
                "integrity@uum.edu.my",
                "integrity123",
                "UUM02115",
                "Unit Integriti (Pejabat Undang-Undang)",
                LocalDate.of(1982, 8, 22),
                LocalDate.of(2010, 3, 15),
                RoleEnum.INTEGRITY_UNIT);

        seedReviewerIfMissing(
                "Prof. Dr. Ahmad Martadha Mohamed",
                "vc@uum.edu.my",
                "vc1234",
                "UUM00001",
                "Pejabat Naib Canselor",
                LocalDate.of(1968, 11, 5),
                LocalDate.of(1998, 1, 10),
                RoleEnum.VC_OFFICE);
    }

    private void seedReviewerIfMissing(String fullName,
            String email,
            String rawPassword,
            String staffId,
            String department,
            LocalDate dateOfBirth,
            LocalDate tarikhLantikan,
            RoleEnum role) {
        if (!userRepository.existsByEmail(email)) {
            UserEntity reviewer = UserEntity.builder()
                    .fullName(fullName)
                    .email(email)
                    .password(passwordEncoder.encode(rawPassword))
                    .role(role)
                    .staffId(staffId)
                    .department(department)
                    .dateOfBirth(dateOfBirth)
                    .tarikhLantikan(tarikhLantikan)
                    .build();
            userRepository.save(reviewer);
            log.info("Seeded {} reviewer account: email = '{}'", role, email);
        } else {
            log.info("Reviewer account '{}' already exists. Skipping seeding.", email);
        }
    }
}
