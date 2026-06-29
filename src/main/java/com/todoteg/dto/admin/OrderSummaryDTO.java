package com.todoteg.dto.admin;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummaryDTO {
    private Long id;
    private Double amount;
    private LocalDateTime date;
    private String status;
    private Integer itemCount;
    
    private CustomerBasicDTO customer;
}