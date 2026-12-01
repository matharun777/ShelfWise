package com.shelfwise;

import com.shelfwise.exception.ItemUnavailableException;
import com.shelfwise.exception.LibraryException;
import com.shelfwise.exception.LimitExceededException;
import com.shelfwise.exception.NotFoundException;
import com.shelfwise.exception.UnpaidFinesException;
import com.shelfwise.model.Book;
import com.shelfwise.model.DVD;
import com.shelfwise.model.FacultyMember;
import com.shelfwise.model.LibraryItem;
import com.shelfwise.model.Loan;
import com.shelfwise.model.Magazine;
import com.shelfwise.model.StudentMember;
import com.shelfwise.repo.Csv;
import com.shelfwise.service.Library;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Small self-made test runner (no JUnit needed):
 *   javac -d out src/.../*.java test/.../*.java  &&  java -cp out com.shelfwise.LibraryTest
 */
public class LibraryTest {

    private static int passed = 0, failed = 0;

    /** A clock we can move forward to test due dates and fines. */
    static class TestClock extends Clock {
        private Instant now = LocalDate.of(2026, 7, 1).atStartOfDay().toInstant(ZoneOffset.UTC);
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
        void plusDays(long d) { now = now.plusSeconds(d * 86400); }
    }

    interface ThrowingRunnable { void run() throws Exception; }

    static void check(boolean condition, String what) {
        if (condition) passed++;
        else { failed++; System.out.println("  FAIL: " + what); }
    }

    static <E extends Exception> void expect(Class<E> type, ThrowingRunnable code, String what) {
        try {
            code.run();
            failed++;
            System.out.println("  FAIL (no exception): " + what);
        } catch (Exception e) {
            check(type.isInstance(e), what + " -> got " + e.getClass().getSimpleName());
        }
    }

