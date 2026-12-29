package by.andd3dfx.localstack;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueueRegistryTest {

    private DemoProperties properties() {
        return new DemoProperties("bucket", "q-something1", "q-something2", "q-send-mail", "sender@example.com");
    }

    @Test
    void mapsQueueKeysToQueueNames() {
        QueueRegistry registry = new QueueRegistry(properties());

        assertEquals(Optional.of("q-something1"), registry.queueName("something1"));
        assertEquals(Optional.of("q-something2"), registry.queueName("something2"));
        assertEquals(Optional.of("q-send-mail"), registry.queueName("send-mail"));
    }

    @Test
    void returnsEmptyForUnknownQueueKey() {
        QueueRegistry registry = new QueueRegistry(properties());

        assertTrue(registry.queueName("unknown").isEmpty());
    }

    @Test
    void exposesAllQueuesInStableOrder() {
        QueueRegistry registry = new QueueRegistry(properties());

        assertEquals(java.util.List.of("something1", "something2", "send-mail"), registry.all().keySet().stream().toList());
    }
}
