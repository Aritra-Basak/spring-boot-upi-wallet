package com.banking.wallet.service;

import com.banking.wallet.constants.TransactionStatus;
import com.banking.wallet.entity.Transaction;
import com.banking.wallet.entity.Wallet;
import com.banking.wallet.exception.InsufficientBalanceException;
import com.banking.wallet.exception.WalletNotFoundException;
import com.banking.wallet.repository.TransactionRepository;
import com.banking.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionAuditService auditService;

    @Transactional(rollbackFor = Exception.class)
    public void transferMoney(String senderUpiId, String receiverUpiId, BigDecimal amount) {
        log.info("Initiating transfer of ₹{} from UPI: {} to UPI: {}", amount, senderUpiId, receiverUpiId);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("Transfer failed: Amount ₹{} is invalid.", amount);
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }

        // Fetch and Lock both wallets using the unique UPI ID
        Wallet sender = walletRepository.findByUpiIdWithLock(senderUpiId)
                .orElseThrow(() -> {
                    log.error("Transfer failed: Sender wallet not found for UPI: {}", senderUpiId);
                    return new WalletNotFoundException("Sender wallet not found for UPI ID: " + senderUpiId);
                });

        Wallet receiver = walletRepository.findByUpiIdWithLock(receiverUpiId)
                .orElseThrow(() -> {
                    log.error("Transfer failed: Receiver wallet not found for UPI: {}", receiverUpiId);
                    return new WalletNotFoundException("Receiver wallet not found for UPI ID: " + receiverUpiId);
                });

        // Business Validation
        if (sender.getBalance().compareTo(amount) < 0) {
            log.error("Transfer failed: {} has insufficient balance (Current: ₹{}, Attempted: ₹{})",
                    senderUpiId, sender.getBalance(), amount);
            throw new InsufficientBalanceException("Transfer failed: Insufficient funds in sender's wallet.");
        }

        // Deduct and Credit
        sender.setBalance(sender.getBalance().subtract(amount));
        receiver.setBalance(receiver.getBalance().add(amount));

        walletRepository.save(sender);
        walletRepository.save(receiver);

        //Record Immutable Ledger Entry
        Transaction tx = new Transaction();
        tx.setSenderWalletId(sender.getWalletId());
        tx.setReceiverWalletId(receiver.getWalletId());
        tx.setAmount(amount);
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setTransactionRemarks("UPI Transfer from " + senderUpiId + " to " + receiverUpiId);

        transactionRepository.save(tx);

        log.info("Transfer successful. Ledger Transaction ID: {}", tx.getId());
    }

    // 1. The Debit
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Transaction debitSender(String senderUpiId, String receiverUpiId, BigDecimal amount) {
        Wallet sender = walletRepository.findByUpiIdWithLock(senderUpiId)
                .orElseThrow(() -> new WalletNotFoundException("Sender not found"));

        if (sender.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient funds.");
        }

        sender.setBalance(sender.getBalance().subtract(amount));
        walletRepository.save(sender);

        Transaction tx = new Transaction();
        tx.setSenderWalletId(sender.getWalletId());
        tx.setReceiverWalletId(receiverUpiId); // Just storing the UPI string for the pending log
        tx.setAmount(amount);
        tx.setStatus(TransactionStatus.PENDING);
        tx.setTransactionRemarks("Money debited, waiting for receiver bank confirmation.");

        return transactionRepository.save(tx);
    }

    // 2. The Compensating Refund
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void refundSender(String senderUpiId, BigDecimal amount, Long failedTransactionId) {
        Wallet sender = walletRepository.findByUpiIdWithLock(senderUpiId)
                .orElseThrow(() -> new RuntimeException("CRITICAL: Sender not found for refund!"));

        sender.setBalance(sender.getBalance().add(amount));
        walletRepository.save(sender);

        Transaction refundTx = new Transaction();
        refundTx.setSenderWalletId("SYSTEM_REVERSAL");
        refundTx.setReceiverWalletId(sender.getWalletId());
        refundTx.setAmount(amount);
        refundTx.setStatus(TransactionStatus.REFUNDED);
        refundTx.setTransactionRemarks("Refund for failed transaction Ref: " + failedTransactionId);

        transactionRepository.save(refundTx);
        log.info("Compensating refund completed for UPI: {}", senderUpiId);
    }

    // 3. Mark Original as Failed
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markTransactionFailed(Long transactionId, String reason) {
        Transaction tx = transactionRepository.findById(transactionId).orElseThrow();
        tx.setStatus(TransactionStatus.FAILED);
        tx.setTransactionRemarks("Failed: " + reason);
        transactionRepository.save(tx);
    }
}