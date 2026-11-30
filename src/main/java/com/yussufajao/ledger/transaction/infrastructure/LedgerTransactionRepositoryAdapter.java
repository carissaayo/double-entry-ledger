package com.yussufajao.ledger.transaction.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.LedgerTransactionRepository;
import com.yussufajao.ledger.transaction.domain.Posting;

@Component
public class LedgerTransactionRepositoryAdapter implements LedgerTransactionRepository {

	private final LedgerTransactionJpaRepository transactions;

	public LedgerTransactionRepositoryAdapter(LedgerTransactionJpaRepository transactions) {
		this.transactions = transactions;
	}

	@Override
	@Transactional
	public LedgerTransaction save(LedgerTransaction transaction) {
		LedgerTransactionEntity saved = transactions.save(LedgerTransactionEntity.from(transaction));
		return toDomain(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<LedgerTransaction> findById(UUID id) {
		return transactions.findById(id).map(LedgerTransactionRepositoryAdapter::toDomain);
	}

	private static LedgerTransaction toDomain(LedgerTransactionEntity row) {
		List<Posting> postings = new ArrayList<>();
		for (PostingEntity posting : row.getPostings()) {
			Currency currency = Currency.of(posting.getCurrency().trim());
			long amount = posting.getAmountMinor();
			if (amount < 0L) {
				postings.add(Posting.debit(posting.getAccountId(), Math.negateExact(amount), currency));
			} else {
				postings.add(Posting.credit(posting.getAccountId(), amount, currency));
			}
		}
		return LedgerTransaction.restore(
				row.getId(),
				row.getReference(),
				row.getType(),
				row.getStatus(),
				Currency.of(row.getCurrency().trim()),
				row.getDescription(),
				postings,
				row.getCreatedAt(),
				row.getPostedAt());
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<LedgerTransaction> findByReference(String reference) {
		return transactions.findByReference(reference)
				.map(LedgerTransactionRepositoryAdapter::toDomain);
	}
}
