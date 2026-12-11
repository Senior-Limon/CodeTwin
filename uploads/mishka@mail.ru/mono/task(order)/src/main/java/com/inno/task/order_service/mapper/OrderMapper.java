package com.inno.task.order_service.mapper;

import com.inno.task.order_service.dto.CreateOrderRequest;
import com.inno.task.order_service.dto.OrderItemDto;
import com.inno.task.order_service.dto.OrderResponse;
import com.inno.task.order_service.dto.UserDto;
import com.inno.task.order_service.entity.Order;
import com.inno.task.order_service.entity.OrderItem;
import org.mapstruct.*;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    // Map basic order fields, ignore items (we set them manually in service)
    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "totalPrice", ignore = true)
    @Mapping(target = "deleted", constant = "false")
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Order toEntity(CreateOrderRequest request);

    // Map order item fields, ignore relations (we set them manually)
    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "item", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    OrderItem toItemEntity(OrderItemDto dto);

    // Map order to response with user info
    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", source = "order.id")
    @Mapping(target = "items", qualifiedByName = "mapItems")
    OrderResponse toResponse(Order order, UserDto user);

    @Named("mapItems")
    default List<OrderItemDto> mapItems(List<OrderItem> items) {
        if (items == null) return List.of();
        return items.stream()
                .map(this::toItemDto)
                .collect(Collectors.toList());
    }

    default OrderItemDto toItemDto(OrderItem orderItem) {
        if (orderItem == null) return null;
        OrderItemDto dto = new OrderItemDto();
        dto.setItemId(orderItem.getItem().getId());
        dto.setQuantity(orderItem.getQuantity());
        return dto;
    }
}