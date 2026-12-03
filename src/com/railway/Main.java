package com.railway;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class Main {
    public static void main(String[] args) throws IOException {
        AutomataEngine engine = new AutomataEngine();
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/api/state", ex -> sendJson(ex, engine.toJson()));

        server.createContext("/api/config", ex -> {
            String query = ex.getRequestURI().getQuery();
            int count = 2;
            if (query != null && query.contains("trains=")) {
                try {
                    count = Integer.parseInt(query.split("trains=")[1].split("&")[0]);
                } catch (NumberFormatException ignored) {}
            }
            engine.configureTrains(count);
            sendJson(ex, engine.toJson());
        });

        server.createContext("/api/step", ex -> {
            String query = ex.getRequestURI().getQuery();
            int trainIdx = 1;
            if (query != null && query.contains("train=")) {
                try {
                    trainIdx = Integer.parseInt(query.split("train=")[1].split("&")[0]);
                } catch (NumberFormatException ignored) {}
            }
            engine.stepTrain(trainIdx);
            sendJson(ex, engine.toJson());
        });

        server.createContext("/api/toggle", ex -> {
            String query = ex.getRequestURI().getQuery();
            boolean enable = query != null && query.contains("true");
            engine.toggleInterlocking(enable);
            sendJson(ex, engine.toJson());
        });

        server.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            if ("/".equals(path)) path = "/index.html";
            Path filePath = Paths.get("docs" + path);

            if (Files.exists(filePath)) {
                String contentType = path.endsWith(".css") ? "text/css; charset=UTF-8" :
                                     path.endsWith(".js")  ? "application/javascript; charset=UTF-8" :
                                                             "text/html; charset=UTF-8";
                byte[] bytes = Files.readAllBytes(filePath);
                ex.getResponseHeaders().set("Content-Type", contentType);
                ex.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
            } else {
                ex.sendResponseHeaders(404, -1);
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Railway Interlocking Simulator running on: http://localhost:8080");
    }

    private static void sendJson(HttpExchange ex, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}