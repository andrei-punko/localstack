package by.andd3dfx.localstack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

/**
 * Documents in the S3 bucket (aws.document-bucket).
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final S3Client s3Client;
    private final DemoProperties properties;

    public DocumentController(S3Client s3Client, DemoProperties properties) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @PostMapping(value = "/{key}", consumes = MediaType.TEXT_PLAIN_VALUE)
    public Map<String, Object> upload(@PathVariable String key, @RequestBody String content) {
        requireValidKey(key);
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(properties.getDocumentBucket())
                        .key(key)
                        .contentType(MediaType.TEXT_PLAIN_VALUE)
                        .build(),
                software.amazon.awssdk.core.sync.RequestBody.fromString(content));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bucket", properties.getDocumentBucket());
        result.put("key", key);
        result.put("size", content.length());
        return result;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> list() {
        return s3Client.listObjectsV2(ListObjectsV2Request.builder().bucket(properties.getDocumentBucket()).build())
                .contents().stream()
                .map(S3Object::key)
                .sorted()
                .toList();
    }

    @GetMapping(value = "/{key}", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> download(@PathVariable String key) throws IOException {
        requireValidKey(key);
        try (ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(
                GetObjectRequest.builder().bucket(properties.getDocumentBucket()).key(key).build())) {
            return ResponseEntity.ok(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @DeleteMapping("/{key}")
    public Map<String, Object> delete(@PathVariable String key) {
        requireValidKey(key);
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(properties.getDocumentBucket()).key(key).build());
        return Map.of("bucket", properties.getDocumentBucket(), "key", key, "deleted", true);
    }

    private void requireValidKey(String key) {
        if (!key.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("Invalid document key: " + key + ". Allowed characters: letters, digits, '.', '_', '-'");
        }
    }
}
