package com.revibe.controller;

import com.revibe.dto.OrderDtos.OrderRequest;
import com.revibe.dto.OrderDtos.OrderResponse;
import com.revibe.dto.OrderDtos.OrderStatusRequest;
import com.revibe.security.UserPrincipal;
import com.revibe.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest req,
                                                @AuthenticationPrincipal UserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(req, me));
    }

    @GetMapping("/my-purchases")
    public List<OrderResponse> myPurchases(@AuthenticationPrincipal UserPrincipal me) {
        return orderService.myPurchases(me);
    }

    @GetMapping("/my-sales")
    public List<OrderResponse> mySales(@AuthenticationPrincipal UserPrincipal me) {
        return orderService.mySales(me);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return orderService.get(id, me);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest req,
                                      @AuthenticationPrincipal UserPrincipal me) {
        return orderService.updateStatus(id, req.status(), me);
    }
}
