package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.dto.CreditDtos;
import com.devmarkabrasaldo.api.entity.CreditAccount;
import com.devmarkabrasaldo.api.entity.Transaction;
import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.WalletAccount;
import com.devmarkabrasaldo.api.repository.CreditAccountRepository;
import com.devmarkabrasaldo.api.repository.TransactionRepository;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// @ExtendWith tells JUnit to let Mockito take over and handle the fake objects!
// This is essential for unit testing because we don't want to hit a real database.
@ExtendWith(MockitoExtension.class)
public class CreditServiceTest {

    // @Mock creates a completely fake version of our repositories. No real database needed!
    // Every time our service calls a repository method, Mockito intercepts it.
    @Mock
    private CreditAccountRepository creditAccountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    // @InjectMocks creates a REAL CreditService, but automatically shoves our fake repositories inside it!
    // This allows us to test the actual business logic of our service in isolation.
    @InjectMocks
    private CreditService creditService;

    /**
     * PURPOSE: Verify that a user can successfully create a new credit line.
     */
    @Test
    public void createCreditLine_Success() {
        // 1. ARRANGE (Set up the fake data and train our mocks)
        String email = "test@test.com";
        User mockUser = new User(email, "password", "Test User");
        
        // The user requests a $1,000 credit limit at a 15% interest rate
        CreditDtos.CreateCreditRequest request = new CreditDtos.CreateCreditRequest(new BigDecimal("1000.00"), new BigDecimal("0.15"));

        // Train our mock: If the service asks for a user by this email, return our fake mockUser
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        
        // Train our mock: When saving a new CreditAccount, pretend the database assigns it ID = 1
        when(creditAccountRepository.save(any(CreditAccount.class))).thenAnswer(i -> {
            CreditAccount account = i.getArgument(0);
            account.setId(1L);
            return account;
        });

        // 2. ACT (Run the real method we are trying to test)
        CreditDtos.CreditAccountResponse response = creditService.createCreditLine(email, request);

        // 3. ASSERT (Check if the result matches what we expect)
        assertNotNull(response);
        assertEquals(new BigDecimal("1000.00"), response.creditLimit());
        assertEquals(new BigDecimal("0.15"), response.interestRate());
        
        // New credit accounts should start with a 0 outstanding balance
        assertEquals(BigDecimal.ZERO, response.balance());
        
        // Verify that the save() method on the repository was called exactly 1 time
        verify(creditAccountRepository, times(1)).save(any(CreditAccount.class));
    }

    /**
     * PURPOSE: Verify that the service can fetch all credit accounts associated with a user.
     */
    @Test
    public void getCreditAccounts_Success() {
        // 1. ARRANGE
        String email = "test@test.com";
        User mockUser = new User(email, "password", "Test User");
        mockUser.setId(1L);

        CreditAccount mockAccount = new CreditAccount(mockUser, "USD", new BigDecimal("1000.00"), new BigDecimal("0.15"));
        mockAccount.setId(10L);

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        // Simulate that the database found 1 credit account for this user ID
        when(creditAccountRepository.findByUserId(1L)).thenReturn(List.of(mockAccount));

        // 2. ACT
        List<CreditDtos.CreditAccountResponse> responses = creditService.getCreditAccounts(email);

        // 3. ASSERT
        assertEquals(1, responses.size());
        assertEquals(10L, responses.get(0).id());
        assertEquals(new BigDecimal("1000.00"), responses.get(0).creditLimit());
    }

    /**
     * PURPOSE: Verify that paying a credit line correctly deducts money from the user's wallet
     * and decreases the credit line's outstanding balance.
     */
    @Test
    public void payCreditLine_Success() {
        // 1. ARRANGE
        String email = "test@test.com";
        User mockUser = new User(email, "password", "Test User");
        mockUser.setId(1L);

        // User has $500 in their checking wallet
        WalletAccount mockWallet = new WalletAccount(mockUser, new BigDecimal("500.00"), "USD");
        
        // User owes $200 on their credit card (Negative balance means they owe money)
        CreditAccount mockCredit = new CreditAccount(mockUser, "USD", new BigDecimal("1000.00"), new BigDecimal("0.15"));
        mockCredit.setId(10L);
        mockCredit.setOutstandingBalance(new BigDecimal("-200.00")); 

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(walletRepository.findByUser(mockUser)).thenReturn(Optional.of(mockWallet));
        when(creditAccountRepository.findById(10L)).thenReturn(Optional.of(mockCredit));

        // The user decides to pay $100 towards their credit card debt
        CreditDtos.PayCreditRequest request = new CreditDtos.PayCreditRequest(new BigDecimal("100.00"));

        // 2. ACT
        String result = creditService.payCreditLine(email, 10L, request);

        // 3. ASSERT
        assertEquals("Successfully paid $100.00 towards your credit line!", result);
        
        // Their wallet balance should have dropped from 500 to 400
        assertEquals(new BigDecimal("400.00"), mockWallet.getBalance()); 
        
        // Their credit debt should have decreased from -200 to -100
        assertEquals(new BigDecimal("-100.00"), mockCredit.getOutstandingBalance()); 

        // Verify that the changes were saved to the database and a transaction record was created
        verify(walletRepository, times(1)).save(mockWallet);
        verify(creditAccountRepository, times(1)).save(mockCredit);
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    /**
     * PURPOSE: Verify that purchasing an item using credit will transfer funds to the receiver
     * while increasing the sender's credit debt.
     */
    @Test
    public void purchaseWithCredit_Success() {
        // 1. ARRANGE
        String senderEmail = "sender@test.com";
        String receiverEmail = "receiver@test.com";

        User sender = new User(senderEmail, "password", "Sender");
        sender.setId(1L);
        
        User receiver = new User(receiverEmail, "password", "Receiver");
        receiver.setId(2L);

        // The sender has a completely paid off credit card ($0 owed, $1000 limit)
        CreditAccount mockCredit = new CreditAccount(sender, "USD", new BigDecimal("1000.00"), new BigDecimal("0.15"));
        mockCredit.setId(10L);

        // The receiver (e.g. a store) has $100 in their wallet
        WalletAccount receiverWallet = new WalletAccount(receiver, new BigDecimal("100.00"), "USD");

        when(userRepository.findByEmail(senderEmail)).thenReturn(Optional.of(sender));
        when(userRepository.findByEmail(receiverEmail)).thenReturn(Optional.of(receiver));
        when(creditAccountRepository.findById(10L)).thenReturn(Optional.of(mockCredit));
        when(walletRepository.findByUser(receiver)).thenReturn(Optional.of(receiverWallet));

        // The sender wants to buy a $250 item using their credit card
        CreditDtos.PayCreditRequest request = new CreditDtos.PayCreditRequest(new BigDecimal("250.00"));

        // 2. ACT
        String result = creditService.purchaseWithCredit(senderEmail, 10L, receiverEmail, request);

        // 3. ASSERT
        assertEquals("Successfully purchased/transferred $250.00 using credit line!", result);
        
        // Sender now owes $250 on their credit card (Outstanding balance becomes -250)
        assertEquals(new BigDecimal("-250.00"), mockCredit.getOutstandingBalance());
        
        // Receiver's wallet gained $250, so their balance goes from 100 to 350
        assertEquals(new BigDecimal("350.00"), receiverWallet.getBalance()); 

        // Verify the database was updated
        verify(creditAccountRepository, times(1)).save(mockCredit);
        verify(walletRepository, times(1)).save(receiverWallet);
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }
}
