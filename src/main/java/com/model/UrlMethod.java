package com.model;

import java.util.Objects;
import java.util.Locale;

public class UrlMethod {
    private String url;
    private String method; // "GET" ou "POST"

    public UrlMethod(String url, String method) {
        String normalizedUrl = url == null ? "" : url.trim();
        if (normalizedUrl.isEmpty()) {
            normalizedUrl = "/";
        } else if (!normalizedUrl.startsWith("/")) {
            normalizedUrl = "/" + normalizedUrl;
        }

        if (method == null || method.trim().isEmpty()) {
            throw new IllegalArgumentException("La methode HTTP ne peut pas etre vide.");
        }

        this.url = normalizedUrl;
        this.method = method.trim().toUpperCase(Locale.ROOT);
    }

    public String getUrl() { return url; }
    public String getMethod() { return method; }

    // Redefinition essentielle pour la HashMap
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UrlMethod urlMethod = (UrlMethod) o;
        return Objects.equals(url, urlMethod.url) && Objects.equals(method, urlMethod.method);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, method);
    }
}