package com.todoteg.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.todoteg.model.OrderStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDetailResponse {
    private Long id;
    private List<ShoppingItemDTO> shopping;
    private OrderUserDTO user;
    private Double amount;
    private LocalDateTime date;
    private OrderStatus status;
    /** Código de la forma de entrega (SHIPPING/PICKUP/TO_ARRANGE) o null si es digital. */
    private String deliveryMethod;
    /** Etiqueta legible de la forma de entrega, o null. */
    private String deliveryMethodLabel;
}