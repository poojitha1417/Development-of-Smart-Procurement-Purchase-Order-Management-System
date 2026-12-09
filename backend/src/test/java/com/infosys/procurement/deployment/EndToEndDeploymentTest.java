package com.infosys.procurement.deployment;

import com.infosys.procurement.auth.Role;
import com.infosys.procurement.auth.SecurityUtils;
import com.infosys.procurement.auth.User;
import com.infosys.procurement.config.HealthController;
import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.order.PurchaseOrderItem;
import com.infosys.procurement.order.PurchaseOrderRepository;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionItem;
import com.infosys.procurement.requisition.RequisitionPriority;
import com.infosys.procurement.requisition.RequisitionRepository;
import com.infosys.procurement.requisition.RequisitionStatus;
import com.infosys.procurement.supplier.SupplierRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EndToEndDeploymentTest {

    @Mock
    private DataSource dataSource;

    @Mock
    private Connection connection;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private RequisitionRepository requisitionRepository;

    @Mock
    private SupplierRepository supplierRepository;

    private User sampleAuthUser;

    @BeforeEach
    void setUp() {
        sampleAuthUser = new User(
                "procurement.officer@procura.com",
                "$2a$10$hashedPassword1234567890",
                "Jane Doe",
                Role.ROLE_PROCUREMENT,
                true
        );

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(sampleAuthUser, null, sampleAuthUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("A. Health Check Endpoint - Verifies Database Liveness and Returns 200 OK")
    void testProductionHealthCheck_HealthyDatabase() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(anyInt())).thenReturn(true);

        HealthController healthController = new HealthController(dataSource);
        ResponseEntity<Map<String, Object>> response = healthController.health();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().get("status"));
        assertEquals("UP", response.getBody().get("database"));
        assertEquals("smart-procurement-api", response.getBody().get("application"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    @DisplayName("A. Health Check Endpoint - Reports 503 SERVICE_UNAVAILABLE when Database is Down")
    void testProductionHealthCheck_DatabaseDown() throws SQLException {
        when(dataSource.getConnection()).thenThrow(new SQLException("Connection refused to MySQL:3306"));

        HealthController healthController = new HealthController(dataSource);
        ResponseEntity<Map<String, Object>> response = healthController.health();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("DOWN", response.getBody().get("status"));
        assertEquals("DOWN", response.getBody().get("database"));
        assertTrue(response.getBody().containsKey("databaseError"));
    }

    @Test
    @DisplayName("F. Impersonation Protection - Authenticated Actor Must Derive from Validated SecurityContext")
    void testImpersonationPrevention_SecurityContextActorAttribution() {
        // Confirm SecurityUtils retrieves the verified authenticated principal
        Optional<User> currentUserOpt = SecurityUtils.getAuthenticatedUser();
        assertTrue(currentUserOpt.isPresent(), "SecurityContext must contain the authenticated user");
        User currentUser = currentUserOpt.get();
        assertEquals("Jane Doe", currentUser.getName());
        assertEquals("procurement.officer@procura.com", currentUser.getEmail());
        assertEquals(Role.ROLE_PROCUREMENT, currentUser.getRole());

        // Attempting to spoof actor with an arbitrary client string must be rejected in favor of SecurityUtils
        String verifiedActor = SecurityUtils.getAuthenticatedActorName("Malicious Hacker");
        assertEquals("Jane Doe (procurement.officer@procura.com)", verifiedActor,
                "System must attribute actions to the authenticated actor rather than spoofed strings");
    }

    @Test
    @DisplayName("D. Financial Precision & Spend Business Rules - Cancelled Orders Excluded from Spend")
    void testFinancialCalculations_CancelledOrdersExclusion() {
        // Given three orders: 1 ISSUED, 1 RECEIVED, 1 CANCELLED
        PurchaseOrder issuedPo = new PurchaseOrder(
                "PO-2026-0001", 1L, 1L, "Apex Office",
                LocalDate.now(), LocalDate.now().plusDays(10),
                OrderStatus.ISSUED, "Net 30", "Tech Park", "Notes"
        );
        issuedPo.addItem(new PurchaseOrderItem(issuedPo, 1L, "Monitor", "4K", 2, "Units", new BigDecimal("500.00")));
        issuedPo.setTaxAmount(new BigDecimal("100.00"));
        issuedPo.setShippingAmount(new BigDecimal("50.00"));
        issuedPo.recalculateTotals(); // Grand total: 1000 + 100 + 50 = 1150.00

        PurchaseOrder receivedPo = new PurchaseOrder(
                "PO-2026-0002", 2L, 1L, "Apex Office",
                LocalDate.now(), LocalDate.now().plusDays(10),
                OrderStatus.RECEIVED, "Net 30", "Tech Park", "Notes"
        );
        receivedPo.addItem(new PurchaseOrderItem(receivedPo, 2L, "Laptops", "Dev", 2, "Units", new BigDecimal("1000.00")));
        receivedPo.setTaxAmount(new BigDecimal("200.00"));
        receivedPo.setShippingAmount(new BigDecimal("100.00"));
        receivedPo.recalculateTotals(); // Grand total: 2000 + 200 + 100 = 2300.00

        PurchaseOrder cancelledPo = new PurchaseOrder(
                "PO-2026-0003", 3L, 2L, "Greenline",
                LocalDate.now(), LocalDate.now().plusDays(10),
                OrderStatus.CANCELLED, "Net 30", "Tech Park", "Cancelled order"
        );
        cancelledPo.addItem(new PurchaseOrderItem(cancelledPo, 3L, "Machinery", "Heavy", 1, "Units", new BigDecimal("5000.00")));
        cancelledPo.setTaxAmount(new BigDecimal("500.00"));
        cancelledPo.setShippingAmount(new BigDecimal("200.00"));
        cancelledPo.recalculateTotals(); // Grand total: 5000 + 500 + 200 = 5700.00

        List<PurchaseOrder> allOrders = List.of(issuedPo, receivedPo, cancelledPo);

        // Business Rule: Total committed spend includes active/completed orders, but strictly EXCLUDES CANCELLED
        BigDecimal totalCommittedSpend = allOrders.stream()
                .filter(po -> po.getStatus() != OrderStatus.CANCELLED)
                .map(PurchaseOrder::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // $1150.00 + $2300.00 = $3450.00 (Cancelled $5700.00 is NOT counted)
        assertEquals(new BigDecimal("3450.00"), totalCommittedSpend);

        // Fulfilled spend sums only RECEIVED
        BigDecimal fulfilledSpend = allOrders.stream()
                .filter(po -> po.getStatus() == OrderStatus.RECEIVED)
                .map(PurchaseOrder::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(new BigDecimal("2300.00"), fulfilledSpend);
    }

    @Test
    @DisplayName("C. Multi-Item Line Requisition Calculation - Verifies Line Total & Grand Total Precision")
    void testRequisitionMultiItem_CalculatedTotals() {
        Requisition req = new Requisition(
                "PR-2026-0099", "Sarah Jenkins", "Information Technology",
                LocalDate.now(), LocalDate.now().plusDays(15),
                RequisitionPriority.HIGH, RequisitionStatus.DRAFT,
                "Developer Workstations", 1L, "Apex Office"
        );

        RequisitionItem item1 = new RequisitionItem(
                req, "Ergonomic Chairs", "Mesh executive chairs",
                4, "Units", new BigDecimal("250.00")
        );

        RequisitionItem item2 = new RequisitionItem(
                req, "Standing Desks", "Motorized dual-motor desks",
                2, "Units", new BigDecimal("450.50")
        );

        req.addItem(item1);
        req.addItem(item2);

        // 4 * 250.00 = 1000.00
        assertEquals(new BigDecimal("1000.00"), item1.getLineTotal());
        // 2 * 450.50 = 901.00
        assertEquals(new BigDecimal("901.00"), item2.getLineTotal());
        // Grand total: 1000.00 + 901.00 = 1901.00
        assertEquals(new BigDecimal("1901.00"), req.getTotalAmount());
    }
}
