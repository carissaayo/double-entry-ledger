package com.yussufajao.ledger.account.domain;

public enum AccountType {
	CUSTOMER_WALLET,
	MERCHANT_WALLET,
	SYSTEM_FUNDING;

	public static AccountType parse(String raw) {
		if ("CUSTOMER_WALLET".equals(raw) || "MERCHANT_WALLET".equals(raw)) {
			return AccountType.valueOf(raw);
		}

		throw new InvalidAccountException(
				"accountType must be CUSTOMER_WALLET or MERCHANT_WALLET");

	}
}
