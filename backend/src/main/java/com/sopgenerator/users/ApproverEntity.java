package com.sopgenerator.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Row of the `approver` table (at most one row, enforced by a unique index). */
@Entity
@Table(name = "approver")
public class ApproverEntity {

    @Id
    @Column(name = "user_id", length = 64)
    private String userId;

    @Column(name = "email", nullable = false, length = 320)
    private String email;

    @Column(name = "full_name", nullable = false, length = 201)
    private String fullName;

    @Column(name = "designation", nullable = false, length = 100)
    private String designation;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ApproverEntity() {}

    ApproverEntity(Approver approver, Instant createdAt) {
        this.userId = approver.userId();
        this.email = approver.email();
        this.fullName = approver.fullName();
        this.designation = approver.designation();
        this.createdAt = createdAt;
    }

    Approver toApprover() {
        return new Approver(userId, email, fullName, designation);
    }
}
