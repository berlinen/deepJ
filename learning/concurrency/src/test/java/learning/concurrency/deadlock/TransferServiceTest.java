package learning.concurrency.deadlock;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TransferServiceTest {

    @Test
    void transfer_updates_balances() {
        Account a = new Account(1L, new BigDecimal("100.00"));
        Account b = new Account(2L, new BigDecimal("50.00"));
        Account[] out = TransferService.transfer(a, b, new BigDecimal("30.00"));
        assertEquals(new BigDecimal("70.00"), out[0].balance());
        assertEquals(new BigDecimal("80.00"), out[1].balance());
    }
}
