package org.immregistries.smm.roster.loader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.immregistries.smm.roster.model.LineDetails;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.model.Student;
import org.immregistries.smm.tester.manager.CsvReader;

public class SchoolRosterCsvLoader implements SchoolRosterLoader {

  @Override
  public void load(LoadDetails details, InputStream inputStream) throws IOException {
    
    try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream))) {
      String line = br.readLine();
      
      if (line == null) {
        details.setOverallErrors(List.of("File is empty."));
        return;
      }
      
      List<String> headers = CsvReader.readValuesFromCsv(line);
      List<String> headerErrors = new ArrayList<>();
      
      int schoolIdColumn = CsvReader.findPosition(COLUMN_SCHOOL_ID, headers);
      int districtIdColumn = CsvReader.findPosition(COLUMN_DISTRICT_ID, headers);
      int studentIdColumn = CsvReader.findPosition(COLUMN_STUDENT_ID, headers);
      int gradeColumn = CsvReader.findPosition(COLUMN_GRADE, headers);
      int firstNameColumn = CsvReader.findPosition(COLUMN_FIRST_NAME, headers);
      int middleNameColumn = CsvReader.findPosition(COLUMN_MIDDLE_NAME, headers);
      int lastNameColumn = CsvReader.findPosition(COLUMN_LAST_NAME, headers);
      int phoneColumn = CsvReader.findPosition(COLUMN_PHONE, headers);
      int addressColumn = CsvReader.findPosition(COLUMN_ADDRESS, headers);
      int cityColumn = CsvReader.findPosition(COLUMN_CITY, headers);
      int stateColumn = CsvReader.findPosition(COLUMN_STATE, headers);
      int zipColumn = CsvReader.findPosition(COLUMN_ZIP, headers);
      int sexColumn = CsvReader.findPosition(COLUMN_SEX, headers);
      
      if (schoolIdColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_SCHOOL_ID + "' column.");
      }
      if (districtIdColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_DISTRICT_ID + "' column.");
      }
      if (studentIdColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_STUDENT_ID + "' column.");
      }
      if (gradeColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_GRADE + "' column.");
      }
      if (firstNameColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_FIRST_NAME + "' column.");
      }
      if (middleNameColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_MIDDLE_NAME + "' column.");
      }
      if (lastNameColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_LAST_NAME + "' column.");
      }
      if (phoneColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_PHONE + "' column.");
      }
      if (addressColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_ADDRESS + "' column.");
      }
      if (cityColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_CITY + "' column.");
      }
      if (stateColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_STATE + "' column.");
      }
      if (zipColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_ZIP + "' column.");
      }
      if (sexColumn == -1) {
        headerErrors.add("Header line missing '" + COLUMN_SEX + "' column.");
      }
      if (!headerErrors.isEmpty()) {
        details.setOverallErrors(headerErrors);
        return;
      }
      
      List<Student> students = new ArrayList<>();
      int lineNumber = 1;
      
      while ((line = br.readLine()) != null) {
        lineNumber++;
        List<String> values = CsvReader.readValuesFromCsv(line);
        Student student = new Student();
        student.setSchoolId(CsvReader.readValue(schoolIdColumn, values));
        student.setDistrictId(CsvReader.readValue(districtIdColumn, values));
        student.setStudentId(CsvReader.readValue(studentIdColumn, values));
        student.setGrade(GradeDeterminer.determine(CsvReader.readValue(gradeColumn, values)));
        student.setFirstName(CsvReader.readValue(firstNameColumn, values));
        student.setMiddleName(CsvReader.readValue(middleNameColumn, values));
        student.setLastName(CsvReader.readValue(lastNameColumn, values));
        student.setPhone(CsvReader.readValue(phoneColumn, values));
        student.setAddress(CsvReader.readValue(addressColumn, values));
        student.setCity(CsvReader.readValue(cityColumn, values));
        student.setState(CsvReader.readValue(stateColumn, values));
        student.setZip(CsvReader.readValue(zipColumn, values));
        student.setSex(SexDeterminer.determine(CsvReader.readValue(sexColumn, values)));
        student.setLoadLine(lineNumber);
        
        List<String> lineErrors = StudentValidator.validate(student);
        if (lineErrors == null || lineErrors.isEmpty()) {
          students.add(student);
          details.getFileLoadDetails().put(
            lineNumber,
            new LineDetails(
              "Student read successfully - "
              + student.getFirstName()
              + " "
              + (StringUtils.isNotBlank(student.getMiddleName()) ? (student.getMiddleName() + " ") : "")
              + student.getLastName()
              + " ["
              + student.getStudentId()
              + ", Grade: "
              + student.getGrade().toString()
              + "; ID: "
              + student.getStudentId()
              + "]."));
        } else {
          details.getFileLoadDetails().put(lineNumber, new LineDetails(lineErrors));
        }
      }
      
      details.setStudents(students);
    }
  }
}
