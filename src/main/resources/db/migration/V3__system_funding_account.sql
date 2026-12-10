ALTER TABLE accounts DROP CONSTRAINT accounts_account_type_check;
ALTER TABLE accounts ADD CONSTRAINT accounts_account_type_check
  CHECK (account_type IN ('CUSTOMER_WALLET', 'MERCHANT_WALLET', 'SYSTEM_FUNDING'));

ALTER TABLE accounts DROP CONSTRAINT accounts_cached_balance_non_negative_check;
ALTER TABLE accounts ADD CONSTRAINT accounts_cached_balance_non_negative_check
  CHECK (account_type = 'SYSTEM_FUNDING' OR cached_balance_minor >= 0);
