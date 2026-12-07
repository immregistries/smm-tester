package org.immregistries.smm.roster.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.immregistries.smm.roster.model.Grade;
import org.immregistries.smm.roster.model.Student;
import org.junit.Test;

public class StudentValidatorTest {

  @Test
  public void testNullStudentReturnsMissingError() {
    assertEquals(Collections.singletonList("Student is missing."), StudentValidator.validate(null));
  }

  @Test
  public void testValidStudentReturnsNoErrors() {
    assertTrue(StudentValidator.validate(createValidStudent()).isEmpty());
  }

  @Test
  public void testMissingRequiredFieldsReturnErrors() {
    assertEquals(Arrays.asList(
      "Student ID is missing.",
      "Student First name is missing.",
      "Student Last name is missing.",
      "Student Grade is missing."),
      StudentValidator.validate(new Student()));
  }

  @Test
  public void testBlankRequiredFieldsReturnErrors() {
    Student student = new Student();
    student.setId("  ");
    student.setFirstName("\t");
    student.setLastName("");

    List<String> errors = StudentValidator.validate(student);

    assertEquals(4, errors.size());
    assertTrue(errors.contains("Student ID is missing."));
    assertTrue(errors.contains("Student First name is missing."));
    assertTrue(errors.contains("Student Last name is missing."));
    assertTrue(errors.contains("Student Grade is missing."));
  }

  private Student createValidStudent() {
    Student student = new Student();
    student.setId("student-123");
    student.setFirstName("Jane");
    student.setLastName("Doe");
    student.setGrade(Grade.FIRST);
    return student;
  }
}
