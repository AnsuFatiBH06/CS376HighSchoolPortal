
package com.highschoolportal.services;

import com.highschoolportal.model.Manager;
import com.highschoolportal.model.School;
import com.highschoolportal.repository.SchoolRepository;

import java.sql.SQLException;
import java.util.List;

/** Exposes school approval, rejection, listing, and removal operations. */
public class SchoolAdministrationService {

    private final SchoolRepository repository = new SchoolRepository();

    /**
     * Retrieves schools whose registration is approved.
     *
     * @return approved schools
     * @throws SQLException if the repository cannot retrieve the schools
     */
    public List<School> getApprovedSchools() throws SQLException {
        return repository.findApprovedSchools();
    }

    /**
     * Retrieves schools awaiting an approval decision.
     *
     * @return pending schools
     * @throws SQLException if the repository cannot retrieve the schools
     */
    public List<School> getPendingSchools() throws SQLException {
        return repository.findPendingSchools();
    }

    /**
     * Retrieves schools whose registration was rejected.
     *
     * @return rejected schools
     * @throws SQLException if the repository cannot retrieve the schools
     */
    public List<School> getRejectedSchools() throws SQLException {
        return repository.findRejectedSchools();
    }

    /**
     * Approves a pending school registration.
     *
     * @param schoolID school to approve
     * @return {@code true} if one school record was changed
     * @throws SQLException if the repository cannot update the school
     */
    public boolean approveSchool(int schoolID) throws SQLException {
        return repository.approveSchool(schoolID);
    }

    /**
     * Rejects a pending school registration.
     *
     * @param schoolID school to reject
     * @return {@code true} if one school record was changed
     * @throws SQLException if the repository cannot update the school
     */
    public boolean rejectSchool(int schoolID) throws SQLException {
        return repository.rejectSchool(schoolID);
    }

    /**
     * Deletes the manager's school while retaining the manager account.
     *
     * @param manager manager whose school is to be removed
     * @return {@code true} if deletion succeeds; updates the manager's school ID on success
     * @throws IllegalArgumentException if the manager is missing or has an invalid ID
     * @throws IllegalStateException if the manager is not associated with a school
     * @throws SQLException if the repository cannot delete the school
     */
    public boolean deleteSchoolAndRetainManager(Manager manager)
            throws SQLException {

        if (manager == null || manager.getUserID() <= 0) {
            throw new IllegalArgumentException(
                    "A valid Manager account is required."
            );
        }

        int schoolID = manager.getSchoolID();

        if (schoolID <= 0) {
            throw new IllegalStateException(
                    "The Manager is not currently assigned to a school."
            );
        }

        boolean deleted = repository.deleteSchoolAndRetainManager(
                schoolID,
                manager.getUserID()
        );

        if (deleted) {
            manager.setSchoolID(-1);
        }

        return deleted;
    }

    /**
     * Builds a rejection notice containing each nonblank reason.
     *
     * @param reasons rejection reasons to include
     * @return formatted rejection email draft
     */
    public String generateEmail(String[] reasons) {
        String draft = "Dear Manager,\nWe are sorry to inform you that your school signup has been rejected.\n"
                + "Our reasons for the rejection are as follows:\n";

        for (int i = 0; i < reasons.length; i++) {
            if (reasons[i] != null && !reasons[i].isBlank()) {
                draft += reasons[i] + "\n";
            }
        }

        draft += "Thank you for your understanding, and best of luck moving forward.";
        return draft;
    }
}
