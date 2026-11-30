package com.yussufajao.ledger.transaction.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.yussufajao.ledger.account.domain.Currency;
import com.yussufajao.ledger.transaction.application.TransferService;
import com.yussufajao.ledger.transaction.domain.InsufficientFundsException;
import com.yussufajao.ledger.transaction.domain.InvalidTransferException;
import com.yussufajao.ledger.transaction.domain.LedgerTransaction;
import com.yussufajao.ledger.transaction.domain.TransactionNotFoundException;

@WebMvcTest(TransferController.class)
@Import(TransferExceptionHandler.class)
class TransferControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TransferService transfers;

	private static final UUID SOURCE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	private static final UUID DEST_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

	@Test
	void postReturnsCreatedTransfer() throws Exception {
		when(transfers.post(any(), any(), anyLong(), any(), anyString(), anyString()))
				.thenReturn(sample());

		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
						  "destinationAccountId": "22222222-2222-2222-2222-222222222222",
						  "amountMinor": 5000,
						  "currency": "NGN",
						  "reference": "ref-123",
						  "description": "Test transfer"
						}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.reference").value("ref-123"))
				.andExpect(jsonPath("$.status").value("POSTED"))
				.andExpect(jsonPath("$.postings[0].amountMinor").value(-5000))
				.andExpect(jsonPath("$.postings[1].amountMinor").value(5000));
	}

	@Test
	void postRejectsNonPositiveAmount() throws Exception {
		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
						  "destinationAccountId": "22222222-2222-2222-2222-222222222222",
						  "amountMinor": 0,
						  "currency": "NGN",
						  "reference": "ref-123",
						  "description": "Test transfer"
						}
						"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void postRejectsInsufficientFunds() throws Exception {
		when(transfers.post(any(), any(), anyLong(), any(), anyString(), anyString()))
				.thenThrow(new InsufficientFundsException(SOURCE_ID, 1000L, -5000L));

		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
						  "destinationAccountId": "22222222-2222-2222-2222-222222222222",
						  "amountMinor": 5000,
						  "currency": "NGN",
						  "reference": "ref-123",
						  "description": "Test transfer"
						}
						"""))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.title").value("Insufficient funds"));
	}

	@Test
	void postRejectsInvalidTransfer() throws Exception {
		when(transfers.post(any(), any(), anyLong(), any(), anyString(), anyString()))
				.thenThrow(new InvalidTransferException("source and destination accounts must differ"));

		mockMvc.perform(post("/api/v1/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
						  "destinationAccountId": "11111111-1111-1111-1111-111111111111",
						  "amountMinor": 5000,
						  "currency": "NGN",
						  "reference": "ref-123",
						  "description": "Test transfer"
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Invalid transfer"));
	}

	@Test
	void getRejectsUnknownId() throws Exception {
		UUID id = UUID.fromString("33333333-3333-3333-3333-333333333333");
		when(transfers.get(id)).thenThrow(new TransactionNotFoundException(id));

		mockMvc.perform(get("/api/v1/transfers/{transactionId}", id))
				.andExpect(status().isNotFound());
	}

	private static LedgerTransaction sample() {
		return LedgerTransaction.transfer(
				SOURCE_ID,
				DEST_ID,
				5000L,
				Currency.of("NGN"),
				"ref-123",
				"Test transfer");
	}
}
