
package com.attraction.session11_bai03.cart.service;

import com.attraction.session11_bai03.cart.model.CartItem;
import com.attraction.session11_bai03.cart.model.Product;
import com.attraction.session11_bai03.cart.model.ShoppingCart;
import com.attraction.session11_bai03.cart.repository.CartRepository;
import com.attraction.session11_bai03.cart.repository.ProductRepository;

import java.util.Optional;

public class ShoppingCartService {
    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        validateQuantity(quantity);
        Product product = getProductOrThrow(productId);

        ShoppingCart cart = cartRepository.findByUserId(userId).orElseGet(() -> new ShoppingCart(userId));
        CartItem existingItem = cart.getItemByProductId(productId);

        if (existingItem == null) {
            ensureStock(product, quantity);
            CartItem newItem = new CartItem(productId, product.getName(), product.getPrice(), quantity);
            cart.getItems().add(newItem);
        } else {
            int newQuantity = existingItem.getQuantity() + quantity;
            ensureStock(product, newQuantity);
            existingItem.setQuantity(newQuantity);
            existingItem.setUnitPrice(product.getPrice());
            existingItem.setProductName(product.getName());
        }

        cart.recalculateTotal();
        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        validateQuantity(newQuantity);
        Product product = getProductOrThrow(productId);

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Cart not found for user: " + userId));

        CartItem existingItem = cart.getItemByProductId(productId);
        if (existingItem == null) {
            throw new IllegalStateException("Product not found in cart: " + productId);
        }

        ensureStock(product, newQuantity);
        existingItem.setQuantity(newQuantity);
        existingItem.setUnitPrice(product.getPrice());
        existingItem.setProductName(product.getName());

        cart.recalculateTotal();
        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Cart not found for user: " + userId));

        CartItem existingItem = cart.getItemByProductId(productId);
        if (existingItem == null) {
            throw new IllegalStateException("Product not found in cart: " + productId);
        }

        Optional<Product> product = productRepository.findById(productId);
        if (product.isEmpty()) {
            // Product no longer exists, but the cart item should still be removable.
        }

        cart.getItems().remove(existingItem);
        cart.recalculateTotal();
        return cartRepository.save(cart);
    }

    private Product getProductOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
    }

    private void ensureStock(Product product, int requestedQuantity) {
        if (product.getStock() < requestedQuantity) {
            throw new IllegalArgumentException("Insufficient stock for product: " + product.getId());
        }
    }
}

