package com.banking.wallet.service;

import com.banking.wallet.entity.KycDetails;
import com.banking.wallet.constants.KycStatus;
import com.banking.wallet.entity.Wallet;
import com.banking.wallet.exception.WalletNotFoundException;
import com.banking.wallet.repository.KycRepository;
import com.banking.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class KycAdminService {

    private final KycRepository kycRepository;
    private final WalletRepository walletRepository;

    @Transactional(rollbackFor = Exception.class)
    public String approveKycAndActivateWallet(Long kycId, String adminRemarks) {

        // Fetch the Pending KYC
        KycDetails kyc = kycRepository.findById(kycId)
                .orElseThrow(() -> new RuntimeException("KYC record not found"));

        if (kyc.getStatus() == KycStatus.APPROVED) {
            throw new IllegalStateException("KYC is already approved.");
        }

        // Update KYC Status
        kyc.setStatus(KycStatus.APPROVED);
        kyc.setVerifiedAt(LocalDateTime.now());
        kycRepository.save(kyc);

        String generatedUpiId = kyc.getMobileNumber() + "@upi";

        Wallet newWallet = new Wallet();
        newWallet.setUserEmail(kyc.getUserEmail());
        newWallet.setMobileNumber(kyc.getMobileNumber());
        newWallet.setUpiId(generatedUpiId);
        newWallet.setBalance(BigDecimal.ZERO);

        walletRepository.save(newWallet);

        log.info("KYC approved for {}. Wallet generated. Assigned UPI ID: {}", kyc.getUserEmail(),generatedUpiId);
        return "KYC Approved and Wallet Activated successfully.";
    }
}