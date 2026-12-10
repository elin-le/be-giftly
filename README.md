# Giftly — E-Commerce Platform

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue.svg)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

**Giftly** is a full-featured e-commerce REST API built with Spring Boot 4.1.2 and Java 21. It provides a complete online gift shop experience with product browsing, shopping cart, order management, custom gift box creation, user reviews, and a comprehensive admin panel.

## ✨ Features

- **Authentication & Authorization** — JWT-based stateless authentication with role-based access control (USER / ADMIN)
- **Product Catalog** — Browse, search, and filter products by category, price range, and keyword (with typo-tolerant fuzzy search via PostgreSQL trigram)
- **Shopping Cart** — Add, update, remove, and clear regular product variants
- **Order Management** — Checkout a cart or a single product, view order history, cancel orders, and track order status
- **Custom Gift Boxes** — Save personalized gift-box drafts and purchase them directly, separately from the cart
- **Product Reviews** — Submit reviews with ratings (1-5) and optional images; admin moderation (approve/reject)
- **Admin Panel** — Full CRUD for products, categories, users, orders, and reviews; dashboard with key metrics
- **Image Upload** — Cloudinary integration for product images and review photos
- **API Documentation** — Interactive Swagger UI at `/swagger-ui.html` and OpenAPI spec at `/api-docs`

## 🏗 Architecture

```
giftly/
├── src/main/java/elin/le/giftly/
│   ├── admin/            # Admin panel (products, categories, orders, users, reviews, dashboard)
│   ├── auth/             # Authentication (JWT, login, register, logout)
│   ├── cart/             # Shopping cart management
│   ├── cloudinary/       # Cloudinary image upload service
│   ├── common/           # Shared DTOs, enums, and utilities
│   ├── config/           # Application configuration (security, OpenAPI, JPA, Cloudinary)
│   ├── giftbox/          # Custom gift box creation and management
│   ├── order/            # Order processing and management
│   ├── payment/          # Payment entities and repository
│   ├── product/          # Product catalog and categories
│   ├── review/           # Product reviews
│   └── user/             # User profile management
├── src/main/resources/
│   └── db/migration/     # Flyway database migrations
└── src/test/java/        # Unit and integration tests
```

See [Architecture Overview](docs/ARCHITECTURE.md) for detailed module descriptions and data flow diagrams.

## 🚀 Cài đặt và cấu hình (từ lúc clone)

> Hướng dẫn này dành cho backend Giftly trong repository hiện tại. Backend cung cấp REST API và Swagger để thao tác/quản trị; repository này không kèm một trang web admin riêng.

### 1. Chuẩn bị công cụ

