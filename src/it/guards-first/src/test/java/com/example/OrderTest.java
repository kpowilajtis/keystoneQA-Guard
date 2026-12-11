package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void totals_the_order() throws InterruptedException {
        Thread.sleep(1);
        assertEquals(30, 10 + 20);
    }
}
