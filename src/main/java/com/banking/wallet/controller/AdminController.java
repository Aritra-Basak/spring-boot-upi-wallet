package com.banking.wallet.controller;

import com.banking.wallet.service.KycAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/kyc")
@RequiredArgsConstructor
public class AdminController {

    private final KycAdminService kycAdminService;

    @PostMapping("/{kycId}/approve")
    public ResponseEntity<String> approveKyc(@PathVariable Long kycId) {
        String response = kycAdminService.approveKycAndActivateWallet(kycId, "Documents look good");
        return ResponseEntity.ok(response);
    }
}