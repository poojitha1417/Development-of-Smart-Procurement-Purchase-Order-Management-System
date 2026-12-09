package com.infosys.procurement.requisition;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequisitionRepository extends JpaRepository<Requisition, Long> {
    Optional<Requisition> findByRequisitionNumber(String requisitionNumber);
    boolean existsByRequisitionNumber(String requisitionNumber);

    List<Requisition> findAllByOrderByCreatedAtDesc();

    @Query("SELECT r FROM Requisition r LEFT JOIN FETCH r.approvalHistory WHERE r.id = :id")
    Optional<Requisition> findByIdWithApprovals(@Param("id") Long id);

    @Query("SELECT DISTINCT r FROM Requisition r WHERE " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:priority IS NULL OR r.priority = :priority) AND " +
           "(:search IS NULL OR :search = '' OR " +
           " LOWER(r.requisitionNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(r.requesterName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(r.department) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(r.businessJustification) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(COALESCE(r.supplierName, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY r.createdAt DESC")
    List<Requisition> findWithFilters(
        @Param("search") String search,
        @Param("status") RequisitionStatus status,
        @Param("priority") RequisitionPriority priority
    );

    long countByStatus(RequisitionStatus status);

    @Query("SELECT COALESCE(SUM(r.totalAmount), 0) FROM Requisition r")
    BigDecimal sumTotalAmount();

    @Query("SELECT COALESCE(SUM(r.totalAmount), 0) FROM Requisition r WHERE r.status = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") RequisitionStatus status);

    @Query("SELECT COALESCE(MAX(r.id), 0) FROM Requisition r")
    Long findMaxId();

    @Query("SELECT r FROM Requisition r WHERE " +
           "(:startDate IS NULL OR r.requisitionDate >= :startDate) AND " +
           "(:endDate IS NULL OR r.requisitionDate <= :endDate) AND " +
           "(:department IS NULL OR :department = '' OR LOWER(r.department) = LOWER(:department)) AND " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:priority IS NULL OR r.priority = :priority) " +
           "ORDER BY r.requisitionDate DESC, r.id DESC")
    List<Requisition> findReportRequisitions(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("department") String department,
        @Param("status") RequisitionStatus status,
        @Param("priority") RequisitionPriority priority
    );

    @Query("SELECT r FROM Requisition r WHERE " +
           "(:startDate IS NULL OR r.requisitionDate >= :startDate) AND " +
           "(:endDate IS NULL OR r.requisitionDate <= :endDate) AND " +
           "(:department IS NULL OR :department = '' OR LOWER(r.department) = LOWER(:department)) AND " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:priority IS NULL OR r.priority = :priority)")
    Page<Requisition> findReportRequisitionsPage(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("department") String department,
        @Param("status") RequisitionStatus status,
        @Param("priority") RequisitionPriority priority,
        Pageable pageable
    );

    @Query("SELECT r.department, COUNT(r), SUM(r.totalAmount) " +
           "FROM Requisition r " +
           "WHERE (:startDate IS NULL OR r.requisitionDate >= :startDate) AND " +
           "(:endDate IS NULL OR r.requisitionDate <= :endDate) " +
           "GROUP BY r.department " +
           "ORDER BY SUM(r.totalAmount) DESC")
    List<Object[]> aggregateDepartmentSpending(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("SELECT DISTINCT r.department FROM Requisition r ORDER BY r.department ASC")
    List<String> findDistinctDepartments();
}
