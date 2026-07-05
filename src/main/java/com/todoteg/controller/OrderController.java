package com.todoteg.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.todoteg.dto.ErrorResponse;
import com.todoteg.dto.OrderCreateRequest;
import com.todoteg.dto.OrderDetailResponse;
import com.todoteg.model.OrderStatus;
import com.todoteg.model.UserProfile;
import com.todoteg.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class OrderController {
    
    private final OrderService orderService;
    
    /**
     * POST /user/order/ - Crear nueva orden ("pagar después").
     * La cuenta sale del token y el estado siempre nace PENDING:
     * una orden solo pasa a PROCESSING cuando un pago verificado lo confirma.
     */
    @PostMapping("/order")
    public ResponseEntity<Void> createOrder(
            Authentication authentication,
            @Valid @RequestBody OrderCreateRequest request) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        // Pay-later: la orden se coloca ya; si necesita coordinación (digital
        // o a convenir), se abre el chat en el acto.
        orderService.createOrder(user.getId(), request, OrderStatus.PENDING, true);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
    
    /**
     * GET /user/orders/ - Listar órdenes del usuario autenticado
     * Soporta filtros por fecha y estado
     */
    @GetMapping("/orders")
    public ResponseEntity<Page<OrderDetailResponse>> getUserOrders(
            Authentication authentication,
            @RequestParam(required = false) String statusOrder,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rangeDate_after,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rangeDate_before,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(name = "page_size", defaultValue = "8") int pageSize) {
        
        UserProfile user = (UserProfile) authentication.getPrincipal();
        Pageable pageable = PageRequest.of(page, pageSize);
        
        OrderStatus status = null;
        if (statusOrder != null && !statusOrder.isEmpty() && !statusOrder.equalsIgnoreCase("ALL")) {
            status = OrderStatus.fromString(statusOrder);
        }
        
        Page<OrderDetailResponse> orders = orderService.getUserOrders(
                user.getId(), status, rangeDate_after, rangeDate_before, pageable
        );
        
        return ResponseEntity.ok(orders);
    }
    
    /**
     * GET /user/orders/{orderId} - Detalle de una orden del usuario autenticado.
     * Responde 404 si la orden no existe o no pertenece al usuario.
     */
    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderDetailResponse> getUserOrderById(
            Authentication authentication,
            @PathVariable Long orderId) {

        UserProfile user = (UserProfile) authentication.getPrincipal();
        return ResponseEntity.ok(orderService.getUserOrderById(user.getId(), orderId));
    }

    /**
     * Manejo global de errores de formato de fecha
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleDateFormatException(
            MethodArgumentTypeMismatchException ex) {
        
        String message = "Formato de fecha inválido. Use el formato: YYYY-MM-DD (ejemplo: 2024-01-15)";
        return ResponseEntity.badRequest().body(new ErrorResponse(message));
    }
}