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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CreditService {

    private final CreditAccountRepository creditAccountRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public CreditService(CreditAccountRepository creditAccountRepository,
                         UserRepository userRepository,
                         WalletRepository walletRepository,
                         TransactionRepository transactionRepository) {
        this.creditAccountRepository = creditAccountRepository;
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public CreditDtos.CreditAccountResponse createCreditLine(String email, CreditDtos.CreateCreditRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if (request.creditLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Credit limit must be greater than zero!");
        }

        CreditAccount creditAccount = new CreditAccount(user, "USD", request.creditLimit(), request.interestRate());
        creditAccountRepository.save(creditAccount);

        return mapToResponse(creditAccount);
    }

    public List<CreditDtos.CreditAccountResponse> getCreditAccounts(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        List<CreditAccount> accounts = creditAccountRepository.findByUserId(user.getId());
        
        return accounts.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public String payCreditLine(String email, Long creditAccountId, CreditDtos.PayCreditRequest request) {
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero!");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        
        WalletAccount userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        CreditAccount creditAccount = creditAccountRepository.findById(creditAccountId)
                .orElseThrow(() -> new RuntimeException("Credit account not found!"));

        if (!creditAccount.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("You do not own this credit account!");
        }

        if (userWallet.getBalance().compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient funds in wallet to make payment!");
        }

        // The user makes a payment, so their wallet balance goes down
        userWallet.setBalance(userWallet.getBalance().subtract(request.amount()));
        
        // The credit account balance goes up (towards 0 if it was negative)
        creditAccount.setOutstandingBalance(creditAccount.getOutstandingBalance().add(request.amount()));

        walletRepository.save(userWallet);
        creditAccountRepository.save(creditAccount);

        Transaction transaction = new Transaction(userWallet,
                creditAccount,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.TRANSFER); // Transferring from wallet to credit line to pay it off
        transactionRepository.save(transaction);

        return "Successfully paid $" + request.amount() + " towards your credit line!";
    }

    @Transactional
    public String purchaseWithCredit(String email, Long creditAccountId, String receiverEmail, CreditDtos.PayCreditRequest request) {
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Purchase amount must be greater than zero!");
        }

        if (email.equals(receiverEmail)) {
            throw new RuntimeException("You cannot transfer money to yourself!");
        }

        User sender = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Sender not found!"));
        
        User receiver = userRepository.findByEmail(receiverEmail)
                .orElseThrow(() -> new RuntimeException("Receiver not found!"));

        CreditAccount creditAccount = creditAccountRepository.findById(creditAccountId)
                .orElseThrow(() -> new RuntimeException("Credit account not found!"));

        if (!creditAccount.getUser().getId().equals(sender.getId())) {
            throw new RuntimeException("You do not own this credit account!");
        }

        WalletAccount receiverWallet = walletRepository.findByUser(receiver)
                .orElseThrow(() -> new RuntimeException("Receiver wallet not found!"));

        BigDecimal availableCredit = creditAccount.getCreditLimit().add(creditAccount.getOutstandingBalance());
        if (availableCredit.compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient available credit!");
        }

        // Deduct from credit (outstandingBalance becomes more negative)
        creditAccount.setOutstandingBalance(creditAccount.getOutstandingBalance().subtract(request.amount()));
        // Add to receiver's wallet
        receiverWallet.setBalance(receiverWallet.getBalance().add(request.amount()));

        creditAccountRepository.save(creditAccount);
        walletRepository.save(receiverWallet);

        Transaction transaction = new Transaction(creditAccount,
                receiverWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.TRANSFER);
        transactionRepository.save(transaction);

        return "Successfully purchased/transferred $" + request.amount() + " using credit line!";
    }

    private CreditDtos.CreditAccountResponse mapToResponse(CreditAccount account) {
        BigDecimal availableCredit = account.getCreditLimit().add(account.getOutstandingBalance()); // balance is <= 0 usually
        return new CreditDtos.CreditAccountResponse(
                account.getId(),
                account.getOutstandingBalance(),
                account.getCreditLimit(),
                account.getInterestRate(),
                availableCredit
        );
    }
}
