package org.immregistries.smm.roster;

import java.io.IOException;
import java.io.PrintWriter;
import org.immregistries.smm.tester.ClientServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class SchoolRosterGettingStartedServlet extends ClientServlet {
  private static final long serialVersionUID = 1L;

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    response.setContentType("text/html;charset=UTF-8");
    PrintWriter out = response.getWriter();

    try {
      printHtmlHead(out, MENU_HEADER_HOME, request);
      printPageHeader(
        out,
        "School Roster Getting Started",
        "Download the CSV template to prepare a school roster for upload.");

      String templateUrl = request.getContextPath() + "/templates/school-roster/template.csv";
      out.println(
      """
        <div class="aira-stack">
          <section class="aira-panel">
            <div class="aira-panel__body">
              <p>Use the template to format your roster before uploading it.</p>
              <p>All fields are required for each student.
                Errors will be shown for students rejected by either the file loader or the immunization registry.</p>
              <p>
                <a
                  class="aira-button aira-button--primary"
                  href="TEMPLATE_URL"
                  download="school-roster-template.csv">
                  Download CSV template
                </a>
              </p>
            </div>
          </section>
        </div>
      """
        .replace("TEMPLATE_URL", templateUrl));
    } finally {
      printHtmlFoot(out);
      out.close();
    }
  }
  
}
