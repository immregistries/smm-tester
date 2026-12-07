package org.immregistries.smm.roster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.tester.connectors.Connector;
import org.immregistries.smm.web.auth.AuthenticatedIdentity;
import org.immregistries.smm.web.auth.SmmUser;
import org.immregistries.smm.workspace.Workspace;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SchoolRosterScannerTest {

  private SmmUser user;

  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  @After
  public void cleanup() {
    if (user != null) {
      user.setSchoolRosterScanning(false);
      SchoolRosterScanner.remove(user);
    }
  }

  @Test
  public void testGetOrCreateRejectsNullUser() {
    assertNull(SchoolRosterScanner.getOrCreate(null));
  }

  @Test
  public void testGetOrCreateReturnsScannerForUser() {
    user = createUser(null);

    SchoolRosterScanner scanner = SchoolRosterScanner.getOrCreate(user);

    assertNotNull(scanner);
    assertEquals(user, scanner.getUser());
    assertEquals(scanner, SchoolRosterScanner.getOrCreate(user));
  }

  @Test
  public void testScanOnceWithNoWorkspaceDoesNothing() {
    user = createUser(null);
    SchoolRosterScanner scanner = SchoolRosterScanner.getOrCreate(user);

    scanner.scanOnce();

    assertFalse(scanner.isEnabled());
  }

  @Test
  public void testScanOnceProcessesCsvAndDeletesScannedFile() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("workspace").toPath();
    Workspace workspace = new Workspace(
        "workspace-id", workspaceDirectory.toFile(), "owner@example.com",
        "Test Owner", "Test Organization", "2026-12-04");
    user = createUser(workspace);
    user.setSchoolRosterScanningConnector(testConnector());
    user.setSchoolRosterScanningMessageProfile(MessageProfile.PROPOSED_WITH_GRADE);

    Path rosterDirectory = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);
    Path csvFile = rosterDirectory.resolve("roster.csv");
    Files.writeString(csvFile,
        "ID,First,Middle,Last,Grade\nstudent-123,Jane,Q,Doe,1\n",
        StandardCharsets.UTF_8);

    SchoolRosterScanner scanner = SchoolRosterScanner.getOrCreate(user);
    scanner.scanOnce();

    assertFalse(Files.exists(csvFile));

    long detailsFiles;
    try (var directories = Files.list(rosterDirectory)) {
      detailsFiles = directories
          .filter(Files::isDirectory)
          .filter(directory -> {
            try {
              return Files.exists(directory.resolve(SchoolRosterFileHandler.JSON_DETAILS));
            } catch (Exception e) {
              return false;
            }
          })
          .count();
    }

    assertEquals(1, detailsFiles);
  }

  @Test
  public void testScanOnceIgnoresNonCsvFiles() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("workspace-ignore").toPath();
    Workspace workspace = new Workspace(
        "workspace-id", workspaceDirectory.toFile(), "owner@example.com",
        "Test Owner", "Test Organization", "2026-12-04");
    user = createUser(workspace);

    Path rosterDirectory = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);
    Path textFile = rosterDirectory.resolve("roster.txt");
    Files.writeString(textFile, "not a roster", StandardCharsets.UTF_8);

    SchoolRosterScanner.getOrCreate(user).scanOnce();

    assertTrue(Files.exists(textFile));
  }

  private SmmUser createUser(Workspace workspace) {
    AuthenticatedIdentity identity = new AuthenticatedIdentity(
        "Test", "subject-123", "test@example.com", "Test User",
        "Test Organization", "Tester");
    return new SmmUser(identity, workspace, false);
  }

  private Connector testConnector() {
    return new Connector("Test Connection", "TEST") {
      @Override
      protected void setupFields(List<String> fields) {}

      @Override
      public String submitMessage(String message, boolean debug) {
        return "MSH|^~\\&|IIS|IIS|||20261204120000||ACK^V04^ACK|1|P|2.5.1\r"
            + "MSA|AA|1|Accepted\r";
      }

      @Override
      public String connectivityTest(String message) {
        return null;
      }

      @Override
      public boolean connectivityTestSupported() {
        return false;
      }

      @Override
      protected void makeScriptAdditions(StringBuilder sb) {}
    };
  }
}
