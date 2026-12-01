package com.shelfwise.ui;

import com.shelfwise.exception.ItemUnavailableException;
import com.shelfwise.exception.LibraryException;
import com.shelfwise.model.Book;
import com.shelfwise.model.DVD;
import com.shelfwise.model.FacultyMember;
import com.shelfwise.model.LibraryItem;
import com.shelfwise.model.Loan;
import com.shelfwise.model.Magazine;
import com.shelfwise.model.Member;
import com.shelfwise.model.StudentMember;
import com.shelfwise.service.Library;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/** Menu-driven console front end. All rules are in Library - this class only reads input and prints. */
public class ConsoleApp {

    private static final Path DATA_DIR = Path.of("data");
    private static final String HEADER = String.format("%-8s %-9s %-34s %-28s %4s  %s",
            "ID", "Type", "Title", "Author / Details", "Year", "Free/Total");

    private final Library library;
    private final Scanner in;

    public ConsoleApp(Library library, Scanner in) {
        this.library = library;
        this.in = in;
    }

    public static void main(String[] args) {
        Library library = new Library();
        try {
            if (Files.exists(DATA_DIR.resolve("items.csv"))) {
                int skipped = library.loadFrom(DATA_DIR);
                System.out.printf("Loaded %d items and %d members from %s%s%n", library.itemCount(),
                        library.memberCount(), DATA_DIR, skipped > 0 ? " (" + skipped + " bad rows skipped)" : "");
            } else {
                SampleData.load(library);
                System.out.println("First run: loaded sample books and members.");
            }
        } catch (IOException | LibraryException e) {
            System.out.println("Could not load data: " + e.getMessage());
        }
        new ConsoleApp(library, new Scanner(System.in)).run();
    }

