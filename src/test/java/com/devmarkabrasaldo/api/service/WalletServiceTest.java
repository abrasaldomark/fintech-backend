package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.WalletAccount;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

// @ExtendWith tells JUnit to let Mockito take over and handle the fake objects!
@ExtendWith(MockitoExtension.class)
public class WalletServiceTest {

    // @Mock creates a completely fake version of our repositories. No real database needed!
    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    // @InjectMocks creates a REAL WalletService, but automatically shoves our fake repositories inside it!
    @InjectMocks
    private WalletService walletService;

    /**
     * PURPOSE: Verify that the service can successfully retrieve and return
     * the exact balance of a valid user's wallet.
     */
    @Test
    public void getWalletBalance_Success() {
        // 1. ARRANGE (Set up the fake data)
        String testEmail = "test@test.com";
        User mockUser = new User(testEmail, "password", "Test User");
        WalletAccount mockWallet = new WalletAccount(mockUser, new BigDecimal("150.00"), "USD");

        // Here we train our mocks: "If the service asks for this email, return this mock user!"
        when(userRepository.findByEmail(testEmail)).thenReturn(Optional.of(mockUser));
        when(walletRepository.findByUser(mockUser)).thenReturn(Optional.of(mockWallet));

        // 2. ACT (Run the real method we are trying to test)
        BigDecimal balance = walletService.getWalletBalance(testEmail);

        // 3. ASSERT (Check if the result matches what we expect)
        assertEquals(new BigDecimal("150.00"), balance);
    }

    /**
     * PURPOSE: Verify that the service correctly catches and throws an Exception
     * when an unknown or deleted email tries to check a balance.
     */
    @Test
    public void getWalletBalance_UserNotFound_ThrowsException() {
        // 1. ARRANGE
        String testEmail = "nobody@test.com";

        // Train the mock to return an empty Optional (simulating a user that doesn't exist)
        when(userRepository.findByEmail(testEmail)).thenReturn(Optional.empty());

        // 2 & 3. ACT and ASSERT
        // Assert that calling the service with a bad email throws a RuntimeException
        Exception exception = assertThrows(RuntimeException.class, () -> {
            walletService.getWalletBalance(testEmail);
        });

        assertEquals("User not found", exception.getMessage());
    }
}
