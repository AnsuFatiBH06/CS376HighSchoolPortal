package com.highschoolportal.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests subject-name, subject-code, and examination-rule validation. */
class SubjectManagementServiceTest {

    /** Verifies a valid subject name and code are accepted. */
    @Test
    void acceptsValidSchoolDetails() {

        assertNull(SubjectManagementService.validateSubject(
                "Logic & Algorithms",
                "CS282"
                // true,
                // 40,
                // 100,
                // 1
        ));
    }

    /** Verifies a blank subject name is rejected. */
    @Test
    void rejectsBlankName() {

        assertTrue(SubjectManagementService.validateSubject(
                " ",
                "CS282"
                // true,
                // 40,
                // 100,
                // 1
        ).contains("Subject Name"));
    }

    /** Verifies a blank subject code is rejected. */
    @Test
    void rejectsBlankCode() {

        assertTrue(SubjectManagementService.validateSubject(
                "Logic & Algorithms",
                " "
                // true,
                // 40,
                // 100,
                // 1
        ).contains("Subject Code"));
    }

    /** Verifies a subject name shorter than the allowed range is rejected. */
    @Test
    void rejectsShortName() {

        assertTrue(SubjectManagementService.validateSubject(
                "LL",
                "CS282"
                // true,
                // 40,
                // 100,
                // 1
        ).contains("between 3 and 45 characters"));
    }

    /** Verifies a subject name longer than the allowed range is rejected. */
    @Test
    void rejectsLongName() {

        assertTrue(SubjectManagementService.validateSubject(
                "Logic & AlgorithmsLogic & AlgorithmsLogic & AlgorithmsLogic & AlgorithmsLogic & AlgorithmsLogic & AlgorithmsLogic & AlgorithmsLogic & Algorithms",
                "CS282"
                // true,
                // 40,
                // 100,
                // 1
        ).contains("between 3 and 45 characters"));
    }

    /** Verifies a subject name containing invalid characters is rejected. */
    @Test
    void rejectsInvalidName() {

        assertTrue(SubjectManagementService.validateSubject(
                "@@@@@###",
                "CS282"
        ).contains("valid subject name"));
    }

    /** Verifies a subject code shorter than the allowed range is rejected. */
    @Test
    void rejectsShortCode() {

        assertTrue(SubjectManagementService.validateSubject(
                "Logic & Algorithms",
                "CS"
        ).contains("between 3 and 15 characters"));
    }

    /** Verifies a subject code longer than the allowed range is rejected. */
    @Test
    void rejectsLongCode() {

        assertTrue(SubjectManagementService.validateSubject(
                "Logic & Algorithms",
                "CS282CS282CS282CS282CS282CS282CS282CS282CS282CS282CS282CS282CS282CS282"
        ).contains("between 3 and 15 characters"));
    }

    /** Verifies subject codes must use uppercase letters, digits, or hyphens. */
    @Test
    void rejectsInvalidCode() {

        assertTrue(SubjectManagementService.validateSubject(
                "Logic & Algorithms",
                "ccccccc"
        ).contains("uppercase letters, numbers, and hyphens"));
    }

    /** Verifies a negative pass mark is rejected. */
    @Test
    void rejectsNegativePassMark() {

        assertTrue(SubjectManagementService.validateRules(
                -50,
                100,
                1
        ).contains("pass mark cannot be negative"));
    }

    /** Verifies a negative maximum mark is rejected. */
    @Test
    void rejectsNegativeMaxMark() {

        assertTrue(SubjectManagementService.validateRules(
                40,
                -100,
                1
        ).contains("maximum mark cannot be negative"));
    }

    /** Verifies equal pass and maximum marks are accepted. */
    @Test
    void acceptsPassMarkEqualToMaxMark() {

        assertNull(SubjectManagementService.validateRules(
                60,
                60,
                1
        ));
    }

    /** Verifies a pass mark greater than the maximum mark is rejected. */
    @Test
    void rejectsPassMarkGreaterThanMaxMark() {

        assertTrue(SubjectManagementService.validateRules(
                90,
                50,
                1
        ).contains("pass mark cannot exceed the maximum mark"));
    }

    /** Verifies the maximum supported number of exam series is accepted. */
    @Test
    void acceptsFourExams() {

        assertNull(SubjectManagementService.validateRules(
                40,
                100,
                4
        ));
    }

    /** Verifies zero exam series is rejected. */
    @Test
    void rejectsZeroExams() {

        assertTrue(SubjectManagementService.validateRules(
                40,
                100,
                0
        ).contains("should be between 1 and 4"));
    }

    /** Verifies more than four exam series are rejected. */
    @Test
    void rejectsMoreThanFourExams() {

        assertTrue(SubjectManagementService.validateRules(
                40,
                100,
                5
        ).contains("should be between 1 and 4"));
    }
}
