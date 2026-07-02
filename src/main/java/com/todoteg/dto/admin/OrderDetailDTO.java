package com.todoteg.dto.admin;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDetailDTO {
    private Long id;
    private Double amount;
    private LocalDateTime date;
    private String status;

    // Snapshot de la dirección de envío al momento de la compra
    private String shippingAddress;

    // Cliente que realizó la orden
    private CustomerBasicDTO customer;
    
    // Productos en la orden
    private List<OrderItemDTO> items;
}