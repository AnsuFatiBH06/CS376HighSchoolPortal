package com.highschoolportal.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests validation of academic-year dates and optional-subject rules. */
class BusinessRuleServiceTest {

    private final LocalDate start =
            LocalDate.of(2026, 9, 1);

    private final LocalDate end =
            LocalDate.of(2027, 6, 30);

    /** Verifies a valid academic year and subject configuration is accepted. */
    @Test
    void acceptsValidAcademicYearAndRules() {

        assertNull(BusinessRuleService.validateAcademicYear(
                "2026/2027",
                start,
                end,
                1,
                3,
                5
        ));
    }

    /** Verifies a blank academic-year name is rejected. */
    @Test
    void rejectsBlankName() {

        assertTrue(BusinessRuleService.validateAcademicYear(
                " ",
                start,
                end,
                0,
                2,
                5
        ).contains("name"));
    }

    /** Verifies the end date must be later than the start date. */
    @Test
    void rejectsEndDateBeforeOrEqualToStartDate() {

        assertTrue(BusinessRuleService.validateAcademicYear(
                "2026/2027",
                start,
                start,
                0,
                2,
                5
        ).contains("after"));
    }

    /** Verifies a negative optional-subject minimum is rejected. */
    @Test
    void rejectsNegativeOptionalSubjectMinimum() {

        assertTrue(BusinessRuleService.validateAcademicYear(
                "2026/2027",
                start,
                end,
                -1,
                2,
                5
        ).contains("negative"));
    }

    /** Verifies the optional-subject minimum cannot exceed its maximum. */
    @Test
    void rejectsMinimumOptionalSubjectsGreaterThanMaximum() {

        assertTrue(BusinessRuleService.validateAcademicYear(
                "2026/2027",
                start,
                end,
                3,
                2,
                5
        ).contains("cannot exceed"));
    }

    /** Verifies at least one passed subject must be required. */
    @Test
    void rejectsRequiredPassedSubjectsBelowOne() {

        assertTrue(BusinessRuleService.validateAcademicYear(
                "2026/2027",
                start,
                end,
                0,
                2,
                0
        ).contains("at least 1"));
    }
}