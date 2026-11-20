CREATE TABLE ledger_transactions (
  id UUID PRIMARY KEY,
  reference VARCHAR(128) NOT NULL,
  type VARCHAR(32) NOT NULL,
  status VARCHAR(16) NOT NULL,
  currency CHAR(3) NOT NULL,
  description VARCHAR(255) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL,
  posted_at TIMESTAMPTZ NOT NULL,
  CONSTRAINT ledger_transactions_reference_key UNIQUE (reference),
  CONSTRAINT ledger_transactions_type_check CHECK (type IN ('TRANSFER', 'REVERSAL', 'ADJUSTMENT')),
  CONSTRAINT ledger_transactions_status_check CHECK (status IN ('PENDING', 'POSTED', 'FAILED', 'REVERSED')),
  CONSTRAINT ledger_transactions_currency_check CHECK (currency ~ '^[A-Z]{3}$')
);

CREATE TABLE postings (
  id UUID PRIMARY KEY,
  transaction_id UUID NOT NULL,
  account_id UUID NOT NULL,
  amount_minor BIGINT NOT NULL,
  currency CHAR(3) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL,
  CONSTRAINT postings_transaction_fk FOREIGN KEY (transaction_id) REFERENCES ledger_transactions (id),
  CONSTRAINT postings_account_fk FOREIGN KEY (account_id) REFERENCES accounts (id),
  CONSTRAINT postings_amount_non_zero_check CHECK (amount_minor <> 0),
  CONSTRAINT postings_currency_check CHECK (currency ~ '^[A-Z]{3}$')
);

CREATE INDEX postings_transaction_id_idx ON postings (transaction_id);
CREATE INDEX postings_account_id_created_at_idx ON postings (account_id, created_at);
