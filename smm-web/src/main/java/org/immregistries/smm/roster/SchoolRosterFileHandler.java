package org.immregistries.smm.roster;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.immregistries.smm.mover.AckAnalyzer;
import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator;
import org.immregistries.smm.roster.hl7.SchoolRosterHL7Generator.MessageProfile;
import org.immregistries.smm.roster.loader.SchoolRosterCsvLoader;
import org.immregistries.smm.roster.loader.SchoolRosterLoader;
import org.immregistries.smm.roster.model.LineDetails;
import org.immregistries.smm.roster.model.LoadDetails;
import org.immregistries.smm.roster.model.Student;
import org.immregistries.smm.roster.model.StudentLoad;
import org.immregistries.smm.tester.connectors.Connector;
import org.immregistries.smm.tester.manager.HL7Reader;
import org.immregistries.smm.workspace.Workspace;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public class SchoolRosterFileHandler {
  
  public static final String JSON_DETAILS = "details.json";
  
  private static final ObjectMapper JSON_MAPPER = new ObjectMapper()
      .registerModule(new JavaTimeModule())
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .enable(SerializationFeature.INDENT_OUTPUT);
  
  public static final String DIRECTORY_SEPARATOR = "-";
  
  private final String username;
  private final Connector connector;
  private final Workspace workspace;
  private final MessageProfile profile;
  
  public SchoolRosterFileHandler(
      String username,
      Connector connector,
      Workspace workspace,
      MessageProfile profile) {
    
    this.username = username;
    this.connector = connector;
    this.workspace = workspace;
    this.profile = profile;
  }
  
  /**
   * copies the file to unique dir, deletes original file
   * loads the copy, sends the HL7, and returns details on the entire process
   */
  public LoadDetails handleScannedFile(Path path) throws IOException {
    String filename = path.getFileName().toString();
    Path rosterDir = createUniqueRosterDirectory(filename, workspace);
    
    if (rosterDir == null) {
      try (InputStream inputStream = Files.newInputStream(path)) {
        LoadDetails details = handle(inputStream, filename, null);
        Files.delete(path);
        return details;
      }
    }
    
    // copy scanned file to new unique directory
    byte[] rosterBytes = Files.readAllBytes(path);
    Path targetFile = rosterDir.resolve(filename);
    try (var out = Files.newOutputStream(targetFile)) {
      out.write(rosterBytes);
    }
    
    // delete the scanned file
    Files.delete(path);
    
    return handle(Files.newInputStream(targetFile), filename, rosterDir);
  }
  
  /**
   * loads the file, sends the HL7, and returns details on the entire process
   */
  public LoadDetails handleUploadedFile(InputStream inputStream, String filename) throws IOException {
    Path rosterDir = createUniqueRosterDirectory(filename, workspace);
    
    if (rosterDir == null) {
      return handle(inputStream, filename, null);
    }
    
    // copy uploaded file to new unique directory
    byte[] rosterBytes = inputStream.readAllBytes();
    Path targetFile = rosterDir.resolve(filename);
    try (var out = Files.newOutputStream(targetFile)) {
      out.write(rosterBytes);
    }
    
    return handle(Files.newInputStream(targetFile), filename, rosterDir);
  }
  
  private LoadDetails handle(InputStream inputStream, String filename, Path rosterDir) throws IOException {
    LoadDetails details = new LoadDetails(username);
    
    if (connector == null) {
      details.addOverallError("Please select a Connection.");
      return details;
    }
    
    if (inputStream == null || StringUtils.isBlank(filename)) {
      details.addOverallError("Please upload a CSV file.");
      return details;
    }
    
    if (!filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
      details.addOverallError("Only CSV files are allowed.");
      return details;
    }
    
    details.setFilename(filename);
    details.setMessageProfile(profile);
    details.setConnectionLabel(connector.getLabel());
    details.setConnectionUrl(connector.getUrl());
    
    byte[] rosterBytes = inputStream.readAllBytes();
    try (InputStream rosterStream = new ByteArrayInputStream(rosterBytes)) {
      SchoolRosterLoader loader = new SchoolRosterCsvLoader();
      loader.load(details, rosterStream);
    }
    
    for (Student student : details.getStudents()) {
      sendStudentMessage(details, connector, profile, student);
    }
    
    details.setEndTime(LocalDateTime.now());
    
    if (rosterDir != null) {
      SchoolRosterLogger.writeOutputLog(rosterDir, details);
      SchoolRosterLogger.writeHL7Log(rosterDir, details, true);
      SchoolRosterLogger.writeHL7Log(rosterDir, details, false);
      
      Path detailsFile = rosterDir.resolve(JSON_DETAILS);
      try (var writer = Files.newBufferedWriter(detailsFile, StandardCharsets.UTF_8)) {
        JSON_MAPPER.writeValue(writer, details);
      }
    }
    
    return details;
  }
  
  private void sendStudentMessage(
      LoadDetails details,
      Connector connector,
      MessageProfile profile,
      Student student) {
    
    LineDetails lineDetails = new LineDetails();
    try {
      StudentLoad load = SchoolRosterHL7Generator.generate(student, profile);
      load.setSent(LocalDateTime.now());
      
      String response = connector.submitMessage(load.getVxu(), false);
      load.setAck(response);
      
      AckAnalyzer ackAnalyzer = new AckAnalyzer(load.getAck(), connector.getAckType());
      load.setAckPositive(ackAnalyzer.isPositive());
      
      boolean hasWarning = messageHasWarningErrSegment(load.getAck());
      load.setAckWarning(hasWarning);

      if (load.isAckPositive()) {
        lineDetails.addMessage(
          "HL7 sent and ACK was accepted"
          + (hasWarning ? " with warnings." : "."));
      } else {
        lineDetails.setError(true);
        lineDetails.addMessage(
          "HL7 sent but ACK was rejected"
          + (hasWarning ? " with warning. " : ". ")
          + ackAnalyzer.getSetupProblemDescription());
      }
      
      details.getStudentLoads().add(load);
    } catch (Exception e) {
      StringWriter sw = new StringWriter();
      e.printStackTrace(new PrintWriter(sw));
      lineDetails.setError(true);
      lineDetails.addMessage(sw.toString());
    }
    
    details.getHl7Details().put(student.getLoadLine(), lineDetails);
  }
  
  private Path createUniqueRosterDirectory(String filename, Workspace workspace) throws IOException {
    
    if (workspace == null) {
      return null;
    }
    
    Path schoolRosterDir = createSchoolRosterDirectory(workspace);
    if (schoolRosterDir == null) {
      return null;
    }
    

    String filenameNoExtension = filename;
    if (filenameNoExtension.contains(".")) {
      filenameNoExtension = filenameNoExtension.substring(0, filenameNoExtension.indexOf("."));
    }
    
    String rosterDirName = filenameNoExtension + DIRECTORY_SEPARATOR + System.currentTimeMillis();
    Path uniqueUploadDir = schoolRosterDir.resolve(rosterDirName);
    Files.createDirectories(uniqueUploadDir);
    
    return uniqueUploadDir;
  }
  
  public static Path createSchoolRosterDirectory(Workspace workspace) throws IOException {
    if (workspace == null || workspace.getDirectory() == null) {
      return null;
    }
    
    File rosterDirectory = new File(workspace.getDirectory(), "school-roster");
    if (!rosterDirectory.exists() && !rosterDirectory.mkdirs()) {
      throw new IOException("Unable to create workspace school-roster directory: " + rosterDirectory.getAbsolutePath());
    }
    
    return rosterDirectory.toPath();
  }
  
  private static boolean messageHasWarningErrSegment(String ack) {
    boolean foundError = false;
    HL7Reader hl7Reader = new HL7Reader(ack);
    while (hl7Reader.advanceToSegment("ERR")) {
      if ("W".equals(hl7Reader.getValue(4))) {
        foundError = true;
      }
    }
    return foundError;
  }
}