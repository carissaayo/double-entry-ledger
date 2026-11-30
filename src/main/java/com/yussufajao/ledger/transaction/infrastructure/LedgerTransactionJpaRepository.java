package com.yussufajao.ledger.transaction.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerTransactionJpaRepository extends JpaRepository<LedgerTransactionEntity, UUID> {

	Optional<LedgerTransactionEntity> findByReference(String reference);
}
