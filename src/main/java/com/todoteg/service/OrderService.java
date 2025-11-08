package com.todoteg.service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.todoteg.dto.DetailProductRequest;
import com.todoteg.dto.OrderCreateRequest;
import com.todoteg.dto.OrderDetailResponse;
import com.todoteg.dto.OrderUserDTO;
import com.todoteg.dto.ShoppingItemDTO;
import com.todoteg.model.Account;
import com.todoteg.model.DetailOrder;
import com.todoteg.model.Order;
import com.todoteg.model.Product;
import com.todoteg.model.UserProfile;
import com.todoteg.repository.AccountRepository;
import com.todoteg.repository.DetailOrderRepository;
import com.todoteg.repository.OrderRepository;
import com.todoteg.repository.ProductRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final DetailOrderRepository detailOrderRepository;
    private final AccountRepository accountRepository;
    private final ProductRepository productRepository;
    
    @Transactional
    public void createOrder(OrderCreateRequest request) {
        Account account = accountRepository.findById(request.getAccount())
                .orElseThrow(() -> new RuntimeException("Account not found"));
        
        Order order = new Order();
        order.setAccount(account);
        order.setAmount(request.getAmount());
        order.setStatus(request.getStatus());
        order.setDate(LocalDate.now());
        
        order = orderRepository.save(order);
        
        // Crear detalles de orden
        for (DetailProductRequest detail : request.getShopping()) {
            Product product = productRepository.findById(detail.getProduct())
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            
            if (product.getStock() < detail.getQuantity()) {
                throw new RuntimeException(
                    "Stock insuficiente para el producto: " + product.getTitle() + 
                    ". Disponible: " + product.getStock() + 
                    ", Solicitado: " + detail.getQuantity()
                );
            }
            
            // Actualizar stock del producto
            int newStock = product.getStock() - detail.getQuantity();
            product.setStock(newStock);
            productRepository.save(product);
            
            DetailOrder detailOrder = new DetailOrder();
            detailOrder.setOrder(order);
            detailOrder.setProduct(product);
            detailOrder.setQuantity(detail.getQuantity());
            detailOrder.setPrice(detail.getPrice());
            
            detailOrderRepository.save(detailOrder);
        }
    }
    
    public Page<OrderDetailResponse> getUserOrders(Long userId, String status, 
                                                    LocalDate startDate, LocalDate endDate, 
                                                    Pageable pageable) {
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        
        Page<Order> orders = orderRepository.findByAccountWithFilters(
                account.getId(), status, startDate, endDate, pageable
        );
        
        return orders.map(this::convertToOrderDetailResponse);
    }
    
    private OrderDetailResponse convertToOrderDetailResponse(Order order) {
        List<DetailOrder> details = detailOrderRepository.findByOrderId(order.getId());
        
        List<ShoppingItemDTO> shoppingItems = details.stream().map(detail -> {
            ShoppingItemDTO item = new ShoppingItemDTO();
            item.setTitle(detail.getProduct().getTitle());
            item.setPrice(detail.getProduct().getPrice().toString());
            item.setQuantity(detail.getQuantity());
            item.setSize(detail.getSize());
            item.setColor(detail.getColor());
            item.setPriceXquantity(detail.getPrice());
            return item;
        }).collect(Collectors.toList());
        
        UserProfile user = order.getAccount().getUser();
        OrderUserDTO userDTO = new OrderUserDTO();
        userDTO.setName(user.getName());
        userDTO.setPhoneNumber(user.getPhoneNumber());
        userDTO.setAddress(order.getAccount().getAddress() != null ? 
                order.getAccount().getAddress().toString() : "");
        
        OrderDetailResponse response = new OrderDetailResponse();
        response.setId(order.getId());
        response.setShopping(shoppingItems);
        response.setUser(userDTO);
        response.setAmount(order.getAmount());
        response.setDate(order.getDate());
        response.setStatus(order.getStatus());
        
        return response;
    }
}