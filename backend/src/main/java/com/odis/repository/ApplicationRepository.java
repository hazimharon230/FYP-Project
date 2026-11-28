package com.odis.repository;

import com.odis.entity.ApplicationEntity;
import com.odis.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {

    Optional<ApplicationEntity> findTopByApplicantOrderByUpdatedAtDesc(UserEntity applicant);

    Optional<ApplicationEntity> findTopByApplicantAndStatusOrderByUpdatedAtDesc(UserEntity applicant, String status);

    Optional<ApplicationEntity> findByIdAndApplicant(Long id, UserEntity applicant);

    List<ApplicationEntity> findByApplicantOrderByUpdatedAtDesc(UserEntity applicant);

    List<ApplicationEntity> findByApplicantOrderByCreatedAtDesc(UserEntity applicant);

    @Query("SELECT a FROM ApplicationEntity a WHERE a.applicant = :applicant AND a.status != 'DRAFT' ORDER BY a.createdAt DESC, a.id DESC")
    List<ApplicationEntity> findNonDraftByApplicantOrderByCreatedAtDesc(@Param("applicant") UserEntity applicant);

    @Query("SELECT a FROM ApplicationEntity a WHERE a.applicant = :applicant ORDER BY CASE WHEN a.status = 'DRAFT' THEN 0 ELSE 1 END, a.updatedAt DESC")
    List<ApplicationEntity> findActiveDraftOrLatest(@Param("applicant") UserEntity applicant);

    List<ApplicationEntity> findByStatusOrderByCreatedAtDesc(String status);

    List<ApplicationEntity> findByStatusInOrderByCreatedAtDesc(Collection<String> statuses);

    List<ApplicationEntity> findByStatusInOrderByUpdatedAtDesc(Collection<String> statuses);
}
