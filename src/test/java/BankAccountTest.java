import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.io.StringReader;

class BankAccountTest {

    private BankAccount account;

    @BeforeEach
    void setUp() {
        account = new BankAccount("12345", 1000.0);
    }

    @Test
    void testGetBalance() {
        assertEquals(1000.0, account.getBalance());
    }

    @Test
    void testGetAccountNumber() {
        assertEquals("12345", account.getAccountNumber());
    }

    @Test
    void testIsActive() {
        assertTrue(account.isActive());
    }

    @Test
    void testDepositValid() {
        assertDoesNotThrow(() -> account.deposit(500.0));
        assertEquals(1500.0, account.getBalance());
    }

    @Test
    void testWithdrawValid() {
        assertDoesNotThrow(() -> account.withdraw(200.0));
        assertEquals(800.0, account.getBalance());
    }

    @Test
    void testTransferValid() {
        BankAccount target = new BankAccount("54321", 500.0);
        assertDoesNotThrow(() -> account.transfer(target, 200.0));
        assertEquals(800.0, account.getBalance());
        assertEquals(700.0, target.getBalance());
    }

    @Test
    void testCalculateMonthlyInterestActive() {
        assertEquals(1000.0 * (0.05 / 12) / 100, account.calculateMonthlyInterest(0.05));
    }

    @Test
    void testReadFromReaderValid() throws IOException {
        String data = "67890,2000.0,true";
        BankAccount acc = BankAccount.readFromReader(new StringReader(data));
        assertEquals("67890", acc.getAccountNumber());
        assertEquals(2000.0, acc.getBalance());
        assertTrue(acc.isActive());
    }

    @Test
    void testReadFromReaderEmpty() {
        assertThrows(IOException.class, () -> BankAccount.readFromReader(new StringReader("")));
    }
}
