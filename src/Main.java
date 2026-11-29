import java.util.*;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static IncidentManager manager;
    private static RescueCoordinator coordinator;
    private static IncidentProcessor processor;

    public static void main(String[] args) {
        manager = new IncidentManager();
        coordinator = new RescueCoordinator("C001", "Main Coordinator", manager);
        processor = new IncidentProcessor(manager);

        if (manager.getAllTeams().isEmpty()) {
            addSampleTeams();
        }

        String role = chooseRole();
        boolean running = true;

        while (running) {
            switch (role) {
                case "REPORTER":
                    running = reporterMenu();
                    break;
                case "COORDINATOR":
                    running = coordinatorMenu();
                    break;
                case "RESCUE_TEAM":
                    running = rescueTeamMenu();
                    break;
            }
        }

        processor.shutdown();
        System.out.println("Goodbye.");
    }

    private static String chooseRole() {
        while (true) {
            System.out.println("\n===== URBAN WILDLIFE RESCUE COORDINATION SYSTEM =====");
            System.out.println("Who are you signing in as?");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Team Coordinator");
            System.out.println("3. Rescue Team");
            System.out.print("Choose: ");

            switch (scanner.nextLine().trim()) {
                case "1": return "REPORTER";
                case "2": return "COORDINATOR";
                case "3": return "RESCUE_TEAM";
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static boolean reporterMenu() {
        System.out.println("\n--- Reporter menu ---");
        System.out.println("1. Report incident");
        System.out.println("2. View my incidents");
        System.out.println("0. Exit");
        System.out.print("Choose: ");

        switch (scanner.nextLine().trim()) {
            case "1": reportIncident(); break;
            case "2": viewMyIncidents(); break;
            case "0": return false;
            default: System.out.println("Invalid choice.");
        }
        return true;
    }

    private static boolean coordinatorMenu() {
        System.out.println("\n--- Rescue Coordinator menu ---");
        System.out.println("1. View all incidents");
        System.out.println("2. View pending incidents");
        System.out.println("3. Maintain rescue team details (add / edit / remove)");
        System.out.println("4. View rescue teams");
        System.out.println("5. Search suitable teams for an incident");
        System.out.println("6. Assign team to an incident");
        System.out.println("7. Generate report (completed / pending)");
        System.out.println("8. Concurrency demo (sample reports processed by threads)");
        System.out.println("0. Exit");
        System.out.print("Choose: ");

        switch (scanner.nextLine().trim()) {
            case "1": printIncidents(coordinator.viewIncidents()); break;
            case "2": printIncidents(manager.getPendingIncidents()); break;
            case "3": maintainTeamMenu(); break;
            case "4": printTeams(manager.getAllTeams()); break;
            case "5": searchTeams(); break;
            case "6": assignTeam(); break;
            case "7": generateReport(); break;
            case "8": concurrencyDemo(); break;
            case "0": return false;
            default: System.out.println("Invalid choice.");
        }
        return true;
    }

    private static boolean rescueTeamMenu() {
        System.out.println("\n--- Rescue Team menu ---");
        System.out.println("1. View my assigned incidents");
        System.out.println("2. Update incident status");
        System.out.println("0. Exit");
        System.out.print("Choose: ");

        switch (scanner.nextLine().trim()) {
            case "1": viewAssignedIncidents(); break;
            case "2": updateStatus(); break;
            case "0": return false;
            default: System.out.println("Invalid choice.");
        }
        return true;
    }

    // ---------------- MENU ACTIONS ----------------

    private static void reportIncident() {
        try {
            System.out.print("Animal type " + Arrays.toString(AnimalCategory.values()) + ": ");
            AnimalCategory category = readEnum(AnimalCategory.class, "animal type");

            System.out.print("Species (e.g. crow, cobra): ");
            String species = scanner.nextLine().trim();

            System.out.print("Condition " + Arrays.toString(AnimalCondition.values()) + ": ");
            AnimalCondition condition = readEnum(AnimalCondition.class, "animal condition");

            System.out.print("Approximate location: ");
            String location = scanner.nextLine();

            System.out.print("Location risk " + Arrays.toString(RiskLevel.values()) + ": ");
            RiskLevel risk = readEnum(RiskLevel.class, "location risk");

            System.out.print("Number of animals: ");
            int count = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Immediate danger (yes/no): ");
            boolean danger = scanner.nextLine().trim().equalsIgnoreCase("yes");

            System.out.print("Required skills (comma separated, or blank): ");
            Set<String> skills = readList();

            System.out.print("Special requirements / equipment (comma separated, or blank): ");
            Set<String> equipment = readList();

            System.out.print("Reporter contact details: ");
            String contact = scanner.nextLine();

            Animal animal = new Animal(
                    "AN-" + UUID.randomUUID().toString().substring(0, 6),
                    category, species
            );

            RescueIncident incident = new RescueIncident(
                    animal, condition, location, risk, count, danger,
                    skills, equipment, contact
            );

            manager.reportIncident(incident);
            manager.processIncident(incident);

            // CHANGED: the Reporter only sees the confirmation, not the team suggestions
            System.out.println("Incident reported. ID: " + incident.getIncidentId());
            System.out.println(incident.getIncidentDetails());

        } catch (InvalidIncidentDataException | DuplicateIncidentException e) {
            System.out.println("Could not report incident: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Could not report incident: number of animals must be a whole number.");
        }
    }

    private static void registerTeam() {
        try {
            System.out.print("Team ID: ");
            String id = scanner.nextLine().trim();

            System.out.print("Team members (comma separated): ");
            List<String> members = new ArrayList<>(readList());

            System.out.print("Animal categories they handle " +
                    Arrays.toString(AnimalCategory.values()) + " (comma separated): ");

            Set<AnimalCategory> cats = new HashSet<>();

            for (String c : readList()) {
                try {
                    cats.add(AnimalCategory.valueOf(c.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    throw new InvalidTeamDataException("Invalid animal type: " + c);
                }
            }

            System.out.print("Rescue skills (comma separated): ");
            Set<String> skills = readList();

            System.out.print("Equipment (comma separated): ");
            Set<Equipment> equipment = new HashSet<>();
            int n = 1;

            for (String name : readList()) {
                equipment.add(new Equipment("EQ-" + id + "-" + n++, name, name));
            }

            System.out.print("Status " + Arrays.toString(TeamStatus.values()) + ": ");
            TeamStatus status;

            try {
                status = TeamStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidTeamDataException("Invalid team status.");
            }

            System.out.print("Maximum simultaneous incidents: ");
            int max = Integer.parseInt(scanner.nextLine().trim());

            manager.registerTeam(
                    new RescueTeam(id, members, cats, skills, equipment, status, max)
            );

            System.out.println("Team registered.");

        } catch (InvalidTeamDataException e) {
            System.out.println("Could not register team: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Could not register team: maximum incidents must be a whole number.");
        }
    }

    private static void searchTeams() {
        RescueIncident incident = askIncident();
        if (incident == null) return;

        List<RescueTeam> suitable = coordinator.searchTeams(incident);

        if (suitable.isEmpty()) {
            System.out.println("No suitable team available. Incident stays Pending Assignment.");
        } else {
            System.out.println("Suitable teams (best first):");
            printTeams(suitable);
        }
    }

    private static void assignTeam() {
        RescueIncident incident = askIncident();
        if (incident == null) return;

        List<RescueTeam> suitable = coordinator.searchTeams(incident);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team available. Incident is Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams (best first):");
        printTeams(suitable);

        System.out.print("Enter team ID to assign: ");
        String teamId = scanner.nextLine().trim();

        RescueTeam chosen = null;

        for (RescueTeam t : manager.getAllTeams()) {
            if (t.getTeamId().equalsIgnoreCase(teamId)) {
                chosen = t;
                break;
            }
        }

        if (chosen == null) {
            System.out.println("Team not found.");
            return;
        }

        try {
            coordinator.assignTeam(incident, chosen);
            System.out.println("Team " + chosen.getTeamId() +
                    " assigned to " + incident.getIncidentId() + ".");
        } catch (TeamAssignmentException e) {
            System.out.println("Assignment failed: " + e.getMessage());
        }
    }

    private static void updateStatus() {
        System.out.print("Enter your team ID: ");
        String teamId = scanner.nextLine().trim();

        RescueIncident incident = askIncident();
        if (incident == null) return;

        boolean assignedToThisTeam = false;

        for (RescueAssignment a : incident.getAssignments()) {
            if (a.getTeam().getTeamId().equalsIgnoreCase(teamId)) {
                assignedToThisTeam = true;
                break;
            }
        }

        if (!assignedToThisTeam) {
            System.out.println("This incident is not assigned to team " + teamId + ".");
            return;
        }

        System.out.print("New status (IN_PROGRESS / COMPLETED): ");
        String text = scanner.nextLine().trim().toUpperCase();

        // CHANGED: only valid status changes are allowed
        IncidentStatus current = incident.getStatus();
        boolean valid = (current == IncidentStatus.ASSIGNED
                && (text.equals("IN_PROGRESS") || text.equals("COMPLETED")))
                || (current == IncidentStatus.IN_PROGRESS && text.equals("COMPLETED"));

        if (valid) {
            coordinator.updateIncidentStatus(incident, IncidentStatus.valueOf(text));
            System.out.println("Status updated to " + text + ".");
        } else {
            System.out.println("Invalid status change from " + current + " to " + text
                    + ". Status not changed.");
        }
    }

    private static void generateReport() {
        System.out.print("Report type (completed / pending): ");
        coordinator.generateReport(scanner.nextLine().trim());
    }

    private static void concurrencyDemo() {
        try {
            String[][] samples = {
                    {"BIRD", "owl", "INJURED", "Galle Road Colombo 03", "HIGH", "1", "yes", "", "animal carrier"},
                    {"REPTILE", "cobra", "TRAPPED", "Kadawatha Market", "MEDIUM", "1", "yes", "snake handling", "snake hook"},
                    {"MAMMAL", "monkey", "TRAPPED", "Negombo Rooftop", "HIGH", "2", "no", "climbing", "climbing equipment"},
                    {"BIRD", "crow", "DISPLACED", "Wattala Park", "LOW", "3", "no", "", ""},
                    {"MAMMAL", "dog", "ABANDONED", "Ja-Ela Bridge", "MEDIUM", "4", "no", "", "animal carrier"}
            };

            for (String[] s : samples) {
                Animal animal = new Animal(
                        "AN-" + UUID.randomUUID().toString().substring(0, 6),
                        AnimalCategory.valueOf(s[0]), s[1]
                );

                Set<String> skills = new HashSet<>();
                if (!s[7].isEmpty()) skills.add(s[7]);

                Set<String> equipment = new HashSet<>();
                if (!s[8].isEmpty()) equipment.add(s[8]);

                RescueIncident incident = new RescueIncident(
                        animal,
                        AnimalCondition.valueOf(s[2]),
                        s[3],
                        RiskLevel.valueOf(s[4]),
                        Integer.parseInt(s[5]),
                        s[6].equals("yes"),
                        skills,
                        equipment,
                        "0771234567"
                );

                manager.reportIncident(incident);
            }

            System.out.println("\n--- Processing incoming reports concurrently ---");
            processor.processIncomingReports();

            System.out.println("\n--- Calculating priorities concurrently ---");
            processor.calculatePrioritiesConcurrently();

            System.out.println("\n--- Matching pending incidents concurrently ---");
            processor.matchPendingIncidentsConcurrently();

        } catch (InvalidIncidentDataException | DuplicateIncidentException e) {
            System.out.println("Demo error: " + e.getMessage());
        }
    }

    // ---------------- HELPERS ----------------

    private static RescueIncident askIncident() {
        System.out.print("Enter incident ID (e.g. INC-001): ");

        RescueIncident incident = manager.getIncident(scanner.nextLine().trim());

        if (incident == null) {
            System.out.println("Incident not found.");
        }

        return incident;
    }

    private static <T extends Enum<T>> T readEnum(Class<T> type, String what)
            throws InvalidIncidentDataException {

        String text = scanner.nextLine().trim().toUpperCase();

        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException e) {
            throw new InvalidIncidentDataException("Invalid " + what + ": '" + text + "'");
        }
    }

    private static Set<String> readList() {
        Set<String> set = new LinkedHashSet<>();
        String line = scanner.nextLine();

        for (String part : line.split(",")) {
            if (!part.trim().isEmpty()) {
                set.add(part.trim());
            }
        }

        return set;
    }

    private static void viewMyIncidents() {
        System.out.print("Enter your contact details (as used when reporting): ");
        String contact = scanner.nextLine().trim();

        printIncidents(manager.getIncidentsByReporter(contact));
    }

    private static void viewAssignedIncidents() {
        System.out.print("Enter your team ID: ");
        String teamId = scanner.nextLine().trim();

        printIncidents(manager.getIncidentsForTeam(teamId));
    }

    private static void maintainTeamMenu() {
        System.out.println("1. Add team  2. Edit team  3. Remove team");
        System.out.print("Choose: ");

        switch (scanner.nextLine().trim()) {
            case "1": registerTeam(); break;
            case "2": editTeam(); break;
            case "3": removeTeam(); break;
            default: System.out.println("Invalid choice.");
        }
    }

    private static void editTeam() {
        System.out.print("Team ID to edit: ");
        String id = scanner.nextLine().trim();

        try {
            System.out.print("Team members (comma separated): ");
            List<String> members = new ArrayList<>(readList());

            System.out.print("Animal categories they handle " +
                    Arrays.toString(AnimalCategory.values()) + " (comma separated): ");

            Set<AnimalCategory> cats = new HashSet<>();

            for (String c : readList()) {
                try {
                    cats.add(AnimalCategory.valueOf(c.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    throw new InvalidTeamDataException("Invalid animal type: " + c);
                }
            }

            System.out.print("Rescue skills (comma separated): ");
            Set<String> skills = readList();

            System.out.print("Equipment (comma separated): ");
            Set<Equipment> equipment = new HashSet<>();
            int n = 1;

            for (String name : readList()) {
                equipment.add(new Equipment("EQ-" + id + "-" + n++, name, name));
            }

            System.out.print("Status " + Arrays.toString(TeamStatus.values()) + ": ");
            TeamStatus status;

            try {
                status = TeamStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidTeamDataException("Invalid team status.");
            }

            System.out.print("Maximum simultaneous incidents: ");
            int max = Integer.parseInt(scanner.nextLine().trim());

            manager.editTeam(
                    new RescueTeam(id, members, cats, skills, equipment, status, max)
            );

            System.out.println("Team updated.");

        } catch (InvalidTeamDataException e) {
            System.out.println("Could not update team: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Could not update team: maximum incidents must be a whole number.");
        }
    }

    private static void removeTeam() {
        System.out.print("Team ID to remove: ");
        String id = scanner.nextLine().trim();

        try {
            manager.removeTeam(id);
            System.out.println("Team removed.");
        } catch (InvalidTeamDataException e) {
            System.out.println("Could not remove team: " + e.getMessage());
        }
    }

    private static void printIncidents(List<RescueIncident> list) {
        if (list.isEmpty()) {
            System.out.println("No incidents to show.");
            return;
        }

        for (RescueIncident i : list) {
            System.out.println(i.getIncidentDetails());
        }
    }

    private static void printTeams(List<RescueTeam> list) {
        if (list.isEmpty()) {
            System.out.println("No teams to show.");
            return;
        }

        for (RescueTeam t : list) {
            System.out.println(t);
        }
    }

    private static void addSampleTeams() {
        try {
            manager.registerTeam(makeTeam(
                    "T001",
                    Arrays.asList("Nimal", "Kamal"),
                    EnumSet.of(AnimalCategory.BIRD),
                    new String[]{"bird handling", "first aid"},
                    new String[]{"animal carrier", "net"},
                    2
            ));

            manager.registerTeam(makeTeam(
                    "T002",
                    Arrays.asList("Sunil", "Amaya"),
                    EnumSet.of(AnimalCategory.MAMMAL, AnimalCategory.BIRD),
                    new String[]{"climbing", "first aid"},
                    new String[]{"climbing equipment", "animal carrier", "ladder"},
                    2
            ));

            manager.registerTeam(makeTeam(
                    "T003",
                    Arrays.asList("Ruwan", "Dilini"),
                    EnumSet.of(AnimalCategory.REPTILE, AnimalCategory.MAMMAL, AnimalCategory.OTHER),
                    new String[]{"snake handling", "first aid"},
                    new String[]{"snake hook", "animal carrier"},
                    1
            ));

            System.out.println("Sample rescue teams added.");

        } catch (InvalidTeamDataException e) {
            System.out.println("Could not add sample teams: " + e.getMessage());
        }
    }

    private static RescueTeam makeTeam(
            String id,
            List<String> members,
            Set<AnimalCategory> cats,
            String[] skills,
            String[] equipmentNames,
            int max) {

        Set<Equipment> equipment = new HashSet<>();
        int n = 1;

        for (String name : equipmentNames) {
            equipment.add(new Equipment("EQ-" + id + "-" + n++, name, name));
        }

        return new RescueTeam(
                id,
                members,
                cats,
                new HashSet<>(Arrays.asList(skills)),
                equipment,
                TeamStatus.AVAILABLE,
                max
        );
    }
}