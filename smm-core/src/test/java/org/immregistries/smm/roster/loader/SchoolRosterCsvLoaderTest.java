package org.immregistries.smm.roster.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.immregistries.smm.roster.model.Grade;
import org.immregistries.smm.roster.model.LineDetails;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.model.Student;
import org.junit.Test;

public class SchoolRosterCsvLoaderTest {

  private final SchoolRosterCsvLoader loader = new SchoolRosterCsvLoader();

  @Test
  public void testEmptyFileReturnsOverallError() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(""));

    assertEquals(1, details.getOverallErrors().size());
    assertEquals("File is empty.", details.getOverallErrors().get(0));
    assertTrue(details.getStudents().isEmpty());
  }

  @Test
  public void testMissingRequiredHeadersReturnOverallErrors() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream("ID,First,Grade\n123,Jane,1\n"));

    assertEquals(2, details.getOverallErrors().size());
    assertTrue(details.getOverallErrors().contains("Header line missing 'Middle' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Last' column."));
  }

  @Test
  public void testValidCsvRowLoadsStudentAndLineDetails() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(
        "First,Middle,Last,ID,Grade\nJane,Q,Doe,student-123,1\n"));

    assertTrue(details.getOverallErrors().isEmpty());
    assertEquals(1, details.getStudents().size());

    Student student = details.getStudents().get(0);
    assertEquals("student-123", student.getId());
    assertEquals("Jane", student.getFirstName());
    assertEquals("Q", student.getMiddleName());
    assertEquals("Doe", student.getLastName());
    assertEquals(Grade.FIRST, student.getGrade());
    assertEquals(2, student.getLoadLine());

    LineDetails lineDetails = details.getFileLoadDetails().get(2);
    assertFalse(lineDetails.isError());
    assertTrue(lineDetails.getMessages().get(0).contains("Student read successfully"));
  }

  @Test
  public void testInvalidCsvRowIsRecordedButNotLoaded() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(
        "ID,First,Middle,Last,Grade\n, , , ,1\n"));

    assertTrue(details.getStudents().isEmpty());

    LineDetails lineDetails = details.getFileLoadDetails().get(2);
    assertTrue(lineDetails.isError());
    assertTrue(lineDetails.getMessages().contains("Student ID is missing."));
    assertTrue(lineDetails.getMessages().contains("Student First name is missing."));
    assertTrue(lineDetails.getMessages().contains("Student Last name is missing."));
  }

  private ByteArrayInputStream inputStream(String csv) {
    return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
  }
}
