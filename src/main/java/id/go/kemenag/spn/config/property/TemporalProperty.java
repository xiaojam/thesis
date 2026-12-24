package id.go.kemenag.spn.config.property;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "temporal")
public class TemporalProperty {

    private String target = "localhost:7233";
    private String namespace = "default";
    private String taskQueue = "MARRIAGE_TASK_QUEUE";
    private boolean workerEnabled = true;
}
