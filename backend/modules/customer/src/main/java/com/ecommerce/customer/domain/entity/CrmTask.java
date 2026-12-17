package com.ecommerce.customer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "crm_task", schema = "customer")
public class CrmTask {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "priority", nullable = false, length = 20)
    private String priority;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "assigned_to", length = 80)
    private String assignedTo;

    @Column(name = "created_by", nullable = false, length = 80)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected CrmTask() {
        // Required by JPA
    }

    private CrmTask(
            UUID id,
            String customerEmail,
            String title,
            String description,
            String priority,
            LocalDate dueDate,
            String assignedTo,
            String createdBy,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        if (customerEmail == null || customerEmail.isBlank()) {
            throw new IllegalArgumentException("customerEmail must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        this.customerEmail = customerEmail.trim().toLowerCase(Locale.ROOT);
        this.title = title.trim();
        this.description = (description == null || description.isBlank()) ? null : description.trim();
        this.priority = normalizePriority(priority);
        this.status = "OPEN";
        this.dueDate = dueDate;
        this.assignedTo = (assignedTo == null || assignedTo.isBlank()) ? createdBy : assignedTo.trim();
        this.createdBy = (createdBy == null || createdBy.isBlank()) ? "admin" : createdBy.trim();
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static CrmTask create(
            String customerEmail,
            String title,
            String description,
            String priority,
            LocalDate dueDate,
            String assignedTo,
            String createdBy,
            Instant now
    ) {
        return new CrmTask(UUID.randomUUID(), customerEmail, title, description, priority, dueDate, assignedTo, createdBy, now);
    }

    public void updateStatus(String newStatus, Instant now) {
        String normalized = normalizeStatus(newStatus);
        this.status = normalized;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
        if ("DONE".equals(normalized)) {
            this.completedAt = now;
        } else {
            this.completedAt = null;
        }
    }

    public boolean isOpen() {
        return "OPEN".equals(status) || "IN_PROGRESS".equals(status);
    }

    public boolean isOverdue(LocalDate today) {
        return isOpen() && dueDate != null && dueDate.isBefore(today);
    }

    private static String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) return "NORMAL";
        String upper = priority.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "LOW", "NORMAL", "HIGH", "URGENT" -> upper;
            default -> "NORMAL";
        };
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return "OPEN";
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "OPEN", "IN_PROGRESS", "DONE", "CANCELLED" -> upper;
            default -> "OPEN";
        };
    }

    public UUID getId() { return id; }
    public String getCustomerEmail() { return customerEmail; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public LocalDate getDueDate() { return dueDate; }
    public String getAssignedTo() { return assignedTo; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getCompletedAt() { return completedAt; }
}