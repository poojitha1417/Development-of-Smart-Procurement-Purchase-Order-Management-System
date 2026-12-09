package com.infosys.procurement.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Optional<PurchaseOrder> findByPurchaseOrderNumber(String purchaseOrderNumber);
    boolean existsByPurchaseOrderNumber(String purchaseOrderNumber);
    boolean existsByRequisitionId(Long requisitionId);
    Optional<PurchaseOrder> findByRequisitionId(Long requisitionId);

    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();

    @Query("SELECT DISTINCT po FROM PurchaseOrder po WHERE " +
           "(:status IS NULL OR po.status = :status) AND " +
           "(:search IS NULL OR :search = '' OR " +
           " LOWER(po.purchaseOrderNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(po.supplierName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(po.paymentTerms) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(po.deliveryAddress) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(COALESCE(po.notes, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY po.createdAt DESC")
    List<PurchaseOrder> findWithFilters(
        @Param("search") String search,
        @Param("status") OrderStatus status
    );

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(po.grandTotal), 0) FROM PurchaseOrder po WHERE po.status != 'CANCELLED'")
    BigDecimal sumTotalCommittedSpend();

    @Query("SELECT COALESCE(SUM(po.grandTotal), 0) FROM PurchaseOrder po WHERE po.status = 'RECEIVED'")
    BigDecimal sumReceivedSpend();

    @Query("SELECT COALESCE(MAX(po.id), 0) FROM PurchaseOrder po")
    Long findMaxId();

    @Query("SELECT po FROM PurchaseOrder po WHERE " +
           "(:startDate IS NULL OR po.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR po.orderDate <= :endDate) AND " +
           "(:supplierId IS NULL OR po.supplierId = :supplierId) AND " +
           "(:status IS NULL OR po.status = :status) " +
           "ORDER BY po.orderDate DESC, po.id DESC")
    List<PurchaseOrder> findReportOrders(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("supplierId") Long supplierId,
        @Param("status") OrderStatus status
    );

    @Query("SELECT po FROM PurchaseOrder po WHERE " +
           "(:startDate IS NULL OR po.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR po.orderDate <= :endDate) AND " +
           "(:supplierId IS NULL OR po.supplierId = :supplierId) AND " +
           "(:status IS NULL OR po.status = :status)")
    Page<PurchaseOrder> findReportOrdersPage(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("supplierId") Long supplierId,
        @Param("status") OrderStatus status,
        Pageable pageable
    );

    @Query("SELECT YEAR(po.orderDate), MONTH(po.orderDate), SUM(po.grandTotal), COUNT(po) " +
           "FROM PurchaseOrder po " +
           "WHERE po.status != 'CANCELLED' AND " +
           "(:startDate IS NULL OR po.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR po.orderDate <= :endDate) AND " +
           "(:supplierId IS NULL OR po.supplierId = :supplierId) " +
           "GROUP BY YEAR(po.orderDate), MONTH(po.orderDate) " +
           "ORDER BY YEAR(po.orderDate) ASC, MONTH(po.orderDate) ASC")
    List<Object[]> aggregateMonthlySpending(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("supplierId") Long supplierId
    );

    @Query("SELECT po.supplierId, po.supplierName, COUNT(po), SUM(po.grandTotal) " +
           "FROM PurchaseOrder po " +
           "WHERE po.status != 'CANCELLED' AND " +
           "(:startDate IS NULL OR po.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR po.orderDate <= :endDate) " +
           "GROUP BY po.supplierId, po.supplierName " +
           "ORDER BY SUM(po.grandTotal) DESC")
    List<Object[]> aggregateTopSuppliers(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("SELECT po.status, COUNT(po), SUM(po.grandTotal) " +
           "FROM PurchaseOrder po " +
           "WHERE (:startDate IS NULL OR po.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR po.orderDate <= :endDate) AND " +
           "(:supplierId IS NULL OR po.supplierId = :supplierId) " +
           "GROUP BY po.status")
    List<Object[]> aggregateStatusDistribution(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("supplierId") Long supplierId
    );
}