- **JDK 21**: tải tại [Eclipse Temurin JDK 21](https://adoptium.net/temurin/releases/?version=21).
- **Docker Desktop**: cài tại [Docker Desktop](https://www.docker.com/products/docker-desktop/) và mở Docker trước khi chạy database.
- **Git**: cài Git nếu máy chưa có; lấy clone URL của repository từ GitHub → **Code** → **HTTPS**. Tham khảo [hướng dẫn clone của GitHub](https://docs.github.com/en/repositories/creating-and-managing-repositories/cloning-a-repository).
- Không cần cài Gradle riêng; repository có Gradle Wrapper `./gradlew`.

Kiểm tra cài đặt:

```bash
java -version
docker --version
docker compose version
git --version
```

### 2. Clone mã nguồn

Thay `<repository-url>` bằng URL HTTPS/SSH của repository bạn được cấp quyền truy cập:

```bash
git clone <repository-url>
cd giftly
```

### 3. Khởi động PostgreSQL

Mở terminal tại thư mục gốc dự án:

```bash
docker compose up -d postgres
docker compose ps postgres
```

Compose tạo database phát triển và expose cổng **`localhost:5433`** (trong container là `5432`). `docker-compose.yml` chứa sẵn thông tin kết nối chỉ dành cho local development; không tái sử dụng các giá trị này cho môi trường public/production. Ứng dụng tự chạy Flyway migrations khi khởi động.

Muốn dùng một PostgreSQL khác, đặt `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` và `SPRING_DATASOURCE_PASSWORD` trước khi chạy ứng dụng; nếu tự chạy PostgreSQL bằng Compose thì cấu hình phía database cũng phải khớp.

### 4. Tạo tài khoản dịch vụ và cấu hình biến môi trường

Các biến dưới đây được Spring Boot đọc từ environment. Trên macOS/Linux, đặt chúng trong **cùng terminal** trước lệnh chạy ứng dụng; nếu chạy từ IntelliJ, khai báo trong **Run/Debug Configuration → Environment variables**. Spring Boot không tự đọc file `.env` thông thường.

| Biến môi trường | Giá trị cần điền / lấy ở đâu |
|---|---|
| `ADMIN_DEFAULT_EMAIL` | Email dùng để tạo và đăng nhập tài khoản admin ban đầu. Chọn email bạn quản lý. |
| `ADMIN_DEFAULT_PASSWORD` | Mật khẩu admin ban đầu; đặt mật khẩu mạnh, riêng cho dự án. |
| `ADMIN_DEFAULT_FULL_NAME` | Tên hiển thị của admin. |
| `ADMIN_DEFAULT_PHONE` | Số điện thoại admin. |
| `ADMIN_SECRET_CODE` | Mã xác thực khi admin cập nhật hồ sơ; tự tạo một giá trị riêng, không dùng giá trị mẫu trong source. |
| `JWT_SECRET` | Khóa ký JWT ngẫu nhiên, tối thiểu 32 byte. Tạo một lần bằng `openssl rand -base64 48`, lưu ở nơi an toàn và dùng ổn định giữa các lần khởi động; thay khóa sẽ làm token hiện có không còn hợp lệ. |
| `CLOUDINARY_CLOUDNAME` | Cloud name trong Dashboard của [Cloudinary Console](https://console.cloudinary.com/). Với `@ConfigurationProperties`, Spring Boot chuyển property dạng `cloud-name` thành biến môi trường bằng cách bỏ dấu gạch nối. |
| `CLOUDINARY_APIKEY` | API Key trong Cloudinary Console → **Settings → API Keys**. |
| `CLOUDINARY_APISECRET` | API Secret tại cùng trang; chỉ đặt ở backend, tuyệt đối không gửi xuống browser/frontend. |
| `SPRING_MAIL_HOST` | Gmail SMTP dùng `smtp.gmail.com`. |
| `SPRING_MAIL_PORT` | Gmail STARTTLS dùng `587`. |
| `SPRING_MAIL_USERNAME` | Địa chỉ Gmail đầy đủ dùng để gửi thư. |
| `SPRING_MAIL_PASSWORD` | Google **App Password**, không phải mật khẩu đăng nhập Gmail thông thường. |
| `SPRING_MAIL_SMTP_AUTH` | Đặt `true` khi dùng Gmail SMTP có xác thực. |
| `SPRING_MAIL_SMTP_STARTTLS_ENABLE` | Đặt `true` khi dùng cổng `587` với STARTTLS. |
| `GIFTLY_ORDER_EMAIL_FROM` | Địa chỉ người gửi; dùng Gmail đã xác thực hoặc địa chỉ/alias được Gmail cho phép gửi. |
| `GIFTLY_ORDER_EMAIL_ADMIN_RECIPIENT` | Hộp thư admin nhận thông báo đơn hàng. Nếu bỏ trống, mặc định dùng `ADMIN_DEFAULT_EMAIL`. |

#### Lấy thông tin Cloudinary

1. Đăng nhập hoặc tạo tài khoản tại [Cloudinary Console](https://console.cloudinary.com/).
2. Trong **Dashboard / Product Environment**, sao chép **Cloud name**; vào **Settings → API Keys** để lấy **API Key** và **API Secret**.
3. Nếu frontend riêng tải ảnh trực tiếp lên Cloudinary, tạo và giới hạn **Upload Preset** tại Cloudinary Settings → Upload Presets; xem [tài liệu Upload Presets](https://cloudinary.com/documentation/upload_presets). Trong backend repository này chưa có upload endpoint/thiết lập preset; `CloudinaryService` hiện dùng credentials cho thao tác quản lý/xóa asset. Vì vậy không cần preset chỉ để khởi động backend. Không bao giờ đưa API Secret vào mã frontend.

#### Lấy Gmail App Password

1. Đăng nhập tài khoản Google sẽ dùng làm địa chỉ gửi thư và bật [2-Step Verification](https://myaccount.google.com/security).
2. Mở trang [Google App Passwords](https://myaccount.google.com/apppasswords), tạo app password cho Giftly và lưu lại ngay. Nếu tài khoản Google Workspace/Advanced Protection không hiện mục này, cần dùng phương thức gửi thư được tổ chức cho phép.
3. Đặt App Password vào `SPRING_MAIL_PASSWORD`; không dùng mật khẩu Google chính. Xem thêm [hướng dẫn chính thức về App Password](https://support.google.com/accounts/answer/185833?hl=en).

Ví dụ khai báo trên macOS/Linux (thay toàn bộ giá trị mẫu; không commit các giá trị thật):

```bash
export ADMIN_DEFAULT_EMAIL="admin@example.com"
export ADMIN_DEFAULT_PASSWORD="replace-with-a-strong-unique-password"
export ADMIN_DEFAULT_FULL_NAME="Giftly Admin"
export ADMIN_DEFAULT_PHONE="0900000000"
export ADMIN_SECRET_CODE="replace-with-a-private-code"
export JWT_SECRET="paste-a-random-secret-generated-once-with-openssl"

export CLOUDINARY_CLOUDNAME="your-cloud-name"
export CLOUDINARY_APIKEY="your-api-key"
export CLOUDINARY_APISECRET="your-api-secret"

export SPRING_MAIL_HOST="smtp.gmail.com"
export SPRING_MAIL_PORT="587"
export SPRING_MAIL_USERNAME="your-sender@gmail.com"
export SPRING_MAIL_PASSWORD="your-google-app-password"
export SPRING_MAIL_SMTP_AUTH="true"
export SPRING_MAIL_SMTP_STARTTLS_ENABLE="true"
export GIFTLY_ORDER_EMAIL_FROM="your-sender@gmail.com"
export GIFTLY_ORDER_EMAIL_ADMIN_RECIPIENT="admin-inbox@example.com"
```

Trên Windows PowerShell, dùng cú pháp `$env:ADMIN_DEFAULT_EMAIL = "admin@example.com"` cho từng biến tương ứng, rồi chạy `.\gradlew.bat bootRun`. Không gửi các giá trị bí mật qua chat, issue, ảnh chụp màn hình hoặc commit Git.

> **Lưu ý bảo mật:** `application.yml` và `docker-compose.yml` trong repository có các giá trị cấu hình mặc định/mẫu được commit. Luôn override bằng thông tin riêng trước khi chạy; không sử dụng cấu hình mẫu cho production. Nếu Cloudinary API Secret hoặc credential thật từng được đưa lên repository/chia sẻ công khai, hãy thu hồi/rotate chúng trong nhà cung cấp dịch vụ.

### 5. Chạy ứng dụng

Sau khi đã bật PostgreSQL và đặt các biến môi trường:

```bash
./gradlew bootRun
```

Ứng dụng chạy tại `http://localhost:8080`. Các địa chỉ truy cập:

| Địa chỉ | Dùng để làm gì |
|---|---|
| [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) | Swagger UI: xem API và gọi thử các API đăng nhập/quản trị. |
| [http://localhost:8080/api-docs](http://localhost:8080/api-docs) | OpenAPI JSON. |
| `POST http://localhost:8080/api/auth/login` | Đăng nhập bằng email hoặc số điện thoại và mật khẩu; response có `accessToken`. |
| `GET http://localhost:8080/api/admin/orders` | Ví dụ API admin; cần JWT của tài khoản có role `ADMIN`. Các API còn lại xem trong Swagger. |
| `localhost:5433` | PostgreSQL local; đây là cổng database, không phải trang web. |

### 6. Đăng nhập và sử dụng API admin

1. **Lần khởi động đầu tiên với database mới**, `AdminInitializer` tạo tài khoản theo `ADMIN_DEFAULT_EMAIL`, `ADMIN_DEFAULT_PASSWORD`, `ADMIN_DEFAULT_FULL_NAME` và `ADMIN_DEFAULT_PHONE`, rồi gán role `ADMIN`.
2. Mở [Swagger UI](http://localhost:8080/swagger-ui.html), tìm `POST /api/auth/login` và gửi JSON, thay email/password bằng giá trị bạn đã cấu hình:

   ```json
   {
     "email": "admin@example.com",
     "password": "your-configured-password"
   }
   ```

3. Sao chép `accessToken` trong response, bấm **Authorize** ở Swagger và nhập token theo định dạng mà hộp thoại yêu cầu. Sau đó gọi các nhóm `/api/admin/...`.
4. Các biến `ADMIN_DEFAULT_*` **chỉ dùng khi tạo tài khoản lần đầu**. Nếu email đó đã tồn tại, ứng dụng không đổi mật khẩu, thông tin hay role của tài khoản trên mỗi lần khởi động; đổi biến môi trường không đặt lại account cũ. Không xóa volume database để “reset” nếu còn dữ liệu cần giữ.

### 7. Kiểm tra email đơn hàng

Email được gửi sau khi admin chuyển đơn sang trạng thái `CONFIRMED`, không phải ngay khi khách vừa tạo đơn. Backend gửi nội dung phù hợp đến admin và khách; nếu khách không có email thì chỉ bỏ qua email khách. Để thử, dùng Swagger đăng nhập admin, tìm `PATCH /api/admin/orders/{orderId}/status` và chuyển một đơn thử sang `CONFIRMED`.

Nếu không có thư, kiểm tra các biến `SPRING_MAIL_*`, dùng đúng Google App Password, kiểm tra `GIFTLY_ORDER_EMAIL_FROM` có được tài khoản Gmail cho phép gửi, và xem log của ứng dụng. Tài khoản không có App Password/SMTP hợp lệ sẽ không gửi được; không bật SMTP thật bằng credential production trong môi trường thử nghiệm.

### 8. Dừng môi trường phát triển

```bash
docker compose stop postgres
```

Lệnh này giữ dữ liệu trong volume. Tránh `docker compose down -v` nếu không chủ ý xóa toàn bộ database local.

## 📚 Documentation

| Document | Description |
|----------|-------------|
| [API Reference](docs/API_DOCUMENTATION.md) | REST endpoints, authentication, and request/response examples |
| [Architecture](docs/ARCHITECTURE.md) | System architecture, module overview, and data flow |
| [Database Schema](docs/DB.md) | Current schema overview and table reference (migrations are authoritative) |
| [Development Guide](docs/DEVELOPMENT.md) | Setup instructions, coding conventions, and testing |
| [Changelog](docs/CHANGELOG.md) | Recent API and behavior changes |
| [Administrative Data](docs/ADMINISTRATIVE_DATA.md) | Source and update procedure for Vietnam's administrative directory |

## 🔐 Authentication

The API uses **JWT Bearer Token** authentication:

1. **Register** a new account via `POST /api/auth/register`
2. **Login** with `POST /api/auth/login` to receive a JWT access token
3. **Include** the token in subsequent requests:
   ```
   Authorization: Bearer <your-jwt-token>
   ```

- **Access Token:** Expires in 1 hour (3600000 ms)
- **Refresh Token:** Expires in 7 days (604800000 ms)

### Public Endpoints (No Authentication Required)

| Endpoint | Description |
|----------|-------------|
| `POST /api/auth/login` | User login |
| `POST /api/auth/register` | User registration |
| `GET /api/products` | Browse products |
| `GET /api/categories` | List categories |
| `GET /api/locations/provinces` | Browse delivery locations |

### Protected Endpoints

All other endpoints require a valid JWT token. Admin endpoints additionally require the `ADMIN` role.

## 🛠 Tech Stack

| Category | Technology |
|----------|-----------|
| **Framework** | Spring Boot 4.1.2 |
| **Language** | Java 21 |
| **Build Tool** | Gradle (Kotlin DSL) |
| **Database** | PostgreSQL 15+ |
| **Migrations** | Flyway |
| **ORM** | Spring Data JPA (Hibernate) |
| **Security** | Spring Security + JWT (jjwt 0.12.6) |
| **API Docs** | SpringDoc OpenAPI 2.6.0 |
| **Image Storage** | Cloudinary |
| **Code Generation** | MapStruct 1.5.5 + Lombok |
| **Validation** | Jakarta Bean Validation |
| **Testing** | JUnit 5 + Spring Boot Test + H2 + JaCoCo |

## 📦 Project Structure

```
├── admin/
│   ├── config/           # Admin auto-initialization
│   ├── controller/       # Admin REST controllers
│   ├── dto/              # Admin request/response DTOs
│   └── service/          # Admin business logic
├── auth/
│   ├── controller/       # Auth endpoints (login, register, logout)
│   ├── dto/              # Auth request/response DTOs
│   ├── entity/           # User, Role, UserRole entities
│   ├── jwt/              # JWT utilities and authentication filter
│   ├── repository/       # User and Role repositories
│   └── service/          # Authentication and user details service
├── cart/
│   ├── controller/       # Cart endpoints
│   ├── dto/              # Cart request/response DTOs
│   ├── entity/           # Cart and CartItem entities
│   ├── repository/       # Cart repositories
│   └── service/          # Cart business logic
├── cloudinary/
│   └── service/          # Cloudinary image upload service
├── common/
│   ├── dto/              # Shared ApiResponse wrapper
│   └── enums/            # Shared enums (OrderStatus, PaymentStatus, etc.)
├── config/
│   ├── cloudinary/       # Cloudinary configuration
│   ├── jpa/              # JPA/Hibernate configuration
│   ├── openapi/          # OpenAPI/Swagger configuration
│   ├── security/         # Spring Security configuration
│   └── web/              # Web MVC configuration
├── giftbox/
│   ├── controller/       # Gift box endpoints
│   ├── dto/              # Gift box request/response DTOs
│   ├── entity/           # GiftBoxConfig and GiftBoxConfigItem entities
│   ├── repository/       # Gift box repositories
│   └── service/          # Gift box business logic
├── order/
│   ├── controller/       # Order endpoints
│   ├── dto/              # Order request/response DTOs
│   ├── entity/           # Order, OrderItem, OrderItemComponent entities
│   ├── repository/       # Order repositories
│   └── service/          # Order business logic
├── payment/
│   ├── entity/           # Payment entity
│   └── repository/       # Payment repository
├── product/
│   ├── controller/       # Product and Category endpoints
│   ├── dto/              # Product request/response DTOs
│   ├── entity/           # Product, ProductImage, Category entities
│   ├── repository/       # Product repositories
│   └── service/          # Product business logic
├── review/
│   ├── controller/       # Review endpoints
│   ├── dto/              # Review request/response DTOs
│   ├── entity/           # Review entity
│   ├── repository/       # Review repository
│   └── service/          # Review business logic
└── user/
    ├── controller/       # User profile endpoints
    ├── dto/              # User request/response DTOs
    ├── entity/           # User and Address entities
    ├── repository/       # User repositories
    └── service/          # User business logic
```

## 🧪 Testing

```bash
# Run all tests; JaCoCo reports are generated afterwards
./gradlew test

# Open the HTML coverage report
open build/reports/jacoco/test/html/index.html

# Run a focused test class
./gradlew test --tests "elin.le.giftly.order.service.OrderEmailNotificationServiceTest"
```

Tests primarily use an in-memory H2 database; migration-specific tests run against H2/PostgreSQL-compatible SQL as appropriate. See the [Development Guide](docs/DEVELOPMENT.md#testing) for coverage output and known coverage gaps.

## 📝 License

This project is licensed under the [Apache 2.0 License](https://www.apache.org/licenses/LICENSE-2.0).

## 👥 Contact

- **Support:** support@giftly.com
- **Project:** [Giftly](https://github.com/elin-le/giftly)
