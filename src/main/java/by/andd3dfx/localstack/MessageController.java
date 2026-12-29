package by.andd3dfx.localstack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

/**
 * Messages in the SQS queues created by docker/localstack/init/10-create-resources.sh.
 * Queue keys: something1, something2, send-mail.
 */
@RestController
@RequestMapping("/api/queues")
public class MessageController {

    private final SqsAsyncClient sqsAsyncClient;
    private final QueueRegistry queueRegistry;

    public MessageController(SqsAsyncClient sqsAsyncClient, QueueRegistry queueRegistry) {
        this.sqsAsyncClient = sqsAsyncClient;
        this.queueRegistry = queueRegistry;
    }

    @GetMapping
    public Map<String, String> queues() {
        return queueRegistry.all();
    }

    @PostMapping(value = "/{queueKey}/messages", consumes = MediaType.TEXT_PLAIN_VALUE)
    public Map<String, Object> send(@PathVariable String queueKey, @RequestBody String body) {
        String queueName = requireQueue(queueKey);
        String queueUrl = queueUrl(queueName);
        String messageId = await(sqsAsyncClient.sendMessage(request -> request.queueUrl(queueUrl).messageBody(body)))
                .messageId();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("queue", queueName);
        result.put("messageId", messageId);
        return result;
    }

    @GetMapping("/{queueKey}/messages")
    public List<Map<String, Object>> receive(@PathVariable String queueKey,
                                             @RequestParam(defaultValue = "10") int max) {
        String queueName = requireQueue(queueKey);
        return receiveMessages(queueUrl(queueName), max).stream().map(this::toView).toList();
    }

    /**
     * Receives up to {@code max} messages and removes them from the queue.
     */
    @PostMapping("/{queueKey}/consume")
    public List<Map<String, Object>> consume(@PathVariable String queueKey,
                                             @RequestParam(defaultValue = "10") int max) {
        String queueName = requireQueue(queueKey);
        String queueUrl = queueUrl(queueName);
        List<Message> messages = receiveMessages(queueUrl, max);
        for (Message message : messages) {
            await(sqsAsyncClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .receiptHandle(message.receiptHandle())
                    .build()));
        }
        return messages.stream().map(this::toView).toList();
    }

    private List<Message> receiveMessages(String queueUrl, int max) {
        int limit = Math.min(Math.max(max, 1), 10);
        return await(sqsAsyncClient.receiveMessage(ReceiveMessageRequest.builder()
                .queueUrl(queueUrl)
                .maxNumberOfMessages(limit)
                .waitTimeSeconds(1)
                .build())).messages();
    }

    private String queueUrl(String queueName) {
        return await(sqsAsyncClient.getQueueUrl(request -> request.queueName(queueName))).queueUrl();
    }

    private String requireQueue(String queueKey) {
        return queueRegistry.queueName(queueKey).orElseThrow(() -> new IllegalArgumentException(
                "Unknown queue key: " + queueKey + ". Available keys: " + queueRegistry.all().keySet()));
    }

    private Map<String, Object> toView(Message message) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("messageId", message.messageId());
        view.put("body", message.body());
        return view;
    }

    private static <T> T await(CompletableFuture<T> future) {
        try {
            return future.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw e;
        }
    }
}
