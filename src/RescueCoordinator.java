import java.util.List;

public class RescueCoordinator {
    private String coordinatorId;
    private String name;
    private IncidentManager incidentManager;

    public RescueCoordinator(String id, String name, IncidentManager incidentManager) {
        this.coordinatorId = id;
        this.name = name;
        this.incidentManager = incidentManager;
    }

    public List<RescueIncident> viewIncidents() {
        return incidentManager.getAllIncidents();
    }

    public List<RescueTeam> searchTeams(RescueIncident incident) {
        TeamMatcher matcher = new TeamMatcher();
        List<RescueTeam> suitable = matcher.findSuitableTeams(incident, incidentManager.getAllTeams());
        if (suitable.isEmpty()) {
            incidentManager.markAsPending(incident);   // Mark as Pending extends Assign Rescue Teams
        }
        return suitable;
    }

    public void assignTeam(RescueIncident incident, RescueTeam team) throws TeamAssignmentException {
        incidentManager.createAssignment(incident, team);
    }

    public void updateIncidentStatus(RescueIncident incident, IncidentStatus status) {
        incident.updateStatus(status);
        if (status == IncidentStatus.COMPLETED) {
            for (RescueAssignment a : incident.getAssignments()) {
                if (a.getCompletedAt() == null) {
                    a.completeAssignment();
                    a.getTeam().releaseIncident();   // team can take new work again
                }
            }
        }
        incidentManager.saveChanges(incident);
    }

    public void generateReport(String type) {
        ReportGenerator generator = new ReportGenerator(incidentManager);
        Report report;
        String path;
        if ("completed".equalsIgnoreCase(type)) {
            report = generator.generateCompletedReport();
            path = "completed_report.txt";
        } else if ("pending".equalsIgnoreCase(type)) {
            report = generator.generatePendingReport();
            path = "pending_report.txt";
        } else {
            System.out.println("Invalid report type. Use 'completed' or 'pending'.");
            return;
        }
        System.out.println(report.generateReport());
        generator.exportReport(report, path);
    }

    public String getCoordinatorId() { return coordinatorId; }
    public String getName() { return name; }
}