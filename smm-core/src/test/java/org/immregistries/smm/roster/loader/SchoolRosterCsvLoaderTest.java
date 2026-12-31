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
import org.immregistries.smm.roster.model.Sex;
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

    loader.load(details, inputStream("Student ID,First,Grade\nstudent-123,Jane,1\n"));

    assertEquals(10, details.getOverallErrors().size());
    assertTrue(details.getOverallErrors().contains("Header line missing 'School ID' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'District ID' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Middle' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Last' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Phone' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Address' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'City' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'State' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Zip' column."));
    assertTrue(details.getOverallErrors().contains("Header line missing 'Sex' column."));
    assertTrue(details.getStudents().isEmpty());
  }

  @Test
  public void testValidCsvRowLoadsStudentAndLineDetails() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(
        "Sex,First,Middle,Last,Student ID,Grade,School ID,District ID,Phone,Address,City,State,Zip\n"
        + "F,Jane,Q,Doe,student-123,1,school-1,district-1,555-1234,123 Main St,Springfield,IL,62704\n"));

    assertTrue(details.getOverallErrors().isEmpty());
    assertEquals(1, details.getStudents().size());

    Student student = details.getStudents().get(0);
    assertEquals("student-123", student.getStudentId());
    assertEquals("Jane", student.getFirstName());
    assertEquals("Q", student.getMiddleName());
    assertEquals("Doe", student.getLastName());
    assertEquals(Grade.FIRST, student.getGrade());
    assertEquals("school-1", student.getSchoolId());
    assertEquals("district-1", student.getDistrictId());
    assertEquals("555-1234", student.getPhone());
    assertEquals("123 Main St", student.getAddress());
    assertEquals("Springfield", student.getCity());
    assertEquals("IL", student.getState());
    assertEquals("62704", student.getZip());
    assertEquals(Sex.FEMALE, student.getSex());
    assertEquals(2, student.getLoadLine());

    LineDetails lineDetails = details.getFileLoadDetails().get(2);
    assertFalse(lineDetails.isError());
    assertTrue(lineDetails.getMessages().get(0).contains("Student read successfully"));
  }

  @Test
  public void testInvalidCsvRowIsRecordedButNotLoaded() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(
        "School ID,District ID,Student ID,Grade,First,Middle,Last,Phone,Address,City,State,Zip,Sex\n"
        + ",,,1,,,,,,,Springfield,IL,62704,F\n"));

    assertTrue(details.getStudents().isEmpty());

    LineDetails lineDetails = details.getFileLoadDetails().get(2);
    assertTrue(lineDetails.isError());
    assertTrue(lineDetails.getMessages().contains("School ID is missing."));
    assertTrue(lineDetails.getMessages().contains("District ID is missing."));
    assertTrue(lineDetails.getMessages().contains("Student ID is missing."));
    assertTrue(lineDetails.getMessages().contains("Student First name is missing."));
    assertTrue(lineDetails.getMessages().contains("Student Last name is missing."));
    assertTrue(lineDetails.getMessages().contains("Phone is missing."));
    assertTrue(lineDetails.getMessages().contains("Address is missing."));
    assertFalse(lineDetails.getMessages().contains("State is missing."));
    assertFalse(lineDetails.getMessages().contains("Zip is missing."));
    assertFalse(lineDetails.getMessages().contains("Sex is missing."));
    assertEquals(7, lineDetails.getMessages().size());
  }

  @Test
  public void testUnknownGradeAndSexValuesAreLoadedAsUnknown() throws IOException {
    LoadDetails details = new LoadDetails();

    loader.load(details, inputStream(
        "School ID,District ID,Student ID,Grade,First,Middle,Last,Phone,Address,City,State,Zip,Sex\n"
        + "school-1,district-1,student-123,not provided,Jane,,Doe,555-1234,123 Main St,Springfield,IL,62704,X\n"));

    assertTrue(details.getOverallErrors().isEmpty());
    assertEquals(1, details.getStudents().size());
    assertEquals(Grade.UNKNOWN, details.getStudents().get(0).getGrade());
    assertEquals(Sex.UNKNOWN, details.getStudents().get(0).getSex());
    assertTrue(details.getFileLoadDetails().get(2).getMessages().get(0)
        .contains("Student read successfully"));
  }

  private ByteArrayInputStream inputStream(String csv) {
    return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
  }
}