    static Library newLibrary(TestClock clock) throws LibraryException {
        Library lib = new Library(clock);
        lib.addItem(new Book("B1", "Clean Code", "Robert Martin", "111", "Software", 2008, 1));
        lib.addItem(new Book("B2", "Introduction to Algorithms", "Cormen", "222", "Algorithms", 2022, 2));
        lib.addItem(new Magazine("M1", "IEEE Spectrum", 10, 2026, 1));
        lib.addItem(new DVD("D1", "The Imitation Game", 114, 2014, 1));
        lib.addMember(new StudentMember("S1", "Ananya", "ananya@x.edu", 2));
        lib.addMember(new StudentMember("S2", "Rahul", "rahul@x.edu", 2));
        lib.addMember(new StudentMember("S3", "Keerthana", "keer@x.edu", 3));
        lib.addMember(new FacultyMember("F1", "Dr. Rao", "rao@x.edu", "CSE"));
        return lib;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("model / validation");
        expect(IllegalArgumentException.class, () -> new Book("", "T", "A", "", "", 2000, 1), "empty id rejected");
        expect(IllegalArgumentException.class, () -> new Book("X", "T", "A", "", "", 2000, 0), "0 copies rejected");
        expect(IllegalArgumentException.class, () -> new StudentMember("S9", "A", "not-an-email", 1), "bad email rejected");
        expect(IllegalArgumentException.class, () -> new StudentMember("S9", "A", "a@b.com", 7), "year 7 rejected");
        LibraryItem b = new Book("b9", "T", "A", "", "", 2000, 1);
        check(b.getId().equals("B9"), "ids are upper-cased");
        b.checkOut();
        expect(IllegalStateException.class, b::checkOut, "can't check out more copies than exist");
        b.checkIn();
        expect(IllegalStateException.class, b::checkIn, "can't return more than total");
        check(new Book("A", "x", "", "", "", 1, 1).getLoanDays() == 14 && new DVD("D", "x", 9, 1, 1).getLoanDays() == 7
                && new Magazine("M", "x", 1, 1, 1).getLoanDays() == 3, "polymorphic loan periods");

        System.out.println("issue / return / fines");
        TestClock clock = new TestClock();
        Library lib = newLibrary(clock);
        Loan l1 = lib.issue("b1", "s1");                                    // ids are case-insensitive
        check(l1.getDue().equals(LocalDate.of(2026, 7, 15)), "book due in 14 days");
        check(lib.getItem("B1").getAvailableCopies() == 0, "copy count goes down");
        expect(ItemUnavailableException.class, () -> lib.issue("B1", "S2"), "no free copy");
        lib.issue("B2", "S1");
        check(lib.openLoansOf("S1").size() == 2, "S1 now has two loans");
        expect(LibraryException.class, () -> lib.issue("B2", "S1"), "can't borrow the same title twice");
        lib.issue("D1", "S1");
        expect(LimitExceededException.class, () -> lib.issue("M1", "S1"), "student limit is 3");
        expect(NotFoundException.class, () -> lib.issue("NOPE", "S1"), "unknown item");

        clock.plusDays(20);                                                 // 6 days late for the book
        expect(UnpaidFinesException.class, () -> lib.issue("M1", "S1"), "overdue items block new loans");
        check(lib.overdueLoans().size() == 3, "3 overdue loans (book, book, dvd)");
        double fine = lib.returnItem(l1.getId());
        check(fine == 12.0, "student fine Rs.2/day x 6 days = 12, got " + fine);
        expect(LibraryException.class, () -> lib.returnItem(l1.getId()), "can't return twice");
        clock.plusDays(200);
        Loan dvdLoan = lib.findOpenLoan("D1", "S1").orElseThrow();
        check(lib.returnItem(dvdLoan.getId()) == 200.0, "fine capped at Rs.200");

        lib.setFinePolicy((loan, member, today) -> 0);                    // strategy swapped with a lambda
        Loan b2 = lib.findOpenLoan("B2", "S1").orElseThrow();
        check(lib.returnItem(b2.getId()) == 0.0, "custom fine policy used");

        System.out.println("reservations + holds");
        TestClock c2 = new TestClock();
        Library lib2 = newLibrary(c2);
        Loan out = lib2.issue("B1", "S1");
        expect(LibraryException.class, () -> lib2.reserve("M1", "S2"), "magazines can't be reserved");
        expect(LibraryException.class, () -> lib2.reserve("B2", "S2"), "can't reserve a free item");
        check(lib2.reserve("B1", "S2") == 1, "S2 first in queue");
        check(lib2.reserve("B1", "S3") == 2, "S3 second in queue");
        expect(LibraryException.class, () -> lib2.reserve("B1", "S3"), "no duplicate reservation");
        lib2.returnItem(out.getId());
        check(lib2.holds().size() == 1 && lib2.holds().get(0).memberId().equals("S2"), "copy held for S2");
        expect(ItemUnavailableException.class, () -> lib2.issue("B1", "F1"), "held copy not given to others");
        Loan s2loan = lib2.issue("B1", "S2");
        check(s2loan != null && lib2.holds().isEmpty(), "S2 collects the held copy");
        lib2.returnItem(s2loan.getId());                                    // goes to S3 now
        c2.plusDays(4);                                                     // book hold is 3 days -> expired
        check(lib2.holds().isEmpty(), "expired hold released");
        check(lib2.issue("B1", "F1") != null, "after expiry anyone can borrow");

        System.out.println("search, generics, reports");
        check(lib.search("cormen").size() == 1, "search by author");
        check(lib.search("ALGO").size() == 1, "search by subject, case-insensitive");
        List<Book> books = lib.itemsOfType(Book.class);
        check(books.size() == 2 && books.get(0).getTitle().equals("Clean Code"), "itemsOfType returns sorted List<Book>");
        check(lib.mostBorrowed(1).values().iterator().next() >= 1, "most borrowed report");
        check(lib.countByType().get("Book") == 3L, "copies by type");
        check(lib.totalFinesCollected() == 212.0, "fines total");

        System.out.println("CSV + save/load");
        check(Csv.split(Csv.join("a,b", "say \"hi\"", "")).equals(List.of("a,b", "say \"hi\"", "")), "CSV escape round trip");
        Path dir = Files.createTempDirectory("shelfwise");
        lib2.saveTo(dir);
        Library copy = new Library(c2);
        check(copy.loadFrom(dir) == 0, "no bad rows");
        check(copy.itemCount() == 4 && copy.memberCount() == 4, "items and members restored");
        check(copy.getItem("B1").getAvailableCopies() == 0, "available copies restored");
        check(copy.historyOf("S2").size() == 1, "loan history restored");
        Loan next = copy.issue("B2", "S3");
        check(next.getId() == 4, "loan ids continue after the saved ones, got " + next.getId());
        Files.writeString(dir.resolve("items.csv"), "type,id\nBook,BROKEN\nAlien,X1,T,2000,1,1,,,\n");
        Library broken = new Library(c2);
        check(broken.loadFrom(dir) == 2, "bad rows are skipped, not crashing");

        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        System.exit(failed == 0 ? 0 : 1);
    }
}
