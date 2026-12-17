package org.immregistries.smm.roster;

import static org.immregistries.smm.web.SmmPage.escapeHtml;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.model.StudentLoad;
import org.immregistries.smm.tester.ClientServlet;
import org.immregistries.smm.web.auth.SmmSession;
import org.immregistries.smm.web.auth.SmmUser;
import org.immregistries.smm.workspace.Workspace;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class SchoolRosterHistoryServlet extends ClientServlet {
  private static final long serialVersionUID = 1L;
  
  private static final ObjectMapper JSON_MAPPER = new ObjectMapper()
    .registerModule(new JavaTimeModule())
    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    .enable(SerializationFeature.INDENT_OUTPUT);
  
  private static final DateTimeFormatter LDF = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final DateTimeFormatter LDTF = DateTimeFormatter.ofPattern("h:mm a");
  
  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {

    String loadDirectory = request.getParameter("load");
    if (loadDirectory != null && !loadDirectory.isBlank()) {
      try {
        printLoadDetailsHtml(request, response, loadDirectory);
      } catch (Exception e) {
        e.printStackTrace();
        throw e;
      }
      return;
    }

    String downloadDirectory = request.getParameter("download");
    if (downloadDirectory != null && !downloadDirectory.isBlank()) {
      downloadDetails(request, response, downloadDirectory);
      return;
    }

    response.setContentType("text/html;charset=UTF-8");
    PrintWriter out = response.getWriter();

    try {
      printHtmlHead(out, MENU_HEADER_HOME, request);

      printPageHeader(
        out,
        "School Roster History",
        "View history of school roster uploads.");

      SmmUser user = SmmSession.getUser(request);
      Workspace workspace = user != null ? user.getWorkspace() : null;

      Path rosterDir = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);
      if (rosterDir == null || !Files.isDirectory(rosterDir)) {
        return;
      }

      displayHistory(rosterDir, out);
    } finally {
      printHtmlFoot(out);
      out.close();
    }
  }

  private void displayHistory(Path rosterDir, PrintWriter out) throws IOException {
    Map<LocalDate, Map<LocalDateTime, Path>> pathsByDate =
      new TreeMap<>((date1, date2) -> date2.compareTo(date1));

    try (Stream<Path> files = Files.list(rosterDir)) {
      files
        .filter(Files::isDirectory)
        .filter(path -> parseLocalDateTime(path.getFileName().toString().toLowerCase(Locale.ROOT)) != null)
        .forEach(path -> {
          LocalDateTime dateTime = parseLocalDateTime(path.getFileName().toString().toLowerCase(Locale.ROOT));
          Map<LocalDateTime, Path> pathsByTime =
            pathsByDate.computeIfAbsent(dateTime.toLocalDate(), ignored ->
              new TreeMap<>((time1, time2) -> time2.compareTo(time1)));
          pathsByTime.put(dateTime, path);
        });
    }

    for (Entry<LocalDate, Map<LocalDateTime, Path>> dateEntry : pathsByDate.entrySet()) {
      out.println(
      """
        <div class="aira-stack">
          <section class="aira-panel smm-accordion-panel">
            <div class="aira-panel__header">
              <div>
                <h2>
                  TITLE
                </h2>
                <p class="aira-field-help">UPLOADS_FOUND</p>
              </div>
            </div>
            <div class="aira-panel__body">
      """
        .replace("TITLE", dateEntry.getKey().format(LDF))
        .replace("UPLOADS_FOUND", dateEntry.getValue().size() + " upload" + (dateEntry.getValue().size() == 1 ? "" : "s")  + " found."));

      for (Entry<LocalDateTime, Path> timeEntry : dateEntry.getValue().entrySet()) {
        printLoadDetails(timeEntry.getKey(), timeEntry.getValue(), out);
      }

      out.println(
      """
            </div>
          </section>
        </div>
      """);
    }

    printAccordionScript(out);
  }

  private LoadDetails parseLoadDetails(Path path) {
    Path detailsFile = path.resolve(SchoolRosterFileHandler.JSON_DETAILS);
    if (Files.isRegularFile(detailsFile)) {
      try (BufferedReader reader = Files.newBufferedReader(detailsFile, StandardCharsets.UTF_8)) {
        return JSON_MAPPER.readValue(reader, LoadDetails.class);
      } catch (IOException e) {
        return null;
      }
    } else {
      return null;
    }
  }
  
  private void printLoadDetails(LocalDateTime datetime, Path path, PrintWriter out) {
    String directoryName = path.getFileName().toString();
    String filename = directoryName;
    int separatorIndex = directoryName.lastIndexOf('-');
    if (separatorIndex > 0) {
      filename = directoryName.substring(0, separatorIndex);
    }

    String loadUrl = "?load=" + URLEncoder.encode(directoryName, StandardCharsets.UTF_8);
    String downloadUrl = "?download=" + URLEncoder.encode(directoryName, StandardCharsets.UTF_8);

    out.println(
    """
      <section class="aira-panel smm-accordion-panel" data-load-url="URL" data-download-url="DOWNLOAD_URL">
        <div class="aira-panel__header">
          <h3>
            TITLE_DATETIME - TITLE_FILENAME
          </h3>
        </div>
        <div class="aira-panel__body">
          <span>Loading...</span>
        </div>
      </section>
    """
      .replace("DOWNLOAD_URL", downloadUrl)
      .replace("URL", loadUrl)
      .replace("TITLE_DATETIME", datetime.format(LDTF))
      .replace("TITLE_FILENAME", filename));
  }
  
  private void printLoadDetailsHtml(
      HttpServletRequest request,
      HttpServletResponse response,
      String loadDirectory) throws IOException {
    
    response.setContentType("text/html;charset=UTF-8");
    
    SmmUser user = SmmSession.getUser(request);
    Workspace workspace = user != null ? user.getWorkspace() : null;
    Path rosterDir = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);
    
    if (rosterDir == null) {
      response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }
    
    Path loadPath = rosterDir.resolve(loadDirectory).normalize();
    if (!loadPath.startsWith(rosterDir.normalize()) || !Files.isDirectory(loadPath)) {
      response.setStatus(HttpServletResponse.SC_NOT_FOUND);
      return;
    }
    
    LoadDetails details = parseLoadDetails(loadPath);
    if (details == null) {
      response.setStatus(HttpServletResponse.SC_NOT_FOUND);
      return;
    }
    
    PrintWriter out = response.getWriter();
    
    out.println("<div class='smm-load-details'>");
    out.println("  <p><strong>Filename:</strong> " + escapeHtml(details.getFilename()) + "</p>");
    out.println("  <p><strong>User:</strong> " + escapeHtml(details.getUser()) + "</p>");
    
    if (details.getConnectionLabel() != null) {
      out.println("  <p><strong>Connection:</strong> " + escapeHtml(details.getConnectionLabel()) + "</p>");
    }
    
    if (details.getConnectionUrl() != null) {
      out.println("  <p><strong>URL:</strong> " + escapeHtml(details.getConnectionUrl()) + "</p>");
    }
    
    if (details.getStartTime() != null) {
      out.println("  <p><strong>Started:</strong> " + escapeHtml(details.getStartTime().format(LDTF)) + "</p>");
    }
    
    if (details.getEndTime() != null) {
      out.println("  <p><strong>Finished:</strong> " + escapeHtml(details.getEndTime().format(LDTF)) + "</p>");
    }
    
    if (details.getMessageProfile() != null) {
      out.println("  <p><strong>Message Profile:</strong> " + escapeHtml(details.getMessageProfile().getFriendly()) + "</p>");
    }
    
    out.println("  <p><strong>Acknowledged Students:</strong> " + details.getStudents().size() + "</p>");

    int positive = 0;
    int warned = 0;
    int rejected = 0;
    for (StudentLoad load : details.getStudentLoads()) {
      if (load.isAckPositive()) {
        positive++;
        if (load.isAckWarning()) {
          warned++;
        }
      } else {
        rejected++;
      }
    }

    out.println("  <p><strong>ACK Outcomes:</strong> "
      + positive + " accepted, "
      + warned + " with warnings, "
      + rejected + " rejected</p>");
    
    out.println("  <div><strong>Overall Errors found:</strong>");
    if (!details.getOverallErrors().isEmpty()) {
      out.println("    <ul>");
      for (String error : details.getOverallErrors()) {
        out.println("      <li>" + escapeHtml(error) + "</li>");
      }
      out.println("    </ul>");
    } else {
      out.println("    <p>None</p>");
    }
    out.println("  </div>");
    
    int fileLoadDetailsMaxLineNumber = 0;
    try {
      fileLoadDetailsMaxLineNumber = Collections.max(details.getFileLoadDetails().keySet());
    } catch (Exception e) {
      // ignore
    }
    
    int hl7LoadDetailsMaxLineNumber = 0;
    try {
      hl7LoadDetailsMaxLineNumber = Collections.max(details.getHl7Details().keySet());
    } catch (Exception e) {
      // ignore
    }
    
    int largestLineNumber = Math.max(fileLoadDetailsMaxLineNumber, hl7LoadDetailsMaxLineNumber);
    if (largestLineNumber > 0) {
      boolean foundError = false;
      out.println("  <div><strong>Line Item Errors found:</strong>");
      for (int lineNumber = 0; lineNumber <= largestLineNumber; lineNumber++) {
        if (!details.getFileLoadDetails().containsKey(lineNumber)
        && !details.getHl7Details().containsKey(lineNumber)
          || !details.getFileLoadDetails().containsKey(lineNumber)
            && !details.getHl7Details().get(lineNumber).isError()
          || !details.getHl7Details().containsKey(lineNumber)
            && !details.getFileLoadDetails().get(lineNumber).isError()
          || details.getHl7Details().containsKey(lineNumber)
            && details.getFileLoadDetails().containsKey(lineNumber)
            && !details.getHl7Details().get(lineNumber).isError()
            && !details.getFileLoadDetails().get(lineNumber).isError()) {
          continue;
        }
        
        out.println("    <p><strong>CSV line " + lineNumber + ":</strong></p>");
        out.println("    <ul>");
        
        if (details.getFileLoadDetails().containsKey(lineNumber)
        && details.getFileLoadDetails().get(lineNumber).isError()) {
          foundError = true;
          for (String message : details.getFileLoadDetails().get(lineNumber).getMessages()) {
            out.println("<li>" + escapeHtml(message) + "</li>");
          }
        }
        
        if (details.getHl7Details().containsKey(lineNumber)
        && details.getHl7Details().get(lineNumber).isError()) {
          foundError = true;
          for (String message : details.getHl7Details().get(lineNumber).getMessages()) {
            out.println("<li>" + escapeHtml(message) + "</li>");
          }
        }
        
        out.println("</ul>");
      }
      
      if (!foundError) {
        out.println("    <p>None</p>");
      }
      out.println("  </div>");
    }
    
    String downloadUrl = "?download=" + URLEncoder.encode(loadDirectory, StandardCharsets.UTF_8);
    out.println("  <p><a class='aira-button aira-button--secondary aira-button--small' href='"
      + downloadUrl + "'>Download " + getDownloadFileName(loadDirectory) + "</a></p>");
    out.println("</div>");
  }
  
  private void downloadDetails(HttpServletRequest request, HttpServletResponse response,
      String downloadDirectory) throws IOException {
    SmmUser user = SmmSession.getUser(request);
    Workspace workspace = user != null ? user.getWorkspace() : null;
    Path rosterDir = SchoolRosterFileHandler.createSchoolRosterDirectory(workspace);

    if (rosterDir == null) {
      response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }

    Path loadPath = rosterDir.resolve(downloadDirectory).normalize();
    Path detailsFile = loadPath.resolve(SchoolRosterFileHandler.JSON_DETAILS).normalize();
    if (!loadPath.startsWith(rosterDir.normalize())
        || !Files.isRegularFile(detailsFile)) {
      response.setStatus(HttpServletResponse.SC_NOT_FOUND);
      return;
    }

    response.setContentType("application/json;charset=UTF-8");
    response.setHeader(
      "Content-Disposition",
      "attachment; filename=\"" + getDownloadFileName(downloadDirectory) + "\"");
    response.setContentLengthLong(Files.size(detailsFile));
    Files.copy(detailsFile, response.getOutputStream());
  }

  private void printAccordionScript(PrintWriter out) {
    out.println(
    """
      <script>
      document.querySelectorAll('.smm-accordion-panel').forEach(function(panel) {
        var header = panel.querySelector(':scope > .aira-panel__header');
        var body = panel.querySelector(':scope > .aira-panel__body');
        if (!header || !body) return;

        header.setAttribute('role', 'button');
        header.setAttribute('tabindex', '0');
        header.setAttribute('aria-expanded', 'false');
        body.setAttribute('aria-hidden', 'true');

        function loadDetails() {
          var loadUrl = panel.dataset.loadUrl;
          if (!loadUrl || panel.dataset.loaded === 'true' || panel.dataset.loaded === 'loading') return;

          panel.dataset.loaded = 'loading';
          body.innerHTML = '<span>Loading...</span>';
          fetch(loadUrl, {headers: {'Accept': 'text/html'}})
            .then(function(response) {
              if (!response.ok) throw new Error('Could not load details');
              return response.text();
            })
            .then(function(html) {
              body.innerHTML = html;
              panel.dataset.loaded = 'true';
            })
            .catch(function(error) {
              body.innerHTML = '<span class="aira-field-error">' + error.message + '</span>';
              panel.dataset.loaded = 'false';
            });
        }

        function toggle() {
          var open = panel.classList.toggle('is-open');
          header.setAttribute('aria-expanded', open ? 'true' : 'false');
          body.setAttribute('aria-hidden', open ? 'false' : 'true');
          if (open) {
            var loadPanels = panel.querySelectorAll(':scope > .aira-panel__body > .smm-accordion-panel');
            if (loadPanels.length === 1) {
              var loadHeader = loadPanels[0].querySelector(':scope > .aira-panel__header');
              if (loadHeader && !loadPanels[0].classList.contains('is-open')) {
                loadHeader.click();
              }
            }
            loadDetails();
          }
        }

        header.addEventListener('click', toggle);
        header.addEventListener('keydown', function(event) {
          if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault();
            toggle();
          }
        });
      });
      </script>
    """);
  }

  private static LocalDateTime parseLocalDateTime(String directoryName) {
    if (!directoryName.contains("-")) {
      return null;
    }
    
    int separatorIndex = directoryName.lastIndexOf('-');
    if (separatorIndex < 0 || separatorIndex == directoryName.length() - 1) {
      return null;
    }
    
    String millisString = directoryName.substring(separatorIndex + 1);
    return parseMilliseconds(millisString);
  }
  
  private static LocalDateTime parseMilliseconds(String millisString) {
    try {
      long millisLong = Long.parseLong(millisString);
      return LocalDateTime.ofInstant(Instant.ofEpochMilli(millisLong), ZoneId.systemDefault());
    } catch (Exception e) {
      return null;
    }
  }

  private static String getDownloadFileName(String directoryName) {
    return
      "details-"
      + directoryName
        .trim()
        .replaceAll("\\s+", "-")
        .replaceAll("[^A-Za-z0-9._-]", "-")
      + ".json";
  }
}