package com.highschoolportal.services;
import com.highschoolportal.model.School;
import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.SchoolRepository;

import java.sql.SQLException;

/** Validates school registration details and persists pending registrations. */
public class SchoolRegistrationService {
    private final SchoolRepository schoolRepository;

    /** Creates the service using the default school repository. */
    public SchoolRegistrationService() {
        this(new SchoolRepository());
    }

    /**
     * Creates the service with a repository, primarily for package-level tests.
     *
     * @param schoolRepository repository used to persist registrations
     */
    SchoolRegistrationService(SchoolRepository schoolRepository) {
        this.schoolRepository = schoolRepository;
    }

    /**
     * Validates school name, email, email domain, and address fields.
     *
     * @param schoolName school name to validate
     * @param email school email address
     * @param emailDomain school's allowed email domain
     * @param address school mailing address
     * @return {@code null} if all values are valid, otherwise the first validation message
     */
    public static String validateSchoolDetails(String schoolName, String email, String emailDomain, String address) {

        if (schoolName == null || schoolName.isBlank()) {
            return "School Name should not be empty";
        }

        if (email == null || email.isBlank()) {
            return "School Email should not be empty";
        }

        if (emailDomain == null || emailDomain.isBlank()) {
            return "School Email Domain should not be empty";
        }

        if (address == null || address.isBlank()) {
            return "School Address should not be empty";
        }

        if (schoolName.trim().length() < 4 || schoolName.trim().length() > 35) {
            return "School Name should be between 4 and 35 characters";
        }

        if(!schoolName.matches("^[A-Za-z0-9 .'-]+$")) {
            return "School name contains invalid characters.";
        }   

        // if (!email.contains("@")) {
        //     //display error next to field
        //     return "School Email should contain the character: '@'";
        // }

        if(!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "Enter a valid school email.";
        }

        // if (!emailDomain.contains(".")) {
        //     //display error next to field
        //     return "Email Domain should contain '.' at least once.";
        // }

        if(!emailDomain.matches("^[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "Enter a valid email domain.";
        }

        String emailDomainPart = email.substring(email.indexOf("@") + 1);

        if(!emailDomainPart.equalsIgnoreCase(emailDomain)) {
            return "Email must match the school domain.";
        }

        if (address.trim().length() < 10 || address.trim().length() > 100) {
            return "Address should be between 10 and 100 characters";
        }

        if(!address.matches("^[A-Za-z0-9 ,./#-]+$")) {
            return "Address contains invalid characters.";
        }

        return null;
    }

    /**
     * Attempts to register a school and manager as a pending school.
     *
     * @param school school details to register
     * @param manager manager account associated with the school
     * @return {@code true} if the repository inserts the registration; {@code false} on SQL failure
     */
    public boolean registerSchool(School school, Manager manager) {
        try {
            return this.schoolRepository.insertPendingSchool(school, manager);
        } catch (SQLException e) {
            return false;
        }
    }
}
