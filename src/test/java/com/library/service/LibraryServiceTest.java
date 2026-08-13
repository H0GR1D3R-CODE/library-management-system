package com.library.service;

import com.library.dao.BookDAO;
import com.library.dao.DatabaseManager;
import com.library.dao.MemberDAO;
import com.library.dao.TransactionDAO;
import com.library.model.Book;
import com.library.model.Member;
import com.library.model.Transaction;
import com.library.model.TransactionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises LibraryService against a fresh in-memory SQLite database for
 * each test, so the availability/fine logic is verified end to end
 * without touching the real library.db file.
 */
class LibraryServiceTest {

    private DatabaseManager db;
    private LibraryService service;
    private TransactionDAO transactionDAO;
    private BookDAO bookDAO;

    @BeforeEach
    void setUp() {
        db = new DatabaseManager(":memory:");
        bookDAO = new BookDAO(db.getConnection());
        MemberDAO memberDAO = new MemberDAO(db.getConnection());
        transactionDAO = new TransactionDAO(db.getConnection());
        service = new LibraryService(bookDAO, memberDAO, transactionDAO);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    private Book aBook(int copies) {
        return service.addBook("Clean Code", "Robert C. Martin", "978-0132350884", "Software", copies);
    }

    private Member aMember() {
        return service.registerMember("Asha Rai", "asha@example.com", "9800000000");
    }

    @Test
    void issuingBookReducesAvailableCopies() {
        Book book = aBook(2);
        Member member = aMember();

        Transaction transaction = service.issueBook(book.getId(), member.getId());

        assertEquals(TransactionStatus.ISSUED, transaction.getStatus());
        assertEquals(LocalDate.now().plusDays(LibraryService.LOAN_PERIOD_DAYS), transaction.getDueDate());

        Book updated = service.findBook(book.getId()).orElseThrow();
        assertEquals(1, updated.getAvailableCopies());
    }

    @Test
    void issuingBookWithNoAvailableCopiesThrows() {
        Book book = aBook(1);
        Member member = aMember();
        service.issueBook(book.getId(), member.getId());

        assertThrows(LibraryException.class, () -> service.issueBook(book.getId(), member.getId()));
    }

    @Test
    void returningOnTimeChargesNoFineAndRestoresCopy() {
        Book book = aBook(1);
        Member member = aMember();
        Transaction issued = service.issueBook(book.getId(), member.getId());

        Transaction returned = service.returnBook(issued.getId());

        assertEquals(TransactionStatus.RETURNED, returned.getStatus());
        assertEquals(0.0, returned.getFineAmount());
        assertEquals(1, service.findBook(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void returningLateChargesFineBasedOnDaysOverdue() {
        Book book = aBook(1);
        Member member = aMember();

        // Simulate a loan that was issued 20 days ago (6 days overdue on a 14-day loan).
        LocalDate issueDate = LocalDate.now().minusDays(20);
        LocalDate dueDate = issueDate.plusDays(LibraryService.LOAN_PERIOD_DAYS);
        Transaction backdated = transactionDAO.insert(new Transaction(book.getId(), member.getId(), issueDate, dueDate));
        book.setAvailableCopies(0);
        bookDAO.update(book);

        Transaction returned = service.returnBook(backdated.getId());

        assertEquals(6 * FineCalculator.DEFAULT_RATE_PER_DAY, returned.getFineAmount());
        assertEquals(1, service.findBook(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void cannotReturnTheSameTransactionTwice() {
        Book book = aBook(1);
        Member member = aMember();
        Transaction issued = service.issueBook(book.getId(), member.getId());
        service.returnBook(issued.getId());

        assertThrows(LibraryException.class, () -> service.returnBook(issued.getId()));
    }

    @Test
    void overdueBooksAreListedUntilReturned() {
        Book book = aBook(1);
        Member member = aMember();
        LocalDate issueDate = LocalDate.now().minusDays(30);
        LocalDate dueDate = issueDate.plusDays(LibraryService.LOAN_PERIOD_DAYS);
        transactionDAO.insert(new Transaction(book.getId(), member.getId(), issueDate, dueDate));

        List<Transaction> overdue = service.listOverdueBooks();

        assertEquals(1, overdue.size());
        assertTrue(overdue.get(0).isOverdue(LocalDate.now()));
    }

    @Test
    void addingBookWithDuplicateIsbnIsRejected() {
        aBook(1);
        assertThrows(LibraryException.class,
                () -> service.addBook("Clean Coder", "Robert C. Martin", "978-0132350884", "Software", 1));
    }

    @Test
    void registeringMemberWithInvalidEmailIsRejected() {
        assertThrows(LibraryException.class,
                () -> service.registerMember("Rita", "not-an-email", "9800000001"));
    }

    @Test
    void memberHistoryReflectsIssueAndReturn() {
        Book book = aBook(1);
        Member member = aMember();
        Transaction issued = service.issueBook(book.getId(), member.getId());
        service.returnBook(issued.getId());

        List<Transaction> history = service.getMemberHistory(member.getId());

        assertFalse(history.isEmpty());
        assertEquals(TransactionStatus.RETURNED, history.get(0).getStatus());
    }
}
