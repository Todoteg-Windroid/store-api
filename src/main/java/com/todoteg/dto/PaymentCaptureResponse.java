package com.todoteg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCaptureResponse {
    /** ID de la orden local ya confirmada. */
    private Long orderId;
    private String status;
}
