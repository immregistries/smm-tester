package org.immregistries.smm.roster.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public class LineDetails implements Serializable {
  private static final long serialVersionUID = -832237763504444637L;
  
  private boolean error;
  private List<String> messages;
  
  public LineDetails() {
    this.error = false;
    this.messages = new ArrayList<>();
  }
  
  public LineDetails(List<String> errors) {
    this.error = true;
    this.messages = errors;
  }
  
  public LineDetails(String message) {
    this.error = false;
    this.messages = new ArrayList<>(List.of(message));
  }
  
  public void addMessage(String message) {
    if (StringUtils.isNotBlank(message)) {
      this.messages.add(message);
    }
  }
  
  @Override
  public String toString() {
    return "LineDetails [error=" + error + ", messages=" + messages + "]";
  }
  
  @Override
  public int hashCode() {
    return Objects.hash(Boolean.valueOf(error), messages);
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
    LineDetails other = (LineDetails) obj;
    return error == other.error && Objects.equals(messages, other.messages);
  }
  
  public boolean isError() {
    return error;
  }
  
  public List<String> getMessages() {
    return messages;
  }
  
  public void setError(boolean error) {
    this.error = error;
  }
  
  public void setMessages(List<String> messages) {
    this.messages = messages;
  }
}
