# Dynamic API Java SDK (`dynamic-api-java`)

> 🌐 **Ngôn ngữ:** [English](./README.md) | **Tiếng Việt (Vietnamese)**

[![CI](https://github.com/sinhsac/dynamic-api-java/actions/workflows/ci.yml/badge.svg)](https://github.com/sinhsac/dynamic-api-java/actions/workflows/ci.yml)
[![Release](https://github.com/sinhsac/dynamic-api-java/actions/workflows/release.yml/badge.svg)](https://github.com/sinhsac/dynamic-api-java/releases)
[![Java 11+](https://img.shields.io/badge/Java-11%2B-ED8B00.svg)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-indigo.svg)](./LICENSE)

Thư viện **Java 11+ chính thức** cho [**Dynamic API Platform**](https://github.com/sinhsac/php-mongo-jwt-api) (Cloud demo: **[hotrogiaiphapso.info](https://hotrogiaiphapso.info)**).

Tối ưu cho **Spring Boot, Quarkus, Micronaut, Kotlin và dịch vụ JVM doanh nghiệp** — dùng trực tiếp `java.net.http.HttpClient` chuẩn JDK 11+ cùng `Gson` siêu nhẹ.

---

## 📦 Cài đặt

### Cách 1: Cài qua JitPack (Maven / Gradle không cần xác thực)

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

### Cách 2: GitHub Packages (`io.github.sinhsac:dynamic-api-java:1.0.0`) hoặc tải JAR trực tiếp

Tải sẵn file `.jar`, `-sources.jar` và `-javadoc.jar` tại [GitHub Releases](https://github.com/sinhsac/dynamic-api-java/releases).

---

## 🚀 Bắt đầu nhanh

### 1. Thu thập dữ liệu & Đọc Headless CMS (API Key)

```java
import io.github.sinhsac.dynamicapi.DynamicApiClient;
import io.github.sinhsac.dynamicapi.QueryOptions;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;

DynamicApiClient api = DynamicApiClient.builder("https://hotrogiaiphapso.info")
        .apiKey("ak_api_key_cua_ban")
        .build();

// Gửi sự kiện / lead từ server-side
api.track("leads", Map.of(
        "email", "minh@congty.vn",
        "source", "spring_boot_checkout"
));

// Gửi hàng loạt (tự động chia nhóm 50 sự kiện/lần)
api.batch(List.of(
        Map.of("schema", "events", "data", Map.of("action", "order_paid", "amount", 490000)),
        Map.of("schema", "events", "data", Map.of("action", "invoice_emailed"))
));

// Đọc dữ liệu công khai Headless CMS (yêu cầu quyền 'read')
JsonObject posts = api.cmsList("posts", QueryOptions.create()
        .q("api")
        .fields(List.of("title", "slug"))
        .limit(10)
        .order("desc"));
```

### 2. CRUD dữ liệu riêng tư & Multi-Project Workspace (JWT)

```java
import io.github.sinhsac.dynamicapi.CollectionClient;
import io.github.sinhsac.dynamicapi.DynamicApiClient;
import io.github.sinhsac.dynamicapi.DynamicApiException;
import io.github.sinhsac.dynamicapi.QueryOptions;

DynamicApiClient api = DynamicApiClient.builder("https://hotrogiaiphapso.info")
        .projectId("shop") // Header X-Project-Id
        .build();

// Đăng nhập 1 lần — SDK tự lưu JWT token
api.login("ten_dang_nhap", "MatKhauManh123");

CollectionClient orders = api.collection("orders");

JsonObject created = orders.create(Map.of(
        "customer", "Nguyễn Minh",
        "amount", 490000,
        "status", "paid"
));

String id = created.getAsJsonObject("data").get("id").getAsString();
JsonObject list = orders.list(QueryOptions.create()
        .q("minh")
        .range("amount:100000..1000000")
        .fields("customer,amount,status"));

orders.update(id, Map.of("status", "shipped"));
orders.delete(id);
```

### 3. Bắt lỗi chi tiết

```java
try {
    api.me();
} catch (DynamicApiException ex) {
    if (ex.isUnauthorized()) {
        System.err.println("Phiên đăng nhập hết hạn");
    } else if (ex.isRateLimited()) {
        System.err.println("Vượt giới hạn tốc độ, thử lại sau " + ex.getRetryAfter() + "s");
    } else if (ex.isValidationError()) {
        System.err.println("Lỗi JSON Schema: " + ex.getDetails());
    }
}
```

---

## 🔗 Hệ sinh thái SDK chính thức

- **TypeScript / JavaScript:** [sinhsac/dynamic-api-sdk](https://github.com/sinhsac/dynamic-api-sdk)
- **PHP:** [sinhsac/dynamic-api-php](https://github.com/sinhsac/dynamic-api-php)
- **Python:** [sinhsac/dynamic-api-python](https://github.com/sinhsac/dynamic-api-python)
- **Java:** [sinhsac/dynamic-api-java](https://github.com/sinhsac/dynamic-api-java) *(repo hiện tại)*
- **Nền tảng Backend:** [sinhsac/php-mongo-jwt-api](https://github.com/sinhsac/php-mongo-jwt-api) · [Tài liệu API](https://hotrogiaiphapso.info/docs)

## 📄 Giấy phép

[MIT License](./LICENSE)
