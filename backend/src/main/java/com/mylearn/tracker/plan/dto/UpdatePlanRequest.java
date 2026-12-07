package com.mylearn.tracker.plan.dto;

import com.mylearn.tracker.plan.PlanStatus;
import com.mylearn.tracker.plan.PlanTag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Full replacement of the editable plan fields. Archiving/activating is a {@code status} change.
 * {@code version} must be the version the client last read; otherwise the update is rejected as stale.
 * {@code targetDate = null} removes the target date; {@code tag = null} (or blank) removes the tag.
 */
public record UpdatePlanRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 4000) String description,
        @NotNull PlanStatus status,
        @NotNull Long version,
        LocalDate targetDate,
        @Pattern(regexp = PlanTag.PATTERN, message = PlanTag.MESSAGE) String tag) {

    public UpdatePlanRequest(String name, String description, PlanStatus status, Long version) {
        this(name, description, status, version, null, null);
    }

    public UpdatePlanRequest(String name, String description, PlanStatus status, Long version, LocalDate targetDate) {
        this(name, description, status, version, targetDate, null);
    }
}
