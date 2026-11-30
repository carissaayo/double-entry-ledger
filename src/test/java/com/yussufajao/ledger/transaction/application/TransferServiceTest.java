package com.yussufajao.ledger.transaction.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.yussufajao.ledger.account.domain.Account;
import com.yussufajao.ledger.account.domain.AccountRepository;
import com.yussufajao.ledger.account.domain.AccountStatus;
import com.yussufajao.ledger.account.domain.AccountType;
import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.domain.InsufficientFundsException;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.LedgerTransactionRepository;

class TransferServiceTest {

	private InMemoryAccounts accounts;
	private InMemoryTransactions transactions;
	private TransferService service;

	private Account source;
	private Account destination;

	@BeforeEach
	void setUp() {
		accounts = new InMemoryAccounts();
		transactions = new InMemoryTransactions();
		service = new TransferService(accounts, transactions);

		Instant now = Instant.parse("2026-11-20T12:00:00Z");
		source = Account.restore(
				UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
				"customer-123",
				"Customer Wallet",
				AccountType.CUSTOMER_WALLET,
				Currency.of("NGN"),
				AccountStatus.ACTIVE,
				3_000_000L,
				0L,
				now,
				now);
		destination = Account.restore(
				UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
				"merchant-123",
				"Merchant Wallet",
				AccountType.MERCHANT_WALLET,
				Currency.of("NGN"),
				AccountStatus.ACTIVE,
				0L,
				0L,
				now,
				now);
		accounts.save(source);
		accounts.save(destination);
	}

	@Test
	void postMovesSpendableBalanceOnBothAccounts() {
		LedgerTransaction posted = service.post(
				source.id(),
				destination.id(),
				2_500_000L,
				Currency.of("NGN"),
				"order-10452",
				"Merchant settlement");

		assertThat(posted.postings()).hasSize(2);
		assertThat(accounts.findById(source.id()).orElseThrow().cachedBalanceMinor()).isEqualTo(500_000L);
		assertThat(accounts.findById(destination.id()).orElseThrow().cachedBalanceMinor()).isEqualTo(2_500_000L);
	}

	@Test
	void postRejectsAnOverdraft() {
		assertThatThrownBy(() -> service.post(
				source.id(),
				destination.id(),
				3_000_001L,
				Currency.of("NGN"),
				"order-too-large",
				"Merchant settlement"))
				.isInstanceOf(InsufficientFundsException.class);

		assertThat(transactions.byId).isEmpty();
		assertThat(accounts.findById(source.id()).orElseThrow().cachedBalanceMinor()).isEqualTo(3_000_000L);
	}

	private static final class InMemoryAccounts implements AccountRepository {
		private final Map<UUID, Account> byId = new HashMap<>();

		@Override
		public Account save(Account account) {
			byId.put(account.id(), account);
			return account;
		}

		@Override
		public Optional<Account> findById(UUID id) {
			return Optional.ofNullable(byId.get(id));
		}

		@Override
		public boolean existsByExternalReferenceAndCurrency(String externalReference, Currency currency) {
			return byId.values().stream().anyMatch(existing -> existing.externalReference().equals(externalReference)
					&& existing.currency().code().equals(currency.code()));
		}

		@Override
		public Optional<Account> findByExternalReferenceAndCurrency(String externalReference, String currency) {
			return byId.values().stream()
					.filter(a -> a.externalReference().equals(externalReference)
							&& a.currency().code().equals(currency))
					.findFirst();
		}
	}

	private static final class InMemoryTransactions implements LedgerTransactionRepository {
		private final Map<UUID, LedgerTransaction> byId = new HashMap<>();

		@Override
		public LedgerTransaction save(LedgerTransaction transaction) {
			byId.put(transaction.id(), transaction);
			return transaction;
		}

		@Override
		public Optional<LedgerTransaction> findById(UUID id) {
			return Optional.ofNullable(byId.get(id));
		}

		@Override
		public Optional<LedgerTransaction> findByReference(String reference) {
			return byId.values().stream()
					.filter(transaction -> transaction.reference().equals(reference))
					.findFirst();
		}
	}
}
