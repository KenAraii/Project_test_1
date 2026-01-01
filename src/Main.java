import java.util.*;
import java.io.*;
import java.time.*;
import java.time.format.*;

class Donor {
    String name;
    String bloodGroup;
    String date;     // original date string DD/MM/YYYY
    String time;     // original time string (user input)
    int priority;    // 1 = urgent, 2 = normal
    LocalDateTime dateTime; // normalized date+time for sorting
    String registeredAt;    // readable registration timestamp

    Donor(String name, String bloodGroup, String date, String time, int priority, LocalDateTime dateTime) {
        this.name = name;
        this.bloodGroup = bloodGroup;
        this.date = date;
        this.time = time;
        this.priority = priority;
        this.dateTime = dateTime;
        this.registeredAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}

public class Main {

    static ArrayList<Donor> donors = new ArrayList<>();
    // allowed blood groups
    static final Set<String> BLOOD_GROUPS = new HashSet<>(Arrays.asList(
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    ));

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int choice = 0;
        do {
            System.out.println("\nBlood Donation Scheduling System");
            System.out.println("1. Add Donor");
            System.out.println("2. View Schedule");
            System.out.println("3. Save to File");
            System.out.println("4. Exit");
            System.out.print("\nEnter choice: ");
            if (!sc.hasNextInt()) {
                sc.nextLine();
                System.out.println("Please enter a number (1-4).");
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine();
            switch (choice) {
                case 1: addDonor(sc); break;
                case 2: viewSchedule(); break;
                case 3: saveToFile(); break;
                case 4: System.out.println("Exiting system..."); break;
                default: System.out.println("Invalid choice!");
            }
        } while (choice != 4);
        sc.close();
    }

    static void addDonor(Scanner sc) {
        System.out.print("\nDonor Name: ");
        String name = sc.nextLine().trim();
        while (name.isEmpty()) {
            System.out.print("Name cannot be empty. Donor Name: ");
            name = sc.nextLine().trim();
        }

        // blood group validation
        String bloodGroup;
        while (true) {
            System.out.print("Blood Group (A+, A-, B+, B-, AB+, AB-, O+, O-): ");
            bloodGroup = sc.nextLine().trim().toUpperCase();
            if (BLOOD_GROUPS.contains(bloodGroup)) break;
            System.out.println("Invalid blood group. Try again.");
        }

        // date input validation DD/MM/YYYY
        String dateStr;
        LocalDate datePart = null;
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("d/M/yyyy");
        while (true) {
            System.out.print("Donation Date (DD/MM/YYYY): ");
            dateStr = sc.nextLine().trim();
            try {
                datePart = LocalDate.parse(dateStr, dateFmt);
                break;
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Example: 05/09/2025");
            }
        }

        // time input validation: accept "HH:mm" (24h) or "h:mm a" (12h with AM/PM)
        String timeStr;
        LocalTime timePart = null;
        DateTimeFormatter t24 = DateTimeFormatter.ofPattern("H:mm");
        DateTimeFormatter t12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
        while (true) {
            System.out.print("Time Slot (e.g. 10:00 or 10:00 AM): ");
            timeStr = sc.nextLine().trim().toUpperCase();
            try {
                // try 24-hour first
                timePart = LocalTime.parse(timeStr, t24);
                break;
            } catch (DateTimeParseException e1) {
                try {
                    // try 12-hour with AM/PM
                    timePart = LocalTime.parse(timeStr, t12);
                    break;
                } catch (DateTimeParseException e2) {
                    System.out.println("Invalid time format. Use 14:30 or 2:30 PM.");
                }
            }
        }

        // combine date and time
        LocalDateTime dateTime = LocalDateTime.of(datePart, timePart);

        // priority input (1 or 2)
        int priority = 2;
        while (true) {
            System.out.print("Priority (1 = Urgent, 2 = Normal): ");
            String pInput = sc.nextLine().trim();
            if (pInput.equals("1") || pInput.equals("2")) {
                priority = Integer.parseInt(pInput);
                break;
            } else {
                System.out.println("Enter 1 or 2.");
            }
        }

        Donor donor = new Donor(name, bloodGroup, dateStr, timeStr, priority, dateTime);
        donors.add(donor);

        System.out.println("Donor added successfully.");
    }

    static void viewSchedule() {
        if (donors.isEmpty()) { System.out.println("No donors scheduled."); return; }

        // sort: priority then date/time
        donors.sort((d1, d2) -> {
            int p = Integer.compare(d1.priority, d2.priority);
            if (p != 0) return p;
            return d1.dateTime.compareTo(d2.dateTime);
        });

        DateTimeFormatter outFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        System.out.println("\nDonation Schedule (Total: " + donors.size() + ")");
        System.out.println("No  | Name                | Blood | Date & Time       | Priority | Registered");
        System.out.println("----+---------------------+-------+-------------------+----------+----------------");
        int idx = 1;
        for (Donor d : donors) {
            String pri = (d.priority == 1) ? "Urgent" : "Normal";
            System.out.printf("%-3d | %-19s | %-5s | %-17s | %-8s | %-16s%n",
                    idx++, d.name, d.bloodGroup, d.dateTime.format(outFmt), pri, d.registeredAt);
        }

        // show next scheduled donor (first in sorted list)
        Donor next = donors.get(0);
        System.out.println("\nNext scheduled: " + next.name + " on " + next.dateTime.format(outFmt)
                + " (" + next.bloodGroup + ", " + (next.priority==1 ? "Urgent" : "Normal") + ")");
    }

    static void saveToFile() {
        try (FileWriter fw = new FileWriter("donors.txt")) {
            DateTimeFormatter iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
            for (Donor d : donors) {
                fw.write(d.name + "," + d.bloodGroup + "," + d.dateTime.format(iso) + "," + d.priority + "\n");
            }
            System.out.println("Data saved to donors.txt");
        } catch (IOException e) {
            System.out.println("File error.");
        }
    }
}
