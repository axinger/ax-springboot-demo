package com.github.axinger.event;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventProducerTest {

    @Test
    void shouldNotifyOnlyManuallyRegisteredListeners() {
        EventProducer<CustomEvent> producer = new EventProducer<>();
        AtomicInteger notificationCount = new AtomicInteger();

        producer.addCustomEventListener(event -> notificationCount.incrementAndGet());
        producer.produceEvent(new CustomEvent("custom"));

        assertEquals(1, notificationCount.get());
    }

    @Test
    void shouldNotifyAllRegisteredListenersWhenOneListenerFails() {
        EventProducer<CustomEvent> producer = new EventProducer<>();
        AtomicInteger notificationCount = new AtomicInteger();

        producer.addCustomEventListener(event -> {
            throw new IllegalStateException("listener failure");
        });
        producer.addCustomEventListener(event -> notificationCount.incrementAndGet());

        producer.produceEvent(new CustomEvent("custom"));

        assertEquals(1, notificationCount.get());
    }
}
