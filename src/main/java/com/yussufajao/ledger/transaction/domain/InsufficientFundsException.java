package com.yussufajao.ledger.transaction.domain;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {
	public InsufficientFundsException(UUID id, long cachedBalanceMinor, long signedAmountMinor) {
		super("Insufficient funds for account %s. Available balance: %d, requested amount: %d"
				.formatted(id, cachedBalanceMinor, signedAmountMinor));
	}
}
