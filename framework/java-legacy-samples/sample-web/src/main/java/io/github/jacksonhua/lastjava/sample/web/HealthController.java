package io.github.jacksonhua.lastjava.sample.web;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("status", "UP");
        response.put("service", "java-legacy-sample-web");
        response.put("baseline", "Java 8 / Spring Boot 2.7.18");
        return response;
    }
}
