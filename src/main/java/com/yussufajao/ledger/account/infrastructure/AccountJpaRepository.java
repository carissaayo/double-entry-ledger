package com.yussufajao.ledger.account.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountJpaRepository extends JpaRepository<AccountEntity, UUID> {

	boolean existsByExternalReferenceAndCurrency(String externalReference, String currency);

	Optional<AccountEntity> findByExternalReferenceAndCurrency(String externalReference, String currency);
}
