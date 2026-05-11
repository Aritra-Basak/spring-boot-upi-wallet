package com.banking.wallet.entity;

import com.banking.wallet.constants.TransactionStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.FetchProfile;


import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@FieldDefaults(level= AccessLevel.PRIVATE)
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
     Long id;
     String senderWalletId;
     String receiverWalletId;
     BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
     TransactionStatus status; // SUCCESS, FAILED, PENDING
     LocalDateTime timestamp = LocalDateTime.now();
     String transactionRemarks;
}
