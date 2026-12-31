package org.immregistries.smm.roster.model;

public enum Sex {
  
  FEMALE("F", "Female"),
  MALE("M", "Male"),
  UNKNOWN("U", "Unknown");
  
  private final String code;
  private final String label;
  
  private Sex(String code, String label) {
    this.code = code;
    this.label = label;
  }
  
  public String getCode() {
    return code;
  }
  
  public String getLabel() {
    return label;
  }
  
  @Override
  public String toString() {
    return label;
  }
}
