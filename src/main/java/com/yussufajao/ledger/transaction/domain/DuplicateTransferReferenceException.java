package com.yussufajao.ledger.transaction.domain;

public class DuplicateTransferReferenceException extends RuntimeException {

	public DuplicateTransferReferenceException(String reference) {
		super("Transfer reference already used with different details: " + reference);
	}
}
