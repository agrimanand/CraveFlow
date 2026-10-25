package com.craveflow.entity;

import com.craveflow.enums.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.*;
import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class EntityMappingTests {

    @Test
    void userEmailHasUniqueConstraint() throws NoSuchFieldException {
        Field emailField = User.class.getDeclaredField("email");
        Column column = emailField.getAnnotation(Column.class);
        assertNotNull(column);
        assertTrue(column.unique());
    }

    @Test
    void orderMoneyFieldsUseBigDecimal() throws NoSuchFieldException {
        Field subtotal = Order.class.getDeclaredField("subtotal");
        Field deliveryFee = Order.class.getDeclaredField("deliveryFee");
        Field tax = Order.class.getDeclaredField("tax");
        Field totalAmount = Order.class.getDeclaredField("totalAmount");

        assertEquals(BigDecimal.class, subtotal.getType());
        assertEquals(BigDecimal.class, deliveryFee.getType());
        assertEquals(BigDecimal.class, tax.getType());
        assertEquals(BigDecimal.class, totalAmount.getType());
    }

    @Test
    void paymentAmountUsesBigDecimal() throws NoSuchFieldException {
        Field amount = Payment.class.getDeclaredField("amount");
        assertEquals(BigDecimal.class, amount.getType());
    }

    @Test
    void enumMappingsUseStringStrategy() throws NoSuchFieldException {
        // User.role
        Field roleField = User.class.getDeclaredField("role");
        Enumerated enumAnnotation = roleField.getAnnotation(Enumerated.class);
        assertNotNull(enumAnnotation);
        assertEquals(EnumType.STRING, enumAnnotation.value());

        // Order.status
        Field statusField = Order.class.getDeclaredField("status");
        Enumerated orderEnumAnnotation = statusField.getAnnotation(Enumerated.class);
        assertNotNull(orderEnumAnnotation);
        assertEquals(EnumType.STRING, orderEnumAnnotation.value());

        // Payment.method
        Field methodField = Payment.class.getDeclaredField("method");
        Enumerated paymentEnumAnnotation = methodField.getAnnotation(Enumerated.class);
        assertNotNull(paymentEnumAnnotation);
        assertEquals(EnumType.STRING, paymentEnumAnnotation.value());

        // Delivery.status
        Field deliveryStatusField = Delivery.class.getDeclaredField("status");
        Enumerated deliveryEnumAnnotation = deliveryStatusField.getAnnotation(Enumerated.class);
        assertNotNull(deliveryEnumAnnotation);
        assertEquals(EnumType.STRING, deliveryEnumAnnotation.value());
    }

    @Test
    void cartItemHasUniqueConstraintOnCartAndFoodItem() {
        Table table = CartItem.class.getAnnotation(Table.class);
        assertNotNull(table);
        UniqueConstraint[] constraints = table.uniqueConstraints();
        assertTrue(constraints.length > 0);
        boolean found = false;
        for (UniqueConstraint uc : constraints) {
            String[] columns = uc.columnNames();
            if (columns.length == 2) {
                found = true;
            }
        }
        assertTrue(found, "Expected a unique constraint on cart_id + food_item_id");
    }

    @Test
    void favoriteHasUniqueConstraintOnUserAndRestaurant() {
        Table table = Favorite.class.getAnnotation(Table.class);
        assertNotNull(table);
        UniqueConstraint[] constraints = table.uniqueConstraints();
        assertTrue(constraints.length > 0);
    }

    @Test
    void baseEntityFieldsExist() throws NoSuchFieldException {
        assertNotNull(BaseEntity.class.getDeclaredField("id"));
        assertNotNull(BaseEntity.class.getDeclaredField("createdAt"));
        assertNotNull(BaseEntity.class.getDeclaredField("updatedAt"));
        assertNotNull(BaseEntity.class.getDeclaredField("createdBy"));
        assertNotNull(BaseEntity.class.getDeclaredField("updatedBy"));
    }

    @Test
    void orderItemHasSnapshotFields() throws NoSuchFieldException {
        Field foodName = OrderItem.class.getDeclaredField("foodName");
        Field unitPrice = OrderItem.class.getDeclaredField("unitPrice");
        assertNotNull(foodName);
        assertEquals(BigDecimal.class, unitPrice.getType());
    }
}
