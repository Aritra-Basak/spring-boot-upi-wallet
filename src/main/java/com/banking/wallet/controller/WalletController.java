package com.banking.wallet.controller;

import com.banking.wallet.dto.TransferRequest;
import com.banking.wallet.service.TransferOrchestrator;
import com.banking.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final TransferOrchestrator orchestrator;

    @PostMapping("/transfer")
    public ResponseEntity<String> processTransfer(@Valid @RequestBody TransferRequest request) {

        walletService.transferMoney(
                request.getSenderUpiId(),
                request.getReceiverUpiId(),
                request.getAmount()
        );

        return ResponseEntity.ok("Transaction completed successfully");
    }

    @PostMapping("/simulate-failure")
    public ResponseEntity<String> simulateFailedTransfer(@Valid @RequestBody TransferRequest request) {
        try {
            orchestrator.executeDistributedTransferSimulation(
                    request.getSenderUpiId(),
                    request.getReceiverUpiId(),
                    request.getAmount()
            );
            return ResponseEntity.ok("Transfer successful.");
        } catch (RuntimeException ex) {
            return ResponseEntity.ok(ex.getMessage());
        }
    }
}