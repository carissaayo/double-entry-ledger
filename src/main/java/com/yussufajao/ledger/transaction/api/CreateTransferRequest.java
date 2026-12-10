package com.yussufajao.ledger.transaction.api;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CreateTransferRequest(
		@NotNull UUID sourceAccountId,
		@NotNull UUID destinationAccountId,
		@Positive long amountMinor,
		@NotBlank String currency,
		@NotBlank @Size(max = 128) String reference,
		@NotBlank @Size(max = 255) String description) {
}
