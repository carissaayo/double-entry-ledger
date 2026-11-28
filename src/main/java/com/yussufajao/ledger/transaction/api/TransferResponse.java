package com.yussufajao.ledger.transaction.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.Posting;
import com.yussufajao.ledger.transaction.domain.TransactionStatus;
import com.yussufajao.ledger.transaction.domain.TransactionType;

public record TransferResponse(
		UUID id,
		String reference,
		TransactionType type,
		TransactionStatus status,
		String currency,
		String description,
		List<PostingResponse> postings,
		Instant createdAt,
		Instant postedAt) {

	public record PostingResponse(
			UUID accountId,
			long amountMinor,
			String currency) {
		static PostingResponse from(Posting posting) {
			return new PostingResponse(
					posting.acccountId(),
					posting.amountMinor(),
					posting.currency().code());
		}
	}

	static TransferResponse from(LedgerTransaction tx) {
		return new TransferResponse(
				tx.id(),
				tx.reference(),
				tx.type(),
				tx.status(),
				tx.currency().code(),
				tx.description(),
				tx.postings().stream().map(PostingResponse::from).toList(),
				tx.createdAt(),
				tx.postedAt());
	}
}
