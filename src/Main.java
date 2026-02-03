import java.util.*;
import java.io.*;
import java.time.*;
import java.time.format.*;

class Donor {
    String name;
    String bloodGroup;
    String date;     // DD/MM/YYYY
    String time;     // time string (user input)
    int priority;    // 1 = urgent, 2 = normal
    LocalDateTime dateTime; // normalized date+time for sorting
    String registeredAt;    // readable registration timestamp

    Donor(String name, String bloodGroup, String date, String time, int priority, LocalDateTime dateTime) {
        this(name, bloodGroup, date, time, priority, dateTime,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
    }

    Donor(String name, String bloodGroup, String date, String time, int priority, LocalDateTime dateTime, String registeredAt) {
        this.name = name;
        this.bloodGroup = bloodGroup;
        this.date = date;
        this.time = time;
        this.priority = priority;
        this.dateTime = dateTime;
        this.registeredAt = registeredAt;
    }
}

public class Main {

    static ArrayList<Donor> donors = new ArrayList<>();
    static final String DATA_FILE = "donors.txt";
    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d/M/yyyy");
    static final DateTimeFormatter DATE_OUT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final DateTimeFormatter TIME_24 = DateTimeFormatter.ofPattern("H:mm");
    static final DateTimeFormatter TIME_12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // allowed blood groups
    static final Set<String> BLOOD_GROUPS = new HashSet<>(Arrays.asList(
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    ));

    static class DateTimeInput {
        String dateStr;
        String timeStr;
        LocalDateTime dateTime;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        loadFromFile();
        int choice = 0;
        do {
            System.out.println("\nBlood Donation Scheduling System");
            System.out.println("1. Add Donor");
            System.out.println("2. View Schedule");
            System.out.println("3. Search/Filter");
            System.out.println("4. Edit Donor");
            System.out.println("5. Remove Donor");
            System.out.println("6. Save to File");
            System.out.println("7. Exit");
            System.out.print("\nEnter choice: ");
            if (!sc.hasNextInt()) {
                sc.nextLine();
                System.out.println("Please enter a number (1-7).");
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine();
            switch (choice) {
                case 1: addDonor(sc); break;
                case 2: viewSchedule(); break;
                case 3: searchMenu(sc); break;
                case 4: editDonor(sc); break;
                case 5: removeDonor(sc); break;
                case 6: saveToFile(); break;
                case 7: System.out.println("Exiting system..."); break;
                default: System.out.println("Invalid choice!");
            }
        } while (choice != 7);
        sc.close();
    }

    static void addDonor(Scanner sc) {
        String name = readNonEmpty(sc, "\nDonor Name: ");
        String bloodGroup = readBloodGroup(sc);

        DateTimeInput input = readDateTime(sc, null);
        int priority = readPriority(sc);

        Donor donor = new Donor(name, bloodGroup, input.dateStr, input.timeStr, priority, input.dateTime);
        donors.add(donor);

        System.out.println("Donor added successfully.");
    }

    static void viewSchedule() {
        List<Donor> sorted = getSortedDonors();
        if (sorted.isEmpty()) {
            System.out.println("No donors scheduled.");
            return;
        }

        printSchedule(sorted);

        Donor next = sorted.get(0);
        System.out.println("\nNext scheduled: " + next.name + " on " + next.dateTime.format(DISPLAY)
                + " (" + next.bloodGroup + ", " + (next.priority == 1 ? "Urgent" : "Normal") + ")");
    }

