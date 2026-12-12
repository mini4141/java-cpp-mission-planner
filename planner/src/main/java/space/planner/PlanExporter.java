package space.planner;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Plan exports: a local folder on the PC, an Azure Blob Storage container in the cloud. */
public interface PlanExporter {

    /** Stores the JSON and returns where it went. */
    String export(String name, String json);

    @Configuration
    class Config {

        @Bean
        @ConditionalOnProperty(name = "planner.export.backend", havingValue = "local", matchIfMissing = true)
        PlanExporter localExporter(PlannerProperties props) {
            Path dir = Path.of(props.export().dir());
            return (name, json) -> {
                try {
                    Files.createDirectories(dir);
                    Path file = dir.resolve(name);
                    Files.writeString(file, json, StandardCharsets.UTF_8);
                    return "file:" + file;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            };
        }

        @Bean
        @ConditionalOnProperty(name = "planner.export.backend", havingValue = "azure")
        PlanExporter blobExporter(PlannerProperties props) {
            BlobContainerClient container = new BlobServiceClientBuilder()
                    .connectionString(props.export().azureConnectionString())
                    .buildClient()
                    .getBlobContainerClient(props.export().azureContainer());
            return (name, json) -> {
                byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                container.getBlobClient(name).upload(new java.io.ByteArrayInputStream(bytes), bytes.length, true);
                return "blob:" + container.getBlobContainerName() + "/" + name;
            };
        }
    }
}
