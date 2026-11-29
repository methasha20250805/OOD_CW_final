import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReportGenerator {
    private IncidentManager incidentManager;

    public ReportGenerator(IncidentManager incidentManager) {
        this.incidentManager = incidentManager;
    }

    public Report generateCompletedReport() {
        List<RescueIncident> completed = new ArrayList<>();
        for (RescueIncident incident : incidentManager.getAllIncidents()) {
            if (incident.getStatus() == IncidentStatus.COMPLETED) {
                completed.add(incident);
            }
        }
        return new CompletedReport(completed);
    }

    public Report generatePendingReport() {
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident incident : incidentManager.getAllIncidents()) {
            if (incident.getStatus() == IncidentStatus.REPORTED
                    || incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(incident);
            }
        }
        Collections.sort(pending);   // highest priority first
        return new PendingReport(pending);
    }

    public void exportReport(Report report, String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.print(report.generateReport());
            System.out.println("Report saved to " + path);
        } catch (IOException e) {
            System.out.println("File error: could not write report to " + path + " (" + e.getMessage() + ")");
        }
    }
}