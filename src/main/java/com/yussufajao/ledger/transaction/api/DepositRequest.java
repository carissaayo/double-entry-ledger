package com.yussufajao.ledger.transaction.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DepositRequest(
		@Positive long amountMinor,
		@NotBlank String currency,
		@NotBlank @Size(max = 128) String reference,
		@NotBlank @Size(max = 255) String description) {
}