    static void searchMenu(Scanner sc) {
        if (donors.isEmpty()) {
            System.out.println("No donors scheduled.");
            return;
        }

        int choice = 0;
        do {
            System.out.println("\nSearch/Filter");
            System.out.println("1. By Blood Group");
            System.out.println("2. By Date");
            System.out.println("3. By Priority");
            System.out.println("4. Back");
            System.out.print("Enter choice: ");
            if (!sc.hasNextInt()) {
                sc.nextLine();
                System.out.println("Please enter a number (1-4).");
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine();
            switch (choice) {
                case 1:
                    String bloodGroup = readBloodGroup(sc);
                    showFiltered(d -> d.bloodGroup.equals(bloodGroup));
                    break;
                case 2:
                    LocalDate date = readDate(sc);
                    showFiltered(d -> d.dateTime.toLocalDate().equals(date));
                    break;
                case 3:
                    int priority = readPriority(sc);
                    showFiltered(d -> d.priority == priority);
                    break;
                case 4:
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        } while (choice != 4);
    }

    static void editDonor(Scanner sc) {
        Donor donor = selectDonor(sc);
        if (donor == null) {
            return;
        }

        System.out.println("\nEditing donor: " + donor.name);
        if (confirm(sc, "Update name? (y/n): ")) {
            donor.name = readNonEmpty(sc, "New Donor Name: ");
        }

        if (confirm(sc, "Update blood group? (y/n): ")) {
            donor.bloodGroup = readBloodGroup(sc);
        }

        if (confirm(sc, "Update date/time? (y/n): ")) {
            DateTimeInput input = readDateTime(sc, donor);
            donor.date = input.dateStr;
            donor.time = input.timeStr;
            donor.dateTime = input.dateTime;
        }

        if (confirm(sc, "Update priority? (y/n): ")) {
            donor.priority = readPriority(sc);
        }

        System.out.println("Donor updated successfully.");
    }

    static void removeDonor(Scanner sc) {
        Donor donor = selectDonor(sc);
        if (donor == null) {
            return;
        }
        donors.remove(donor);
        System.out.println("Donor removed.");
    }

    static void saveToFile() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(DATA_FILE))) {
            DateTimeFormatter iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
            for (Donor d : donors) {
                bw.write(d.name + "," + d.bloodGroup + "," + d.dateTime.format(iso) + "," + d.priority
                        + "," + d.registeredAt);
                bw.newLine();
            }
            System.out.println("Data saved to " + DATA_FILE);
        } catch (IOException e) {
            System.out.println("File error.");
        }
    }

