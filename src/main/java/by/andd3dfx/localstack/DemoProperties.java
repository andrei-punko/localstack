package by.andd3dfx.localstack;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Resource names from application-localstack.properties: the same file is used by the
 * LocalStack init script to create the bucket, queues and the SES identity.
 */
@Component
public class DemoProperties {

    private final String documentBucket;
    private final String something1Queue;
    private final String something2Queue;
    private final String sendMailQueue;
    private final String senderEmail;

    public DemoProperties(
            @Value("${aws.document-bucket}") String documentBucket,
            @Value("${aws.something1-queue}") String something1Queue,
            @Value("${aws.something2-queue}") String something2Queue,
            @Value("${aws.send-mail-queue}") String sendMailQueue,
            @Value("${sender.email-address}") String senderEmail) {
        this.documentBucket = documentBucket;
        this.something1Queue = something1Queue;
        this.something2Queue = something2Queue;
        this.sendMailQueue = sendMailQueue;
        this.senderEmail = senderEmail;
    }

    public String getDocumentBucket() {
        return documentBucket;
    }

    public String getSomething1Queue() {
        return something1Queue;
    }

    public String getSomething2Queue() {
        return something2Queue;
    }

    public String getSendMailQueue() {
        return sendMailQueue;
    }

    public String getSenderEmail() {
        return senderEmail;
    }
}
