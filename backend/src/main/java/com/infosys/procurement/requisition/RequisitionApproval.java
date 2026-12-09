package com.infosys.procurement.requisition;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "requisition_approvals")
public class RequisitionApproval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisition_id", nullable = false)
    @JsonBackReference
    private Requisition requisition;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(nullable = false, length = 150)
    private String actor;

    @Column(length = 500)
    private String comments;

    @Column(name = "action_date", nullable = false)
    private LocalDateTime actionDate = LocalDateTime.now();

    protected RequisitionApproval() {}

    public RequisitionApproval(Requisition requisition, String action, String actor, String comments) {
        this.requisition = requisition;
        this.action = action;
        this.actor = actor;
        this.comments = comments;
        this.actionDate = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Requisition getRequisition() { return requisition; }
    public void setRequisition(Requisition requisition) { this.requisition = requisition; }
    public String getAction() { return action; }
    public String getActor() { return actor; }
    public String getComments() { return comments; }
    public LocalDateTime getActionDate() { return actionDate; }
}
