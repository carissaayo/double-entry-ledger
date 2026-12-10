package com.yussufajao.ledger.transaction.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class StatementQueryTest {

	private final UUID accountId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

	@Test
	void queryCoversTheWholeEndDate() {
		StatementQuery query = StatementQuery.of(
				accountId,
				LocalDate.parse("2026-01-01"),
				LocalDate.parse("2026-01-31"),
				1,
				50);

		assertThat(query.offset()).isEqualTo(50L);
		assertThat(query.fromInclusive()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
		assertThat(query.toExclusive()).isEqualTo(Instant.parse("2026-02-01T00:00:00Z"));
	}

	@Test
	void queryRejectsAReversedRangeAndAPageThatIsTooLarge() {
		assertThatThrownBy(() -> StatementQuery.of(
				accountId,
				LocalDate.parse("2026-02-01"),
				LocalDate.parse("2026-01-01"),
				0,
				50))
				.isInstanceOf(InvalidStatementException.class);

		assertThatThrownBy(() -> StatementQuery.of(
				accountId,
				LocalDate.parse("2026-01-01"),
				LocalDate.parse("2026-01-31"),
				0,
				51))
				.isInstanceOf(InvalidStatementException.class);
	}
}
