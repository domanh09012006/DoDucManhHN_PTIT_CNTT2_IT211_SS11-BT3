package com.attraction.session11_bai03.cart.repository;

import com.attraction.session11_bai03.cart.model.ShoppingCart;

import java.util.Optional;

public interface CartRepository {
    Optional<ShoppingCart> findByUserId(Long userId);

    ShoppingCart save(ShoppingCart cart);
}

