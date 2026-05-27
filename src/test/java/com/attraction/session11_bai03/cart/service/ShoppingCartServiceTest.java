package com.attraction.session11_bai03.cart.service;

import com.attraction.session11_bai03.cart.model.CartItem;
import com.attraction.session11_bai03.cart.model.Product;
import com.attraction.session11_bai03.cart.model.ShoppingCart;
import com.attraction.session11_bai03.cart.repository.CartRepository;
import com.attraction.session11_bai03.cart.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {
    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    private ShoppingCartService shoppingCartService;

    @BeforeEach
    void setUp() {
        shoppingCartService = new ShoppingCartService(productRepository, cartRepository);
    }

    @Test
    void addProductToCart_createsNewCartWhenMissing() {
        Long userId = 10L;
        Long productId = 1L;
        Product product = new Product(productId, "Keyboard", BigDecimal.valueOf(25.50), 10);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 2);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(userId, savedCart.getUserId());
        assertEquals(1, savedCart.getItems().size());
        assertEquals(BigDecimal.valueOf(51.0), savedCart.getTotal());
        assertEquals(savedCart.getTotal(), result.getTotal());
    }

    @Test
    void addProductToCart_addsNewItemToExistingCart() {
        Long userId = 11L;
        Long productId = 2L;
        Product product = new Product(productId, "Mouse", BigDecimal.valueOf(15.00), 6);

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(99L, "Headset", BigDecimal.valueOf(40.00), 1));
        cart.recalculateTotal();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(2, savedCart.getItems().size());
        assertEquals(BigDecimal.valueOf(85.00), savedCart.getTotal());
        assertEquals(savedCart.getTotal(), result.getTotal());
    }

    @Test
    void addProductToCart_incrementsExistingItemQuantity() {
        Long userId = 12L;
        Long productId = 3L;
        Product product = new Product(productId, "Cable", BigDecimal.valueOf(5.00), 10);

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, "Cable", BigDecimal.valueOf(4.50), 2));
        cart.recalculateTotal();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        CartItem updatedItem = result.getItemByProductId(productId);
        assertNotNull(updatedItem);
        assertEquals(5, updatedItem.getQuantity());
        assertEquals(BigDecimal.valueOf(5.00), updatedItem.getUnitPrice());
        assertEquals(BigDecimal.valueOf(25.00), result.getTotal());
    }

    @Test
    void addProductToCart_rejectsNonPositiveQuantity() {
        Long userId = 13L;
        Long productId = 4L;

        assertThrows(IllegalArgumentException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 0));

        verify(cartRepository, never()).save(any(ShoppingCart.class));
        verifyNoInteractions(cartRepository);
    }

    @Test
    void addProductToCart_rejectsInsufficientStock() {
        Long userId = 14L;
        Long productId = 5L;
        Product product = new Product(productId, "Monitor", BigDecimal.valueOf(120.00), 2);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 3));

        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_updatesQuantityAndPrice() {
        Long userId = 15L;
        Long productId = 6L;
        Product product = new Product(productId, "SSD", BigDecimal.valueOf(75.00), 10);

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, "SSD", BigDecimal.valueOf(70.00), 1));
        cart.recalculateTotal();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.updateProductQuantity(userId, productId, 4);

        CartItem updatedItem = result.getItemByProductId(productId);
        assertNotNull(updatedItem);
        assertEquals(4, updatedItem.getQuantity());
        assertEquals(BigDecimal.valueOf(75.00), updatedItem.getUnitPrice());
        assertEquals(BigDecimal.valueOf(300.00), result.getTotal());
    }

    @Test
    void updateProductQuantity_rejectsInsufficientStockAfterDecrease() {
        Long userId = 16L;
        Long productId = 7L;
        Product product = new Product(productId, "GPU", BigDecimal.valueOf(400.00), 3);

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, "GPU", BigDecimal.valueOf(390.00), 2));
        cart.recalculateTotal();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        assertThrows(IllegalArgumentException.class,
                () -> shoppingCartService.updateProductQuantity(userId, productId, 5));

        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_rejectsMissingItem() {
        Long userId = 17L;
        Long productId = 8L;
        Product product = new Product(productId, "Router", BigDecimal.valueOf(55.00), 10);

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(99L, "Switch", BigDecimal.valueOf(35.00), 1));
        cart.recalculateTotal();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        assertThrows(IllegalStateException.class,
                () -> shoppingCartService.updateProductQuantity(userId, productId, 2));

        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void removeProductFromCart_removesItemEvenIfProductMissing() {
        Long userId = 18L;
        Long productId = 9L;

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, "Tablet", BigDecimal.valueOf(200.00), 1));
        cart.recalculateTotal();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, productId);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(0, savedCart.getItems().size());
        assertEquals(BigDecimal.ZERO, savedCart.getTotal());
        assertEquals(savedCart.getTotal(), result.getTotal());
    }

    @Test
    void removeProductFromCart_rejectsMissingCart() {
        Long userId = 19L;
        Long productId = 10L;

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> shoppingCartService.removeProductFromCart(userId, productId));

        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }
}
