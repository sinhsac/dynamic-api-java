# Dynamic API Java SDK (`dynamic-api-java`)

> 🌐 **Languages:** **English** | [Tiếng Việt (Vietnamese)](./README.vi.md)

[![CI](https://github.com/sinhsac/dynamic-api-java/actions/workflows/ci.yml/badge.svg)](https://github.com/sinhsac/dynamic-api-java/actions/workflows/ci.yml)
[![Release](https://github.com/sinhsac/dynamic-api-java/actions/workflows/release.yml/badge.svg)](https://github.com/sinhsac/dynamic-api-java/releases)
[![Java 11+](https://img.shields.io/badge/Java-11%2B-ED8B00.svg)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-indigo.svg)](./LICENSE)

Official **Java 11+ SDK** for [**Dynamic API Platform**](https://github.com/sinhsac/php-mongo-jwt-api) (live cloud: **[hotrogiaiphapso.info](https://hotrogiaiphapso.info)**).

Built for **Spring Boot, Quarkus, Micronaut, Kotlin, and standalone JVM services** — uses the JDK's native `java.net.http.HttpClient` and lightweight `Gson`.

---

## 📦 Installation

### Option 1: JitPack (Instant Maven / Gradle — No Auth Required)

**Maven (`pom.xml`):**
```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependency>
  <groupId>com.github.sinhsac</groupId>
  <artifactId>dynamic-api-java</artifactId>
  <version>v1.0.0</version>
</dependency>
```

**Gradle (`build.gradle`):**
```gradle
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.sinhsac:dynamic-api-java:v1.0.0'
}
```

### Option 2: GitHub Packages (`io.github.sinhsac:dynamic-api-java:1.0.0`) or Direct JAR

Download the pre-built `.jar`, `-sources.jar`, and `-javadoc.jar` directly from [GitHub Releases](https://github.com/sinhsac/dynamic-api-java/releases).

---

## 🚀 Quick Start

### 1. Public Analytics & Headless CMS (API Key)

```java
import io.github.sinhsac.dynamicapi.DynamicApiClient;
import io.github.sinhsac.dynamicapi.QueryOptions;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;

DynamicApiClient api = DynamicApiClient.builder("https://hotrogiaiphapso.info")
        .apiKey("ak_your_api_key_here")
        .build();

// Track a server-side event / lead
api.track("leads", Map.of(
        "email", "alex@company.com",
        "source", "spring_boot_checkout"
));

// Batch ingest (automatically chunks >50 events)
api.batch(List.of(
        Map.of("schema", "events", "data", Map.of("action", "order_paid", "amount", 490000)),
        Map.of("schema", "events", "data", Map.of("action", "invoice_emailed"))
));

// Public Headless CMS Read (requires 'read' scope)
JsonObject posts = api.cmsList("posts", QueryOptions.create()
        .q("api")
        .fields(List.of("title", "slug"))
        .limit(10)
        .order("desc"));
```

### 2. Authenticated Private CRUD & Multi-Project Workspaces (JWT)

```java
import io.github.sinhsac.dynamicapi.CollectionClient;
import io.github.sinhsac.dynamicapi.DynamicApiClient;
import io.github.sinhsac.dynamicapi.DynamicApiException;
import io.github.sinhsac.dynamicapi.QueryOptions;

DynamicApiClient api = DynamicApiClient.builder("https://hotrogiaiphapso.info")
        .projectId("shop") // Sends X-Project-Id workspace header
        .build();

// Login once — JWT token is stored automatically
api.login("your_username", "YourStrongPassword123");

CollectionClient orders = api.collection("orders");

JsonObject created = orders.create(Map.of(
        "customer", "Alex",
        "amount", 490000,
        "status", "paid"
));

String id = created.getAsJsonObject("data").get("id").getAsString();
JsonObject list = orders.list(QueryOptions.create()
        .q("alex")
        .range("amount:100000..1000000")
        .fields("customer,amount,status"));

orders.update(id, Map.of("status", "shipped"));
orders.delete(id);
```

### 3. Error Handling

```java
try {
    api.me();
} catch (DynamicApiException ex) {
    if (ex.isUnauthorized()) {
        System.err.println("Session expired");
    } else if (ex.isRateLimited()) {
        System.err.println("Retry after " + ex.getRetryAfter() + "s");
    } else if (ex.isValidationError()) {
        System.err.println("Schema validation failed: " + ex.getDetails());
    }
}
```

---

## 🔗 Official SDK Family

- **TypeScript / JavaScript:** [sinhsac/dynamic-api-sdk](https://github.com/sinhsac/dynamic-api-sdk)
- **PHP:** [sinhsac/dynamic-api-php](https://github.com/sinhsac/dynamic-api-php)
- **Python:** [sinhsac/dynamic-api-python](https://github.com/sinhsac/dynamic-api-python)
- **Java:** [sinhsac/dynamic-api-java](https://github.com/sinhsac/dynamic-api-java) *(this repo)*
- **Backend Platform:** [sinhsac/php-mongo-jwt-api](https://github.com/sinhsac/php-mongo-jwt-api) · [Live Docs](https://hotrogiaiphapso.info/docs)

## 📄 License

[MIT License](./LICENSE)
