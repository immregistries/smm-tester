package org.immregistries.smm.roster.loader;

import org.apache.commons.lang3.StringUtils;
import org.immregistries.smm.roster.model.Sex;

public class SexDeterminer {
  
  private SexDeterminer() {}
  
  public static Sex determine(String input) {
    if (StringUtils.isBlank(input)) {
      return Sex.UNKNOWN;
    }

    String normalized = input.trim();

    if ("F".equalsIgnoreCase(normalized)
        || "female".equalsIgnoreCase(normalized)) {
      return Sex.FEMALE;
    }

    if ("M".equalsIgnoreCase(normalized)
        || "male".equalsIgnoreCase(normalized)) {
      return Sex.MALE;
    }

    if ("U".equalsIgnoreCase(normalized)
        || "unknown".equalsIgnoreCase(normalized)) {
      return Sex.UNKNOWN;
    }

    return Sex.UNKNOWN;
  }
}