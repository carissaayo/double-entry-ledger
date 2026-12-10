package com.yussufajao.ledger.transaction.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.yussufajao.ledger.transaction.domain.DuplicateTransferReferenceException;
import com.yussufajao.ledger.transaction.domain.InsufficientFundsException;
import com.yussufajao.ledger.transaction.domain.InvalidTransferException;
import com.yussufajao.ledger.transaction.domain.TransactionNotFoundException;

@RestControllerAdvice
public class TransferExceptionHandler {

	@ExceptionHandler(InvalidTransferException.class)
	ProblemDetail invalid(InvalidTransferException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid transfer", ex.getMessage());
	}

	@ExceptionHandler(InsufficientFundsException.class)
	ProblemDetail insufficientFunds(InsufficientFundsException ex) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Insufficient funds", ex.getMessage());
	}

	@ExceptionHandler(TransactionNotFoundException.class)
	ProblemDetail missing(TransactionNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "Transaction not found", ex.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

	@ExceptionHandler(DuplicateTransferReferenceException.class)
	ProblemDetail duplicateReference(DuplicateTransferReferenceException ex) {
		return problem(HttpStatus.CONFLICT, "Duplicate transfer reference", ex.getMessage());
	}
}
