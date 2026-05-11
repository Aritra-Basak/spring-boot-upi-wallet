package com.banking.wallet.service;

import com.banking.wallet.entity.Transaction;
import com.banking.wallet.constants.TransactionStatus;
import com.banking.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionAuditService {

    private final TransactionRepository transactionRepository;

    // REQUIRES_NEW ensures this ledger entry is saved immediately and won't be erased when the parent transaction rolls back.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedTransaction(String senderWalletId, String receiverUpiId, BigDecimal amount, String errorMsg) {

        Transaction failedTx = new Transaction();
        failedTx.setSenderWalletId(senderWalletId);
        failedTx.setReceiverWalletId(receiverUpiId);
        failedTx.setAmount(amount);
        failedTx.setStatus(TransactionStatus.FAILED);
        failedTx.setTransactionRemarks("Transfer Failed: " + errorMsg);

        transactionRepository.save(failedTx);
        log.info("Persisted FAILED ledger entry for audit trail.");
    }
}