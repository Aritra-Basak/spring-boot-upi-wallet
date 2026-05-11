package com.banking.wallet.controller;

import com.banking.wallet.service.WalletFundingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class FundingController {

    private final WalletFundingService fundingService;

    @PostMapping("/fund")
    public ResponseEntity<String> fundWallet(
            @RequestParam String upiId,
            @RequestParam BigDecimal amount,
            @RequestParam String bankReferenceId) {

        fundingService.addFundsFromBank(upiId, amount, bankReferenceId);
        return ResponseEntity.ok("₹" + amount + " successfully added to wallet linked with UPI: " + upiId);
    }
}