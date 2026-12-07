package com.mylearn.tracker.plan.dto;

import com.mylearn.tracker.plan.PlanTag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * @param targetDate optional "finish by" day
 * @param tag        optional subject area (CS, MATH, SCIENCE, FINANCE, BUSINESS, LANGUAGE, HUMANITIES, OTHER; case-insensitive)
 */
public record CreatePlanRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 4000) String description,
        LocalDate targetDate,
        @Pattern(regexp = PlanTag.PATTERN, message = PlanTag.MESSAGE) String tag) {

    public CreatePlanRequest(String name, String description) {
        this(name, description, null, null);
    }

    public CreatePlanRequest(String name, String description, LocalDate targetDate) {
        this(name, description, targetDate, null);
    }
}
