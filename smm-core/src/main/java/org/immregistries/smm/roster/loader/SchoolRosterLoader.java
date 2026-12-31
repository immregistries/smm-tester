package org.immregistries.smm.roster.loader;

import java.io.IOException;
import java.io.InputStream;
import org.immregistries.smm.roster.model.LoadDetails;

public interface SchoolRosterLoader {
  
  static final String COLUMN_SCHOOL_ID = "School ID";
  static final String COLUMN_DISTRICT_ID = "District ID";
  static final String COLUMN_STUDENT_ID = "Student ID";
  static final String COLUMN_GRADE = "Grade";
  static final String COLUMN_FIRST_NAME = "First";
  static final String COLUMN_MIDDLE_NAME = "Middle";
  static final String COLUMN_LAST_NAME = "Last";
  static final String COLUMN_PHONE = "Phone";
  static final String COLUMN_ADDRESS = "Address";
  static final String COLUMN_CITY = "City";
  static final String COLUMN_STATE = "State";
  static final String COLUMN_ZIP = "Zip";
  static final String COLUMN_SEX = "Sex";
  
  public void load(LoadDetails loadDetails, InputStream inputStream) throws IOException;
}
