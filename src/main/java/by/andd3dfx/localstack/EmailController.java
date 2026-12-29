package by.andd3dfx.localstack;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;
import software.amazon.awssdk.services.ses.model.SendEmailResponse;

/**
 * Emails sent through SES (LocalStack) from sender.email-address.
 */
@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final SesClient sesClient;
    private final DemoProperties properties;

    public EmailController(SesClient sesClient, DemoProperties properties) {
        this.sesClient = sesClient;
        this.properties = properties;
    }

    @PostMapping
    public Map<String, Object> send(@Valid @RequestBody EmailRequest request) {
        SendEmailResponse response = sesClient.sendEmail(SendEmailRequest.builder()
                .source(properties.getSenderEmail())
                .destination(destination -> destination.toAddresses(request.to()))
                .message(message -> message
                        .subject(subject -> subject.data(request.subject()))
                        .body(body -> body.text(text -> text.data(request.body()))))
                .build());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", properties.getSenderEmail());
        result.put("to", request.to());
        result.put("messageId", response.messageId());
        return result;
    }

    public record EmailRequest(
            @NotBlank @Email String to,
            @NotBlank String subject,
            @NotBlank String body) {
    }
}
