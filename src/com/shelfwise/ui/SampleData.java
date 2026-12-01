package com.shelfwise.ui;

import com.shelfwise.exception.LibraryException;
import com.shelfwise.model.Book;
import com.shelfwise.model.DVD;
import com.shelfwise.model.FacultyMember;
import com.shelfwise.model.Magazine;
import com.shelfwise.model.StudentMember;
import com.shelfwise.service.Library;

/** Fills an empty library with CSE books, magazines, DVDs and members for the demo. */
public final class SampleData {

    private SampleData() { }

    public static void load(Library lib) throws LibraryException {
        lib.addItem(new Book("B001", "Introduction to Algorithms", "Cormen, Leiserson, Rivest, Stein", "9780262046305", "Algorithms", 2022, 4));
        lib.addItem(new Book("B002", "The C Programming Language", "Kernighan, Ritchie", "9780131103627", "C", 1988, 3));
        lib.addItem(new Book("B003", "Head First Java", "Kathy Sierra, Bert Bates", "9781491910771", "Java", 2022, 2));
        lib.addItem(new Book("B004", "Database System Concepts", "Silberschatz, Korth, Sudarshan", "9789390727506", "DBMS", 2019, 3));
        lib.addItem(new Book("B005", "Digital Design", "M. Morris Mano", "9780134549897", "Digital Electronics", 2018, 2));
        lib.addItem(new Book("B006", "Discrete Mathematics and Its Applications", "Kenneth Rosen", "9781259676512", "Discrete Maths", 2019, 2));
        lib.addItem(new Book("B007", "Linear Algebra and Its Applications", "Gilbert Strang", "9780030105678", "Linear Algebra", 2006, 2));
        lib.addItem(new Book("B008", "Clean Code", "Robert C. Martin", "9780132350884", "Software Engineering", 2008, 1));
        lib.addItem(new Book("B009", "Operating System Concepts", "Silberschatz, Galvin, Gagne", "9781119800361", "OS", 2021, 3));
        lib.addItem(new Book("B010", "Computer Organization and Design", "Patterson, Hennessy", "9780128201091", "COA", 2020, 2));
        lib.addItem(new Book("B011", "Effective Java", "Joshua Bloch", "9780134685991", "Java", 2018, 1));
        lib.addItem(new Book("B012", "Data Structures Using C", "Reema Thareja", "9780198099307", "Data Structures", 2014, 3));
        lib.addItem(new Magazine("M001", "Communications of the ACM", 11, 2026, 2));
        lib.addItem(new Magazine("M002", "IEEE Spectrum", 10, 2026, 2));
        lib.addItem(new Magazine("M003", "Electronics For You", 9, 2026, 1));
        lib.addItem(new DVD("D001", "MIT 6.006 Lectures (Vol 1)", 540, 2020, 1));
        lib.addItem(new DVD("D002", "The Social Network", 120, 2010, 1));
        lib.addItem(new DVD("D003", "The Imitation Game", 114, 2014, 1));

        lib.addMember(new StudentMember("CB.EN.U4CSE24001", "Ananya Nair", "ananya@cb.students.amrita.edu", 2));
        lib.addMember(new StudentMember("CB.EN.U4CSE24002", "Rahul Menon", "rahul@cb.students.amrita.edu", 2));
        lib.addMember(new StudentMember("CB.EN.U4CSE24003", "Keerthana Iyer", "keerthana@cb.students.amrita.edu", 2));
        lib.addMember(new StudentMember("CB.EN.U4AIE23010", "Vishnu Kumar", "vishnu@cb.students.amrita.edu", 3));
        lib.addMember(new StudentMember("CB.EN.U4ECE25004", "Divya Pillai", "divya@cb.students.amrita.edu", 1));
        lib.addMember(new FacultyMember("FAC101", "Dr. Lakshmi Rao", "lakshmi.r@cb.amrita.edu", "CSE"));
        lib.addMember(new FacultyMember("FAC102", "Dr. Suresh Krishnan", "suresh.k@cb.amrita.edu", "ECE"));
    }
}
