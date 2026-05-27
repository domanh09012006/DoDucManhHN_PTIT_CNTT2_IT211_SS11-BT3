package com.attraction.session11_bai03.cart.repository;

import com.attraction.session11_bai03.cart.model.Product;

import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(Long id);
}

