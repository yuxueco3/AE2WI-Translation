package io.github.ae2wichinese.smoke;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.ae2wichinese.web.WebTranslations;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.apache.commons.io.IOUtils;

final class WebSmoke {
    private WebSmoke() {}

    static void verify() throws Exception {
        Class<?> handler = Class.forName("pl.kuba6000.ae2webintegration.core.http.WebHandler");
        Method serveAsset = handler.getDeclaredMethod("serveAsset", HttpExchange.class, String.class);
        serveAsset.setAccessible(true);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/assets/web/", exchange -> {
            try {
                serveAsset.invoke(null, exchange, exchange.getRequestURI().getPath());
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IOException("Upstream asset handler failed", e);
            }
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            HttpURLConnection request = (HttpURLConnection) new URL(base + "/assets/web/app/i18n.js").openConnection();
            try (InputStream input = request.getInputStream()) {
                String module = IOUtils.toString(input, StandardCharsets.UTF_8);
                if (!module.contains("translations['zh-CN'] = ae2wiChinese.common;"))
                    throw new AssertionError("Real WebHandler did not serve transformed i18n");
                if (!request.getContentType().contains("javascript")) throw new AssertionError("Wrong JS content type");
            } finally { request.disconnect(); }
            HttpURLConnection head = (HttpURLConnection) new URL(base + "/assets/web/app/ae2wi-zh-cn.js").openConnection();
            head.setRequestMethod("HEAD");
            try {
                if (head.getResponseCode() != 200 || head.getContentLengthLong() <= 0)
                    throw new AssertionError("Injected module HEAD failed");
                if (head.getInputStream().read() != -1) throw new AssertionError("HEAD returned a body");
            } finally { head.disconnect(); }
            HttpURLConnection pinyin = (HttpURLConnection) new URL(base + "/assets/web/app/ae2wi-pinyin-pro.js").openConnection();
            try (InputStream input = pinyin.getInputStream()) {
                if (!pinyin.getContentType().contains("javascript") || input.read() == -1)
                    throw new AssertionError("Pinyin module was not served as JavaScript");
            } finally { pinyin.disconnect(); }
        } finally { server.stop(0); }

        String output = System.getProperty("ae2wichinese.webTestDirectory");
        if (output != null) exportResources(handler, Paths.get(output));
        System.out.println("WEB_SMOKE_PASSED: real WebHandler Mixin, localized module GET and injected module HEAD");
    }

    private static void exportResources(Class<?> handler, Path directory) throws Exception {
        Files.createDirectories(directory);
        java.net.JarURLConnection connection = (java.net.JarURLConnection) handler
            .getResource("/pl/kuba6000/ae2webintegration/core/http/WebHandler.class").openConnection();
        connection.setUseCaches(false);
        try (JarFile jar = connection.getJarFile()) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || (!name.startsWith("assets/web/") && !name.equals("assets/login.html"))) continue;
                Path target = directory.resolve(name).normalize();
                if (!target.startsWith(directory)) throw new IOException("Unsafe upstream asset path: " + name);
                Files.createDirectories(target.getParent());
                try (InputStream input = WebTranslations.open(handler, "/" + name)) {
                    Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
            for (String name : new String[] {"i18n.js", "themes/default/translations.js", "themes/default/server-settings-translations.js"}) {
                String resource = "i18n.js".equals(name) ? "assets/web/app/" + name : "assets/web/" + name;
                String filename = name.substring(name.lastIndexOf('/') + 1).replace(".js", ".mjs");
                try (InputStream input = jar.getInputStream(jar.getJarEntry(resource))) {
                    String original = IOUtils.toString(input, StandardCharsets.UTF_8);
                    if ("i18n.js".equals(name)) original += "\nexport { translations };\n";
                    original = original.replace("'./server-settings-translations.js'", "'./original-server-settings-translations.mjs'");
                    Files.write(directory.resolve("original-" + filename), original.getBytes(StandardCharsets.UTF_8));
                }
            }
        }
        for (String name : new String[] {"ae2wi-zh-cn.js", "ae2wi-pinyin-pro.js", "ae2wi-login.js", "ae2wi-theme.js"}) {
            try (InputStream input = WebTranslations.open(handler, "/assets/web/app/" + name)) {
                Files.copy(input, directory.resolve("assets").resolve("web").resolve("app").resolve(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.write(directory.resolve("package.json"), "{\"type\":\"module\"}".getBytes(StandardCharsets.UTF_8));
        Files.copy(directory.resolve("assets").resolve("login.html"), directory.resolve("index.html"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
}
