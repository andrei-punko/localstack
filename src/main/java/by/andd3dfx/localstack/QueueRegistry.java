package by.andd3dfx.localstack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

/**
 * Maps short queue keys used in the REST API to real queue names from the properties file.
 */
@Component
public class QueueRegistry {

    private final Map<String, String> queues;

    public QueueRegistry(DemoProperties properties) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("something1", properties.getSomething1Queue());
        map.put("something2", properties.getSomething2Queue());
        map.put("send-mail", properties.getSendMailQueue());
        this.queues = Collections.unmodifiableMap(map);
    }

    public Optional<String> queueName(String key) {
        return Optional.ofNullable(queues.get(key));
    }

    public Map<String, String> all() {
        return queues;
    }
}
