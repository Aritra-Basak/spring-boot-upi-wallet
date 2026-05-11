package com.banking.wallet.service;

import com.banking.wallet.entity.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferOrchestrator {

    private final WalletService walletService;

    // Notice: NO @Transactional annotation here!
    // If it fails, we handle the refund manually instead of relying on a database rollback.
    public void executeDistributedTransferSimulation(String senderUpiId, String receiverUpiId, BigDecimal amount) {

        log.info("Orchestrating distributed transfer of ₹{} from {} to {}", amount, senderUpiId, receiverUpiId);

        // Step 1: Debit the sender immediately and COMMIT. (Releases the lock immediately!)
        Transaction pendingTx = walletService.debitSender(senderUpiId, receiverUpiId, amount);
        log.info("Debit successful. Ledger ID: {}. Attempting to contact receiver bank...", pendingTx.getId());

        try {
            // Step 2: Simulate External Network Call
            simulateExternalBankNetwork();

            // (If success, you would call walletService.creditReceiver here and update status to SUCCESS)

        } catch (Exception e) {
            log.error("External bank failed. Triggering Saga Compensation workflow...");

            // Step 3: Mark the original transaction as FAILED
            walletService.markTransactionFailed(pendingTx.getId(), e.getMessage());

            // Step 4: Issue the reverse credit (Refund) back to the sender
            walletService.refundSender(senderUpiId, amount, pendingTx.getId());

            throw new RuntimeException("Receiver bank timeout. ₹" + amount + " has been refunded to your account.");
        }
    }

    private void simulateExternalBankNetwork() {
        log.warn("Simulating 504 Gateway Timeout from HDFC/SBI servers...");
        throw new RuntimeException("HTTP 504: Receiver Bank Unreachable");
    }
}