package com.highschoolportal.model;

import java.util.ArrayList;
import java.util.List;

// Holds the outcome of a bulk student import
public class StudentImportResult {

    private int createdCount;
    private final List<String> errors = new ArrayList<>();

    /** Increments the number of student records successfully created. */
    public void incrementCreated() { createdCount++; }

    /**
     * Adds an error reported while processing an import row.
     *
     * @param error description of the import error
     */
    public void addError(String error) { errors.add(error); }

    /** @return the number of students created by the import */
    public int getCreatedCount() { return createdCount; }

    /** @return the errors collected during the import */
    public List<String> getErrors() { return errors; }
}