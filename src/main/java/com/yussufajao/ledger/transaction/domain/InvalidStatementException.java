package com.yussufajao.ledger.transaction.domain;

public class InvalidStatementException extends RuntimeException {
	public InvalidStatementException(String message) {
		super(message);
	}
}
