package com.banking.wallet.entity;

import com.banking.wallet.constants.KycDocumentType;
import com.banking.wallet.constants.KycStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Entity
@Data
@FieldDefaults(level= AccessLevel.PRIVATE)
public class KycDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(unique = true, nullable = false, length = 10)
    String mobileNumber;

    @Column(nullable = false, unique = true)
    String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    KycDocumentType documentType;

    @Column(nullable = false)
    String documentNumber;

    @Column(nullable = false)
    String documentFilePath; // The reference to the saved file

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    KycStatus status = KycStatus.PENDING;

     LocalDateTime uploadedAt = LocalDateTime.now();

     LocalDateTime verifiedAt;
}