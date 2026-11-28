package com.odis.repository;

import com.odis.entity.ApplicationEntity;
import com.odis.entity.DocumentAttachmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentAttachmentRepository extends JpaRepository<DocumentAttachmentEntity, Long> {

    List<DocumentAttachmentEntity> findByApplication(ApplicationEntity application);

    @org.springframework.data.jpa.repository.Query("SELECT d FROM DocumentAttachmentEntity d WHERE d.application.id = :applicationId")
    List<DocumentAttachmentEntity> findByApplicationId(@org.springframework.data.repository.query.Param("applicationId") Long applicationId);

    List<DocumentAttachmentEntity> findByIdIn(List<Long> ids);
}
