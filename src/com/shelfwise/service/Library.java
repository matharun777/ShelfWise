package com.shelfwise.service;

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
import com.shelfwise.model.Member;
import com.shelfwise.model.Reservable;
import com.shelfwise.model.StudentMember;
import com.shelfwise.repo.Csv;
import com.shelfwise.repo.InMemoryRepository;
import com.shelfwise.repo.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * All library rules live here. The console UI only calls these methods.
 */
public class Library {

    /** A returned copy kept aside for the first person in the reservation queue. */
    public record Hold(String itemId, String memberId, LocalDate until) { }

    private final Repository<LibraryItem, String> items = new InMemoryRepository<>();
    private final Repository<Member, String> members = new InMemoryRepository<>();
    private final Repository<Loan, Integer> loans = new InMemoryRepository<>();
    private final Map<String, Deque<String>> reservations = new HashMap<>();   // itemId -> queue of memberIds
    private final List<Hold> holds = new ArrayList<>();
    private final Clock clock;                       // injectable so tests can "travel in time"
    private FinePolicy finePolicy = FinePolicy.standard();
    private int nextLoanId = 1;

    public Library() {
        this(Clock.systemDefaultZone());
    }

    public Library(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public void setFinePolicy(FinePolicy policy) {
        this.finePolicy = policy;
    }

    // ------------------------------------------------------------------ catalogue
    public void addItem(LibraryItem item) throws LibraryException {
        if (items.exists(item.getId())) throw new LibraryException("Item id already used: " + item.getId());
        items.save(item);
    }

    public LibraryItem getItem(String id) throws NotFoundException {
        return items.findById(id.trim().toUpperCase()).orElseThrow(() -> new NotFoundException("Item", id));
    }

    public List<LibraryItem> allItemsSorted() {
        return items.findAll().stream().sorted().collect(Collectors.toList());   // natural order (Comparable)
    }

    /** Search title, author/details and id - case insensitive. */
    public List<LibraryItem> search(String keyword) {
        String k = keyword.toLowerCase();
        return items.where(i -> i.getTitle().toLowerCase().contains(k)
                        || i.getDetails().toLowerCase().contains(k)
                        || i.getId().toLowerCase().contains(k)
                        || (i instanceof Book b && b.getSubject().toLowerCase().contains(k)))
                .stream().sorted().collect(Collectors.toList());
    }

    /** Generic method with a bounded type:  itemsOfType(Book.class) returns List<Book>. */
    public <T extends LibraryItem> List<T> itemsOfType(Class<T> type) {
        return items.findAll().stream().filter(type::isInstance).map(type::cast).sorted()
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ members
    public void addMember(Member m) throws LibraryException {
        if (members.exists(m.getId())) throw new LibraryException("Member id already used: " + m.getId());
        members.save(m);
    }

    public Member getMember(String id) throws NotFoundException {
        return members.findById(id.trim().toUpperCase()).orElseThrow(() -> new NotFoundException("Member", id));
    }

    public List<Member> allMembers() {
        return members.findAll().stream().sorted(Comparator.comparing(Member::getName)).collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ loans
    public List<Loan> openLoansOf(String memberId) {
        return loans.where(l -> l.isOpen() && l.getMemberId().equals(memberId));
    }

    private int activeHoldCount(String itemId) {
        holds.removeIf(h -> h.until().isBefore(today()));   // expired holds go back to the shelf
        return (int) holds.stream().filter(h -> h.itemId().equals(itemId)).count();
    }

    private Optional<Hold> holdFor(String itemId, String memberId) {
        activeHoldCount(itemId);
        return holds.stream().filter(h -> h.itemId().equals(itemId) && h.memberId().equals(memberId)).findFirst();
    }

    /** Issue an item. Checks: limits, overdue items, copies free (not held for someone else). */
    public Loan issue(String itemId, String memberId) throws LibraryException {
        LibraryItem item = getItem(itemId);
        Member member = getMember(memberId);

        List<Loan> open = openLoansOf(member.getId());
        long overdue = open.stream().filter(l -> l.daysOverdue(today()) > 0).count();
        if (overdue > 0) throw new UnpaidFinesException(member.getName(), overdue);
        if (open.size() >= member.maxLoans()) throw new LimitExceededException(member.getName(), member.maxLoans());
        if (open.stream().anyMatch(l -> l.getItemId().equals(item.getId())))
            throw new LibraryException(member.getName() + " already has a copy of " + item.getTitle());

        Optional<Hold> myHold = holdFor(item.getId(), member.getId());
        int freeForOthers = item.getAvailableCopies() - activeHoldCount(item.getId());
        if (myHold.isEmpty() && freeForOthers <= 0) {
            boolean reservable = item instanceof Reservable;
            throw new ItemUnavailableException("No copies of \"" + item.getTitle() + "\" are free right now"
                    + (reservable ? " - you can reserve it." : "."), reservable);
        }
        myHold.ifPresent(holds::remove);

        item.checkOut();
        LocalDate now = today();
        Loan loan = new Loan(nextLoanId++, item.getId(), member.getId(), now, now.plusDays(item.getLoanDays()));
        loans.save(loan);
        return loan;
    }

    /** Return an item. Returns the fine. If someone reserved it, the copy is held for them. */
    public double returnItem(int loanId) throws LibraryException {
        Loan loan = loans.findById(loanId).orElseThrow(() -> new NotFoundException("Loan", loanId));
        if (!loan.isOpen()) throw new LibraryException("Loan #" + loanId + " was already returned");
        Member member = getMember(loan.getMemberId());
        LibraryItem item = getItem(loan.getItemId());

        double fine = finePolicy.fineFor(loan, member, today());
        loan.close(today(), fine);
        item.checkIn();

        Deque<String> queue = reservations.get(item.getId());
        if (queue != null && !queue.isEmpty() && item instanceof Reservable r) {
            String next = queue.pollFirst();
            holds.add(new Hold(item.getId(), next, today().plusDays(r.holdDays())));
        }
        return fine;
    }

    /** Join the waiting queue for an item that has no free copies. Returns the position in the queue. */
    public int reserve(String itemId, String memberId) throws LibraryException {
        LibraryItem item = getItem(itemId);
        Member member = getMember(memberId);
        if (!(item instanceof Reservable)) throw new LibraryException(item.getType() + "s can't be reserved");
        if (item.getAvailableCopies() - activeHoldCount(item.getId()) > 0)
            throw new LibraryException("A copy is available - just borrow it");
        Deque<String> queue = reservations.computeIfAbsent(item.getId(), k -> new ArrayDeque<>());
        if (queue.contains(member.getId())) throw new LibraryException("Already in the queue for this item");
        queue.addLast(member.getId());
        return queue.size();
    }

    public List<String> reservationQueue(String itemId) {
        return new ArrayList<>(reservations.getOrDefault(itemId.toUpperCase(), new ArrayDeque<>()));
    }

    public List<Hold> holds() {
        activeHoldCount("");
        return List.copyOf(holds);
    }

    public Optional<Loan> findOpenLoan(String itemId, String memberId) {
        return loans.findAll().stream().filter(l -> l.isOpen() && l.getItemId().equalsIgnoreCase(itemId)
                && l.getMemberId().equalsIgnoreCase(memberId)).findFirst();
    }

    // ------------------------------------------------------------------ reports (streams + collectors)
    public List<Loan> overdueLoans() {
        return loans.where(l -> l.isOpen() && l.daysOverdue(today()) > 0).stream()
                .sorted(Comparator.comparingLong((Loan l) -> l.daysOverdue(today())).reversed())
                .collect(Collectors.toList());
    }

    /** item -> times borrowed, most popular first. */
    public LinkedHashMap<LibraryItem, Long> mostBorrowed(int limit) {
        Map<String, Long> counts = loans.findAll().stream()
                .collect(Collectors.groupingBy(Loan::getItemId, Collectors.counting()));
        LinkedHashMap<LibraryItem, Long> result = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .forEach(e -> items.findById(e.getKey()).ifPresent(i -> result.put(i, e.getValue())));
        return result;
    }

    public Map<String, Long> countByType() {
        return items.findAll().stream().collect(Collectors.groupingBy(LibraryItem::getType, TreeMap::new,
                Collectors.summingLong(LibraryItem::getTotalCopies)));
    }

    public double totalFinesCollected() {
        return loans.findAll().stream().mapToDouble(Loan::getFinePaid).sum();
    }

    public List<Loan> historyOf(String memberId) {
        return loans.where(l -> l.getMemberId().equalsIgnoreCase(memberId)).stream()
                .sorted(Comparator.comparing(Loan::getIssued).reversed()).collect(Collectors.toList());
    }

    public int itemCount() { return items.count(); }
    public int memberCount() { return members.count(); }
    public int openLoanCount() { return loans.where(Loan::isOpen).size(); }

    // ------------------------------------------------------------------ files
    public void saveTo(Path dir) throws IOException {
        List<String> rows = new ArrayList<>();
        for (LibraryItem i : items.findAll()) {
            String extra1 = "", extra2 = "", extra3 = "";
            if (i instanceof Book b) { extra1 = b.getAuthor(); extra2 = b.getIsbn(); extra3 = b.getSubject(); }
            else if (i instanceof Magazine m) extra1 = String.valueOf(m.getIssueNumber());
            else if (i instanceof DVD d) extra1 = String.valueOf(d.getMinutes());
            rows.add(Csv.join(i.getType(), i.getId(), i.getTitle(), String.valueOf(i.getYear()),
                    String.valueOf(i.getTotalCopies()), String.valueOf(i.getAvailableCopies()), extra1, extra2, extra3));
        }
        Csv.write(dir.resolve("items.csv"), "type,id,title,year,copies,available,extra1,extra2,extra3", rows);

        rows.clear();
        for (Member m : members.findAll()) {
            String extra = m instanceof StudentMember s ? String.valueOf(s.getYear())
                    : ((FacultyMember) m).getDepartment();
            rows.add(Csv.join(m.getType(), m.getId(), m.getName(), m.getEmail(), extra));
        }
        Csv.write(dir.resolve("members.csv"), "type,id,name,email,extra", rows);

        rows.clear();
        for (Loan l : loans.findAll()) {
            rows.add(Csv.join(String.valueOf(l.getId()), l.getItemId(), l.getMemberId(), l.getIssued().toString(),
                    l.getDue().toString(), l.getReturned() == null ? "" : l.getReturned().toString(),
                    String.valueOf(l.getFinePaid())));
        }
        Csv.write(dir.resolve("loans.csv"), "id,item,member,issued,due,returned,fine", rows);

        rows.clear();
        reservations.forEach((item, q) -> rows.add(Csv.join(item, String.join(";", q))));
        Csv.write(dir.resolve("reservations.csv"), "item,queue", rows);

        rows.clear();
        for (Hold h : holds) rows.add(Csv.join(h.itemId(), h.memberId(), h.until().toString()));
        Csv.write(dir.resolve("holds.csv"), "item,member,until", rows);
    }

    /** Loads a library saved with saveTo. Bad rows are skipped and counted. */
    public int loadFrom(Path dir) throws IOException {
        int skipped = 0;
        for (List<String> r : Csv.read(dir.resolve("items.csv"))) {
            try {
                LibraryItem item = switch (r.get(0)) {
                    case "Book" -> new Book(r.get(1), r.get(2), r.get(6), r.get(7), r.get(8),
                            Integer.parseInt(r.get(3)), Integer.parseInt(r.get(4)));
                    case "Magazine" -> new Magazine(r.get(1), r.get(2), Integer.parseInt(r.get(6)),
                            Integer.parseInt(r.get(3)), Integer.parseInt(r.get(4)));
                    case "DVD" -> new DVD(r.get(1), r.get(2), Integer.parseInt(r.get(6)),
                            Integer.parseInt(r.get(3)), Integer.parseInt(r.get(4)));
                    default -> throw new IllegalArgumentException("Unknown type " + r.get(0));
                };
                item.restoreAvailable(Integer.parseInt(r.get(5)));
                items.save(item);
            } catch (RuntimeException e) {
                skipped++;
            }
        }
        for (List<String> r : Csv.read(dir.resolve("members.csv"))) {
            try {
                members.save(r.get(0).equals("Student")
                        ? new StudentMember(r.get(1), r.get(2), r.get(3), Integer.parseInt(r.get(4)))
                        : new FacultyMember(r.get(1), r.get(2), r.get(3), r.get(4)));
            } catch (RuntimeException e) {
                skipped++;
            }
        }
        for (List<String> r : Csv.read(dir.resolve("loans.csv"))) {
            try {
                Loan l = new Loan(Integer.parseInt(r.get(0)), r.get(1), r.get(2), LocalDate.parse(r.get(3)),
                        LocalDate.parse(r.get(4)));
                if (!r.get(5).isEmpty()) l.close(LocalDate.parse(r.get(5)), Double.parseDouble(r.get(6)));
                loans.save(l);
                nextLoanId = Math.max(nextLoanId, l.getId() + 1);
            } catch (RuntimeException e) {
                skipped++;
            }
        }
        for (List<String> r : Csv.read(dir.resolve("reservations.csv"))) {
            if (r.size() > 1 && !r.get(1).isEmpty())
                reservations.put(r.get(0), new ArrayDeque<>(List.of(r.get(1).split(";"))));
        }
        for (List<String> r : Csv.read(dir.resolve("holds.csv"))) {
            try {
                holds.add(new Hold(r.get(0), r.get(1), LocalDate.parse(r.get(2))));
            } catch (RuntimeException e) {
                skipped++;
            }
        }
        return skipped;
    }
}
