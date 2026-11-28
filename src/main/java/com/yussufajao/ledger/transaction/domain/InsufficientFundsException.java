package com.yussufajao.ledger.transaction.domain;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {
	public InsufficientFundsException(UUID id, long cachedBalanceMinor, long signedAmountMinor) {
		super("Insufficient funds for account " + id + " Available balance: " + cachedBalanceMinor
				+ " requested amount: " + signedAmountMinor);
	}
}
