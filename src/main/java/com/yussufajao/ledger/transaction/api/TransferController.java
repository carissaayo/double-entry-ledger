package com.yussufajao.ledger.transaction.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.application.TransferService;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/v1/transfers")
public class TransferController {

	private final TransferService transfers;

	public TransferController(TransferService transfers) {
		this.transfers = transfers;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TransferResponse post(@Valid @RequestBody CreateTransferRequest request) {
		LedgerTransaction tx = transfers.post(
				request.sourceAccountId(),
				request.destinationAccountId(),
				request.amountMinor(),
				Currency.of(request.currency()),
				request.reference(),
				request.description());

		return TransferResponse.from(tx);
	}

	@GetMapping("/{transactionId}")
	public TransferResponse get(@PathVariable UUID transactionId) {
		return TransferResponse.from(transfers.get(transactionId));
	}

	@PostMapping("/deposits/{accountId}")
	@ResponseStatus(HttpStatus.CREATED)
	public TransferResponse deposit(
			@PathVariable UUID accountId,
			@Valid @RequestBody DepositRequest request) {

		LedgerTransaction tx = transfers.deposit(
				accountId, request.amountMinor(), Currency.of(request.currency()), request.reference(),
				request.description());

		return TransferResponse.from(tx);
	}
}
