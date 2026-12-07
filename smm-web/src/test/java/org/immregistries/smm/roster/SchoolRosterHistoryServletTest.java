package org.immregistries.smm.roster;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.immregistries.smm.roster.model.LineDetails;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.web.auth.AuthenticatedIdentity;
import org.immregistries.smm.web.auth.SmmSession;
import org.immregistries.smm.web.auth.SmmUser;
import org.immregistries.smm.workspace.Workspace;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class SchoolRosterHistoryServletTest {

  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  @Test
  public void testDownloadDetailsWritesJsonAttachment() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("download-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    SmmUser user = createUser(workspace);
    String directoryName = "roster.csv-1700000000000";
    Path loadDirectory = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace)
        .resolve(directoryName);
    Files.createDirectories(loadDirectory);

    byte[] detailsJson =
        ("{\"filename\":\"roster.csv\",\"user\":\"test@example.com\","
            + "\"students\":[],\"fileLoadDetails\":{},\"hl7Details\":{},"
            + "\"overallErrors\":[],\"studentLoads\":[]}").getBytes(StandardCharsets.UTF_8);
    Files.write(loadDirectory.resolve(SchoolRosterFileHandler.JSON_DETAILS), detailsJson);

    ByteArrayServletOutputStream outputStream = new ByteArrayServletOutputStream();
    HttpServletResponse response = mock(HttpServletResponse.class);
    when(response.getOutputStream()).thenReturn(outputStream);

    new SchoolRosterHistoryServlet().doGet(
        testRequest(user, "download", directoryName), response);

    verify(response).setContentType("application/json;charset=UTF-8");
    verify(response).setHeader(
        "Content-Disposition",
        "attachment; filename=\"details-roster.csv-1700000000000.json\"");
    assertEquals(detailsJson.length, outputStream.size());
    assertArrayEquals(detailsJson, outputStream.toByteArray());
  }

  @Test
  public void testDownloadMissingDetailsReturnsNotFound() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("missing-download-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    SmmUser user = createUser(workspace);
    SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);

    HttpServletResponse response = mock(HttpServletResponse.class);

    new SchoolRosterHistoryServlet().doGet(
        testRequest(user, "download", "roster.csv-1700000000000"), response);

    verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
  }

  @Test
  public void testLoadRejectsDirectoryTraversal() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("traversal-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    SmmUser user = createUser(workspace);

    HttpServletResponse response = mock(HttpServletResponse.class);

    new SchoolRosterHistoryServlet().doGet(
        testRequest(user, "load", "../outside"), response);

    verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
  }

  @Test
  public void testLoadValidDetailsSetsHtmlResponse() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("load-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    SmmUser user = createUser(workspace);
    String directoryName = "roster.csv-1700000000000";
    Path loadDirectory = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace)
        .resolve(directoryName);
    Files.createDirectories(loadDirectory);

    LoadDetails details = new LoadDetails("test@example.com");
    details.setFilename("roster.csv");
    details.setStartTime(LocalDateTime.of(2026, 12, 3, 10, 15));
    details.setEndTime(LocalDateTime.of(2026, 12, 3, 10, 16));
    details.setMessageProfile(MessageProfile.PROPOSED_WITH_GRADE);
    details.getFileLoadDetails().put(2, new LineDetails("Student read successfully"));
    details.getHl7Details().put(2, new LineDetails("HL7 sent and ACK was accepted."));

    ObjectMapper mapper = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    Files.writeString(loadDirectory.resolve(SchoolRosterFileHandler.JSON_DETAILS),
        mapper.writeValueAsString(details), StandardCharsets.UTF_8);

    StringWriter writer = new StringWriter();
    HttpServletResponse response = mock(HttpServletResponse.class);
    when(response.getWriter()).thenReturn(new PrintWriter(writer));

    new SchoolRosterHistoryServlet().doGet(
        testRequest(user, "load", directoryName), response);

    verify(response).setContentType("text/html;charset=UTF-8");
  }

  @Test
  public void testPrivateTimestampAndFilenameHelpers() throws Exception {
    Method parseMilliseconds = SchoolRosterHistoryServlet.class
        .getDeclaredMethod("parseMilliseconds", String.class);
    parseMilliseconds.setAccessible(true);
    assertNotNull(parseMilliseconds.invoke(null, "1700000000000"));

    Method parseMillisecondsInvalid = SchoolRosterHistoryServlet.class
        .getDeclaredMethod("parseMilliseconds", String.class);
    parseMillisecondsInvalid.setAccessible(true);
    assertNull(parseMillisecondsInvalid.invoke(null, "not-a-timestamp"));

    Method getDownloadFileName = SchoolRosterHistoryServlet.class
        .getDeclaredMethod("getDownloadFileName", String.class);
    getDownloadFileName.setAccessible(true);
    assertEquals(
        "details-roster.csv-1700000000000.json",
        getDownloadFileName.invoke(null, "roster.csv-1700000000000"));
  }

  private Workspace createWorkspace(Path directory) {
    return new Workspace(
        "workspace-id", directory.toFile(), "owner@example.com",
        "Test Owner", "Test Organization", "2026-12-03");
  }

  private SmmUser createUser(Workspace workspace) {
    AuthenticatedIdentity identity = new AuthenticatedIdentity(
        "Test", "subject-123", "test@example.com", "Test User",
        "Test Organization", "Tester");
    return new SmmUser(identity, workspace, false);
  }

  private HttpServletRequest testRequest(SmmUser user, String parameter, String value) {
    HttpServletRequest request = mock(HttpServletRequest.class);
    when(request.getParameter(parameter)).thenReturn(value);

    HttpSession session = mock(HttpSession.class);
    when(session.getAttribute(SmmSession.ATTRIBUTE_USER)).thenReturn(user);
    when(request.getSession(false)).thenReturn(session);

    return request;
  }

  private static class ByteArrayServletOutputStream extends ServletOutputStream {
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();

    @Override
    public void write(int b) throws IOException {
      output.write(b);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
      output.write(b, off, len);
    }

    @Override
    public boolean isReady() {
      return true;
    }

    @Override
    public void setWriteListener(WriteListener writeListener) {}

    public byte[] toByteArray() {
      return output.toByteArray();
    }

    public int size() {
      return output.size();
    }
  }
}