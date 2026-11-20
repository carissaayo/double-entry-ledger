package com.yussufajao.ledger.transaction.infrastructure;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Persistable;

import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.TransactionStatus;
import com.yussufajao.ledger.transaction.domain.TransactionType;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "ledger_transactions")
public class LedgerTransactionEntity implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(nullable = false, length = 128)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private TransactionType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private TransactionStatus status;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(nullable = false, length = 255)
	private String description;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "posted_at", nullable = false)
	private Instant postedAt;

	@OneToMany(mappedBy = "transaction", cascade = CascadeType.PERSIST)
	private List<PostingEntity> postings = new ArrayList<>();

	@Transient
	private boolean newTransaction = true;

	protected LedgerTransactionEntity() {

	}

	public static LedgerTransactionEntity from(LedgerTransaction transaction) {
		LedgerTransactionEntity row = new LedgerTransactionEntity();

		row.id = transaction.id();
		row.reference = transaction.reference();
		row.type = transaction.type();
		row.status = transaction.status();
		row.currency = transaction.currency().code();
		row.description = transaction.description();
		row.createdAt = transaction.createdAt();
		row.postedAt = transaction.postedAt();
		row.newTransaction = true;
		for (var posting : transaction.postings()) {
			row.postings.add(PostingEntity.from(posting, row));
		}
		return row;
	}

	@Override
	public UUID getId() {
		return id;
	}

	public boolean isNew() {
		return newTransaction;
	}

	@PostPersist
	@PostLoad
	void markNotNew() {
		newTransaction = false;
	}

	public String getReference() {
		return reference;
	}

	public TransactionType getType() {
		return type;
	}

	public TransactionStatus getStatus() {
		return status;
	}

	public String getCurrency() {
		return currency;
	}

	public String getDescription() {
		return description;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getPostedAt() {
		return postedAt;
	}

	public List<PostingEntity> getPostings() {
		return postings;
	}
}
