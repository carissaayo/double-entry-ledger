package com.yussufajao.ledger.transaction.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.jayway.jsonpath.JsonPath;
import com.yussufajao.ledger.account.domain.AccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TransferApiIT {

	@Container
	static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@DynamicPropertySource
	static void datasource(DynamicPropertyRegistry registry) {
		registry.add("LEDGER_DATASOURCE_URL", postgres::getJdbcUrl);
		registry.add("LEDGER_DATASOURCE_USERNAME", postgres::getUsername);
		registry.add("LEDGER_DATASOURCE_PASSWORD", postgres::getPassword);
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@MockitoSpyBean
	private AccountRepository accounts;

	@Test
	void postThenGetPersistsJournalAndUpdatesBothBalances() throws Exception {
		UUID sourceId = openFundedAccount("src-roundtrip", 10_000L);
		UUID destId = openFundedAccount("dst-roundtrip", 0L);

		MvcResult created = mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content(transferJson(sourceId, destId, 3_500L, "ref-roundtrip", "Payment")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("POSTED"))
				.andExpect(jsonPath("$.postings[0].amountMinor").value(-3_500L))
				.andExpect(jsonPath("$.postings[1].amountMinor").value(3_500L))
				.andReturn();

		String txId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/transfers/{transactionId}", txId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reference").value("ref-roundtrip"));

		assertThat(balanceOf(sourceId)).isEqualTo(6_500L);
		assertThat(balanceOf(destId)).isEqualTo(3_500L);
	}

	@Test
	void failedSecondWriteRollsBackJournalAndBalances() throws Exception {
		UUID sourceId = openFundedAccount("src-rollback", 10_000L);
		UUID destId = openFundedAccount("dst-rollback", 0L);

		doThrow(new RuntimeException("simulated second write failure"))
				.when(accounts)
				.save(argThat(account -> account.id().equals(destId)));

		try {
			mockMvc.perform(post("/api/v1/transfers")
					.contentType(MediaType.APPLICATION_JSON)
					.content(transferJson(sourceId, destId, 3_500L, "ref-rollback", "Should roll back")));
		} catch (Exception ignored) {
			// Unhandled RuntimeException bubbles out of MockMvc
		}

		Integer journalCount = jdbc.queryForObject(
				"select count(*) from ledger_transactions where reference = ?",
				Integer.class,
				"ref-rollback");
		assertThat(journalCount).isZero();
		assertThat(balanceOf(sourceId)).isEqualTo(10_000L);
		assertThat(balanceOf(destId)).isZero();
	}

	@Test
	void depositCreditsWalletAndDebitsFundingAccount() throws Exception {
		UUID walletId = openFundedAccount("wallet-deposit", 0L);

		mockMvc.perform(post("/api/v1/transfers/deposits/{accountId}", walletId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "amountMinor": 10000,
						  "currency": "NGN",
						  "reference": "dep-1",
						  "description": "Fund wallet"
						}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.postings[0].amountMinor").value(-10_000L))
				.andExpect(jsonPath("$.postings[1].amountMinor").value(10_000L));

		assertThat(balanceOf(walletId)).isEqualTo(10_000L);

		Long fundingBalance = jdbc.queryForObject(
				"select cached_balance_minor from accounts where external_reference = ? and currency = ?",
				Long.class,
				"system-funding-NGN",
				"NGN");
		assertThat(fundingBalance).isEqualTo(-10_000L);
	}

	private UUID openFundedAccount(String externalRef, long initialBalanceMinor) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/v1/accounts")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "externalReference": "%s",
						  "name": "Wallet %s",
						  "accountType": "CUSTOMER_WALLET",
						  "currency": "NGN"
						}
						""".formatted(externalRef, externalRef)))
				.andExpect(status().isCreated())
				.andReturn();

		UUID id = UUID.fromString(JsonPath.read(res.getResponse().getContentAsString(), "$.id"));
		if (initialBalanceMinor > 0) {
			jdbc.update("update accounts set cached_balance_minor = ? where id = ?", initialBalanceMinor, id);
		}
		return id;
	}

	private long balanceOf(UUID accountId) {
		Long balance = jdbc.queryForObject(
				"select cached_balance_minor from accounts where id = ?",
				Long.class,
				accountId);
		return balance != null ? balance : 0L;
	}

	private static String transferJson(
			UUID sourceId,
			UUID destId,
			long amountMinor,
			String reference,
			String description) {
		return """
				{
				  "sourceAccountId": "%s",
				  "destinationAccountId": "%s",
				  "amountMinor": %d,
				  "currency": "NGN",
				  "reference": "%s",
				  "description": "%s"
				}
				""".formatted(sourceId, destId, amountMinor, reference, description);
	}

	@Test
	void retryingSameReferenceIsIdempotent() throws Exception {
		UUID sourceId = openFundedAccount("src-idem", 10_000L);
		UUID destId = openFundedAccount("dst-idem", 0L);
		String body = transferJson(sourceId, destId, 2_500L, "ref-idem-1", "Idempotent test");

		MvcResult first = mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated())
				.andReturn();

		MvcResult second = mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated())
				.andReturn();

		String firstId = JsonPath.read(first.getResponse().getContentAsString(), "$.id");
		String secondId = JsonPath.read(second.getResponse().getContentAsString(), "$.id");
		assertThat(secondId).isEqualTo(firstId);
		assertThat(balanceOf(sourceId)).isEqualTo(7_500L);
		assertThat(balanceOf(destId)).isEqualTo(2_500L);
	}

	@Test
	void reusingReferenceWithDifferentAmountConflicts() throws Exception {
		UUID sourceId = openFundedAccount("src-conflict", 10_000L);
		UUID destId = openFundedAccount("dst-conflict", 0L);

		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content(transferJson(sourceId, destId, 2_500L, "ref-conflict-1", "First")))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content(transferJson(sourceId, destId, 3_000L, "ref-conflict-1", "Different amount")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Duplicate transfer reference"));
	}
}
