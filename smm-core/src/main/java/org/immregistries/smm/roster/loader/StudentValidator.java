package org.immregistries.smm.roster.loader;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.immregistries.smm.roster.model.Student;

public class StudentValidator {
  
  private StudentValidator() {}
  
  public static List<String> validate(Student student) {
    List<String> errors = new ArrayList<>();
    
    if (student == null) {
      errors.add("Student is missing.");
      return errors;
    }
    
    if (StringUtils.isBlank(student.getSchoolId())) {
      errors.add("School ID is missing.");
    }
    
    if (StringUtils.isBlank(student.getDistrictId())) {
      errors.add("District ID is missing.");
    }
    
    if (StringUtils.isBlank(student.getStudentId())) {
      errors.add("Student ID is missing.");
    }
    
    if (student.getGrade() == null) {
      errors.add("Student Grade is missing.");
    }
    
    if (StringUtils.isBlank(student.getFirstName())) {
      errors.add("Student First name is missing.");
    }
    
    if (StringUtils.isBlank(student.getMiddleName())) {
      // middle name not required
    }
    
    if (StringUtils.isBlank(student.getLastName())) {
      errors.add("Student Last name is missing.");
    }
    
    if (StringUtils.isBlank(student.getPhone())) {
      errors.add("Phone is missing.");
    }
    
    if (StringUtils.isBlank(student.getAddress())) {
      errors.add("Address is missing.");
    }
    
    if (StringUtils.isBlank(student.getState())) {
      errors.add("State is missing.");
    }
    
    if (StringUtils.isBlank(student.getZip())) {
      errors.add("Zip is missing.");
    }
    
    if (student.getSex() == null) {
      errors.add("Sex is missing.");
    }
    
    return errors;
  }
}
