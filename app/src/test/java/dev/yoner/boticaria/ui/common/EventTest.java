package dev.yoner.boticaria.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Pruebas unitarias en JVM para {@link Event}. */
public class EventTest {

    @Test
    public void consumeDevuelveElValorUnaSolaVezYPeekSiempre() {
        Event<String> event = new Event<>("nav_orders");

        assertEquals("nav_orders", event.peek());
        assertEquals("nav_orders", event.consume());
        assertNull(event.consume());
        assertNull(event.consume());
        assertEquals("nav_orders", event.peek());
    }

    @Test
    public void eventoConContenidoNuloDevuelveNullSinFallar() {
        Event<String> event = new Event<>(null);

        assertNull(event.peek());
        assertNull(event.consume());
        assertNull(event.consume());
        assertNull(event.peek());
    }
}
