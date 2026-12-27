package io.github.gabrielcunha.orderevents.api;

import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@RequestBody @Valid OrderRequest orderRequest) {
        Order newOrder = orderRequest.pending();
        orderService.create(newOrder);
        return OrderResponse.fromOrder(newOrder);
    }
}
