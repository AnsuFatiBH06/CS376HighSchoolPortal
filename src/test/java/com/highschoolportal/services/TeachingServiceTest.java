package com.highschoolportal.services;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Tests teaching-service validation for enrollment and material operations. */
class TeachingServiceTest {

    /** Verifies an invalid teacher ID is rejected when listing enrolled students. */
    @Test
    void rejectsInvalidTeacherIDForEnrolledStudents() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().getEnrolledStudents(0, 1)
        );

        assertTrue(exception.getMessage().contains("Teacher"));
    }

    /** Verifies an invalid subject ID is rejected when listing enrolled students. */
    @Test
    void rejectsInvalidSubjectForEnrolledStudents() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().getEnrolledStudents(1, 0)
        );

        assertTrue(exception.getMessage().contains("subject"));
    }

    /** Verifies a PDF upload with valid identifiers is accepted. */
    @Test
    void acceptsValidTeachingMaterialUpload() {

        assertNull(TeachingService.validateTeachingMaterialUpload(
                1,
                1,
                1,
                "lecture.pdf"
        ));
    }

    /** Verifies an invalid teacher ID is rejected for material upload. */
    @Test
    void rejectsInvalidTeacherForTeachingMaterialUpload() {

        assertTrue(TeachingService.validateTeachingMaterialUpload(
                0,
                1,
                1,
                "lecture.pdf"
        ).contains("Teacher"));
    }

    /** Verifies an invalid subject ID is rejected for material upload. */
    @Test
    void rejectsInvalidSubjectForTeachingMaterialUpload() {

        assertTrue(TeachingService.validateTeachingMaterialUpload(
                1,
                0,
                1,
                "lecture.pdf"
        ).contains("subject"));
    }

    /** Verifies a nonpositive week is rejected for material upload. */
    @Test
    void rejectsInvalidWeekForTeachingMaterialUpload() {

        assertTrue(TeachingService.validateTeachingMaterialUpload(
                1,
                1,
                0,
                "lecture.pdf"
        ).contains("week number"));
    }

    /** Verifies a non-PDF material filename is rejected. */
    @Test
    void rejectsNonPdfTeachingMaterialUpload() {

        assertTrue(TeachingService.validateTeachingMaterialUpload(
                1,
                1,
                1,
                "lecture.docx"
        ).contains("PDF file"));
    }

    /** Verifies an invalid student ID is rejected when listing materials. */
    @Test
    void rejectsInvalidStudentForTeachingMaterials() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().getStudentTeachingMaterials(0, 1)
        );

        assertTrue(exception.getMessage().contains("Student"));
    }

    /** Verifies an invalid subject ID is rejected when listing materials. */
    @Test
    void rejectsInvalidSubjectForTeachingMaterials() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().getStudentTeachingMaterials(1, 0)
        );

        assertTrue(exception.getMessage().contains("subject"));
    }

    /** Verifies an invalid student ID is rejected when downloading material. */
    @Test
    void rejectsInvalidStudentForTeachingMaterialDownload() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().downloadTeachingMaterial(0, 1)
        );

        assertTrue(exception.getMessage().contains("Student"));
    }

    /** Verifies an invalid material ID is rejected when downloading material. */
    @Test
    void rejectsInvalidMaterialForTeachingMaterialDownload() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TeachingService().downloadTeachingMaterial(1, 0)
        );

        assertTrue(exception.getMessage().contains("teaching material"));
    }
}