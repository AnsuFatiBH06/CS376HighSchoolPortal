package com.highschoolportal.repository;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises exam-mark calculations, persistence, and teacher authorization in the test database. */
@EnabledIfEnvironmentVariable(named="HSPS_IT_SHARED_DB_ACK", matches="I_ACCEPT_SHARED_DB_WRITES")
class ExamMarkRepositoryIntegrationTest {
    private static final String URL = "jdbc:mysql://127.0.0.1:3307/xbb24198";
    private String user, password;
    private ExamMarkRepository repo;
    private final List<Fixture> fixtures = new ArrayList<>();
    /** Identifies a generated fixture row for exact cleanup. */
    private record Fixture(String table, String key, int id) {}
    private int teacher, otherTeacher, foreignTeacher, student, otherStudent, detail, credential, otherCredential, foreignCredential, year, offering;
    /** Parses a decimal fixture value.
     * @param value textual decimal value
     * @return the parsed decimal
     */
    private static java.math.BigDecimal n(String value) { return new java.math.BigDecimal(value); }
    private boolean verified;

    /** Opens the configured integration-test database connection.
     * @return an open database connection
     * @throws SQLException if connection setup fails
     */
    private Connection open() throws SQLException {
        return DriverManager.getConnection(URL, user, password);
    }
    /** Creates isolated teacher, student, subject, and enrollment fixtures.
     * @throws SQLException if fixture creation fails
     */
    @BeforeEach void setup() throws SQLException {
        assertEquals(URL, System.getenv("HSPS_IT_URL"));
        user = System.getenv("HSPS_IT_USER"); password = System.getenv("HSPS_IT_PASSWORD");
        assertEquals("xbb24198", user); assertNotNull(password);
        try (Connection c = open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT DATABASE()")) {
            assertTrue(r.next()); assertEquals("xbb24198", r.getString(1));
        }
        verified = true;
        repo = new ExamMarkRepository(this::open);
        String suffix = UUID.randomUUID().toString();
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                int school = school(c, "a-"+suffix), foreign = school(c, "b-"+suffix);
                credential = credentials(c, "Teacher");
                teacher = person(c,"Teacher",school,credential,"t-"+suffix);
                otherCredential=credentials(c,"Teacher");
                otherTeacher = person(c,"Teacher",school,otherCredential,"o-"+suffix);
                foreignCredential=credentials(c,"Teacher");
                foreignTeacher = person(c,"Teacher",foreign,foreignCredential,"f-"+suffix);
                student = person(c,"Student",school,credentials(c,"Student"),"s-"+suffix);
                otherStudent = person(c,"Student",school,credentials(c,"Student"),"x-"+suffix);
                year = insert(c,"AcademicYear","AcademicYearID","SchoolID,Name,ExamPeriodOpen",school,"IT-"+suffix,1);
                int subject = insert(c,"Subject","SubjectID","SchoolID,Code,Name",school,"IT-"+suffix,"Test mathematics");
                offering = insert(c,"SubjectAcademicYear","SubjectAcademicYearID","SubjectID,AcademicYearID,TeacherID,PassMark,MaxMark,ExamSeriesNumber",subject,year,teacher,n("50"),n("100"),2);
                int enrollment = insert(c,"StudentAcademicYear","StudentAcademicYearID","StudentID,AcademicYearID,Grade",student,year,"10");
                detail = insert(c,"Details","DetailID","StudentAcademicYearID,SubjectAcademicYearID",enrollment,offering);
                c.commit();
            } catch (SQLException | RuntimeException | Error ex) { c.rollback(); fixtures.clear(); throw ex; }
        }
    }
    /** Inserts a uniquely named school fixture.
     * @param c connection used for insertion
     * @param suffix unique suffix for the fixture
     * @return generated school ID
     * @throws SQLException if insertion fails
     */
    private int school(Connection c,String suffix) throws SQLException {
        return insert(c,"School","SchoolID","Name,Email,EmailDomain,Address,Status","IT-"+suffix,"office@"+suffix+".example",suffix+".example","Test only","Approved");
    }
    /** Inserts active test credentials for the specified role.
     * @param c connection used for insertion
     * @param role credentials role
     * @return generated credentials ID
     * @throws SQLException if insertion fails
     */
    private int credentials(Connection c,String role) throws SQLException {
        return insert(c,"Credentials","CredentialsID","PasswordHash,Role,MustChangePassword,Status","unusable-test-hash",role,0,"Active");
    }
    /** Inserts a person fixture associated with a school and credentials.
     * @param c connection used for insertion
     * @param table person table name
     * @param school school ID
     * @param cred credentials ID
     * @param suffix unique email suffix
     * @return generated person ID
     * @throws SQLException if insertion fails
     */
    private int person(Connection c,String table,int school,int cred,String suffix) throws SQLException {
        return insert(c,table,table+"ID","FName,LName,Email,DOB,SchoolID,CredentialsID","Test","Fixture",suffix+"@example.invalid",LocalDate.of(2000,1,1),school,cred);
    }
    /** Inserts a fixture and tracks its generated ID for teardown.
     * @param c connection used for insertion
     * @param table table receiving the fixture
     * @param key generated-key column
     * @param columns columns to populate
     * @param values bound values
     * @return generated fixture ID
     * @throws SQLException if insertion or key retrieval fails
     */
    private int insert(Connection c,String table,String key,String columns,Object... values) throws SQLException {
        String placeholders = String.join(",",Collections.nCopies(values.length,"?"));
        try (PreparedStatement p = c.prepareStatement("INSERT INTO "+table+" ("+columns+") VALUES ("+placeholders+")",Statement.RETURN_GENERATED_KEYS)) {
            for(int i=0;i<values.length;i++) p.setObject(i+1,values[i]);
            assertEquals(1,p.executeUpdate());
            try(ResultSet r=p.getGeneratedKeys()) { assertTrue(r.next()); int id=r.getInt(1); fixtures.add(new Fixture(table,key,id)); return id; }
        }
    }
    /** Executes a parameterized update to alter a test fixture.
     * @param sql SQL update statement
     * @param values bound values
     * @throws SQLException if update execution fails
     */
    private void update(String sql,Object... values) throws SQLException {
        try(Connection c=open(); PreparedStatement p=c.prepareStatement(sql)) {
            for(int i=0;i<values.length;i++) p.setObject(i+1,values[i]); p.executeUpdate();
        }
    }
    /** Removes exam records and all fixture rows created by this test.
     * @throws SQLException if cleanup fails
     */
    @AfterEach void cleanup() throws SQLException {
        if(!verified || fixtures.isEmpty()) return;
        try(Connection c=open()) {
            c.setAutoCommit(false);
            try {
                if(detail>0) try(PreparedStatement p=c.prepareStatement("DELETE FROM ExamMark WHERE DetailID=?")) { p.setInt(1,detail); p.executeUpdate(); }
                if(offering>0) try(PreparedStatement p=c.prepareStatement("DELETE FROM Exam WHERE SubjectAcademicYearID=?")) { p.setInt(1,offering); p.executeUpdate(); }
                for(int i=fixtures.size()-1;i>=0;i--) {
                    Fixture f=fixtures.get(i);
                    try(PreparedStatement p=c.prepareStatement("DELETE FROM "+f.table()+" WHERE "+f.key()+"=?")) { p.setInt(1,f.id()); p.executeUpdate(); }
                }
                c.commit();
            } catch(SQLException ex) { c.rollback(); throw ex; }
        }
    }
    /** Saves a mark for the fixture teacher and enrollment.
     * @param series exam series number
     * @param mark decimal mark text
     * @return calculated mark result
     * @throws SQLException if persistence fails
     */
    private com.highschoolportal.model.ExamMarkRules.Result save(int series,String mark) throws SQLException { return repo.saveMark(teacher,credential,detail,series,n(mark)); }
    /** Retrieves the fixture student's mark entry for its teacher.
     * @return matching mark entry
     * @throws SQLException if mark retrieval fails
     */
    private ExamMarkRepository.MarkEntry entry() throws SQLException { return repo.listForTeacher(teacher,credential).stream().filter(e->e.detailID()==detail).findFirst().orElseThrow(); }
    /** Verifies series marks are stored and the final mark is calculated. */
    @Test void storesSeriesAndCalculatesFinalMark() throws SQLException {
        assertTrue(entry().editable()); assertTrue(entry().marks().isEmpty());
        assertEquals("Incomplete",save(1,"30").status());assertNull(entry().finalMark());
        assertEquals("Passed",save(2,"25").status());assertEquals(n("55.00"),entry().finalMark());assertEquals(2,entry().marks().size());assertEquals("Passed",entry().resultStatus());
    }
    /** Verifies editing a series recalculates totals without adding a duplicate. */
    @Test void editingSeriesRecalculatesWithoutDuplicate() throws SQLException {
        save(1,"30");save(2,"25");assertEquals("Failed",save(2,"10").status());
        assertEquals(n("40.00"),entry().finalMark());assertEquals(n("10.00"),entry().marks().get(2));assertEquals(2,entry().marks().size());
    }
    /** Verifies over-maximum edits are atomic and leave the prior marks unchanged. */
    @Test void rejectsExcessTotalAtomically() throws SQLException {
        save(1,"60");assertThrows(IllegalArgumentException.class,()->save(2,"41"));assertEquals(1,entry().marks().size());assertNull(entry().finalMark());
        save(2,"40");assertEquals(n("100.00"),entry().finalMark());assertThrows(IllegalArgumentException.class,()->save(1,"61"));assertEquals(n("60.00"),entry().marks().get(1));assertEquals(n("100.00"),entry().finalMark());
    }
    /** Verifies wrong-school teachers and mismatched credentials cannot read or save marks. */
    @Test void preventsUnauthorizedTeachersAndCredentialMismatch() throws SQLException {
        assertTrue(repo.listForTeacher(otherTeacher,otherCredential).isEmpty());assertTrue(repo.listForTeacher(foreignTeacher,foreignCredential).isEmpty());assertTrue(repo.listForTeacher(teacher,otherCredential).isEmpty());
        assertThrows(SQLException.class,()->repo.saveMark(otherTeacher,otherCredential,detail,1,n("20")));
        assertThrows(SQLException.class,()->repo.saveMark(foreignTeacher,foreignCredential,detail,1,n("20")));
        assertThrows(SQLException.class,()->repo.saveMark(teacher,otherCredential,detail,1,n("20")));assertTrue(entry().marks().isEmpty());
    }
    /** Verifies a closed exam period and frozen enrollment prevent mark changes. */
    @Test void blocksClosedPeriodAndFrozenEnrolment() throws SQLException {
        update("UPDATE AcademicYear SET ExamPeriodOpen=0 WHERE AcademicYearID=?",year);assertFalse(entry().editable());assertThrows(SQLException.class,()->save(1,"20"));
        update("UPDATE AcademicYear SET ExamPeriodOpen=1 WHERE AcademicYearID=?",year);update("UPDATE Details SET IsFrozen=1 WHERE DetailID=?",detail);assertFalse(entry().editable());assertThrows(SQLException.class,()->save(1,"20"));assertTrue(entry().marks().isEmpty());
    }
    /** Verifies invalid series and inactive teacher credentials prevent mark saves. */
    @Test void rejectsInvalidSeriesAndInactiveTeacher() throws SQLException {
        assertThrows(IllegalArgumentException.class,()->save(3,"20"));assertTrue(entry().marks().isEmpty());
        update("UPDATE Credentials SET Status='Inactive' WHERE CredentialsID=?",credential);assertTrue(repo.listForTeacher(teacher,credential).isEmpty());assertThrows(SQLException.class,()->save(1,"20"));
    }
}
