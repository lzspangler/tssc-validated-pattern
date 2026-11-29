package com.redhat.tpa.vulnerable;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HelloControllerIT {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void rootReturnsHtml() {
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:" + port + "/", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode(), "Root endpoint should return 200 OK");
        String body = response.getBody();
        assertNotNull(body, "Response body must not be null");
        assertTrue(body.contains("<title>Help, I'm Vulnerable!</title>"), "HTML title should be present");
        assertTrue(body.contains("Vulnerable Dependencies"), "HTML should contain the stats section");
    }

    @Test
    void apiStatusReturnsJsonWithAllDependenciesLoaded() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:" + port + "/api/status", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode(), "/api/status should return 200 OK");
        String json = response.getBody();
        assertNotNull(json, "JSON response must not be null");

        ObjectMapper mapper = new ObjectMapper();
        List<Map<String, Object>> list = mapper.readValue(json, new TypeReference<>() {});

        // The controller reports 18 dependency entries
        assertEquals(18, list.size(), "There should be 18 dependency status objects");

        // Every dependency should be reported as loaded
        for (Map<String, Object> entry : list) {
            assertTrue((Boolean) entry.get("loaded"), "Dependency " + entry.get("library") + " should be loaded");
        }
    }

    @Test
    void securityPermitsAllRequests() {
        // A request to a non‑existent path should result in 404, not a 401/403 challenge
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:" + port + "/nonexistent", String.class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode(), "Non‑existent path should return 404, confirming no auth challenge");
    }
}
