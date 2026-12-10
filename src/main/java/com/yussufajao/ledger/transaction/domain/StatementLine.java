package com.yussufajao.ledger.transaction.domain;

import java.time.Instant;
import java.util.UUID;

import com.yussufajao.ledger.account.domain.Currency;

public final class StatementLine {
	private final UUID transactionId;
	private final String reference;
	private final String description;
	private final long amountMinor;
	private final Currency currency;
	private final Instant postedAt;

	private StatementLine(
			UUID transactionId,
			String reference,
			String description,
			long amountMinor,
			Currency currency,
			Instant postedAt) {
		if (transactionId == null) {
			throw new InvalidStatementException("transactionId is required");
		}
		if (reference == null || reference.isBlank()) {
			throw new InvalidStatementException("reference is required");
		}
		if (description == null || description.isBlank()) {
			throw new InvalidStatementException("description is required");
		}
		if (amountMinor == 0L) {
			throw new InvalidStatementException("amountMinor must not be zero");
		}
		if (currency == null) {
			throw new InvalidStatementException("currency is required");
		}
		if (postedAt == null) {
			throw new InvalidStatementException("postedAt is required");
		}
		this.transactionId = transactionId;
		this.reference = reference.trim();
		this.description = description.trim();
		this.amountMinor = amountMinor;
		this.currency = currency;
		this.postedAt = postedAt;
	}

	public static StatementLine of(
			UUID transactionId,
			String reference,
			String description,
			long amountMinor,
			Currency currency,
			Instant postedAt) {
		return new StatementLine(transactionId, reference, description, amountMinor, currency, postedAt);
	}

	public UUID transactionId() {
		return transactionId;
	}

	public String reference() {
		return reference;
	}

	public String description() {
		return description;
	}

	public long amountMinor() {
		return amountMinor;
	}

	public Currency currency() {
		return currency;
	}

	public Instant postedAt() {
		return postedAt;
	}
}
