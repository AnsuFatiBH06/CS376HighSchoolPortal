-- CS376 High School Portal | Final database setup
-- Source: structure export dated 2026-12-03; MariaDB 11.8.6.
-- Run once in an EMPTY database. No DROP, CREATE DATABASE or USE statements.
-- Demo passwords are documented in README_DATABASE.md.
SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Import into an EMPTY MariaDB 11.8 database selected by the operator.
--

-- --------------------------------------------------------

--
-- Table structure for table `AcademicYear`
--

CREATE TABLE `AcademicYear` (
  `AcademicYearID` int(11) NOT NULL,
  `SchoolID` int(11) NOT NULL,
  `Name` varchar(255) NOT NULL,
  `StartDate` date DEFAULT NULL,
  `EndDate` date DEFAULT NULL,
  `MinOptionalSubjects` int(11) DEFAULT NULL,
  `MaxOptionalSubjects` int(11) DEFAULT NULL,
  `RequiredPassedSubjects` int(11) DEFAULT NULL,
  `ExamPeriodOpen` tinyint(1) NOT NULL DEFAULT 0,
  `IsEnded` tinyint(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Attendance`
--

CREATE TABLE `Attendance` (
  `AttendanceID` int(11) NOT NULL,
  `DetailID` int(11) NOT NULL,
  `SessionDate` date NOT NULL,
  `WeekNumber` int(11) NOT NULL,
  `Status` enum('Present','Late','Absent') NOT NULL,
  `ApprovalStatus` enum('Pending','Approved','Rejected') NOT NULL DEFAULT 'Pending'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Credentials`
--

CREATE TABLE `Credentials` (
  `CredentialsID` int(11) NOT NULL,
  `PasswordHash` varchar(255) NOT NULL,
  `Role` enum('Admin','Manager','Teacher','Student') NOT NULL,
  `MustChangePassword` tinyint(1) NOT NULL DEFAULT 0,
  `Status` enum('Active','Inactive') NOT NULL DEFAULT 'Active'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Details`
--

CREATE TABLE `Details` (
  `DetailID` int(11) NOT NULL,
  `StudentAcademicYearID` int(11) NOT NULL,
  `SubjectAcademicYearID` int(11) NOT NULL,
  `StudentNameSnapshot` varchar(255) DEFAULT NULL,
  `TeacherNameSnapshot` varchar(255) DEFAULT NULL,
  `SubjectNameSnapshot` varchar(255) DEFAULT NULL,
  `AcademicYearNameSnapshot` varchar(255) DEFAULT NULL,
  `AttendancePercentage` decimal(5,2) DEFAULT NULL,
  `FinalMark` decimal(8,2) DEFAULT NULL,
  `ResultStatus` enum('Incomplete','Passed','Failed') NOT NULL DEFAULT 'Incomplete',
  `IsFrozen` tinyint(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Exam`
--

CREATE TABLE `Exam` (
  `ExamID` int(11) NOT NULL,
  `SubjectAcademicYearID` int(11) NOT NULL,
  `SeriesNumber` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `ExamMark`
--

CREATE TABLE `ExamMark` (
  `ExamMarkID` int(11) NOT NULL,
  `DetailID` int(11) NOT NULL,
  `ExamID` int(11) NOT NULL,
  `Mark` decimal(8,2) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Manager`
--

CREATE TABLE `Manager` (
  `ManagerID` int(11) NOT NULL,
  `FName` varchar(100) NOT NULL,
  `LName` varchar(100) NOT NULL,
  `Email` varchar(255) NOT NULL,
  `SchoolID` int(11) DEFAULT NULL,
  `CredentialsID` int(11) NOT NULL,
  `SuperManagerStatus` enum('none','pending','approved') NOT NULL DEFAULT 'none'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `PasswordResetRequest`
--

CREATE TABLE `PasswordResetRequest` (
  `RequestID` int(11) NOT NULL,
  `CredentialsID` int(11) NOT NULL,
  `NewPasswordHash` varchar(255) DEFAULT NULL,
  `RequestedAt` datetime NOT NULL DEFAULT current_timestamp(),
  `Status` enum('Pending','Approved','Rejected','Completed') NOT NULL DEFAULT 'Pending',
  `ReviewedByCredentialsID` int(11) DEFAULT NULL,
  `ReviewedAt` datetime DEFAULT NULL,
  `RequestedPasswordHash` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `RememberMeToken`
--

CREATE TABLE `RememberMeToken` (
  `TokenID` bigint(20) NOT NULL,
  `CredentialsID` int(11) NOT NULL,
  `TokenHash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `CreatedAt` datetime NOT NULL DEFAULT current_timestamp(),
  `ExpiresAt` datetime NOT NULL,
  `RevokedAt` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `School`
--

CREATE TABLE `School` (
  `SchoolID` int(11) NOT NULL,
  `Name` varchar(255) NOT NULL,
  `Email` varchar(255) NOT NULL,
  `EmailDomain` varchar(255) NOT NULL,
  `Address` varchar(255) NOT NULL,
  `Status` enum('Pending','Approved','Rejected') NOT NULL DEFAULT 'Pending'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Student`
--

CREATE TABLE `Student` (
  `StudentID` int(11) NOT NULL,
  `FName` varchar(100) NOT NULL,
  `LName` varchar(100) NOT NULL,
  `Email` varchar(255) NOT NULL,
  `DOB` date NOT NULL,
  `SchoolID` int(11) NOT NULL,
  `CredentialsID` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `StudentAcademicYear`
--

CREATE TABLE `StudentAcademicYear` (
  `StudentAcademicYearID` int(11) NOT NULL,
  `StudentID` int(11) NOT NULL,
  `AcademicYearID` int(11) NOT NULL,
  `Grade` enum('9','10','11','12') DEFAULT NULL,
  `CertificateStatus` enum('Results Processing','Qualified','Unqualified') NOT NULL DEFAULT 'Results Processing',
  `IsCurriculumComplete` tinyint(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `StudentNotification`
--

CREATE TABLE `StudentNotification` (
  `NotificationID` int(11) NOT NULL,
  `StudentID` int(11) NOT NULL,
  `ManagerID` int(11) NOT NULL,
  `Message` varchar(500) NOT NULL,
  `SentAt` datetime NOT NULL DEFAULT current_timestamp(),
  `IsRead` tinyint(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Subject`
--

CREATE TABLE `Subject` (
  `SubjectID` int(11) NOT NULL,
  `Code` varchar(50) NOT NULL,
  `Name` varchar(255) NOT NULL,
  `SchoolID` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `SubjectAcademicYear`
--

CREATE TABLE `SubjectAcademicYear` (
  `SubjectAcademicYearID` int(11) NOT NULL,
  `SubjectID` int(11) NOT NULL,
  `AcademicYearID` int(11) NOT NULL,
  `TeacherID` int(11) DEFAULT NULL,
  `IsCore` tinyint(1) NOT NULL DEFAULT 0,
  `PassMark` decimal(8,2) DEFAULT NULL,
  `MaxMark` decimal(8,2) DEFAULT NULL,
  `ExamSeriesNumber` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `SystemAdmin`
--

CREATE TABLE `SystemAdmin` (
  `AdminID` int(11) NOT NULL,
  `FName` varchar(100) NOT NULL,
  `LName` varchar(100) NOT NULL,
  `Email` varchar(255) NOT NULL,
  `CredentialsID` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `Teacher`
--

CREATE TABLE `Teacher` (
  `TeacherID` int(11) NOT NULL,
  `FName` varchar(100) NOT NULL,
  `LName` varchar(100) NOT NULL,
  `Email` varchar(255) NOT NULL,
  `DOB` date NOT NULL,
  `SchoolID` int(11) NOT NULL,
  `CredentialsID` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `TeachingMaterial`
--

CREATE TABLE `TeachingMaterial` (
  `MaterialID` int(11) NOT NULL,
  `TeacherID` int(11) NOT NULL,
  `SubjectAcademicYearID` int(11) NOT NULL,
  `WeekNumber` int(11) NOT NULL,
  `FilePath` varchar(1024) NOT NULL,
  `UploadDate` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

--
-- Indexes for dumped tables
--

--
-- Indexes for table `AcademicYear`
--
ALTER TABLE `AcademicYear`
  ADD PRIMARY KEY (`AcademicYearID`),
  ADD UNIQUE KEY `uq_year_school_name` (`SchoolID`,`Name`);

--
-- Indexes for table `Attendance`
--
ALTER TABLE `Attendance`
  ADD PRIMARY KEY (`AttendanceID`),
  ADD UNIQUE KEY `uq_attendance_session` (`DetailID`,`SessionDate`);

--
-- Indexes for table `Credentials`
--
ALTER TABLE `Credentials`
  ADD PRIMARY KEY (`CredentialsID`);

--
-- Indexes for table `Details`
--
ALTER TABLE `Details`
  ADD PRIMARY KEY (`DetailID`),
  ADD UNIQUE KEY `uq_student_subject_year` (`StudentAcademicYearID`,`SubjectAcademicYearID`),
  ADD KEY `idx_details_offering` (`SubjectAcademicYearID`);

--
-- Indexes for table `Exam`
--
ALTER TABLE `Exam`
  ADD PRIMARY KEY (`ExamID`),
  ADD UNIQUE KEY `uq_exam_series` (`SubjectAcademicYearID`,`SeriesNumber`);

--
-- Indexes for table `ExamMark`
--
ALTER TABLE `ExamMark`
  ADD PRIMARY KEY (`ExamMarkID`),
  ADD UNIQUE KEY `uq_exammark_detail_exam` (`DetailID`,`ExamID`),
  ADD KEY `idx_exammark_exam` (`ExamID`);

--
-- Indexes for table `Manager`
--
ALTER TABLE `Manager`
  ADD PRIMARY KEY (`ManagerID`),
  ADD UNIQUE KEY `uq_manager_email` (`Email`),
  ADD UNIQUE KEY `uq_manager_credentials` (`CredentialsID`),
  ADD KEY `idx_manager_school` (`SchoolID`);

--
-- Indexes for table `PasswordResetRequest`
--
ALTER TABLE `PasswordResetRequest`
  ADD PRIMARY KEY (`RequestID`),
  ADD KEY `idx_reset_account_status` (`CredentialsID`,`Status`),
  ADD KEY `idx_reset_reviewer` (`ReviewedByCredentialsID`);

--
-- Indexes for table `RememberMeToken`
--
ALTER TABLE `RememberMeToken`
  ADD PRIMARY KEY (`TokenID`),
  ADD UNIQUE KEY `uq_remember_token_hash` (`TokenHash`),
  ADD KEY `idx_remember_account` (`CredentialsID`,`ExpiresAt`);

--
-- Indexes for table `School`
--
ALTER TABLE `School`
  ADD PRIMARY KEY (`SchoolID`),
  ADD UNIQUE KEY `uq_school_email` (`Email`);

--
-- Indexes for table `Student`
--
ALTER TABLE `Student`
  ADD PRIMARY KEY (`StudentID`),
  ADD UNIQUE KEY `uq_student_email` (`Email`),
  ADD UNIQUE KEY `uq_student_credentials` (`CredentialsID`),
  ADD KEY `idx_student_school` (`SchoolID`);

--
-- Indexes for table `StudentAcademicYear`
--
ALTER TABLE `StudentAcademicYear`
  ADD PRIMARY KEY (`StudentAcademicYearID`),
  ADD UNIQUE KEY `uq_student_year` (`StudentID`,`AcademicYearID`),
  ADD KEY `idx_enrol_year` (`AcademicYearID`);

--
-- Indexes for table `StudentNotification`
--
ALTER TABLE `StudentNotification`
  ADD PRIMARY KEY (`NotificationID`),
  ADD KEY `fk_notification_student` (`StudentID`),
  ADD KEY `fk_notification_manager` (`ManagerID`);

--
-- Indexes for table `Subject`
--
ALTER TABLE `Subject`
  ADD PRIMARY KEY (`SubjectID`),
  ADD UNIQUE KEY `uq_subject_school_code` (`SchoolID`,`Code`);

--
-- Indexes for table `SubjectAcademicYear`
--
ALTER TABLE `SubjectAcademicYear`
  ADD PRIMARY KEY (`SubjectAcademicYearID`),
  ADD UNIQUE KEY `uq_subject_in_year` (`SubjectID`,`AcademicYearID`),
  ADD KEY `idx_offer_year` (`AcademicYearID`),
  ADD KEY `idx_offer_teacher` (`TeacherID`);

--
-- Indexes for table `SystemAdmin`
--
ALTER TABLE `SystemAdmin`
  ADD PRIMARY KEY (`AdminID`),
  ADD UNIQUE KEY `uq_admin_email` (`Email`),
  ADD UNIQUE KEY `uq_admin_credentials` (`CredentialsID`);

--
-- Indexes for table `Teacher`
--
ALTER TABLE `Teacher`
  ADD PRIMARY KEY (`TeacherID`),
  ADD UNIQUE KEY `uq_teacher_email` (`Email`),
  ADD UNIQUE KEY `uq_teacher_credentials` (`CredentialsID`),
  ADD KEY `idx_teacher_school` (`SchoolID`);

--
-- Indexes for table `TeachingMaterial`
--
ALTER TABLE `TeachingMaterial`
  ADD PRIMARY KEY (`MaterialID`),
  ADD KEY `idx_material_teacher` (`TeacherID`),
  ADD KEY `idx_material_offering_week` (`SubjectAcademicYearID`,`WeekNumber`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `AcademicYear`
--
ALTER TABLE `AcademicYear`
  MODIFY `AcademicYearID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Attendance`
--
ALTER TABLE `Attendance`
  MODIFY `AttendanceID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Credentials`
--
ALTER TABLE `Credentials`
  MODIFY `CredentialsID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Details`
--
ALTER TABLE `Details`
  MODIFY `DetailID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Exam`
--
ALTER TABLE `Exam`
  MODIFY `ExamID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `ExamMark`
--
ALTER TABLE `ExamMark`
  MODIFY `ExamMarkID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Manager`
--
ALTER TABLE `Manager`
  MODIFY `ManagerID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `PasswordResetRequest`
--
ALTER TABLE `PasswordResetRequest`
  MODIFY `RequestID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `RememberMeToken`
--
ALTER TABLE `RememberMeToken`
  MODIFY `TokenID` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `School`
--
ALTER TABLE `School`
  MODIFY `SchoolID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Student`
--
ALTER TABLE `Student`
  MODIFY `StudentID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `StudentAcademicYear`
--
ALTER TABLE `StudentAcademicYear`
  MODIFY `StudentAcademicYearID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `StudentNotification`
--
ALTER TABLE `StudentNotification`
  MODIFY `NotificationID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Subject`
--
ALTER TABLE `Subject`
  MODIFY `SubjectID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `SubjectAcademicYear`
--
ALTER TABLE `SubjectAcademicYear`
  MODIFY `SubjectAcademicYearID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `SystemAdmin`
--
ALTER TABLE `SystemAdmin`
  MODIFY `AdminID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `Teacher`
--
ALTER TABLE `Teacher`
  MODIFY `TeacherID` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `TeachingMaterial`
--
ALTER TABLE `TeachingMaterial`
  MODIFY `MaterialID` int(11) NOT NULL AUTO_INCREMENT;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `AcademicYear`
--
ALTER TABLE `AcademicYear`
  ADD CONSTRAINT `fk_academicyear_school` FOREIGN KEY (`SchoolID`) REFERENCES `School` (`SchoolID`) ON UPDATE CASCADE;

--
-- Constraints for table `Attendance`
--
ALTER TABLE `Attendance`
  ADD CONSTRAINT `fk_attendance_details` FOREIGN KEY (`DetailID`) REFERENCES `Details` (`DetailID`) ON UPDATE CASCADE;

--
-- Constraints for table `Details`
--
ALTER TABLE `Details`
  ADD CONSTRAINT `fk_details_enrol` FOREIGN KEY (`StudentAcademicYearID`) REFERENCES `StudentAcademicYear` (`StudentAcademicYearID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_details_offering` FOREIGN KEY (`SubjectAcademicYearID`) REFERENCES `SubjectAcademicYear` (`SubjectAcademicYearID`) ON UPDATE CASCADE;

--
-- Constraints for table `Exam`
--
ALTER TABLE `Exam`
  ADD CONSTRAINT `fk_exam_offering` FOREIGN KEY (`SubjectAcademicYearID`) REFERENCES `SubjectAcademicYear` (`SubjectAcademicYearID`) ON UPDATE CASCADE;

--
-- Constraints for table `ExamMark`
--
ALTER TABLE `ExamMark`
  ADD CONSTRAINT `fk_exammark_details` FOREIGN KEY (`DetailID`) REFERENCES `Details` (`DetailID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_exammark_exam` FOREIGN KEY (`ExamID`) REFERENCES `Exam` (`ExamID`) ON UPDATE CASCADE;

--
-- Constraints for table `Manager`
--
ALTER TABLE `Manager`
  ADD CONSTRAINT `fk_manager_credentials` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_manager_school` FOREIGN KEY (`SchoolID`) REFERENCES `School` (`SchoolID`) ON UPDATE CASCADE;

--
-- Constraints for table `PasswordResetRequest`
--
ALTER TABLE `PasswordResetRequest`
  ADD CONSTRAINT `fk_reset_requester` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_reset_reviewer` FOREIGN KEY (`ReviewedByCredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE;

--
-- Constraints for table `RememberMeToken`
--
ALTER TABLE `RememberMeToken`
  ADD CONSTRAINT `fk_remember_credentials` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON DELETE CASCADE ON UPDATE CASCADE;

--
-- Constraints for table `Student`
--
ALTER TABLE `Student`
  ADD CONSTRAINT `fk_student_credentials` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_student_school` FOREIGN KEY (`SchoolID`) REFERENCES `School` (`SchoolID`) ON UPDATE CASCADE;

--
-- Constraints for table `StudentAcademicYear`
--
ALTER TABLE `StudentAcademicYear`
  ADD CONSTRAINT `fk_enrol_student` FOREIGN KEY (`StudentID`) REFERENCES `Student` (`StudentID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_enrol_year` FOREIGN KEY (`AcademicYearID`) REFERENCES `AcademicYear` (`AcademicYearID`) ON UPDATE CASCADE;

--
-- Constraints for table `StudentNotification`
--
ALTER TABLE `StudentNotification`
  ADD CONSTRAINT `fk_notification_manager` FOREIGN KEY (`ManagerID`) REFERENCES `Manager` (`ManagerID`),
  ADD CONSTRAINT `fk_notification_student` FOREIGN KEY (`StudentID`) REFERENCES `Student` (`StudentID`);

--
-- Constraints for table `Subject`
--
ALTER TABLE `Subject`
  ADD CONSTRAINT `fk_subject_school` FOREIGN KEY (`SchoolID`) REFERENCES `School` (`SchoolID`) ON UPDATE CASCADE;

--
-- Constraints for table `SubjectAcademicYear`
--
ALTER TABLE `SubjectAcademicYear`
  ADD CONSTRAINT `fk_offer_subject` FOREIGN KEY (`SubjectID`) REFERENCES `Subject` (`SubjectID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_offer_teacher` FOREIGN KEY (`TeacherID`) REFERENCES `Teacher` (`TeacherID`) ON DELETE SET NULL ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_offer_year` FOREIGN KEY (`AcademicYearID`) REFERENCES `AcademicYear` (`AcademicYearID`) ON UPDATE CASCADE;

--
-- Constraints for table `SystemAdmin`
--
ALTER TABLE `SystemAdmin`
  ADD CONSTRAINT `fk_admin_credentials` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE;

--
-- Constraints for table `Teacher`
--
ALTER TABLE `Teacher`
  ADD CONSTRAINT `fk_teacher_credentials` FOREIGN KEY (`CredentialsID`) REFERENCES `Credentials` (`CredentialsID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_teacher_school` FOREIGN KEY (`SchoolID`) REFERENCES `School` (`SchoolID`) ON UPDATE CASCADE;

--
-- Constraints for table `TeachingMaterial`
--
ALTER TABLE `TeachingMaterial`
  ADD CONSTRAINT `fk_material_offering` FOREIGN KEY (`SubjectAcademicYearID`) REFERENCES `SubjectAcademicYear` (`SubjectAcademicYearID`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_material_teacher` FOREIGN KEY (`TeacherID`) REFERENCES `Teacher` (`TeacherID`) ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;


-- Synthetic demonstration records only. Do not use on a live/shared schema.
START TRANSACTION;
INSERT INTO `School` (`SchoolID`,`Name`,`Email`,`EmailDomain`,`Address`,`Status`) VALUES
(1,'HSPS Demonstration School','office@hsps-demo.example','hsps-demo.example','Demonstration address','Approved');
INSERT INTO `Credentials` (`CredentialsID`,`PasswordHash`,`Role`,`MustChangePassword`,`Status`) VALUES
(1,'$2a$12$wh3.ZQWQmq2ErBgIAYNssu50jt7bpl9hRjMke.5UQqHQT3CFJhB0G','Admin',0,'Active'),
(2,'$2a$12$9frIVmdDfGalSLFuMSMoaOGb.ftFuXeShJlV3MRqmidEDGK89Z5/C','Manager',0,'Active'),
(3,'$2a$12$WVnJBL5RITR6M3Hn119d1OUVvwig9J4M.lo.6RDkABVFY8DuGT/j.','Teacher',0,'Active'),
(4,'$2a$12$4yzFJDpaSIP43LdZ3OvcPO3HUDY5fM3xn5WJ9xZ//DDmdQFq/Qep2','Student',0,'Active');
INSERT INTO `SystemAdmin` (`AdminID`,`FName`,`LName`,`Email`,`CredentialsID`) VALUES (1,'Demo','Admin','admin@hsps-demo.example',1);
INSERT INTO `Manager` (`ManagerID`,`FName`,`LName`,`Email`,`SchoolID`,`CredentialsID`,`SuperManagerStatus`) VALUES (1,'Demo','Manager','manager@hsps-demo.example',1,2,'approved');
INSERT INTO `Teacher` (`TeacherID`,`FName`,`LName`,`Email`,`DOB`,`SchoolID`,`CredentialsID`) VALUES (1,'Demo','Teacher','teacher@hsps-demo.example','1990-05-15',1,3);
INSERT INTO `Student` (`StudentID`,`FName`,`LName`,`Email`,`DOB`,`SchoolID`,`CredentialsID`) VALUES (1,'Demo','Student','student@hsps-demo.example','2010-05-15',1,4);
INSERT INTO `AcademicYear` (`AcademicYearID`,`SchoolID`,`Name`,`StartDate`,`EndDate`,`MinOptionalSubjects`,`MaxOptionalSubjects`,`RequiredPassedSubjects`,`ExamPeriodOpen`,`IsEnded`) VALUES (1,1,'Demo Academic Year',CURRENT_DATE - INTERVAL 90 DAY,CURRENT_DATE + INTERVAL 180 DAY,0,0,2,1,0);
INSERT INTO `Subject` (`SubjectID`,`Code`,`Name`,`SchoolID`) VALUES (1,'MATH101','Mathematics',1),(2,'SCI101','Science',1);
INSERT INTO `SubjectAcademicYear` (`SubjectAcademicYearID`,`SubjectID`,`AcademicYearID`,`TeacherID`,`IsCore`,`PassMark`,`MaxMark`,`ExamSeriesNumber`) VALUES (1,1,1,1,1,50,100,2),(2,2,1,1,1,50,100,2);
INSERT INTO `StudentAcademicYear` (`StudentAcademicYearID`,`StudentID`,`AcademicYearID`,`Grade`,`IsCurriculumComplete`) VALUES (1,1,1,'10',1);
INSERT INTO `Details` (`DetailID`,`StudentAcademicYearID`,`SubjectAcademicYearID`,`StudentNameSnapshot`,`TeacherNameSnapshot`,`SubjectNameSnapshot`,`AcademicYearNameSnapshot`) VALUES (1,1,1,'Demo Student','Demo Teacher','Mathematics','Demo Academic Year'),(2,1,2,'Demo Student','Demo Teacher','Science','Demo Academic Year');
INSERT INTO `Attendance` (`DetailID`,`SessionDate`,`WeekNumber`,`Status`,`ApprovalStatus`) VALUES (1,CURRENT_DATE - INTERVAL 7 DAY,WEEK(CURRENT_DATE - INTERVAL 7 DAY,3),'Present','Approved'),(1,CURRENT_DATE - INTERVAL 2 DAY,WEEK(CURRENT_DATE - INTERVAL 2 DAY,3),'Late','Pending'),(2,CURRENT_DATE - INTERVAL 7 DAY,WEEK(CURRENT_DATE - INTERVAL 7 DAY,3),'Absent','Approved');
INSERT INTO `Exam` (`ExamID`,`SubjectAcademicYearID`,`SeriesNumber`) VALUES (1,1,1),(2,1,2),(3,2,1),(4,2,2);
INSERT INTO `ExamMark` (`DetailID`,`ExamID`,`Mark`) VALUES (1,1,78),(2,3,85);
INSERT INTO `StudentNotification` (`StudentID`,`ManagerID`,`Message`) VALUES (1,1,'Welcome to the demonstration school.');
COMMIT;
