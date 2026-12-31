package org.immregistries.smm.roster.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.immregistries.smm.roster.model.Grade;
import org.immregistries.smm.roster.model.Sex;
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
      "School ID is missing.",
      "District ID is missing.",
      "Student ID is missing.",
      "Student Grade is missing.",
      "Student First name is missing.",
      "Student Last name is missing.",
      "Phone is missing.",
      "Address is missing.",
      "State is missing.",
      "Zip is missing.",
      "Sex is missing."),
      StudentValidator.validate(new Student()));
  }

  @Test
  public void testBlankRequiredFieldsReturnErrors() {
    Student student = new Student();
    student.setSchoolId("  ");
    student.setDistrictId("  ");
    student.setStudentId("  ");
    student.setFirstName("\t");
    student.setLastName("");
    student.setPhone("  ");
    student.setAddress("\t");
    student.setState("");
    student.setZip("  ");

    List<String> errors = StudentValidator.validate(student);

    assertEquals(11, errors.size());
    assertTrue(errors.contains("School ID is missing."));
    assertTrue(errors.contains("District ID is missing."));
    assertTrue(errors.contains("Student ID is missing."));
    assertTrue(errors.contains("Student First name is missing."));
    assertTrue(errors.contains("Student Last name is missing."));
    assertTrue(errors.contains("Student Grade is missing."));
    assertTrue(errors.contains("Phone is missing."));
    assertTrue(errors.contains("Address is missing."));
    assertTrue(errors.contains("State is missing."));
    assertTrue(errors.contains("Zip is missing."));
    assertTrue(errors.contains("Sex is missing."));
  }

  private Student createValidStudent() {
    Student student = new Student();
    student.setSchoolId("school-1");
    student.setDistrictId("district-1");
    student.setStudentId("student-123");
    student.setFirstName("Jane");
    student.setLastName("Doe");
    student.setGrade(Grade.FIRST);
    student.setPhone("555-1234");
    student.setAddress("123 Main St");
    student.setState("IL");
    student.setZip("62704");
    student.setSex(Sex.FEMALE);
    return student;
  }
}
