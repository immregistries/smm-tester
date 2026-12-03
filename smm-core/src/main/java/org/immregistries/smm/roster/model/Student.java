package org.immregistries.smm.roster.model;

import java.io.Serializable;
import java.util.Objects;

public class Student implements Serializable {
  private static final long serialVersionUID = 6514984100507741950L;
  
  private String id;
  private String firstName;
  private String middleName;
  private String lastName;
  private Grade grade;
  private int loadLine;
  
  @Override
  public String toString() {
    return "Student [id=" + id + ", firstName=" + firstName + ", middleName=" + middleName
        + ", lastName=" + lastName + ", grade=" + grade + "]";
  }
  
  @Override
  public int hashCode() {
    return Objects.hash(grade, id, firstName, middleName, lastName, loadLine);
  }
  
  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (obj == null) {
      return false;
    }
    if (getClass() != obj.getClass()) {
      return false;
    }
    Student other = (Student) obj;
    return grade == other.grade
      && Objects.equals(id, other.id)
      && Objects.equals(firstName, other.firstName)
      && Objects.equals(middleName, other.middleName)
      && Objects.equals(lastName, other.lastName)
      && Objects.equals(loadLine, other.loadLine);
  }
  
  public String getId() {
    return id;
  }
  
  public String getFirstName() {
    return firstName;
  }
  
  public String getMiddleName() {
    return middleName;
  }
  
  public String getLastName() {
    return lastName;
  }
  
  public Grade getGrade() {
    return grade;
  }
  
  public int getLoadLine() {
    return loadLine;
  }
  
  public void setId(String id) {
    this.id = id;
  }
  
  public void setFirstName(String firstName) {
    this.firstName = firstName;
  }
  
  public void setMiddleName(String middleName) {
    this.middleName = middleName;
  }
  
  public void setLastName(String lastName) {
    this.lastName = lastName;
  }
  
  public void setGrade(Grade grade) {
    this.grade = grade;
  }
  
  public void setLoadLine(int loadLine) {
    this.loadLine = loadLine;
  }
}
