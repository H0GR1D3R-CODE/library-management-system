package com.library.app;

import com.library.dao.BookDAO;
import com.library.dao.DatabaseManager;
import com.library.dao.MemberDAO;
import com.library.dao.TransactionDAO;
import com.library.model.Book;
import com.library.model.Member;
import com.library.model.Transaction;
import com.library.service.LibraryException;
import com.library.service.LibraryService;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console entry point for the Library Management System. Wires up the
 * database, DAOs and service, then drives a simple text menu.
 */
public class Main {

    private static final String DB_FILE = "library.db";

    private final Scanner scanner = new Scanner(System.in);
    private final LibraryService libraryService;

    public Main(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    public static void main(String[] args) {
        DatabaseManager db = new DatabaseManager(DB_FILE);
        LibraryService service = new LibraryService(
                new BookDAO(db.getConnection()),
                new MemberDAO(db.getConnection()),
                new TransactionDAO(db.getConnection())
        );

        Main app = new Main(service);
        try {
            app.run();
        } finally {
            db.close();
        }
    }

    private void run() {
        System.out.println("=========================================");
        System.out.println(" Library Management System");
        System.out.println("=========================================");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> addBook();
                    case 2 -> updateBook();
                    case 3 -> removeBook();
                    case 4 -> listAllBooks();
                    case 5 -> searchBooks();
                    case 6 -> registerMember();
                    case 7 -> listAllMembers();
                    case 8 -> issueBook();
                    case 9 -> returnBook();
                    case 10 -> listOverdueBooks();
                    case 11 -> memberHistory();
                    case 0 -> {
                        running = false;
                        System.out.println("Goodbye!");
                    }
                    default -> System.out.println("Invalid option, try again.");
                }
            } catch (LibraryException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
            System.out.println();
        }
        scanner.close();
    }

    private void printMenu() {
        System.out.println("-----------------------------------------");
        System.out.println("1.  Add Book");
        System.out.println("2.  Update Book");
        System.out.println("3.  Remove Book");
        System.out.println("4.  List All Books");
        System.out.println("5.  Search Books");
        System.out.println("6.  Register Member");
        System.out.println("7.  List All Members");
        System.out.println("8.  Issue Book");
        System.out.println("9.  Return Book");
        System.out.println("10. List Overdue Books");
        System.out.println("11. Member Borrow History");
        System.out.println("0.  Exit");
        System.out.println("-----------------------------------------");
    }

    // ---------- Book operations ----------

    private void addBook() {
        System.out.println("-- Add Book --");
        String title = readNonEmpty("Title: ");
        String author = readNonEmpty("Author: ");
        String isbn = readNonEmpty("ISBN: ");
        String category = readLine("Category: ");
        int copies = readInt("Total copies: ");

        Book book = libraryService.addBook(title, author, isbn, category, copies);
        System.out.println("Book added successfully: " + book);
    }

    private void updateBook() {
        System.out.println("-- Update Book --");
        int id = readInt("Book id to update: ");
        Optional<Book> existing = libraryService.findBook(id);
        if (existing.isEmpty()) {
            System.out.println("No book found with id " + id);
            return;
        }
        Book book = existing.get();
        System.out.println("Current: " + book);

        String title = readLine("New title (blank to keep \"" + book.getTitle() + "\"): ");
        if (!title.isBlank()) book.setTitle(title);

        String author = readLine("New author (blank to keep \"" + book.getAuthor() + "\"): ");
        if (!author.isBlank()) book.setAuthor(author);

        String category = readLine("New category (blank to keep \"" + book.getCategory() + "\"): ");
        if (!category.isBlank()) book.setCategory(category);

        String totalStr = readLine("New total copies (blank to keep " + book.getTotalCopies() + "): ");
        if (!totalStr.isBlank()) {
            int newTotal = Integer.parseInt(totalStr.trim());
            int issuedCopies = book.getTotalCopies() - book.getAvailableCopies();
            if (newTotal < issuedCopies) {
                System.out.println("Cannot set total below number of copies currently issued (" + issuedCopies + ")");
                return;
            }
            book.setAvailableCopies(newTotal - issuedCopies);
            book.setTotalCopies(newTotal);
        }

        libraryService.updateBook(book);
        System.out.println("Book updated: " + book);
    }

    private void removeBook() {
        System.out.println("-- Remove Book --");
        int id = readInt("Book id to remove: ");
        libraryService.removeBook(id);
        System.out.println("Book removed.");
    }

    private void listAllBooks() {
        System.out.println("-- All Books --");
        printBooks(libraryService.listAllBooks());
    }

    private void searchBooks() {
        System.out.println("-- Search Books --");
        System.out.println("1. By title  2. By author  3. By category");
        int type = readInt("Search by: ");
        String keyword = readNonEmpty("Keyword: ");

        List<Book> results = switch (type) {
            case 1 -> libraryService.searchBooksByTitle(keyword);
            case 2 -> libraryService.searchBooksByAuthor(keyword);
            case 3 -> libraryService.searchBooksByCategory(keyword);
            default -> List.of();
        };
        printBooks(results);
    }

    private void printBooks(List<Book> books) {
        if (books.isEmpty()) {
            System.out.println("No books found.");
            return;
        }
        books.forEach(System.out::println);
    }

    // ---------- Member operations ----------

    private void registerMember() {
        System.out.println("-- Register Member --");
        String name = readNonEmpty("Name: ");
        String email = readNonEmpty("Email: ");
        String phone = readLine("Phone: ");

        Member member = libraryService.registerMember(name, email, phone);
        System.out.println("Member registered: " + member);
    }

    private void listAllMembers() {
        System.out.println("-- All Members --");
        List<Member> members = libraryService.listAllMembers();
        if (members.isEmpty()) {
            System.out.println("No members found.");
            return;
        }
        members.forEach(System.out::println);
    }

    // ---------- Borrowing workflow ----------

    private void issueBook() {
        System.out.println("-- Issue Book --");
        int bookId = readInt("Book id: ");
        int memberId = readInt("Member id: ");

        Transaction transaction = libraryService.issueBook(bookId, memberId);
        System.out.println("Book issued. Due back on " + transaction.getDueDate()
                + " (transaction id " + transaction.getId() + ")");
    }

    private void returnBook() {
        System.out.println("-- Return Book --");
        int transactionId = readInt("Transaction id: ");

        Transaction transaction = libraryService.returnBook(transactionId);
        if (transaction.getFineAmount() > 0) {
            System.out.printf("Book returned. Late fine: Rs.%.2f%n", transaction.getFineAmount());
        } else {
            System.out.println("Book returned on time. No fine.");
        }
    }

    private void listOverdueBooks() {
        System.out.println("-- Overdue Books --");
        List<Transaction> overdue = libraryService.listOverdueBooks();
        if (overdue.isEmpty()) {
            System.out.println("No overdue books.");
            return;
        }
        overdue.forEach(System.out::println);
    }

    private void memberHistory() {
        System.out.println("-- Member Borrow History --");
        int memberId = readInt("Member id: ");
        List<Transaction> history = libraryService.getMemberHistory(memberId);
        if (history.isEmpty()) {
            System.out.println("No borrow history for this member.");
            return;
        }
        history.forEach(System.out::println);
    }

    // ---------- Input helpers ----------

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private String readNonEmpty(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (!line.isBlank()) {
                return line;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
