package com.infosys.procurement.audit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowNotificationRepository extends JpaRepository<WorkflowNotification, Long> {
    List<WorkflowNotification> findTop30ByOrderByCreatedAtDesc();
    List<WorkflowNotification> findByReadFalse();
}
