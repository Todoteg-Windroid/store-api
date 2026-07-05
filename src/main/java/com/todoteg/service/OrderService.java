package com.todoteg.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.todoteg.dto.DetailProductRequest;
import com.todoteg.dto.OrderCreateRequest;
import com.todoteg.dto.OrderDetailResponse;
import com.todoteg.dto.OrderUserDTO;
import com.todoteg.dto.ShoppingItemDTO;
import com.todoteg.exception.ResourceNotFoundException;
import com.todoteg.model.Account;
import com.todoteg.model.Address;
import com.todoteg.model.DeliveryMethod;
import com.todoteg.model.DetailOrder;
import com.todoteg.model.Order;
import com.todoteg.model.OrderStatus;
import com.todoteg.model.Product;
import com.todoteg.model.UserProfile;
import com.todoteg.repository.AccountRepository;
import com.todoteg.repository.AddressRepository;
import com.todoteg.repository.DetailOrderRepository;
import com.todoteg.repository.OrderRepository;
import com.todoteg.repository.ProductRepository;
import com.todoteg.repository.UserProfileRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final DetailOrderRepository detailOrderRepository;
    private final AccountRepository accountRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final com.todoteg.repository.ProductVariantRepository variantRepository;
    private final UserProfileRepository userRepository;
    private final CloudinaryService cloudinaryService;
    private final NotificationService notificationService;
    private final ChatNotificationService chatNotificationService;

    /** Formas de entrega que ofrece ESTA tienda (config, separadas por coma). */
    @org.springframework.beans.factory.annotation.Value("${store.delivery-methods}")
    private String deliveryMethodsConfig;

    /**
     * Crea una orden para el usuario autenticado. La cuenta sale del JWT,
     * el precio de cada ítem se lee de la BD (nunca del cliente) y el
     * estado inicial lo decide el servidor.
     *
     * @param notifyCoordination si true, dispara el mensaje de chat de
     *        coordinación (digital / a convenir). El flujo de PayPal pasa
     *        false acá y notifica recién cuando el pago se confirma.
     */
    @Transactional
    public Order createOrder(Long userId, OrderCreateRequest request, OrderStatus initialStatus,
                             boolean notifyCoordination) {
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta no encontrada para el usuario"));

        // Pre-cargar variantes para saber si el carrito necesita entrega física
        // ANTES de tocar stock o crear la orden (así la validación falla limpio).
        List<com.todoteg.model.ProductVariant> variants = new java.util.ArrayList<>();
        boolean cartRequiresShipping = false;
        for (DetailProductRequest detail : request.getShopping()) {
            com.todoteg.model.ProductVariant variant = variantRepository.findById(detail.getProduct())
                    .orElseThrow(() -> new ResourceNotFoundException("Variante no encontrada: " + detail.getProduct()));
            variants.add(variant);
            if (Boolean.TRUE.equals(variant.getProduct().getRequiresShipping())) {
                cartRequiresShipping = true;
            }
        }

        // Resolver y validar la forma de entrega contra el contenido del carrito.
        DeliveryMethod deliveryMethod = DeliveryMethod.fromString(request.getDeliveryMethod());
        Address shippingAddress = null;
        if (cartRequiresShipping) {
            if (deliveryMethod == null) {
                throw new IllegalArgumentException("Elegí una forma de entrega para tu pedido.");
            }
            if (!offeredDeliveryMethods().contains(deliveryMethod)) {
                throw new IllegalArgumentException("La tienda no ofrece esa forma de entrega.");
            }
            // Solo el envío a domicilio necesita dirección; el resto se coordina.
            if (deliveryMethod.requiresAddress()) {
                shippingAddress = resolveAddress(request.getAddressId(), account.getId());
                if (shippingAddress == null) {
                    throw new IllegalArgumentException("Seleccioná una dirección de envío para tu pedido.");
                }
            }
        } else {
            // Carrito 100% digital: no hay nada que entregar físicamente.
            deliveryMethod = null;
        }

        Order order = new Order();
        order.setAccount(account);
        order.setStatus(initialStatus);
        order.setDate(LocalDateTime.now());
        order.setDeliveryMethod(deliveryMethod);
        if (shippingAddress != null) {
            order.setShippingAddress(shippingAddress.getFormattedAddress());
        }

        order = orderRepository.save(order);

        double total = 0.0;
        List<DetailProductRequest> details = request.getShopping();
        for (int i = 0; i < variants.size(); i++) {
            com.todoteg.model.ProductVariant variant = variants.get(i);
            DetailProductRequest detail = details.get(i);

            if (variant.getStock() < detail.getQuantity()) {
                throw new RuntimeException(
                    "Stock insuficiente para el producto: " + variant.getProduct().getTitle() +
                    ". Disponible: " + variant.getStock() +
                    ", Solicitado: " + detail.getQuantity()
                );
            }

            // Actualizar stock de la variante
            variant.setStock(variant.getStock() - detail.getQuantity());
            variantRepository.save(variant);

            // Extraer datos antes de salir del contexto transaccional (product es lazy)
            Hibernate.initialize(variant.getProduct());
            String productTitle = variant.getProduct().getTitle();
            String variantDesc = variant.getOptions().stream()
                    .map(opt -> opt.getValue())
                    .reduce((a, b) -> a + " / " + b)
                    .orElse("variante");
            notificationService.checkAndNotifyStock(variant.getProduct().getId(), variant.getId(), productTitle, variantDesc, variant.getStock());

            // Precio unitario desde la BD × cantidad: el cliente jamás fija precios
            double linePrice = variant.getProduct().getPrice().doubleValue() * detail.getQuantity();
            total += linePrice;

            DetailOrder detailOrder = new DetailOrder();
            detailOrder.setOrder(order);
            detailOrder.setVariant(variant);
            detailOrder.setQuantity(detail.getQuantity());
            detailOrder.setPrice(linePrice);

            detailOrderRepository.save(detailOrder);
        }

        order.setAmount(total);
        order = orderRepository.save(order);

        notificationService.notifyOrderCreated(order.getId(), account.getUser().getName(), order.getAmount());

        if (notifyCoordination) {
            chatNotificationService.notifyDeliveryCoordination(order);
        }
        return order;
    }

    /** Resuelve la dirección elegida (validando propiedad) o la predeterminada. */
    private Address resolveAddress(Long addressId, Long accountId) {
        if (addressId != null) {
            return addressRepository.findByIdAndAccountId(addressId, accountId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "La dirección no existe o no pertenece a la cuenta"));
        }
        return addressRepository.findFirstByAccountIdAndIsDefaultTrue(accountId).orElse(null);
    }

    /** Métodos de entrega que la tienda ofrece, parseados desde configuración. */
    private java.util.Set<DeliveryMethod> offeredDeliveryMethods() {
        return java.util.Arrays.stream(deliveryMethodsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(DeliveryMethod::fromString)
                .collect(Collectors.toSet());
    }

    /**
     * Cancela una orden y devuelve el stock reservado. Se usa cuando el
     * usuario abandona un checkout de pago y crea uno nuevo.
     */
    @Transactional
    public void cancelOrderAndRestoreStock(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) return;
        List<DetailOrder> details = detailOrderRepository.findByOrderId(order.getId());
        for (DetailOrder detail : details) {
            com.todoteg.model.ProductVariant variant = detail.getVariant();
            variant.setStock(variant.getStock() + detail.getQuantity());
            variantRepository.save(variant);
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
    }
    
    public Page<OrderDetailResponse> getUserOrders(Long userId, OrderStatus status, 
                                                    LocalDate startDate, LocalDate endDate, 
                                                    Pageable pageable) {
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        
        LocalDateTime start = startDate != null ? startDate.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0);
        LocalDateTime end = endDate != null ? endDate.atTime(23, 59, 59) : LocalDateTime.of(2099, 12, 31, 23, 59, 59);
        Page<Order> orders = orderRepository.findByAccountWithFilters(
                account.getId(), status, start, end, pageable
        );
        
        return orders.map(this::convertToOrderDetailResponse);
    }
    
    /**
     * Detalle de una orden del usuario autenticado.
     * Valida propiedad: la orden debe pertenecer a la cuenta del usuario.
     */
    @Transactional(readOnly = true)
    public OrderDetailResponse getUserOrderById(Long userId, Long orderId) {
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta no encontrada para el usuario"));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Orden no encontrada con ID: " + orderId));

        if (!order.getAccount().getId().equals(account.getId())) {
            throw new ResourceNotFoundException("Orden no encontrada con ID: " + orderId);
        }

        return convertToOrderDetailResponse(order);
    }

    private OrderDetailResponse convertToOrderDetailResponse(Order order) {
        List<DetailOrder> details = detailOrderRepository.findByOrderId(order.getId());
        
        List<ShoppingItemDTO> shoppingItems = details.stream().map(detail -> {
            ShoppingItemDTO item = new ShoppingItemDTO();
            item.setTitle(detail.getVariant().getProduct().getTitle());
            item.setSlug(detail.getVariant().getProduct().getSlug());
            
            if (detail.getVariant().getImageUrl() != null) {
                item.setImage(detail.getVariant().getImageUrl());
            } else if (!detail.getVariant().getProduct().getImages().isEmpty()) {
                item.setImage(cloudinaryService.getImageUrl(detail.getVariant().getProduct().getImages().iterator().next().getImage()));
            }
            
            item.setPrice(detail.getVariant().getProduct().getPrice().toString());
            item.setQuantity(detail.getQuantity());
            
            String optionsStr = detail.getVariant().getOptions().stream()
                    .map(com.todoteg.model.VariantOption::getValue)
                    .collect(Collectors.joining(", "));
            item.setVariantDetails(optionsStr);
            
            item.setPriceXquantity(detail.getPrice());
            return item;
        }).collect(Collectors.toList());
        
        UserProfile user = order.getAccount().getUser();
        OrderUserDTO userDTO = new OrderUserDTO();
        userDTO.setName(user.getName());
        userDTO.setPhoneNumber(user.getPhoneNumber());
        // Snapshot inmutable tomado al crear la orden. Sin fallback a la
        // dirección actual: una orden histórica jamás debe "cambiar" de
        // destino. Las órdenes previas al refactor se completan vía backfill SQL.
        userDTO.setAddress(order.getShippingAddress() != null ? order.getShippingAddress() : "");
        
        OrderDetailResponse response = new OrderDetailResponse();
        response.setId(order.getId());
        response.setShopping(shoppingItems);
        response.setUser(userDTO);
        response.setAmount(order.getAmount());
        response.setDate(order.getDate());
        response.setStatus(order.getStatus());
        if (order.getDeliveryMethod() != null) {
            response.setDeliveryMethod(order.getDeliveryMethod().name());
            response.setDeliveryMethodLabel(order.getDeliveryMethod().getDescription());
        }
        
        return response;
    }
    
    
    /**
     * Buscar todas las órdenes con filtros opcionales
     */
    @Transactional(readOnly = true)
    public Page<Order> findAllOrders(String statusStr, Long userId, Pageable pageable) {
        OrderStatus status = null;
        if (statusStr != null && !statusStr.isEmpty() && !statusStr.equals("ALL")) {
            status = OrderStatus.fromString(statusStr);
        }

        Page<Order> page;
        if (status != null && userId != null) {
            page = orderRepository.findByStatusAndAccount_User_Id(status, userId, pageable);
        } else if (status != null) {
            page = orderRepository.findByStatus(status, pageable);
        } else if (userId != null) {
            page = orderRepository.findByAccount_User_Id(userId, pageable);
        } else {
            page = orderRepository.findAll(pageable);
        }

        // Initialize lazy shopping collections while still inside the transaction
        page.getContent().forEach(o -> Hibernate.initialize(o.getShopping()));
        return page;
    }
    
    /**
     * Buscar orden por ID
     */
    @Transactional(readOnly = true)
    public Order findById(Long id) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Orden no encontrada con ID: " + id));
        // Initialize lazy collections while still inside the transaction
        Hibernate.initialize(order.getShopping());
        order.getShopping().forEach(detail -> {
            Hibernate.initialize(detail.getVariant());
            Hibernate.initialize(detail.getVariant().getOptions());
            Hibernate.initialize(detail.getVariant().getProduct());
            Hibernate.initialize(detail.getVariant().getProduct().getImages());
        });
        return order;
    }
    
    /**
     * Buscar órdenes de un usuario específico
     */
    @Transactional(readOnly = true)
    public Page<Order> findOrdersByUserId(Long userId, Pageable pageable) {
        // Verificar que el usuario existe
        userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));
        
        Page<Order> page = orderRepository.findByAccount_User_Id(userId, pageable);
        // Initialize lazy shopping collections while still inside the transaction
        page.getContent().forEach(o -> Hibernate.initialize(o.getShopping()));
        return page;
    }
    
    /**
     * Actualizar estado de una orden
     */
    @Transactional
    public Order updateOrderStatus(Long id, String statusStr) {
        Order order = findById(id);
        
        OrderStatus status;
        try {
            status = OrderStatus.fromString(statusStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado inválido: " + statusStr);
        }
        
        order.setStatus(status);
        Order saved = orderRepository.save(order);
        Hibernate.initialize(saved.getShopping());

        Long customerId = saved.getAccount().getUser().getId();
        notificationService.notifyOrderStatusChanged(saved.getId(), customerId, status);

        return saved;
    }
    
    // Removing unused isValidStatus method as we rely on enum valueOf
    
    
}