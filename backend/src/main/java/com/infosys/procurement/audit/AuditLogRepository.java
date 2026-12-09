package com.infosys.procurement.audit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
        SELECT a FROM AuditLog a
        WHERE (:module IS NULL OR UPPER(a.module) = UPPER(:module))
          AND (:search IS NULL OR LOWER(a.action) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(a.actorName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(a.actorEmail, '')) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(a.details, '')) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(a.entityId, '')) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY a.createdAt DESC
        """)
    List<AuditLog> findFiltered(@Param("module") String module, @Param("search") String search);

    List<AuditLog> findTop20ByOrderByCreatedAtDesc();
}
