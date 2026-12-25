
package com.example.tomatolive.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

    class OrderStatusTest {

        @Test
        void shouldAllowValidTransitions() {
            assertTrue(OrderStatus.PLACED.canMoveTo(OrderStatus.ACCEPTED));
            assertTrue(OrderStatus.PLACED.canMoveTo(OrderStatus.CANCELLED));

            assertTrue(OrderStatus.ACCEPTED.canMoveTo(OrderStatus.READY));
            assertTrue(OrderStatus.READY.canMoveTo(OrderStatus.PICKED_UP));

            assertTrue(OrderStatus.PICKED_UP.canMoveTo(OrderStatus.DELIVERED));
        }

        @Test
        void shouldRejectInvalidTransitions() {
            assertFalse(OrderStatus.PLACED.canMoveTo(OrderStatus.DELIVERED));
            assertFalse(OrderStatus.DELIVERED.canMoveTo(OrderStatus.CANCELLED));
            assertFalse(OrderStatus.CANCELLED.canMoveTo(OrderStatus.ACCEPTED));
        }

        @Test
        void shouldIdentifyTerminalStatuses() {
            assertTrue(OrderStatus.DELIVERED.isTerminal());
            assertTrue(OrderStatus.CANCELLED.isTerminal());

            assertFalse(OrderStatus.PLACED.isTerminal());
            assertFalse(OrderStatus.READY.isTerminal());
        }
    }



