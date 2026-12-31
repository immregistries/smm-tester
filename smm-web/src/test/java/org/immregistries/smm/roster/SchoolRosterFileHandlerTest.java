package org.immregistries.smm.roster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.tester.connectors.Connector;
import org.immregistries.smm.workspace.Workspace;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SchoolRosterFileHandlerTest {

  private static final String POSITIVE_ACK =
      "MSH|^~\\&|IIS|IIS|||20261203120000||ACK^V04^ACK|1|P|2.5.1\r"
      + "MSA|AA|1|Message accepted\r";

  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  @Test
  public void testMissingConnectionReturnsOverallError() throws IOException {
    SchoolRosterFileHandler handler = new SchoolRosterFileHandler(
        "test-user", null, null, MessageProfile.COMPATIBLE_BASELINE);

    LoadDetails details = handler.handleUploadedFile(csvStream(validCsv()), "roster.csv");

    assertEquals(1, details.getOverallErrors().size());
    assertEquals("Please select a Connection.", details.getOverallErrors().get(0));
  }

  @Test
  public void testMissingFilenameReturnsOverallError() throws IOException {
    SchoolRosterFileHandler handler = new SchoolRosterFileHandler(
        "test-user", testConnector(POSITIVE_ACK), null,
        MessageProfile.COMPATIBLE_BASELINE);

    LoadDetails details = handler.handleUploadedFile(csvStream(validCsv()), "  ");

    assertEquals("Please upload a CSV file.", details.getOverallErrors().get(0));
  }

  @Test
  public void testNonCsvFileReturnsOverallError() throws IOException {
    SchoolRosterFileHandler handler = new SchoolRosterFileHandler(
        "test-user", testConnector(POSITIVE_ACK), null,
        MessageProfile.COMPATIBLE_BASELINE);

    LoadDetails details = handler.handleUploadedFile(csvStream(validCsv()), "roster.txt");

    assertEquals("Only CSV files are allowed.", details.getOverallErrors().get(0));
  }

  @Test
  public void testValidUploadLoadsSendsAndWritesDetails() throws IOException {
    Path workspaceDirectory = temporaryFolder.newFolder("workspace").toPath();
    Workspace workspace = new Workspace(
        "workspace-id", workspaceDirectory.toFile(), "owner@example.com",
        "Test Owner", "Test Organization", "2026-12-03");

    Connector connector = testConnector(POSITIVE_ACK);
    connector.setUrl("https://example.org/vxu");

    SchoolRosterFileHandler handler = new SchoolRosterFileHandler(
        "test-user", connector, workspace, MessageProfile.PROPOSED_WITH_GRADE);

    LoadDetails details = handler.handleUploadedFile(csvStream(validCsv()), "roster.csv");

    assertTrue(details.getOverallErrors().isEmpty());
    assertEquals("roster.csv", details.getFilename());
    assertEquals("Test Connection", details.getConnectionLabel());
    assertEquals("https://example.org/vxu", details.getConnectionUrl());
    assertEquals(1, details.getStudents().size());
    assertEquals(1, details.getStudentLoads().size());
    assertFalse(details.getHl7Details().get(2).isError());
    assertTrue(details.getHl7Details().get(2).getMessages().get(0)
        .startsWith("HL7 sent and ACK was accepted"));

    Path schoolRosterDirectory = workspaceDirectory.resolve("school-roster");
    assertTrue(Files.isDirectory(schoolRosterDirectory));
    assertTrue(Files.exists(schoolRosterDirectory.resolve("roster.csv"))
        || Files.walk(schoolRosterDirectory).anyMatch(path ->
            path.getFileName().toString().equals(SchoolRosterFileHandler.JSON_DETAILS)));
  }

  private String validCsv() {
    return "School ID,District ID,Student ID,Grade,First,Middle,Last,Phone,Address,City,State,Zip,Sex\n"
        + "school-1,district-1,student-123,1,Jane,Q,Doe,555-1234,123 Main St,Springfield,IL,62704,F\n";
  }

  private ByteArrayInputStream csvStream(String csv) {
    return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
  }

  private Connector testConnector(String ack) {
    return new Connector("Test Connection", "TEST") {
      private final String response = ack;

      @Override
      protected void setupFields(List<String> fields) {}

      @Override
      public String submitMessage(String message, boolean debug) {
        return response;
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
