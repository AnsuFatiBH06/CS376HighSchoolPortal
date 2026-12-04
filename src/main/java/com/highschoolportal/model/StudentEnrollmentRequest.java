package com.highschoolportal.model;

public class StudentEnrollmentRequest {
    
    // Student's Information
    private final String firstName;
    private final String lastName;
    private final String dateOfBirth;
    private final int academicYearID;

    /**
     * Creates a request to enroll a student in an academic year.
     *
     * @param firstName student's first name
     * @param lastName student's last name
     * @param dateOfBirth student's date of birth as supplied by the form
     * @param academicYearID identifier of the requested academic year
     */
    public StudentEnrollmentRequest(String firstName, String lastName, String dateOfBirth, int academicYearID) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.academicYearID = academicYearID;
    }

    /** @return student's first name */
    public String getFirstName() {
        return firstName;
    }

    /** @return student's last name */
    public String getLastName() {
        return lastName;
    }

    /** @return student's date of birth in its supplied string form */
    public String getDateOfBirth() {
        return dateOfBirth;
    }

    /** @return identifier of the requested academic year */
    public int getAcademicYearID() {
        return academicYearID;
    }
}
