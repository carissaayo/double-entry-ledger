package com.yussufajao.ledger.transaction.infrastructure;

import java.time.Instant;
import java.util.UUID;

import com.yussufajao.ledger.transaction.domain.Posting;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "postings")
public class PostingEntity {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "transaction_id", nullable = false)
	private LedgerTransactionEntity transaction;

	@Column(name = "account_id", nullable = false)
	private UUID accountId;

	@Column(name = "amount_minor", nullable = false)
	private long amountMinor;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected PostingEntity() {
	}

	static PostingEntity from(Posting posting, LedgerTransactionEntity transaction) {
		PostingEntity row = new PostingEntity();
		row.id = UUID.randomUUID();
		row.transaction = transaction;
		row.accountId = posting.acccountId();
		row.amountMinor = posting.amountMinor();
		row.currency = posting.currency().code();
		row.createdAt = transaction.getCreatedAt();
		return row;
	}

	public UUID getAccountId() {
		return accountId;
	}

	public long getAmountMinor() {
		return amountMinor;
	}

	public String getCurrency() {
		return currency;
	}
}
