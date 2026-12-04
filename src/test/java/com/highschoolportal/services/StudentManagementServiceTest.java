package com.highschoolportal.services;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Tests validation of student enrollment, filters, manager IDs, and notifications. */
class StudentManagementServiceTest {

    /** Verifies valid student enrollment details are accepted. */
    @Test
    void acceptsValidStudentDetails() {

        assertNull(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                "Smith",
                "2008-05-10",
                1
        ));
    }

    /** Verifies a blank first name is rejected. */
    @Test
    void rejectsBlankFirstName() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                " ",
                "Smith",
                "2008-05-10",
                1
        ).contains("first name"));
    }

    /** Verifies a blank last name is rejected. */
    @Test
    void rejectsBlankLastName() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                " ",
                "2008-05-10",
                1
        ).contains("last name"));
    }

    /** Verifies a blank date of birth is rejected. */
    @Test
    void rejectsBlankDateOfBirth() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                "Smith",
                " ",
                1
        ).contains("date of birth"));
    }

    /** Verifies a date of birth not in ISO format is rejected. */
    @Test
    void rejectsInvalidDateOfBirthFormat() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                "Smith",
                "10/05/2008",
                1
        ).contains("YYYY-MM-DD"));
    }

    /** Verifies a nonpositive academic-year ID is rejected. */
    @Test
    void rejectsInvalidAcademicYear() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                "Smith",
                "2008-05-10",
                0
        ).contains("academic year"));
    }

    /** Verifies digits are rejected in a first name. */
    @Test
    void rejectsInvalidFirstName() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John123",
                "Smith",
                "2008-05-10",
                1
        ).contains("First name contains invalid characters"));
    }

    /** Verifies digits are rejected in a last name. */
    @Test
    void rejectsInvalidLastName() {

        assertTrue(StudentManagementService.validateStudentEnrollmentDetails(
                "John",
                "Smith123",
                "2008-05-10",
                1
        ).contains("Last name contains invalid characters"));
    }

    /** Verifies invalid subject-code filter characters are rejected. */
    @Test
    void rejectsInvalidSubjectCodeFilter() {

        assertTrue(StudentManagementService.validateStudentFilters(
                "MATHS123!",
                null
        ).contains("Subject code contains invalid characters"));
    }

    /** Verifies invalid certificate-status filter characters are rejected. */
    @Test
    void rejectsInvalidCertificateStatusFilter() {

        assertTrue(StudentManagementService.validateStudentFilters(
                null,
                "Passed!"
        ).contains("Certificate status contains invalid characters"));
    }

    /** Verifies a nonpositive manager ID is rejected for student listing. */
    @Test
    void rejectsInvalidManagerIDForStudentList() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new StudentManagementService().getAllStudents(0)
        );

        assertTrue(exception.getMessage().contains("Manager"));
    }

    /** Verifies a nonpositive manager ID is rejected for incomplete-curriculum listing. */
    @Test
    void rejectsInvalidManagerIDForIncompleteCurricula() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new StudentManagementService()
                        .getStudentsWithIncompleteCurricula(0)
        );

        assertTrue(exception.getMessage().contains("Manager"));
    }

    /** Verifies a valid notification message and identifiers are accepted. */
    @Test
    void acceptsValidNotification() {

        assertNull(StudentManagementService.validateNotification(
                1,
                1,
                "Please select your missing optional subjects."
        ));
    }

    /** Verifies a nonpositive manager ID is rejected for notifications. */
    @Test
    void rejectsInvalidManagerForNotification() {

        assertTrue(StudentManagementService.validateNotification(
                0,
                1,
                "Please select your missing optional subjects."
        ).contains("School Manager"));
    }

    /** Verifies a nonpositive student ID is rejected for notifications. */
    @Test
    void rejectsInvalidStudentForNotification() {

        assertTrue(StudentManagementService.validateNotification(
                1,
                0,
                "Please select your missing optional subjects."
        ).contains("student"));
    }

    /** Verifies a blank notification message is rejected. */
    @Test
    void rejectsBlankNotificationMessage() {

        assertTrue(StudentManagementService.validateNotification(
                1,
                1,
                " "
        ).contains("notification message"));
    }

    /** Verifies notification messages longer than 500 characters are rejected. */
    @Test
    void rejectsLongNotificationMessage() {

        assertTrue(StudentManagementService.validateNotification(
                1,
                1,
                "a".repeat(501)
        ).contains("500 characters or fewer"));
    }
}