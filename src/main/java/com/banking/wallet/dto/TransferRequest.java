package com.banking.wallet.dto;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Data;
import java.math.BigDecimal;

import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@FieldDefaults(level= AccessLevel.PRIVATE)
public class TransferRequest {
    @NotBlank(message = "Sender UPI ID is required")
    @Pattern(regexp = "^\\d{10}@upi$", message = "Invalid UPI ID format")
    String senderUpiId;

    @NotBlank(message = "Receiver UPI ID is required")
    @Pattern(regexp = "^\\d{10}@upi$", message = "Invalid UPI ID format")
    String receiverUpiId;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    BigDecimal amount;
}
