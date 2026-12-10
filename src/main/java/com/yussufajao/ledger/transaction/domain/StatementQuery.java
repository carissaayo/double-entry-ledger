package com.yussufajao.ledger.transaction.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

public class StatementQuery {

	private static final int MAX_PAGE_SIZE = 50;

	private final UUID accountId;
	private final LocalDate from;
	private final LocalDate to;
	private final int page;
	private final int size;

	private StatementQuery(UUID accountId, LocalDate from, LocalDate to, int page, int size) {

		if (accountId == null) {
			throw new InvalidStatementException("accountId is required");
		}

		if (from == null || to == null) {
			throw new InvalidStatementException("from and to are required");
		}

		if (from.isAfter(to)) {
			throw new InvalidStatementException("from must be on or before to");
		}

		if (page < 0) {
			throw new InvalidStatementException("page must be zero or greater");
		}

		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new InvalidStatementException("size must be from 1 to 50");
		}

		this.accountId = accountId;
		this.from = from;
		this.to = to;
		this.page = page;
		this.size = size;
	}

	public static StatementQuery of(UUID accountId, LocalDate from, LocalDate to, int page, int size) {
		return new StatementQuery(accountId, from, to, page, size);
	}

	public UUID accountId() {
		return accountId;
	}

	public LocalDate from() {
		return from;
	}

	public LocalDate to() {
		return to;
	}

	public int page() {
		return page;
	}

	public int size() {
		return size;
	}

	public Instant fromInclusive() {
		return from.atStartOfDay(ZoneOffset.UTC).toInstant();
	}

	public Instant toExclusive() {
		return to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
	}

	public long offset() {
		return (long) page * size;
	}
}
