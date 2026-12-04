package com.highschoolportal.services;

import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.ManagerRepository;

import java.sql.SQLException;
import java.util.List;


/** Provides manager requests and administration of super-manager status. */
public class SuperManagerService {
    private final ManagerRepository managerRepository;

    /** Creates the service with its default manager repository. */
    public SuperManagerService() {
        this(new ManagerRepository());
    }

    /**
     * Creates the service with a repository, primarily for package-level tests.
     *
     * @param managerRepository repository used for super-manager status
     */
    SuperManagerService(ManagerRepository managerRepository) {
        this.managerRepository = managerRepository;
    }

    /**
     * Submits a super-manager request; reports database failures as {@code false}.
     *
     * @param manager manager requesting super-manager status
     * @return {@code true} if the request was stored, otherwise {@code false}
     */
    public boolean requestSuperStatus(Manager manager) {
        try {
            return this.managerRepository.requestSuperManagerStatus(manager);
        } catch (SQLException exception) {
            return false;
        }
    }

    /**
     * Lists managers with approved super-manager status.
     *
     * @return approved super managers
     * @throws SQLException if the repository cannot retrieve the list
     */
    public List<Manager> getApprovedSuperManagers() throws SQLException {
        return this.managerRepository.findApprovedSuperManagers();
    }

    /**
     * Lists managers with pending super-manager requests.
     *
     * @return pending super-manager requests
     * @throws SQLException if the repository cannot retrieve the list
     */
    public List<Manager> getPendingSuperManagers() throws SQLException {
        return this.managerRepository.findPendingSuperManagers();
    }

    /**
     * Approves a manager's super-manager request.
     *
     * @param managerID manager to approve
     * @return {@code true} if one manager record was updated
     * @throws SQLException if the repository cannot update the record
     */
    public boolean approveSuperManager(int managerID) throws SQLException {
        return this.managerRepository.approveSuperManager(managerID);
    }

    /**
     * Rejects a manager's super-manager request by clearing its status.
     *
     * @param managerID manager to reject
     * @return {@code true} if one manager record was updated
     * @throws SQLException if the repository cannot update the record
     */
    public boolean rejectSuperManager(int managerID) throws SQLException {
        return this.managerRepository.rejectSuperManager(managerID);
    }
}
