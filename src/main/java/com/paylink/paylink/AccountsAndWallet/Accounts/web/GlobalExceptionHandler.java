package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AuthenticationFailedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps domain exceptions to HTTP problem responses. The parent class already turns bean-validation
 * failures, unreadable JSON and missing headers into 400 responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(AccountNotFoundException.class)
  ProblemDetail notFound(AccountNotFoundException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler({
    DuplicateAccountException.class,
    InvalidAccountStateException.class,
    InsufficientFundsException.class
  })
  ProblemDetail conflict(RuntimeException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
  }

  /** Safety net for two simultaneous registrations that both passed the duplicate check. */
  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail integrityViolation(DataIntegrityViolationException ex) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT, "An account with these details already exists");
  }

  @ExceptionHandler(InsufficientRoleException.class)
  ProblemDetail forbidden(InsufficientRoleException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ProblemDetail badRequest(IllegalArgumentException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler(AuthenticationFailedException.class)
  ProblemDetail unauthorized(AuthenticationFailedException ex) {
    return ProblemDetail.forStatusAndDetail(
            HttpStatus.UNAUTHORIZED,
            ex.getMessage()
    );
  }
}
