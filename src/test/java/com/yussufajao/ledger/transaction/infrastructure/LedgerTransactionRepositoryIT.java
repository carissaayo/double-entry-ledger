package com.yussufajao.ledger.transaction.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.yussufajao.ledger.account.domain.Account;
import com.yussufajao.ledger.account.domain.AccountRepository;
import com.yussufajao.ledger.account.domain.AccountType;
import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.LedgerTransactionRepository;

@SpringBootTest
@Testcontainers
class LedgerTransactionRepositoryIT {

	@Container
	static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@DynamicPropertySource
	static void datasource(DynamicPropertyRegistry registry) {
		registry.add("LEDGER_DATASOURCE_URL", postgres::getJdbcUrl);
		registry.add("LEDGER_DATASOURCE_USERNAME", postgres::getUsername);
		registry.add("LEDGER_DATASOURCE_PASSWORD", postgres::getPassword);
	}

	@Autowired
	private AccountRepository accounts;

	@Autowired
	private LedgerTransactionRepository transactions;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void saveWritesTheTransactionAndBothPostings() {
		Account source = accounts.save(Account.open(
				"customer-transfer", "Customer Wallet", AccountType.CUSTOMER_WALLET, Currency.of("NGN")));
		Account destination = accounts.save(Account.open(
				"merchant-transfer", "Merchant Wallet", AccountType.MERCHANT_WALLET, Currency.of("NGN")));

		LedgerTransaction transfer = LedgerTransaction.transfer(
				source.id(), destination.id(), 2_500_000L, Currency.of("NGN"), "order-10452", "Merchant settlement");

		transactions.save(transfer);

		LedgerTransaction loaded = transactions.findById(transfer.id()).orElseThrow();
		assertThat(loaded.postings()).hasSize(2);
		assertThat(loaded.postings().stream().mapToLong(posting -> posting.amountMinor()).sum()).isZero();

		Integer postingCount = jdbc.queryForObject(
				"select count(*) from postings where transaction_id = ?",
				Integer.class,
				transfer.id());
		assertThat(postingCount).isEqualTo(2);
	}

	@Test
	void aPostingForAnUnknownAccountLeavesNoTransactionRow() {
		LedgerTransaction transfer = LedgerTransaction.transfer(
				UUID.randomUUID(),
				UUID.randomUUID(),
				2_500_000L,
				Currency.of("NGN"),
				"order-missing-account",
				"Merchant settlement");

		assertThatThrownBy(() -> transactions.save(transfer))
				.isInstanceOf(DataIntegrityViolationException.class);

		Integer transactionCount = jdbc.queryForObject(
				"select count(*) from ledger_transactions where id = ?",
				Integer.class,
				transfer.id());
		assertThat(transactionCount).isZero();
	}
}
