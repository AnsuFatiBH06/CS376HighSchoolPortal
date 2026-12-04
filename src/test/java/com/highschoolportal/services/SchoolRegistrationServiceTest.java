package com.highschoolportal.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests acceptance and validation errors for school registration details. */
class SchoolRegistrationServiceTest {

    /** Verifies valid school name, email, domain, and address are accepted. */
    @Test
    void acceptsValidSchoolDetails() {

        assertNull(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ));
    }

    /** Verifies a blank school name is rejected. */
    @Test
    void rejectsBlankSchoolName() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                " ",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("School Name"));
    }

    /** Verifies a blank school email is rejected. */
    @Test
    void rejectsBlankEmail() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                " ",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("School Email"));
    }

    /** Verifies a blank email domain is rejected. */
    @Test
    void rejectsBlankEmailDomain() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uks",
                " ",
                "City of Glasgow, Scotland"
        ).contains("School Email Domain"));
    }

    /** Verifies a blank school address is rejected. */
    @Test
    void rejectsBlankAddress() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                " "
        ).contains("School Address"));
    }

    /** Verifies a school name shorter than the allowed range is rejected. */
    @Test
    void rejectsShortSchoolName() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Str",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("between 4 and 35 characters"));
    }

    /** Verifies a school name longer than the allowed range is rejected. */
    @Test
    void rejectsLongSchoolName() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strrrrrrrrrrrrrrrrrraaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaathclyyyyyyyyyyyyyyyyyyyyyyyyde",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("between 4 and 35 characters"));
    }

    /** Verifies unsupported characters in a school name are rejected. */
    @Test
    void rejectsInvalidSchoolName() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "@@@@@@########,,,",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("invalid characters"));
    }

    /** Verifies an email without a valid address format is rejected. */
    @Test
    void rejectsInvalidEmail() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "managerstrath.ac.uk",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("valid school email"));
    }

    /** Verifies an invalid email domain is rejected. */
    @Test
    void rejectsInvalidEmailDomain() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "@strathuk",
                "City of Glasgow, Scotland"
        ).contains("valid email domain"));
    }

    /** Verifies the email address must match the configured school domain. */
    @Test
    void rejectsUnmatchingEmailAndDomain() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@test.com",
                "strath.ac.uk",
                "City of Glasgow, Scotland"
        ).contains("Email must match"));
    }

    /** Verifies an address shorter than the allowed range is rejected. */
    @Test
    void rejectsShortAddress() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "test"
        ).contains("between 10 and 100 characters"));
    }

    /** Verifies an address longer than the allowed range is rejected. */
    @Test
    void rejectsLongAddress() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        ).contains("between 10 and 100 characters"));
    }

    /** Verifies unsupported characters in a school address are rejected. */
    @Test
    void rejectsInvalidAddress() {

        assertTrue(SchoolRegistrationService.validateSchoolDetails(
                "Strathclyde School",
                "manager@strath.ac.uk",
                "strath.ac.uk",
                "@@@@@@@@:::"
        ).contains("Address contains"));
    }
}