package edu.sst.campusequipmentlending;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Sends real HTTP requests, so tests see the same status codes and bodies as a client. */
class ApiClient {

    record Result(int status, JsonNode body, HttpResponse<String> raw) {
        long id() {
            return body.get("id").asLong();
        }
    }

    private final JsonMapper json = new JsonMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private final String baseUrl;

    ApiClient(int port) {
        this.baseUrl = "http://localhost:" + port;
    }

    Result get(String path) {
        return send("GET", path, null);
    }

    Result post(String path, String body) {
        return send("POST", path, body);
    }

    Result put(String path, String body) {
        return send("PUT", path, body);
    }

    Result patch(String path, String body) {
        return send("PATCH", path, body);
    }

    private Result send(String method, String path, String body) {
        return send(method, path, body, "application/json");
    }

    Result send(String method, String path, String body, String contentType) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", contentType)
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            return new Result(response.statusCode(), json.readTree(response.body()), response);
        } catch (Exception e) {
            throw new IllegalStateException(method + " " + path + " failed", e);
        }
    }
}
