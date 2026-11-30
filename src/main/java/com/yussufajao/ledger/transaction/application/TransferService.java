package com.yussufajao.ledger.transaction.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yussufajao.ledger.account.application.AccountNotFoundException;
import com.yussufajao.ledger.account.domain.Account;
import com.yussufajao.ledger.account.domain.AccountRepository;
import com.yussufajao.ledger.account.domain.AccountType;
import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.domain.DuplicateTransferReferenceException;
import com.yussufajao.ledger.transaction.domain.InvalidTransferException;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.LedgerTransactionRepository;
import com.yussufajao.ledger.transaction.domain.Posting;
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

		Optional<LedgerTransaction> existing = transactions.findByReference(reference);
		if (existing.isPresent()) {
			LedgerTransaction tx = existing.get();
			if (matchesTransfer(tx, sourceAccountId, destinationAccountId, amountMinor, currency)) {
				return tx;
			}

			throw new DuplicateTransferReferenceException(reference);
		}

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

	@Transactional
	public LedgerTransaction deposit(
			UUID destinationAccountId,
			long amountMinor,
			Currency currency,
			String reference,
			String description) {

		Account destination = accounts.findById(destinationAccountId)
				.orElseThrow(() -> new AccountNotFoundException(destinationAccountId));

		if (!destination.currency().code().equals(currency.code())) {
			throw new InvalidTransferException("account must use the deposit currency");
		}

		// Using a deterministic system funding account per currency
		String fundingRef = "system-funding-" + currency.code();
		Account funding = accounts.findByExternalReferenceAndCurrency(fundingRef, currency.code())
				.orElseGet(() -> accounts.save(Account.open(fundingRef, "System Funding (" + currency.code() + ")",
						AccountType.MERCHANT_WALLET, currency)));

		LedgerTransaction tx = LedgerTransaction.deposit(funding.id(), destination.id(), amountMinor, currency,
				reference, description);

		Account credited = destination.apply(amountMinor);

		LedgerTransaction saved = transactions.save(tx);

		accounts.save(credited);

		return saved;
	}

	private static boolean matchesTransfer(
			LedgerTransaction tx,
			UUID sourceAccountId,
			UUID destinationAccountId,
			long amountMinor,
			Currency currency) {
		if (!tx.currency().code().equals(currency.code()) || tx.postings().size() != 2) {
			return false;
		}

		Posting debit = tx.postings().get(0);
		Posting credit = tx.postings().get(1);

		return debit.acccountId().equals(sourceAccountId) && debit.amountMinor() == -amountMinor
				&& credit.acccountId().equals(destinationAccountId) && credit.amountMinor() == amountMinor;
	}

	@Transactional(readOnly = true)
	public LedgerTransaction get(UUID id) {
		return transactions.findById(id)
				.orElseThrow(() -> new TransactionNotFoundException(id));
	}
}
