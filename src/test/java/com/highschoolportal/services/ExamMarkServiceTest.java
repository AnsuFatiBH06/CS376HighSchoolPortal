package com.highschoolportal.services;

import com.highschoolportal.model.User;
import com.highschoolportal.model.ExamMarkRules;
import com.highschoolportal.repository.ExamMarkRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Tests exam-mark delegation, validation, and grading-rule calculations. */
class ExamMarkServiceTest {
    /** Parses a decimal test value without losing its textual scale.
     * @param value decimal text to parse
     * @return the corresponding decimal value
     */
    private static BigDecimal n(String value){return new BigDecimal(value);}
    private static final User TEACHER=new User(7,"Test","Teacher","test@example.invalid",42);
    private static final BigDecimal PASS=n("50.00"),MAX=n("100.00");
    /** Captures service calls and calculates results without a live database. */
    private static class FakeRepository extends ExamMarkRepository {
        int teacher,credential,detail,series,calls;
        BigDecimal mark;
        boolean fail;
        /** Creates a test repository that rejects attempts to connect to a database. */
        FakeRepository(){super(()->{throw new AssertionError("No live database in unit tests");});}
        /** Captures a teacher listing request and optionally simulates a SQL failure.
         * @param t teacher ID
         * @param c credentials ID
         * @return an empty list for the configured test scenario
         * @throws SQLException if failure simulation is enabled
         */
        @Override public List<MarkEntry> listForTeacher(int t,int c)throws SQLException {teacher=t;credential=c;calls++;if(fail)throw new SQLException("database unavailable");return List.of();}
        /** Captures a mark save request and optionally calculates or fails.
         * @param t teacher ID
         * @param c credentials ID
         * @param d enrollment detail ID
         * @param s exam series number
         * @param m mark to save
         * @return calculated result for the supplied series mark
         * @throws SQLException if failure simulation is enabled
         */
        @Override public ExamMarkRules.Result saveMark(int t,int c,int d,int s,BigDecimal m)throws SQLException {teacher=t;credential=c;detail=d;series=s;mark=m;calls++;if(fail)throw new SQLException("database unavailable");return ExamMarkRules.calculate(Map.of(s,m),2,PASS,MAX);}
    }
    /** Verifies listing forwards the teacher and credential identifiers. */
    @Test void passesTeacherAndCredentialIDs()throws SQLException {FakeRepository r=new FakeRepository();assertTrue(new ExamMarkService(r).listForTeacher(TEACHER).isEmpty());assertEquals(7,r.teacher);assertEquals(42,r.credential);}
    /** Verifies mark text is trimmed, parsed, and forwarded as a decimal. */
    @Test void savesValidatedDecimal()throws SQLException {FakeRepository r=new FakeRepository();new ExamMarkService(r).saveMark(TEACHER,11,2," 25.5 ");assertEquals(7,r.teacher);assertEquals(42,r.credential);assertEquals(11,r.detail);assertEquals(2,r.series);assertEquals(n("25.50"),r.mark);}
    /** Verifies absent or invalid teacher authentication is rejected before delegation. */
    @Test void rejectsInvalidLogin(){FakeRepository r=new FakeRepository();ExamMarkService s=new ExamMarkService(r);assertThrows(IllegalArgumentException.class,()->s.listForTeacher(null));assertThrows(IllegalArgumentException.class,()->s.saveMark(new User(7,"A","B","a",0),1,1,"10"));assertEquals(0,r.calls);}
    /** Verifies invalid enrollment and series identifiers are rejected before delegation. */
    @Test void rejectsInvalidIDs(){FakeRepository r=new FakeRepository();ExamMarkService s=new ExamMarkService(r);assertThrows(IllegalArgumentException.class,()->s.saveMark(TEACHER,0,1,"10"));assertThrows(IllegalArgumentException.class,()->s.saveMark(TEACHER,1,0,"10"));assertEquals(0,r.calls);}
    /** Verifies malformed, null, and invalid-range marks are rejected. */
    @Test void rejectsInvalidMarks(){FakeRepository r=new FakeRepository();ExamMarkService s=new ExamMarkService(r);for(String text:new String[]{"","abc","-1","1.234","1000000","NaN"})assertThrows(IllegalArgumentException.class,()->s.saveMark(TEACHER,1,1,text));assertThrows(IllegalArgumentException.class,()->s.saveMark(TEACHER,1,1,null));assertEquals(0,r.calls);}
    /** Verifies SQL failures from repository operations propagate through the service. */
    @Test void propagatesDatabaseFailure(){FakeRepository r=new FakeRepository();r.fail=true;ExamMarkService s=new ExamMarkService(r);assertThrows(SQLException.class,()->s.listForTeacher(TEACHER));assertThrows(SQLException.class,()->s.saveMark(TEACHER,1,1,"10"));}
    /** Verifies a partial set of exam marks remains incomplete. */
    @Test void incompleteUntilAllSeriesEntered(){var result=ExamMarkRules.calculate(Map.of(1,n("60")),2,PASS,MAX);assertEquals(n("60.00"),result.total());assertNull(result.finalMark());assertEquals("Incomplete",result.status());}
    /** Verifies all marks are summed and the pass threshold is inclusive. */
    @Test void sumsMarksAndPassesAtThreshold(){var result=ExamMarkRules.calculate(Map.of(1,n("25"),2,n("25")),2,PASS,MAX);assertEquals(n("50.00"),result.finalMark());assertEquals("Passed",result.status());}
    /** Verifies an entered zero mark can produce a failing final result. */
    @Test void zeroIsAnEnteredMarkAndCanFail(){var result=ExamMarkRules.calculate(Map.of(1,n("0"),2,n("40")),2,PASS,MAX);assertEquals(n("40.00"),result.finalMark());assertEquals("Failed",result.status());}
    /** Verifies combined marks above the maximum are rejected. */
    @Test void rejectsCombinedMarksOverMaximum(){assertThrows(IllegalArgumentException.class,()->ExamMarkRules.calculate(Map.of(1,n("60"),2,n("41")),2,PASS,MAX));}
    /** Verifies a mark assigned to an out-of-range series is rejected. */
    @Test void rejectsOutOfRangeSeries(){assertThrows(IllegalArgumentException.class,()->ExamMarkRules.calculate(Map.of(3,n("20")),2,PASS,MAX));}
    /** Verifies invalid grading configurations are rejected. */
    @Test void rejectsMissingOrInvalidRules(){assertFalse(ExamMarkRules.validConfiguration(0,PASS,MAX));assertFalse(ExamMarkRules.validConfiguration(2,null,MAX));assertFalse(ExamMarkRules.validConfiguration(2,MAX,PASS));assertThrows(IllegalArgumentException.class,()->ExamMarkRules.calculate(Map.of(),0,PASS,MAX));}
}
