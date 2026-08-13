package com.library.service;

import com.library.dao.BookDAO;
import com.library.dao.MemberDAO;
import com.library.dao.TransactionDAO;
import com.library.model.Book;
import com.library.model.Member;
import com.library.model.Transaction;
import com.library.model.TransactionStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Holds all the business rules for the library: issuing/returning books,
 * keeping copy counts in sync, and computing fines. The console UI
 * (Main) talks only to this class, never directly to the DAOs.
 */
public class LibraryService {

    public static final int LOAN_PERIOD_DAYS = 14;

    private final BookDAO bookDAO;
    private final MemberDAO memberDAO;
    private final TransactionDAO transactionDAO;

    public LibraryService(BookDAO bookDAO, MemberDAO memberDAO, TransactionDAO transactionDAO) {
        this.bookDAO = bookDAO;
        this.memberDAO = memberDAO;
        this.transactionDAO = transactionDAO;
    }

    // ---------- Book management ----------

    public Book addBook(String title, String author, String isbn, String category, int totalCopies) {
        if (title == null || title.isBlank()) {
            throw new LibraryException("Title cannot be empty");
        }
        if (isbn == null || isbn.isBlank()) {
            throw new LibraryException("ISBN cannot be empty");
        }
        if (totalCopies < 1) {
            throw new LibraryException("Total copies must be at least 1");
        }
        if (bookDAO.findByIsbn(isbn).isPresent()) {
            throw new LibraryException("A book with ISBN " + isbn + " already exists");
        }
        return bookDAO.insert(new Book(title, author, isbn, category, totalCopies));
    }

    public boolean updateBook(Book book) {
        if (bookDAO.findById(book.getId()).isEmpty()) {
            throw new LibraryException("No book found with id " + book.getId());
        }
        return bookDAO.update(book);
    }

    public boolean removeBook(int bookId) {
        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new LibraryException("No book found with id " + bookId));
        if (book.getAvailableCopies() < book.getTotalCopies()) {
            throw new LibraryException("Cannot remove book: some copies are currently issued");
        }
        return bookDAO.delete(bookId);
    }

    public Optional<Book> findBook(int bookId) {
        return bookDAO.findById(bookId);
    }

    public List<Book> listAllBooks() {
        return bookDAO.findAll();
    }

    public List<Book> searchBooksByTitle(String keyword) {
        return bookDAO.searchByTitle(keyword);
    }

    public List<Book> searchBooksByAuthor(String keyword) {
        return bookDAO.searchByAuthor(keyword);
    }

    public List<Book> searchBooksByCategory(String keyword) {
        return bookDAO.searchByCategory(keyword);
    }

    // ---------- Member management ----------

    public Member registerMember(String name, String email, String phone) {
        if (name == null || name.isBlank()) {
            throw new LibraryException("Name cannot be empty");
        }
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new LibraryException("Invalid email address: " + email);
        }
        if (memberDAO.findByEmail(email).isPresent()) {
            throw new LibraryException("A member with email " + email + " already exists");
        }
        return memberDAO.insert(new Member(name, email, phone));
    }

    public Optional<Member> findMember(int memberId) {
        return memberDAO.findById(memberId);
    }

    public List<Member> listAllMembers() {
        return memberDAO.findAll();
    }

    // ---------- Borrowing workflow ----------

    /** Issues a copy of {@code bookId} to {@code memberId}, due back in {@link #LOAN_PERIOD_DAYS} days. */
    public Transaction issueBook(int bookId, int memberId) {
        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new LibraryException("No book found with id " + bookId));
        memberDAO.findById(memberId)
                .orElseThrow(() -> new LibraryException("No member found with id " + memberId));

        if (!book.isAvailable()) {
            throw new LibraryException("No copies of \"" + book.getTitle() + "\" are currently available");
        }

        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(LOAN_PERIOD_DAYS);
        Transaction transaction = transactionDAO.insert(new Transaction(bookId, memberId, issueDate, dueDate));

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookDAO.update(book);

        return transaction;
    }

    /** Returns a book against an open transaction, applying a late fine if applicable. */
    public Transaction returnBook(int transactionId) {
        Transaction transaction = transactionDAO.findById(transactionId)
                .orElseThrow(() -> new LibraryException("No transaction found with id " + transactionId));

        if (transaction.getStatus() == TransactionStatus.RETURNED) {
            throw new LibraryException("Transaction " + transactionId + " was already returned");
        }

        LocalDate returnDate = LocalDate.now();
        double fine = FineCalculator.calculate(transaction.getDueDate(), returnDate);

        transaction.setReturnDate(returnDate);
        transaction.setFineAmount(fine);
        transaction.setStatus(TransactionStatus.RETURNED);
        transactionDAO.update(transaction);

        Book book = bookDAO.findById(transaction.getBookId())
                .orElseThrow(() -> new LibraryException("Book referenced by transaction not found"));
        book.setAvailableCopies(Math.min(book.getTotalCopies(), book.getAvailableCopies() + 1));
        bookDAO.update(book);

        return transaction;
    }

    public List<Transaction> listOverdueBooks() {
        return transactionDAO.findOverdue(LocalDate.now());
    }

    public List<Transaction> getMemberHistory(int memberId) {
        memberDAO.findById(memberId)
                .orElseThrow(() -> new LibraryException("No member found with id " + memberId));
        return transactionDAO.findByMember(memberId);
    }

    public List<Transaction> listAllTransactions() {
        return transactionDAO.findAll();
    }
}