    public void run() {
        while (true) {
            System.out.println("""

                    =============== ShelfWise Library ===============
                     1. List catalogue          8. Return item
                     2. Search                  9. Reserve item
                     3. Add item               10. Member history
                     4. List members           11. Overdue report
                     5. Add member             12. Most borrowed
                     6. Issue item             13. Statistics
                     7. Loans of a member       0. Save and exit""");
            String choice = ask("Choice: ");
            try {
                switch (choice) {
                    case "1" -> listCatalogue();
                    case "2" -> search();
                    case "3" -> addItem();
                    case "4" -> listMembers();
                    case "5" -> addMember();
                    case "6" -> issue();
                    case "7" -> loansOf();
                    case "8" -> returnItem();
                    case "9" -> reserve();
                    case "10" -> history();
                    case "11" -> overdue();
                    case "12" -> mostBorrowed();
                    case "13" -> statistics();
                    case "0" -> {
                        library.saveTo(DATA_DIR);
                        System.out.println("Saved to " + DATA_DIR + "/. Bye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (LibraryException e) {                     // business rule broken
                System.out.println("X " + e.getMessage());
            } catch (IllegalArgumentException e) {             // bad input values
                System.out.println("X Invalid input: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("X Could not save: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ input helpers
    private String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "0";     // end of input -> exit cleanly
    }

    private int askInt(String prompt) {
        String s = ask(prompt);
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + s + "' is not a number");
        }
    }

    private void printItems(List<? extends LibraryItem> list) {     // wildcard: works for List<Book> too
        if (list.isEmpty()) {
            System.out.println("Nothing found.");
            return;
        }
        System.out.println(HEADER);
        list.forEach(i -> System.out.println(i.describe()));
    }

    // ------------------------------------------------------------------ actions
    private void listCatalogue() {
        String t = ask("Show 1) All  2) Books  3) Magazines  4) DVDs : ");
        switch (t) {
            case "2" -> printItems(library.itemsOfType(Book.class));
            case "3" -> printItems(library.itemsOfType(Magazine.class));
            case "4" -> printItems(library.itemsOfType(DVD.class));
            default -> printItems(library.allItemsSorted());
        }
    }

    private void search() {
        printItems(library.search(ask("Title / author / subject contains: ")));
    }

    private void addItem() throws LibraryException {
        String type = ask("Type 1) Book  2) Magazine  3) DVD : ");
        String id = ask("Item id (eg. B013): ");
        String title = ask("Title: ");
        int year = askInt("Year: ");
        int copies = askInt("Copies: ");
        LibraryItem item = switch (type) {
            case "1" -> new Book(id, title, ask("Author: "), ask("ISBN: "), ask("Subject: "), year, copies);
            case "2" -> new Magazine(id, title, askInt("Issue number: "), year, copies);
            case "3" -> new DVD(id, title, askInt("Duration (minutes): "), year, copies);
            default -> throw new IllegalArgumentException("choose 1, 2 or 3");
        };
        library.addItem(item);
        System.out.println("Added " + item);
    }

    private void listMembers() {
        System.out.printf("%-18s %-24s %-8s %s%n", "ID", "Name", "Type", "Email");
        for (Member m : library.allMembers()) {
            System.out.println(m + "   (" + library.openLoansOf(m.getId()).size() + "/" + m.maxLoans() + " borrowed)");
        }
    }

    private void addMember() throws LibraryException {
        String type = ask("1) Student  2) Faculty : ");
        String id = ask("ID / roll number: ");
        String name = ask("Name: ");
        String email = ask("Email: ");
        Member m = type.equals("2")
                ? new FacultyMember(id, name, email, ask("Department: "))
                : new StudentMember(id, name, email, askInt("Year (1-4): "));
        library.addMember(m);
        System.out.println("Registered " + m.getName() + " (" + m.getType() + ", up to " + m.maxLoans() + " items)");
    }

    private void issue() throws LibraryException {
        String itemId = ask("Item id: ");
        String memberId = ask("Member id: ");
        try {
            Loan loan = library.issue(itemId, memberId);
            System.out.println("Issued. Loan #" + loan.getId() + ", due on " + loan.getDue());
        } catch (ItemUnavailableException e) {
            System.out.println("X " + e.getMessage());
            if (e.canReserve() && ask("Reserve it? (y/n): ").equalsIgnoreCase("y")) {
                int pos = library.reserve(itemId, memberId);
                System.out.println("Reserved. You are number " + pos + " in the queue.");
            }
        }
    }

    private void loansOf() throws LibraryException {
        Member m = library.getMember(ask("Member id: "));
        List<Loan> open = library.openLoansOf(m.getId());
        System.out.println(m.getName() + " has " + open.size() + " item(s):");
        for (Loan l : open) {
            long late = l.daysOverdue(library.today());
            System.out.println("  " + l + (late > 0 ? "   <-- " + late + " day(s) late" : ""));
        }
    }

    private void returnItem() throws LibraryException {
        String itemId = ask("Item id: ");
        String memberId = ask("Member id: ");
        Loan loan = library.findOpenLoan(itemId, memberId)
                .orElseThrow(() -> new LibraryException("No open loan of " + itemId + " for " + memberId));
        double fine = library.returnItem(loan.getId());
        System.out.println(fine > 0 ? String.format("Returned late. Fine: Rs.%.0f", fine) : "Returned on time. No fine.");
        library.holds().stream().filter(h -> h.itemId().equalsIgnoreCase(itemId))
                .forEach(h -> System.out.println("Copy is now held for " + h.memberId() + " until " + h.until()));
    }

    private void reserve() throws LibraryException {
        int pos = library.reserve(ask("Item id: "), ask("Member id: "));
        System.out.println("Reserved. Position in queue: " + pos);
    }

    private void history() throws LibraryException {
        Member m = library.getMember(ask("Member id: "));
        List<Loan> h = library.historyOf(m.getId());
        System.out.println(m.getName() + " - " + h.size() + " loan(s)");
        h.forEach(l -> System.out.println("  " + l));
    }

    private void overdue() {
        List<Loan> list = library.overdueLoans();
        if (list.isEmpty()) {
            System.out.println("Nothing is overdue.");
            return;
        }
        list.forEach(l -> System.out.println(l + "   " + l.daysOverdue(library.today()) + " day(s) late"));
    }

    private void mostBorrowed() {
        Map<LibraryItem, Long> top = library.mostBorrowed(5);
        if (top.isEmpty()) System.out.println("No loans yet.");
        int rank = 1;
        for (Map.Entry<LibraryItem, Long> e : top.entrySet()) {
            System.out.printf("%d. %-40s %d time(s)%n", rank++, e.getKey().getTitle(), e.getValue());
        }
    }

    private void statistics() {
        System.out.println("Items     : " + library.itemCount() + " titles");
        library.countByType().forEach((type, copies) -> System.out.println("  " + type + ": " + copies + " copies"));
        System.out.println("Members   : " + library.memberCount());
        System.out.println("On loan   : " + library.openLoanCount());
        System.out.println("Overdue   : " + library.overdueLoans().size());
        System.out.printf("Fines     : Rs.%.0f collected%n", library.totalFinesCollected());
    }
}
