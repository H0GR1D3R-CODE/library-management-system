package com.library.service;

/**
 * Thrown for business-rule violations in the service layer, e.g. issuing
 * a book with no copies available, or duplicate ISBN/email on insert.
 * Kept unchecked so the console UI can catch it in one place without
 * every DAO call needing a throws clause.
 */
public class LibraryException extends RuntimeException {

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
