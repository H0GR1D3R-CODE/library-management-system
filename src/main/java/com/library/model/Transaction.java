package com.library.model;

import java.time.LocalDate;

/**
 * Records a single book issue/return event for a member, including the
 * due date and any late fine charged on return.
 */
public class Transaction {

    private int id;
    private int bookId;
    private int memberId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private double fineAmount;
    private TransactionStatus status;

    // Convenience fields populated by joined queries (not persisted directly).
    private String bookTitle;
    private String memberName;

    public Transaction() {
    }

    public Transaction(int bookId, int memberId, LocalDate issueDate, LocalDate dueDate) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.status = TransactionStatus.ISSUED;
        this.fineAmount = 0.0;
    }

    public Transaction(int id, int bookId, int memberId, LocalDate issueDate, LocalDate dueDate,
                        LocalDate returnDate, double fineAmount, TransactionStatus status) {
        this.id = id;
        this.bookId = bookId;
        this.memberId = memberId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.fineAmount = fineAmount;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getBookId() {
        return bookId;
    }

    public void setBookId(int bookId) {
        this.bookId = bookId;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDate issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public double getFineAmount() {
        return fineAmount;
    }

    public void setFineAmount(double fineAmount) {
        this.fineAmount = fineAmount;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getMemberName() {
        return memberName;
    }

    public void setMemberName(String memberName) {
        this.memberName = memberName;
    }

    public boolean isOverdue(LocalDate today) {
        return status == TransactionStatus.ISSUED && today.isAfter(dueDate);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("[%d] Book: %s | Member: %s | Issued: %s | Due: %s | Status: %s",
                id,
                bookTitle != null ? bookTitle : ("#" + bookId),
                memberName != null ? memberName : ("#" + memberId),
                issueDate, dueDate, status));
        if (returnDate != null) {
            sb.append(" | Returned: ").append(returnDate);
        }
        if (fineAmount > 0) {
            sb.append(String.format(" | Fine: Rs.%.2f", fineAmount));
        }
        return sb.toString();
    }
}
