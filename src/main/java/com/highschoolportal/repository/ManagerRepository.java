package com.highschoolportal.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.Manager.SuperManagerStatus;

/** Reads and updates manager super-manager request statuses. */
public class ManagerRepository {
    /**
     * Marks a manager's super-manager status as pending.
     *
     * @param manager manager submitting the request
     * @return {@code true} if exactly one manager record was updated
     * @throws SQLException if the database update fails
     */
    public boolean requestSuperManagerStatus(Manager manager) throws SQLException {
        String sql =
        """
        UPDATE Manager
        SET SuperManagerStatus = 'pending'
        WHERE ManagerID = ?;
        """;

        try(Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, manager.getUserID());

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Lists managers whose super-manager status is pending.
     *
     * @return pending managers
     * @throws SQLException if the query fails
     */
    public List<Manager> findPendingSuperManagers() throws SQLException {
        String sql =
                """
                SELECT *
                FROM Manager
                WHERE SuperManagerStatus = 'pending'
                """;

        return getManagers(sql);
    }

    /**
     * Lists managers whose super-manager status is approved.
     *
     * @return approved managers
     * @throws SQLException if the query fails
     */
    public List<Manager> findApprovedSuperManagers() throws SQLException {
        String sql =
                """
                SELECT *
                FROM Manager
                WHERE SuperManagerStatus = 'approved'
                """;

        return getManagers(sql);
    }

    /**
     * Changes a manager's super-manager status to approved.
     *
     * @param managerID manager to approve
     * @return {@code true} if exactly one manager record was updated
     * @throws SQLException if the database update fails
     */
    public boolean approveSuperManager(int managerID) throws SQLException {
        String sql =
                """
                UPDATE Manager
                SET SuperManagerStatus = 'approved'
                WHERE ManagerID = ?
                """;

        try(Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, managerID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Clears a manager's super-manager status after rejection.
     *
     * @param managerID manager to reject
     * @return {@code true} if exactly one manager record was updated
     * @throws SQLException if the database update fails
     */
    public boolean rejectSuperManager(int managerID) throws SQLException {
        String sql =
                """
                UPDATE Manager
                SET SuperManagerStatus = 'none'
                WHERE ManagerID = ?
                """;

        try(Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, managerID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Maps query results to manager models, preserving nullable school assignments.
     *
     * @param sql SQL query selecting manager records
     * @return mapped managers
     * @throws SQLException if the query or result mapping fails
     */
    private List<Manager> getManagers(String sql) throws SQLException {
        List<Manager> managers = new ArrayList<>();

        try(Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet result = statement.executeQuery()) {

            while(result.next()) {
                Integer schoolId = (Integer) result.getObject("SchoolID");
                String superManagerStatus = result.getString("SuperManagerStatus");
                if (schoolId == null) {
                    managers.add(new Manager(
                                    result.getInt("ManagerID"),
                                    result.getString("FName"),
                                    result.getString("LName"),
                                    result.getString("Email"),
                                    result.getInt("CredentialsID"),
                                    SuperManagerStatus.valueOf(superManagerStatus.toUpperCase())
                                )
                    );
                } else {
                    managers.add(new Manager(
                                    result.getInt("ManagerID"),
                                    result.getString("FName"),
                                    result.getString("LName"),
                                    result.getString("Email"),
                                    result.getInt("CredentialsID"),
                                    SuperManagerStatus.valueOf(superManagerStatus.toUpperCase()),
                                    schoolId
                                )
                    );
                }
            }
        }
        return managers;
    }
}
