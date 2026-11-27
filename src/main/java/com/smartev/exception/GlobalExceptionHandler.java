package com.smartev.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Global, user-friendly error handling.
 *
 * Instead of showing raw Java stack traces, we log the real error server-side
 * and render a clean message on an error page. Different exception types map to
 * different friendly messages (Exception Handling requirement).
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ChargerUnavailableException.class, SlotAlreadyBookedException.class,
            InvalidBookingException.class})
    public String handleBooking(RuntimeException ex, Model model) {
        log.warn("Booking/validation issue: {}", ex.getMessage());
        model.addAttribute("errorTitle", "Booking problem");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(UserNotFoundException.class)
    public String handleUserNotFound(RuntimeException ex, Model model) {
        log.warn("User not found: {}", ex.getMessage());
        model.addAttribute("errorTitle", "Not found");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(AuthenticationException.class)
    public String handleAuth(RuntimeException ex, Model model) {
        model.addAttribute("errorTitle", "Access denied");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(DatabaseException.class)
    public String handleDatabase(DatabaseException ex, Model model) {
        log.error("Database error", ex);
        model.addAttribute("errorTitle", "Database error");
        model.addAttribute("errorMessage", "Unable to connect to database. Please try again later.");
        return "error";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public String handleIllegalArgument(IllegalArgumentException ex, Model model) {
        log.warn("Bad request: {}", ex.getMessage());
        model.addAttribute("errorTitle", "Invalid input");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(Exception.class)
    public String handleGeneric(Exception ex, Model model) {
        log.error("Unexpected error", ex);
        model.addAttribute("errorTitle", "Something went wrong");
        model.addAttribute("errorMessage", "An unexpected error occurred. Please try again.");
        return "error";
    }
}
