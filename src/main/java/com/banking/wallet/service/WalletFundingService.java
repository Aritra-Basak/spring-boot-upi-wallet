package com.banking.wallet.service;

import com.banking.wallet.entity.Transaction;
import com.banking.wallet.constants.TransactionStatus;
import com.banking.wallet.entity.Wallet;
import com.banking.wallet.exception.WalletNotFoundException;
import com.banking.wallet.repository.TransactionRepository;
import com.banking.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletFundingService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    // Simulates an endpoint called by an external Payment Gateway webhook or deposit
    @Transactional(rollbackFor = Exception.class)
    public void addFundsFromBank(String upiId, BigDecimal amount, String bankReferenceId) {

        log.info("Received funding request for UPI: {}. Amount: ₹{}, Bank Ref: {}", upiId, amount, bankReferenceId);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("Funding failed: Invalid deposit amount ₹{} for UPI: {}", amount, upiId);
            throw new IllegalArgumentException("Deposit amount must be strictly positive");
        }

        // 1. Fetch and Lock the Wallet using the unique UPI ID
        Wallet wallet = walletRepository.findByUpiIdWithLock(upiId)
                .orElseThrow(() -> {
                    log.error("Funding failed: Wallet not found for UPI: {}", upiId);
                    return new WalletNotFoundException("Wallet not found or KYC not approved for UPI ID: " + upiId);
                });

        // 2. Add the Funds
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);

        // 3. Create the Ledger Entry (Double-Entry Bookkeeping)
        Transaction depositTx = new Transaction();
        depositTx.setSenderWalletId("SYSTEM_EXTERNAL_BANK"); // Indicates money entered the ecosystem
        depositTx.setReceiverWalletId(wallet.getWalletId()); // Internal DB UUID
        depositTx.setAmount(amount);
        depositTx.setStatus(TransactionStatus.SUCCESS);
        depositTx.setTransactionRemarks("External Bank Deposit. Ref: " + bankReferenceId);

        transactionRepository.save(depositTx);

        log.info("Successfully funded ₹{} to UPI: {}. Ledger Transaction ID: {}", amount, upiId, depositTx.getId());
    }
}