    static void loadFromFile() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            return;
        }
        int loaded = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 4) {
                    continue;
                }
                String name = parts[0].trim();
                String bloodGroup = parts[1].trim().toUpperCase();
                if (!BLOOD_GROUPS.contains(bloodGroup)) {
                    continue;
                }
                LocalDateTime dateTime = LocalDateTime.parse(parts[2].trim());
                int priority = Integer.parseInt(parts[3].trim());
                String registeredAt = parts.length >= 5 ? parts[4].trim()
                        : LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
                String dateStr = dateTime.format(DATE_OUT_FMT);
                String timeStr = dateTime.format(TIME_24);
                donors.add(new Donor(name, bloodGroup, dateStr, timeStr, priority, dateTime, registeredAt));
                loaded++;
            }
        } catch (IOException | DateTimeParseException | NumberFormatException e) {
            System.out.println("Warning: could not fully load " + DATA_FILE + ".");
            return;
        }
        if (loaded > 0) {
            System.out.println("Loaded " + loaded + " donor(s) from " + DATA_FILE + ".");
        }
    }

    static String readNonEmpty(Scanner sc, String prompt) {
        System.out.print(prompt);
        String value = sc.nextLine().trim();
        while (value.isEmpty()) {
            System.out.print("Value cannot be empty. " + prompt);
            value = sc.nextLine().trim();
        }
        return value;
    }

    static String readBloodGroup(Scanner sc) {
        while (true) {
            System.out.print("Blood Group (A+, A-, B+, B-, AB+, AB-, O+, O-): ");
            String bloodGroup = sc.nextLine().trim().toUpperCase();
            if (BLOOD_GROUPS.contains(bloodGroup)) {
                return bloodGroup;
            }
            System.out.println("Invalid blood group. Try again.");
        }
    }

    static LocalDate readDate(Scanner sc) {
        while (true) {
            System.out.print("Donation Date (DD/MM/YYYY): ");
            String dateStr = sc.nextLine().trim();
            try {
                return LocalDate.parse(dateStr, DATE_FMT);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Example: 05/09/2025");
            }
        }
    }

    static LocalTime readTime(Scanner sc) {
        while (true) {
            System.out.print("Time Slot (e.g. 10:00 or 10:00 AM): ");
            String timeStr = sc.nextLine().trim().toUpperCase();
            try {
                return LocalTime.parse(timeStr, TIME_24);
            } catch (DateTimeParseException e1) {
                try {
                    return LocalTime.parse(timeStr, TIME_12);
                } catch (DateTimeParseException e2) {
                    System.out.println("Invalid time format. Use 14:30 or 2:30 PM.");
                }
            }
        }
    }

    static DateTimeInput readDateTime(Scanner sc, Donor ignore) {
        while (true) {
            LocalDate datePart = readDate(sc);
            LocalTime timePart = readTime(sc);
            LocalDateTime dateTime = LocalDateTime.of(datePart, timePart);
            if (hasConflict(dateTime, ignore)) {
                System.out.println("That time slot is already booked. Choose another date/time.");
                continue;
            }
            DateTimeInput input = new DateTimeInput();
            input.dateStr = datePart.format(DATE_OUT_FMT);
            input.timeStr = timePart.format(TIME_24);
            input.dateTime = dateTime;
            return input;
        }
    }

    static int readPriority(Scanner sc) {
        while (true) {
            System.out.print("Priority (1 = Urgent, 2 = Normal): ");
            String pInput = sc.nextLine().trim();
            if (pInput.equals("1") || pInput.equals("2")) {
                return Integer.parseInt(pInput);
            }
            System.out.println("Enter 1 or 2.");
        }
    }

    static boolean confirm(Scanner sc, String prompt) {
        System.out.print(prompt);
        String answer = sc.nextLine().trim().toLowerCase();
        return answer.equals("y") || answer.equals("yes");
    }

    static boolean hasConflict(LocalDateTime dateTime, Donor ignore) {
        for (Donor d : donors) {
            if (d != ignore && d.dateTime.equals(dateTime)) {
                return true;
            }
        }
        return false;
    }

    static List<Donor> getSortedDonors() {
        List<Donor> sorted = new ArrayList<>(donors);
        sorted.sort((d1, d2) -> {
            int p = Integer.compare(d1.priority, d2.priority);
            if (p != 0) return p;
            return d1.dateTime.compareTo(d2.dateTime);
        });
        return sorted;
    }

    static void printSchedule(List<Donor> sorted) {
        System.out.println("\nDonation Schedule (Total: " + sorted.size() + ")");
        System.out.println("No  | Name                | Blood | Date & Time       | Priority | Registered");
        System.out.println("----+---------------------+-------+-------------------+----------+----------------");
        int idx = 1;
        for (Donor d : sorted) {
            String pri = (d.priority == 1) ? "Urgent" : "Normal";
            System.out.printf("%-3d | %-19s | %-5s | %-17s | %-8s | %-16s%n",
                    idx++, d.name, d.bloodGroup, d.dateTime.format(DISPLAY), pri, d.registeredAt);
        }
    }

    static void showFiltered(Filter filter) {
        List<Donor> filtered = new ArrayList<>();
        for (Donor d : donors) {
            if (filter.matches(d)) {
                filtered.add(d);
            }
        }
        if (filtered.isEmpty()) {
            System.out.println("No matching donors.");
            return;
        }
        List<Donor> sorted = new ArrayList<>(filtered);
        sorted.sort((d1, d2) -> {
            int p = Integer.compare(d1.priority, d2.priority);
            if (p != 0) return p;
            return d1.dateTime.compareTo(d2.dateTime);
        });
        printSchedule(sorted);
    }

    interface Filter {
        boolean matches(Donor donor);
    }

    static Donor selectDonor(Scanner sc) {
        List<Donor> sorted = getSortedDonors();
        if (sorted.isEmpty()) {
            System.out.println("No donors scheduled.");
            return null;
        }
        printSchedule(sorted);
        while (true) {
            System.out.print("Select donor number (or 0 to cancel): ");
            if (!sc.hasNextInt()) {
                sc.nextLine();
                System.out.println("Please enter a number.");
                continue;
            }
            int selection = sc.nextInt();
            sc.nextLine();
            if (selection == 0) {
                return null;
            }
            if (selection >= 1 && selection <= sorted.size()) {
                return sorted.get(selection - 1);
            }
            System.out.println("Invalid selection.");
        }
    }
}
