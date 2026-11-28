package com.yussufajao.ledger.transaction.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yussufajao.ledger.account.application.AccountNotFoundException;
import com.yussufajao.ledger.account.domain.Account;
import com.yussufajao.ledger.account.domain.AccountRepository;
import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.domain.InvalidTransferException;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.LedgerTransactionRepository;
import com.yussufajao.ledger.transaction.domain.TransactionNotFoundException;

@Service
public class TransferService {

	private final AccountRepository accounts;
	private final LedgerTransactionRepository transactions;

	public TransferService(AccountRepository accounts, LedgerTransactionRepository transactions) {
		this.accounts = accounts;
		this.transactions = transactions;
	}

	@Transactional
	public LedgerTransaction post(
			UUID sourceAccountId,
			UUID destinationAccountId,
			long amountMinor,
			Currency currency,
			String reference,
			String description) {
		Account source = accounts.findById(sourceAccountId)
				.orElseThrow(() -> new AccountNotFoundException(sourceAccountId));
		Account destination = accounts.findById(destinationAccountId)
				.orElseThrow(() -> new AccountNotFoundException(destinationAccountId));

		if (!source.currency().code().equals(currency.code())
				|| !destination.currency().code().equals(currency.code())) {
			throw new InvalidTransferException("both account must use the transfer currency");
		}

		LedgerTransaction transfer = LedgerTransaction.transfer(
				source.id(), destination.id(), amountMinor, currency,
				reference, description);

		Account debited = source.apply(-amountMinor);
		Account credited = destination.apply(amountMinor);

		LedgerTransaction saved = transactions.save(transfer);
		accounts.save(debited);
		accounts.save(credited);

		return saved;
	}

	@Transactional(readOnly = true)
	public LedgerTransaction get(UUID id) {
		return transactions.findById(id)
				.orElseThrow(() -> new TransactionNotFoundException(id));
	}
}
