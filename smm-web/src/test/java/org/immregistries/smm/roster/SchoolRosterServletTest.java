package org.immregistries.smm.roster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.tester.connectors.Connector;
import org.immregistries.smm.web.auth.AuthenticatedIdentity;
import org.immregistries.smm.web.auth.SmmSession;
import org.immregistries.smm.web.auth.SmmUser;
import org.immregistries.smm.workspace.Workspace;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

public class SchoolRosterServletTest {

  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  private SmmUser scannerUser;

  @After
  public void cleanupScanner() {
    if (scannerUser != null) {
      scannerUser.setSchoolRosterScanning(false);
      SchoolRosterScanner.remove(scannerUser);
    }
  }

  @Test
  public void testHandleUploadRequiresConnection() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpSession session = mock(HttpSession.class);
    Map<String, Object> attributes = new HashMap<>();

    when(request.getSession(true)).thenReturn(session);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("username")).thenReturn("test@example.com");
    stubRequestAttributes(request, attributes);

    invokeHandleUpload(request);

    LoadDetails details = (LoadDetails) attributes.get("loadDetails");
    assertNotNull(details);
    assertEquals(1, details.getOverallErrors().size());
    assertEquals("Please select a Connection.", details.getOverallErrors().get(0));
  }

  @Test
  public void testHandleUploadRejectsInvalidMessageProfile() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpSession session = mock(HttpSession.class);
    Map<String, Object> attributes = new HashMap<>();

    when(request.getSession(true)).thenReturn(session);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("username")).thenReturn("test@example.com");
    when(request.getParameter("connectionId")).thenReturn("1");
    when(request.getParameter("messageProfile")).thenReturn("NOT_A_PROFILE");
    stubRequestAttributes(request, attributes);

    invokeHandleUpload(request);

    LoadDetails details = (LoadDetails) attributes.get("loadDetails");
    assertNotNull(details);
    assertEquals("Invalid message profile selected.", details.getOverallErrors().get(0));
  }

  @Test
  public void testHandleUploadProcessesValidCsvAndSetsDetails() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("upload-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    SmmUser user = createUser(workspace);

    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpSession session = mock(HttpSession.class);
    Map<String, Object> attributes = new HashMap<>();
    List<Connector> connectors = new ArrayList<>();
    Connector connector = testConnector();
    connector.setUrl("https://example.org/vxu");
    connectors.add(connector);

    when(request.getSession(true)).thenReturn(session);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("username")).thenReturn("test@example.com");
    when(session.getAttribute("connectors")).thenReturn(connectors);
    when(session.getAttribute(SmmSession.ATTRIBUTE_USER)).thenReturn(user);
    when(request.getParameter("connectionId")).thenReturn("1");
    when(request.getParameter("messageProfile")).thenReturn(
        MessageProfile.PROPOSED_WITH_GRADE.name());

    Part part = mock(Part.class);
    when(part.getHeader("content-disposition"))
        .thenReturn("form-data; name=\"file\"; filename=\"roster.csv\"");
    when(part.getInputStream()).thenReturn(new ByteArrayInputStream(
        ("School ID,District ID,Student ID,Grade,First,Middle,Last,Phone,Address,City,State,Zip,Sex\n"
            + "school-1,district-1,student-123,1,Jane,Q,Doe,555-1234,123 Main St,Springfield,IL,62704,F\n")
                .getBytes(StandardCharsets.UTF_8)));
    when(request.getPart("file")).thenReturn(part);
    stubRequestAttributes(request, attributes);

    invokeHandleUpload(request);

    LoadDetails details = (LoadDetails) attributes.get("loadDetails");
    assertNotNull(details);
    assertTrue(details.getOverallErrors().isEmpty());
    assertEquals("roster.csv", details.getFilename());
    assertEquals("Test Connection", details.getConnectionLabel());
    assertEquals("https://example.org/vxu", details.getConnectionUrl());
    assertEquals(1, details.getStudents().size());
  }

  @Test
  public void testDoPostEnablesWorkspaceScanning() throws Exception {
    Path workspaceDirectory = temporaryFolder.newFolder("scanning-workspace").toPath();
    Workspace workspace = createWorkspace(workspaceDirectory);
    scannerUser = createUser(workspace);

    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpSession session = mock(HttpSession.class);
    List<Connector> connectors = new ArrayList<>();
    connectors.add(testConnector());

    when(request.getSession(true)).thenReturn(session);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("connectors")).thenReturn(connectors);
    when(session.getAttribute(SmmSession.ATTRIBUTE_USER)).thenReturn(scannerUser);
    when(request.getParameter("formType")).thenReturn("workspaceScanning");
    when(request.getParameter("connectionId")).thenReturn("1");
    when(request.getParameter("enableWorkspaceScanning")).thenReturn("true");
    when(request.getParameter("messageProfile")).thenReturn(
        MessageProfile.PROPOSED_WITH_GRADE.name());

    HttpServletResponse response = mock(HttpServletResponse.class);
    when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

    new SchoolRosterServlet().doPost(request, response);

    assertTrue(scannerUser.isSchoolRosterScanning());
    assertEquals(MessageProfile.PROPOSED_WITH_GRADE,
        scannerUser.getSchoolRosterScanningMessageProfile());
    assertEquals("Test Connection",
        scannerUser.getSchoolRosterScanningConnector().getLabel());
    assertTrue(SchoolRosterScanner.getOrCreate(scannerUser).isEnabled());
  }

  @Test
  public void testGetSubmittedFileName() throws Exception {
    Part part = mock(Part.class);
    when(part.getHeader("content-disposition"))
        .thenReturn("form-data; name=\"file\"; filename=\"roster.csv\"");

    Method method = SchoolRosterServlet.class
        .getDeclaredMethod("getSubmittedFileName", Part.class);
    method.setAccessible(true);

    assertEquals("roster.csv", method.invoke(new SchoolRosterServlet(), part));
    assertNull(method.invoke(new SchoolRosterServlet(), (Part) null));
  }

  @Test
  public void testGetConnectionIdUsesSingleConnectorOrSessionValue() throws Exception {
    Method method = SchoolRosterServlet.class
        .getDeclaredMethod("getConnectionId", List.class, HttpServletRequest.class,
            HttpSession.class);
    method.setAccessible(true);

    SchoolRosterServlet servlet = new SchoolRosterServlet();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpSession session = mock(HttpSession.class);
    List<Connector> oneConnector = new ArrayList<>();
    oneConnector.add(testConnector());

    assertEquals(1, method.invoke(servlet, oneConnector, request, session));

    List<Connector> multipleConnectors = new ArrayList<>();
    multipleConnectors.add(testConnector());
    multipleConnectors.add(testConnector());
    when(request.getParameter("connectionId")).thenReturn(null);
    when(session.getAttribute("connectionId")).thenReturn(2);

    assertEquals(2, method.invoke(servlet, multipleConnectors, request, session));
  }

  private void invokeHandleUpload(HttpServletRequest request) throws Exception {
    Method method = SchoolRosterServlet.class
        .getDeclaredMethod("handleUpload", HttpServletRequest.class);
    method.setAccessible(true);
    method.invoke(new SchoolRosterServlet(), request);
  }

  private void stubRequestAttributes(
      HttpServletRequest request, Map<String, Object> attributes) {
    org.mockito.Mockito.doAnswer(invocation -> {
      attributes.put(invocation.getArgument(0), invocation.getArgument(1));
      return null;
    }).when(request).setAttribute(any(String.class), any());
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

  private Connector testConnector() {
    return new Connector("Test Connection", "TEST") {
      @Override
      protected void setupFields(List<String> fields) {}

      @Override
      public String submitMessage(String message, boolean debug) {
        return "MSH|^~\\&|IIS|IIS|||20261207120000||ACK^V04^ACK|1|P|2.5.1\r"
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