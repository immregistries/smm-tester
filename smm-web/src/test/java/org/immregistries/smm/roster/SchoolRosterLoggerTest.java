package org.immregistries.smm.roster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.roster.model.LineDetails;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.model.Student;
import org.immregistries.smm.roster.model.StudentLoad;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SchoolRosterLoggerTest {

  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  @Test
  public void testWriteOutputLogReturnsNullForNullRosterDirectory() {
    assertNull(SchoolRosterLogger.writeOutputLog(null, new LoadDetails()));
  }

  @Test
  public void testWriteOutputLogReturnsNullForNullDetails() throws Exception {
    Path rosterDirectory = temporaryFolder.newFolder("roster").toPath();

    assertNull(SchoolRosterLogger.writeOutputLog(rosterDirectory, null));
  }

  @Test
  public void testWriteOutputLogCreatesExpectedContent() throws Exception {
    Path rosterDirectory = temporaryFolder.newFolder("roster-output").toPath();
    LoadDetails details = createDetails();

    Path logFile = SchoolRosterLogger.writeOutputLog(rosterDirectory, details);

    assertEquals(rosterDirectory.resolve("output.log"), logFile);
    assertTrue(Files.isRegularFile(logFile));

    String output = Files.readString(logFile, StandardCharsets.UTF_8);
    assertTrue(output.contains("Upload started by: test-user"));
    assertTrue(output.contains("CSV lines converted to Students without error: 1"));
    assertTrue(output.contains("Students successfully sent to the Connection: 1"));
    assertTrue(output.contains("HL7 Message Profile: Proposed Roster Message with Grade"));
    assertTrue(output.contains("  - Missing connection description\n"));
    assertTrue(output.contains("  Line 2:\n    - Student read successfully"));
    assertTrue(output.contains("  Line 2:\n    - HL7 sent and ACK was accepted."));
  }

  @Test
  public void testWriteVxuLog() throws Exception {
    Path rosterDirectory = temporaryFolder.newFolder("roster-vxu").toPath();

    Path logFile = SchoolRosterLogger.writeHL7Log(
        rosterDirectory, createDetails(), true);

    assertEquals(rosterDirectory.resolve("hl7-roster-update.log"), logFile);
    String output = Files.readString(logFile, StandardCharsets.UTF_8);
    assertTrue(output.contains("MSH|^~\\&|SMM|TEST"));
    assertTrue(output.contains("PID|1||student-123"));
    assertTrue(output.endsWith("\n\n") || output.endsWith("\r\n\r\n"));
  }

  @Test
  public void testWriteAcknowledgementLog() throws Exception {
    Path rosterDirectory = temporaryFolder.newFolder("roster-ack").toPath();

    Path logFile = SchoolRosterLogger.writeHL7Log(
        rosterDirectory, createDetails(), false);

    assertEquals(rosterDirectory.resolve("hl7-acknowledgement.log"), logFile);
    String output = Files.readString(logFile, StandardCharsets.UTF_8);
    assertTrue(output.contains("MSA|AA|1|Accepted"));
    assertTrue(output.endsWith("\n\n") || output.endsWith("\r\n\r\n"));
  }

  @Test
  public void testWriteHl7LogReturnsNullForNullRosterDirectory() throws Exception {
    assertNull(SchoolRosterLogger.writeHL7Log(null, createDetails(), true));
  }

  private LoadDetails createDetails() {
    LoadDetails details = new LoadDetails("test-user");
    details.setStartTime(LocalDateTime.of(2026, 12, 3, 10, 15, 30));
    details.setEndTime(LocalDateTime.of(2026, 12, 3, 10, 16, 45));
    details.setMessageProfile(MessageProfile.PROPOSED_WITH_GRADE);

    Student student = new Student();
    student.setStudentId("student-123");
    student.setFirstName("Jane");
    student.setLastName("Doe");
    student.setLoadLine(2);
    details.setStudents(List.of(student));

    StudentLoad studentLoad = new StudentLoad();
    studentLoad.setStudent(student);
    studentLoad.setVxu("MSH|^~\\&|SMM|TEST\rPID|1||student-123");
    studentLoad.setAck("MSA|AA|1|Accepted");
    studentLoad.setAckPositive(true);
    details.setStudentLoads(Arrays.asList(studentLoad));

    details.setOverallErrors(List.of("Missing connection description"));
    details.getFileLoadDetails().put(
        2, new LineDetails("Student read successfully"));
    details.getHl7Details().put(
        2, new LineDetails("HL7 sent and ACK was accepted."));

    return details;
  }
}