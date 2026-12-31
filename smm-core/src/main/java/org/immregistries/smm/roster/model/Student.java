package org.immregistries.smm.roster.model;

import java.io.Serializable;
import java.util.Objects;

public class Student implements Serializable {
  private static final long serialVersionUID = 6514984100507741950L;
  
  private String schoolId;
  private String districtId;
  private String studentId;
  private Grade grade;
  private String firstName;
  private String middleName;
  private String lastName;
  private String phone;
  private String address;
  private String city;
  private String state;
  private String zip;
  private Sex sex;
  
  private int loadLine;
  
  @Override
  public String toString() {
    return "Student [schoolId=" + schoolId + ", districtId=" + districtId + ", studentId="
        + studentId + ", grade=" + grade + ", firstName=" + firstName + ", middleName=" + middleName
        + ", lastName=" + lastName + ", phone=" + phone + ", address=" + address + ", city=" + city
        + ", state=" + state + ", zip=" + zip + ", sex=" + sex + ", loadLine=" + loadLine + "]";
  }
  
  @Override
  public int hashCode() {
    return Objects.hash(address, city, districtId, firstName, grade, lastName,
        Integer.valueOf(loadLine), middleName, phone, schoolId, sex, state, studentId, zip);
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
    return Objects.equals(address, other.address)
        && Objects.equals(city, other.city)
        && Objects.equals(districtId, other.districtId)
        && Objects.equals(firstName, other.firstName)
        && grade == other.grade
        && Objects.equals(lastName, other.lastName)
        && loadLine == other.loadLine
        && Objects.equals(middleName, other.middleName)
        && Objects.equals(phone, other.phone)
        && Objects.equals(schoolId, other.schoolId)
        && Objects.equals(sex, other.sex)
        && Objects.equals(state, other.state)
        && Objects.equals(studentId, other.studentId)
        && Objects.equals(zip, other.zip);
  }

  public String getSchoolId() {
    return schoolId;
  }

  public void setSchoolId(String schoolId) {
    this.schoolId = schoolId;
  }

  public String getDistrictId() {
    return districtId;
  }

  public void setDistrictId(String districtId) {
    this.districtId = districtId;
  }

  public String getStudentId() {
    return studentId;
  }

  public void setStudentId(String studentId) {
    this.studentId = studentId;
  }

  public Grade getGrade() {
    return grade;
  }

  public void setGrade(Grade grade) {
    this.grade = grade;
  }

  public String getFirstName() {
    return firstName;
  }

  public void setFirstName(String firstName) {
    this.firstName = firstName;
  }

  public String getMiddleName() {
    return middleName;
  }

  public void setMiddleName(String middleName) {
    this.middleName = middleName;
  }

  public String getLastName() {
    return lastName;
  }

  public void setLastName(String lastName) {
    this.lastName = lastName;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getAddress() {
    return address;
  }

  public void setAddress(String address) {
    this.address = address;
  }

  public String getCity() {
    return city;
  }

  public void setCity(String city) {
    this.city = city;
  }

  public String getState() {
    return state;
  }

  public void setState(String state) {
    this.state = state;
  }

  public String getZip() {
    return zip;
  }

  public void setZip(String zip) {
    this.zip = zip;
  }

  public Sex getSex() {
    return sex;
  }

  public void setSex(Sex sex) {
    this.sex = sex;
  }

  public int getLoadLine() {
    return loadLine;
  }

  public void setLoadLine(int loadLine) {
    this.loadLine = loadLine;
  }
}
