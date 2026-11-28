package com.odis.repository;

import com.odis.entity.ApprovalWorkflowEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalWorkflowRepository extends JpaRepository<ApprovalWorkflowEntity, Long> {

    List<ApprovalWorkflowEntity> findByApplicationIdOrderByDecidedAtAsc(Long applicationId);
}
