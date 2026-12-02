package com.highschoolportal.model;

import java.util.ArrayList;
import java.util.List;

// Holds the outcome of a bulk student import
public class StudentImportResult {

    private int createdCount;
    private final List<String> errors = new ArrayList<>();

    public void incrementCreated() { createdCount++; }

    public void addError(String error) { errors.add(error); }

    public int getCreatedCount() { return createdCount; }

    public List<String> getErrors() { return errors; }
}