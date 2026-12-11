package com.staffforge.allocation;

import com.staffforge.project.ProjectPosition;
import com.staffforge.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Assigns a person (userId) to a ProjectPosition for a period, at a given percentage.
 * The project is reachable through position.getProject().
 */
@Entity
@Table(name = "allocations")
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "position_id", nullable = false)
    private ProjectPosition position;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "allocation_percentage", nullable = false)
    @Min(0)
    @Max(100)
    private Integer allocationPercentage;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        validateCapacity();
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        validateCapacity();
    }

    private void validateCapacity() {
        if (allocationPercentage == null || allocationPercentage < 0 || allocationPercentage > 100) {
            throw new IllegalArgumentException("Allocation percentage must be between 0 and 100");
        }
        if (startDate == null) {
            throw new IllegalArgumentException("Allocation start date is required");
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Allocation end date must not be before start date");
        }
    }

    public Allocation() {}

    public Allocation(ProjectPosition position, User user, Integer allocationPercentage,
                      LocalDate startDate, LocalDate endDate) {
        this.position = position;
        this.user = user;
        setAllocationPercentage(allocationPercentage);
        this.startDate = startDate;
        this.endDate = endDate;
        validateDates();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProjectPosition getPosition() { return position; }
    public void setPosition(ProjectPosition position) { this.position = position; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Long getUserId() { return user != null ? user.getId() : null; }
    public Integer getAllocationPercentage() { return allocationPercentage; }
    public void setAllocationPercentage(Integer allocationPercentage) {
        if (allocationPercentage == null || allocationPercentage < 0 || allocationPercentage > 100) {
            throw new IllegalArgumentException("Allocation percentage must be between 0 and 100");
        }
        this.allocationPercentage = allocationPercentage;
    }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
        validateDates();
    }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
        validateDates();
    }
    public LocalDateTime getCreatedAt() { return createdAt; }

    private void validateDates() {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Allocation end date must not be before start date");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Allocation that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
