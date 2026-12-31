package org.immregistries.smm.roster.loader;

import static org.junit.Assert.assertEquals;

import org.immregistries.smm.roster.model.Sex;
import org.junit.Test;

public class SexDeterminerTest {

  @Test
  public void testBlankInputReturnsUnknown() {
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine(""));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("   "));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine(null));
  }

  @Test
  public void testFemale() {
    assertEquals(Sex.FEMALE, SexDeterminer.determine("F"));
    assertEquals(Sex.FEMALE, SexDeterminer.determine("f"));
    assertEquals(Sex.FEMALE, SexDeterminer.determine("Female"));
    assertEquals(Sex.FEMALE, SexDeterminer.determine("female"));
  }

  @Test
  public void testMale() {
    assertEquals(Sex.MALE, SexDeterminer.determine("M"));
    assertEquals(Sex.MALE, SexDeterminer.determine("m"));
    assertEquals(Sex.MALE, SexDeterminer.determine("Male"));
    assertEquals(Sex.MALE, SexDeterminer.determine("male"));
  }

  @Test
  public void testUnknown() {
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("U"));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("u"));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("Unknown"));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("unknown"));
  }

  @Test
  public void testUnknownValues() {
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("abc"));
    assertEquals(Sex.UNKNOWN, SexDeterminer.determine("sex 99"));
  }
}
