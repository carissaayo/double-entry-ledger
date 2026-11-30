package com.yussufajao.ledger.transaction.domain;

import java.util.Optional;
import java.util.UUID;

public interface LedgerTransactionRepository {

	LedgerTransaction save(LedgerTransaction transaction);

	Optional<LedgerTransaction> findById(UUID id);

	Optional<LedgerTransaction> findByReference(String reference);
}
