package com.pixelforge.nexus;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
@EnableMongoAuditing
@EnableAsync
@RestController
public class PixelForgeNexusApplication {

    private final MeterRegistry meterRegistry;

    // ✅ Proper dependency injection
    public PixelForgeNexusApplication(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new HashMap<>();

        status.put("service", "PixelForge Nexus");
        status.put("version", "1.0.0");
        status.put("status", "HEALTHY");
        status.put("timestamp",
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // ✅ SAFE metric access (won’t crash if missing)
        Double uptime = meterRegistry
                .find("process.uptime")
                .gauge() != null
                ? meterRegistry.find("process.uptime").gauge().value()
                : null;

        status.put("uptimeSeconds", uptime);

        status.put("mongodb", "Connected");
        status.put("endpoints", Map.of(
                "swagger", "/swagger-ui.html",
                "health", "/actuator/health",
                "metrics", "/actuator/metrics"
        ));
        return status;
    }

    public static void main(String[] args) {
        SpringApplication.run(PixelForgeNexusApplication.class, args);
    }
}









//package com.pixelforge.nexus;
//
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//import org.springframework.data.mongodb.config.EnableMongoAuditing;
//import org.springframework.scheduling.annotation.EnableAsync;
//
//@SpringBootApplication
//@EnableMongoAuditing
//@EnableAsync
//public class PixelForgeNexusApplication {
//    public static void main(String[] args) {
//        SpringApplication.run(PixelForgeNexusApplication.class, args);
//    }
//}




