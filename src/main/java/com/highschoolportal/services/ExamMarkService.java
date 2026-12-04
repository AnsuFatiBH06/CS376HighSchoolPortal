package com.highschoolportal.services;

import com.highschoolportal.model.ExamMarkRules;
import com.highschoolportal.model.User;
import com.highschoolportal.repository.ExamMarkRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Validates teacher mark-entry requests before delegating them to the repository. */
public class ExamMarkService {
    private final ExamMarkRepository repository;
    /** Creates the service with the default exam-mark repository. */
    public ExamMarkService() { this(new ExamMarkRepository()); }
    /**
     * Creates the service with a specific repository.
     *
     * @param repository repository used for mark operations
     * @throws NullPointerException if {@code repository} is {@code null}
     */
    public ExamMarkService(ExamMarkRepository repository) { this.repository=Objects.requireNonNull(repository); }
    /**
     * Ensures the supplied user identifies a logged-in teacher.
     *
     * @param user user whose teacher and credential IDs are checked
     * @throws IllegalArgumentException if the user or either ID is invalid
     */
    private void validateUser(User user) {
        if(user==null || user.getUserID()<1 || user.getCredentialsID()<1) throw new IllegalArgumentException("A valid teacher login is required.");
    }
    /**
     * Retrieves marks for the authenticated teacher.
     *
     * @param user logged-in teacher
     * @return mark entries for the teacher's assigned offerings
     * @throws IllegalArgumentException if {@code user} is not a valid login
     * @throws SQLException if the repository cannot retrieve marks
     */
    public List<ExamMarkRepository.MarkEntry> listForTeacher(User user) throws SQLException {
        validateUser(user);
        return repository.listForTeacher(user.getUserID(),user.getCredentialsID());
    }
    /**
     * Parses, validates, and saves a mark for the teacher's assigned student.
     *
     * @param user logged-in teacher
     * @param detailID enrollment detail receiving the mark
     * @param series examination series number
     * @param text textual mark value entered by the teacher
     * @return the recalculated final mark and result status
     * @throws IllegalArgumentException if the login, detail, series, or mark is invalid
     * @throws SQLException if the repository cannot save the mark
     */
    public ExamMarkRules.Result saveMark(User user,int detailID,int series,String text) throws SQLException {
        validateUser(user);
        if(detailID<1 || series<1) throw new IllegalArgumentException("Select a student and examination series.");
        BigDecimal mark;
        try { mark=new BigDecimal(text==null?"":text.trim()); }
        catch(NumberFormatException ex) { throw new IllegalArgumentException("Enter a valid numeric mark.",ex); }
        return repository.saveMark(user.getUserID(),user.getCredentialsID(),detailID,series,ExamMarkRules.validateMark(mark));
    }
}
