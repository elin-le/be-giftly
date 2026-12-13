# Giftly API Documentation

## Tổng quan

Tài liệu API này mô tả đầy đủ tất cả endpoint của hệ thống Giftly — nền tảng bán quà tặng online.

| Thành phần | Chi tiết |
|---|---|
| **Base URL** | `http://localhost:8080` |
| **API Prefix** | `/api` |
| **Content-Type** | `application/json`; FE upload ảnh trực tiếp lên Cloudinary và gửi metadata ảnh về API |
| **CORS** | Cho phép `http://localhost:5173` với credentials |
| **Xác thực** | JWT Bearer token + HttpOnly cookie (refresh token) |
| **Database** | PostgreSQL |
| **Swagger UI** | `http://localhost:8080/swagger-ui.html` |

---

## 1. Cấu trúc Response Chung

Tất cả response thành công đều được bọc trong `ApiResponse`:

```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2026-11-22T17:00:00"
}
```

Tất cả response lỗi đều có cấu trúc:

```json
{
  "timestamp": "2026-11-22T17:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Lỗi cụ thể",
  "path": "/api/..."
}
```

Validation lỗi trả về thêm `fieldErrors`:

```json
{
  "timestamp": "2026-11-22T17:00:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields failed validation",
  "path": "/api/...",
  "fieldErrors": {
    "email": "Email is required",
    "password": "Password must be at least 6 characters"
  }
}
```

---

## 2. Xác thực (Authentication)

### Cơ chế JWT

- **Access Token**: Trả về trong response body, hết hạn sau **1 giờ** (3600000ms).
- **Refresh Token**: Lưu trong **HttpOnly cookie** (không có trong response body), hết hạn sau **7 ngày** (604800000ms).

### Gửi token

Mọi request cần xác thực phải gửi:

```
Authorization: Bearer <access_token>
```

Refresh token được trình duyệt tự động gửi qua cookie (HttpOnly, Secure=false cho dev, Path=/).

### CORS & Credentials

Frontend phải cấu hình `withCredentials: true` (Axios) hoặc `credentials: 'include'` (Fetch) để gửi cookie cross-origin.

```javascript
// Axios
axios.defaults.withCredentials = true;

// Fetch
fetch(url, { credentials: 'include' });
```

---

## 3. Enum Quan Trọng

### 3.1. OrderStatus

| Giá trị | Mô tả |
|---|---|
| `PENDING_CONFIRMATION` | Chờ xác nhận |
| `CONFIRMED` | Đã xác nhận |
| `PROCESSING` | Đang xử lý |
| `PACKAGING` | Đang đóng gói |
| `READY_TO_SHIP` | Sẵn sàng giao |
| `SHIPPING` | Đang giao |
| `DELIVERED` | Đã giao |
| `COMPLETED` | Hoàn thành |
| `CANCELLED` | Đã hủy |
| `RETURN_REQUESTED` | Yêu cầu trả hàng |
| `RETURNED` | Đã trả hàng |
| `FAILED` | Thất bại |

### 3.2. UserStatus

| Giá trị | Mô tả |
|---|---|
| `ACTIVE` | Hoạt động |
| `INACTIVE` | Không hoạt động |
| `SUSPENDED` | Tạm khóa |

### 3.3. ProductStatus

| Giá trị | Mô tả |
|---|---|
| `AVAILABLE` | Có sẵn |
| `OUT_OF_STOCK` | Hết hàng |
| `DISCONTINUED` | Ngừng kinh doanh |

### 3.4. ProductType

| Giá trị | Mô tả |
|---|---|
| `REGULAR` | Sản phẩm thông thường (gấu bông, hoa, socola...) |
| `READY_MADE_GIFT_SET` | Bộ quà sẵn có cấu hình |
| `READY_MADE_GIFT_BOX` | Hộp quà sẵn bán riêng |
| `PACKAGING_ACCESSORY` | Phụ kiện đóng gói (giấy, xốp...) |
| `GREETING_CARD` | Thiệp chúc mừng |

### 3.5. CustomComponentType

| Giá trị | Mô tả |
|---|---|
| `BOX` | Hộp chứa (được chọn riêng bằng `boxVariantId`) |
| `WRAPPING` | Giấy gói |
| `RIBBON` | Ruy-băng |
| `FILLER` | Vật liệu chèn/lót |
| `GREETING_CARD` | Thiệp |
| `ACCESSORY` | Phụ kiện đóng gói khác |

### 3.6. PaymentMethod

| Giá trị | Mô tả |
|---|---|
| `COD` | Thanh toán khi nhận hàng |
| `ZALOPAY` | ZaloPay |

### 3.7. PaymentStatus

| Giá trị | Mô tả |
|---|---|
| `PENDING` | Chờ thanh toán |
| `PAID` | Đã thanh toán |
| `FAILED` | Thất bại |
| `REFUNDED` | Đã hoàn tiền |

### 3.8. PaymentStage

| Giá trị | Mô tả |
|---|---|
| `FULL_PAYMENT` | Thanh toán toàn bộ |
| `ADVANCE_PAYMENT` | Đặt cọc trước |
| `REMAINING_PAYMENT` | Thanh toán số dư |

### 3.9. VariantStatus

| Giá trị | Mô tả |
|---|---|
| `AVAILABLE` | Có sẵn |
| `OUT_OF_STOCK` | Hết hàng |
| `DISCONTINUED` | Ngừng kinh doanh |

### 3.10. ReviewStatus

| Giá trị | Mô tả |
|---|---|
| `PENDING` | Chờ duyệt |
| `APPROVED` | Đã duyệt |
| `REJECTED` | Từ chối |

### 3.11. ReturnPolicy

| Giá trị | Mô tả |
|---|---|
| `RETURNABLE` | Có thể trả hàng |
| `NO_RETURN` | Không trả hàng |

### 3.12. GroupType

| Giá trị | Mô tả |
|---|---|
| `GREETING_CARD` | Nhóm chọn thiệp |
| `PACKAGING_ACCESSORY` | Nhóm chọn phụ kiện |
| `OTHER` | Nhóm tùy chỉnh khác |

### 3.13. SelectionType

| Giá trị | Mô tả |
|---|---|
| `SINGLE` | Chọn 1 |
| `MULTIPLE` | Chọn nhiều |

### 3.14. PricingMode

| Giá trị | Mô tả |
|---|---|
| `FREE` | Miễn phí |
| `PRODUCT_PRICE` | Giá theo sản phẩm |
| `FIXED_PRICE` | Giá cố định |

### 3.15. ComponentRole

| Giá trị | Mô tả |
|---|---|
| `BOX` | Hộp chứa |
| `PRODUCT` | Sản phẩm trong bundle |
| `ACCESSORY` | Phụ kiện |
| `GREETING_CARD` | Thiệp |

### 3.16. MessageRenderingMethod

| Giá trị | Mô tả |
|---|---|
| `HANDWRITTEN` | Viết tay |
| `PRINTED` | In |

### 3.17. DimensionUnit

| Giá trị | Mô tả |
|---|---|
| `MM` | Milimet |
| `CM` | Xentimét |
| `M` | Mét |

### 3.18. WeightUnit

| Giá trị | Mô tả |
|---|---|
| `G` | Gam |
| `KG` | Kilogam |

### 3.18. GiftBoxReviewStatus

| Giá trị | Mô tả |
|---|---|
| `PENDING` | Chờ duyệt |
| `APPROVED` | Đã duyệt |
| `REJECTED` | Từ chối |
| `REVISION_REQUIRED` | Cần sửa đổi |

---

## 4. API Endpoint

### 4.1. Authentication (Không cần auth)

#### 4.1.1. Đăng nhập

```
POST /api/auth/login
```

**Request Body:**

```json
{
  "phone": "0901234567",
  "password": "SecurePass123!"
}
```

Gửi một trong hai trường `phone` hoặc `email`; `phone` dành cho đăng nhập bằng số điện thoại. Để tương thích client cũ, trường `email` vẫn được chấp nhận và cũng có thể chứa số điện thoại. Nếu gửi cả hai, backend ưu tiên `email`. Số điện thoại được chuẩn hóa về chữ số trước khi xác thực. Tài khoản không có email vẫn đăng nhập bằng `phone`; trường `email` trong response là `null` và `phone` chứa số điện thoại.

**Response (200):**

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "email": null,
    "fullName": "Nguyễn Minh Anh",
    "phone": "0901234567"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

**Cookie:** `refreshToken` (HttpOnly, Secure=false, Path=/, MaxAge=604800s)

**Lỗi:**
- `401` — Email hoặc mật khẩu sai

---

#### 4.1.2. Đăng ký

```
POST /api/auth/register
```

**Request Body:**

```json
{
  "email": "user@example.com",
  "password": "SecurePass123!",
  "fullName": "John Doe",
  "phone": "0839003848"
}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Registration successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "email": "user@example.com",
    "fullName": "John Doe"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

**Cookie:** `refreshToken` (HttpOnly, Secure=false, Path=/, MaxAge=604800s)

**Lỗi:**
- `400` — Validation lỗi
- `409` — Email đã tồn tại

---

#### 4.1.3. Làm mới token

```
POST /api/auth/refresh
```

Không cần Authorization header. Endpoint đọc refresh token từ HttpOnly cookie.

**Response (200):**

```json
{
  "success": true,
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "email": "user@example.com",
    "fullName": "John Doe"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

**Cookie:** `refreshToken` cũ được giữ nguyên (không dùng token rotation)

**Lỗi:**
- `401` — Refresh token không tìm thấy, không hợp lệ hoặc đã hết hạn. Nếu cookie tồn tại nhưng token không hợp lệ/hết hạn, backend xóa cookie; client cần yêu cầu người dùng đăng nhập lại.

**Ví dụ Axios interceptor tự động refresh:**

```javascript
axios.interceptors.response.use(
  response => response,
  async error => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        await axios.post('/api/auth/refresh');
        return axios(originalRequest);
      } catch (refreshError) {
        // Redirect to login
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);
```

---

#### 4.1.4. Đăng xuất

```
POST /api/auth/logout
```

**Response (200):**

```json
{
  "success": true,
  "message": "Logout successful.",
  "data": "Logged out",
  "timestamp": "2026-11-22T17:00:00"
}
```

**Cookie:** `refreshToken` bị xóa (MaxAge=0)

---

### 4.2. Products (Không cần auth)

#### 4.2.1. Lấy danh sách sản phẩm

```
GET /api/products
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `categoryId` | UUID | Không | Lọc theo danh mục |
| `keyword` | String | Không | Tìm tên/mô tả gần đúng, theo cụm hoặc từng từ; không phân biệt dấu tiếng Việt |
| `type` | String | Không | `CUSTOM`, `REGULAR`/`RETAIL`, `SET`, `BOX` hoặc enum `ProductType` như `PACKAGING_ACCESSORY`, `GREETING_CARD` |
| `customComponentType` | String | Không | Lọc lựa chọn custom theo `BOX`, `WRAPPING`, `RIBBON`, `FILLER`, `GREETING_CARD`, `ACCESSORY` |
| `minPrice` | decimal | Không | Giá tối thiểu (bao gồm), tính theo giá của variant |
| `maxPrice` | decimal | Không | Giá tối đa (bao gồm), tính theo giá của variant |
| `cursor` | String | Không | Con trỏ phân trang |
| `pageSize` | int | Không | Số lượng (mặc định 20) |

Các bộ lọc được kết hợp đồng thời. `type=CUSTOM` chọn sản phẩm có `isCustomBoxEligible=true`; các bộ lọc giá chọn sản phẩm có ít nhất một variant nằm trong khoảng giá. Dùng `customComponentType=RIBBON` để lấy product variant dùng làm ruy-băng; response chứa `customComponentType` và ảnh của product/variant. Kết quả luôn sắp xếp sản phẩm mới tạo trước (`createdAt DESC`, sau đó `id DESC`); `cursor` vẫn là UUID sản phẩm cuối trang trước. Ví dụ: `/api/products?customComponentType=RIBBON`.

**Response (200):**

```json
{
  "success": true,
  "message": "Products retrieved successfully",
  "data": {
    "products": [
      {
        "id": "uuid",
        "name": "Gấu bông Teddy 30cm",
        "description": "Gấu bông mềm mại...",
        "productType": "REGULAR",
        "customComponentType": null,
        "status": "AVAILABLE",
        "isCustomBoxEligible": true,
        "category": {
          "id": "uuid",
          "name": "Gấu bông",
          "image": {
            "publicId": "giftly/categories/toys",
            "secureUrl": "https://res.cloudinary.com/demo/toys.jpg"
          }
        },
        "images": [
          {
            "id": "uuid",
            "imageUrl": "http://...",
            "publicId": "...",
            "secureUrl": "https://...",
            "isPrimary": true,
            "displayOrder": 0
          }
        ],
        "variants": [
          {
            "id": "uuid",
            "sku": "SM-RED",
            "price": 50000,
            "stockQuantity": 100,
            "status": "AVAILABLE",
            "images": [ ... ],
            "optionValues": [
              {
                "optionValueId": "uuid",
                "optionName": "Màu sắc",
                "value": "Đỏ",
                "colorHex": "#FF0000"
              },
              {
                "optionValueId": "uuid",
                "optionName": "Kích cỡ",
                "value": "S",
                "colorHex": null
              }
            ]
          }
        ],
        "averageRating": 4.5,
        "reviewCount": 10
      }
    ],
    "nextCursor": "uuid",
    "hasMore": true,
    "totalSize": 20
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.2.2. Lấy chi tiết sản phẩm

```
GET /api/products/{productId}
```

Lấy thông tin chi tiết của một sản phẩm bao gồm variants, ảnh chung, rating và số lượng đánh giá.

**Response (200):**

```json
{
  "success": true,
  "message": "Product retrieved successfully",
  "data": {
    "id": "uuid",
    "name": "Gấu bông Teddy 30cm",
    "description": "Gấu bông mềm mại...",
    "productType": "REGULAR",
    "customComponentType": null,
    "status": "AVAILABLE",
    "isCustomBoxEligible": true,
    "category": {
      "id": "uuid",
      "name": "Gấu bông"
    },
    "images": [
      {
        "id": "uuid",
        "imageUrl": "http://...",
        "publicId": "...",
        "secureUrl": "https://...",
        "isPrimary": true,
        "displayOrder": 0
      }
    ],
    "variants": [
      {
        "id": "uuid",
        "sku": "SM-RED",
        "price": 50000,
        "finalPrice": 55000,
        "stockQuantity": 100,
        "length": 30.0,
        "width": 20.0,
        "height": 15.0,
        "dimensionUnit": "cm",
        "weight": 0.5,
        "weightUnit": "kg",
        "status": "AVAILABLE",
        "isPerishable": false,
        "isBulky": false,
        "returnPolicy": "RETURNABLE",
        "images": [ ... ],
        "optionValues": [
          {
            "optionValueId": "uuid",
            "optionName": "Màu sắc",
            "value": "Đỏ",
            "colorHex": "#FF0000"
          }
        ]
      }
    ],
    "averageRating": 4.5,
    "reviewCount": 10
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

### 4.3. Product Options (Không cần auth)

#### 4.3.1. Lấy tùy chọn sản phẩm

```
GET /api/products/{productId}/options
```

Lấy danh sách tùy chọn (màu sắc, kích thước...) của sản phẩm.

**Response (200):**

```json
{
  "success": true,
  "message": "Product options retrieved successfully",
  "data": [
    {
      "id": "uuid",
      "name": "Màu sắc",
      "displayOrder": 0,
      "values": [
        {
          "id": "uuid",
          "value": "Đỏ",
          "colorHex": "#FF0000"
        },
        {
          "id": "uuid",
          "value": "Xanh",
          "colorHex": "#0000FF"
        }
      ]
    }
  ],
  "timestamp": "2026-11-22T17:00:00"
}
```

#### 4.3.2. Tìm biến thể theo tùy chọn đã chọn (Mới)

```
GET /api/products/{productId}/resolve-variant?optionValueIds=id1,id2,id3
```

Dùng để tìm biến thể (variant) tương ứng với các tùy chọn (màu, kích cỡ...) mà người dùng đã chọn. FE gọi endpoint này khi người dùng chọn màu/kích cỡ trên trang chi tiết sản phẩm.

**Query Parameters:**
- `optionValueIds` (bắt buộc): Danh sách các option value ID, phân cách bằng dấu phẩy

**Response (200):**

```json
{
  "success": true,
  "message": "Variant resolved successfully",
  "data": {
    "id": "uuid",
    "sku": "RED-M-001",
    "price": 99000,
    "length": 30.0,
    "width": 20.0,
    "height": 15.0,
    "dimensionUnit": "cm",
    "weight": 0.5,
    "weightUnit": "kg",
    "stockQuantity": 50,
    "status": "ACTIVE",
    "isPerishable": false,
    "isBulky": false,
    "returnPolicy": "RETURNABLE",
    "images": [
      {
        "id": "uuid",
        "imageUrl": "https://...",
        "isPrimary": true,
        "displayOrder": 0
      }
    ],
    "optionValues": [
      {
        "optionValueId": "uuid",
        "optionName": "Màu sắc",
        "value": "Đỏ",
        "colorHex": "#FF0000"
      },
      {
        "optionValueId": "uuid",
        "optionName": "Kích cỡ",
        "value": "M",
        "colorHex": null
      }
    ]
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

**Lỗi:**
- `404` — Không tìm thấy variant khớp với các option value IDs đã cho

---

### 4.3.3. Admin Product Options (Cần auth, Admin)

Quản lý các nhóm tùy chọn (màu sắc, kích cỡ) và giá trị của chúng cho sản phẩm.

**Cơ chế tính giá:**
- Mỗi variant có `price` (base price) — admin đặt khi tạo variant.
- Mỗi option value có `priceAdjustment` (mặc định 0) — admin đặt mức tăng/giảm giá cho từng giá trị tùy chọn.
- Giá cuối cùng (`finalPrice`) = base price + tổng priceAdjustment của các option values gắn với variant.
- **Ví dụ:** Variant base price = 50000. Option value "Size L" có priceAdjustment = +5000. Option value "Màu đỏ" có priceAdjustment = +0. Final price = 50000 + 5000 + 0 = 55000.
- **Lợi ích:** Xóa option value không ảnh hưởng đến variant — variant vẫn giữ base price. Admin chỉ cần set priceAdjustment cho option value để điều chỉnh giá.

#### Tạo nhóm tùy chọn

```
POST /api/admin/products/{productId}/options
Authorization: Bearer <token>
```

Tạo nhóm tùy chọn mới (ví dụ: "Màu sắc") với các giá trị đi kèm.

**Request Body:**

```json
{
  "name": "Màu sắc",
  "displayOrder": 0,
  "values": [
    { "value": "Đỏ", "colorHex": "#FF0000", "priceAdjustment": 0 },
    { "value": "Xanh", "colorHex": "#0000FF", "priceAdjustment": 0 },
    { "value": "Vàng", "colorHex": "#FFFF00", "priceAdjustment": 5000 }
  ]
}
```

**Response (200):** Trả về `ProductOption` object với danh sách `ProductOptionValue` đã tạo.

#### Cập nhật nhóm tùy chọn

```
PUT /api/admin/products/{productId}/options/{optionId}
Authorization: Bearer <token>
```

Cập nhật tên, thứ tự hiển thị, và/hoặc thay thế toàn bộ giá trị của nhóm option. Nếu `values` được cung cấp, các giá trị cũ sẽ bị thay thế và các link variant-option của giá trị bị xóa sẽ được dọn dẹp.

**Request Body:**

```json
{
  "name": "Màu sắc",
  "displayOrder": 1,
  "values": [
    { "value": "Đỏ", "colorHex": "#FF0000", "priceAdjustment": 0 },
    { "value": "Xanh lá", "colorHex": "#00FF00", "priceAdjustment": 3000 },
    { "value": "Vàng", "colorHex": "#FFFF00", "priceAdjustment": 5000 }
  ]
}
```

**Response (200):** Trả về `ProductOption` object đã cập nhật.

#### Xóa nhóm tùy chọn

```
DELETE /api/admin/products/{productId}/options/{optionId}
Authorization: Bearer <token>
```

Xóa nhóm tùy chọn và tất cả giá trị của nó. Các link variant-option của tất cả giá trị sẽ bị xóa.

**Response (200):** `{"success": true, "message": "Option deleted successfully"}`

#### Thêm giá trị vào nhóm tùy chọn

```
POST /api/admin/products/{productId}/options/{optionId}/values
Authorization: Bearer <token>
```

Thêm giá trị mới (ví dụ: "Xanh lá") vào nhóm tùy chọn đã tồn tại.

**Request Body:**

```json
{
  "value": "Xanh lá",
  "colorHex": "#00FF00",
  "priceAdjustment": 3000
}
```

**Response (200):** Trả về `ProductOptionValue` object đã tạo.

**Lỗi:**
- `400` — Giá trị đã tồn tại trong nhóm (trùng tên, không phân biệt hoa/thường)

#### Cập nhật giá trị tùy chọn

```
PUT /api/admin/products/{productId}/options/{optionId}/values/{valueId}
Authorization: Bearer <token>
```

Cập nhật tên và/hoặc mã màu HEX của một giá trị tùy chọn.

**Request Body:**

```json
{
  "value": "Đỏ tươi",
  "colorHex": "#FF3333",
  "priceAdjustment": 2000
}
```

**Response (200):** Trả về `ProductOptionValue` object đã cập nhật.

#### Xóa giá trị tùy chọn

```
DELETE /api/admin/products/{productId}/options/{optionId}/values/{valueId}
Authorization: Bearer <token>
```

Xóa một giá trị tùy chọn khỏi nhóm. Các link variant-option của giá trị này sẽ bị xóa.

**Response (200):** `{"success": true, "message": "Option value deleted successfully"}`

---

### 4.4. Categories (Không cần auth)

#### 4.4.1. Lấy danh sách danh mục

```
GET /api/categories
```

**Response (200):**

```json
{
  "success": true,
  "message": "Categories retrieved successfully",
  "data": [
    {
      "id": "uuid",
      "name": "Gấu bông",
      "description": "Các loại gấu bông",
      "image": {
        "publicId": "giftly/categories/teddy",
        "secureUrl": "https://res.cloudinary.com/demo/teddy.jpg"
      }
    }
  ],
  "timestamp": "2026-11-22T17:00:00"
}
```

---

### 4.5. Bundles và hộp quà custom

Các API tra cứu bundle không yêu cầu đăng nhập; endpoint mua hộp custom cần xác thực người dùng.

#### 4.5.1. Lấy nhóm tùy chọn bundle

```
GET /api/bundles/variants/{variantId}/option-groups
```

**Response (200):**

```json
{
  "success": true,
  "message": "Bundle option groups retrieved successfully",
  "data": [
    {
      "id": "uuid",
      "name": "Thiệp chúc mừng",
      "groupType": "GREETING_CARD",
      "selectionType": "SINGLE",
      "minSelections": 1,
      "maxSelections": 1,
      "isRequired": true,
      "displayOrder": 0,
      "options": [
        {
          "id": "uuid",
          "productVariantId": "uuid",
          "pricingMode": "FIXED_PRICE",
          "fixedPrice": 10000
        }
      ]
    }
  ],
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.5.2. Lấy thành phần bundle

```
GET /api/bundles/variants/{variantId}/components
```

**Response (200):**

```json
{
  "success": true,
  "message": "Bundle components retrieved successfully",
  "data": [
    {
      "id": "uuid",
      "componentVariantId": "uuid",
      "componentRole": "ACCESSORY",
      "quantity": 1,
      "isRequired": true
    }
  ],
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.5.3. Lấy chính sách biến thể

```
GET /api/bundles/variants/{variantId}/policy
```

**Response (200):**

```json
{
  "success": true,
  "message": "Variant policy retrieved successfully",
  "data": {
    "id": "uuid",
    "variantId": "uuid",
    "isPerishable": true,
    "isBulky": false,
    "shelfLifeHours": 24,
    "returnPolicy": "NO_RETURN",
    "advancePaymentPercent": 50.00
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.5.4. Lấy thông tin hộp quà

```
GET /api/bundles/variants/{variantId}/gift-box-detail
```

**Response (200):**

```json
{
  "success": true,
  "message": "Gift box detail retrieved successfully",
  "data": {
    "id": "uuid",
    "variantId": "uuid",
    "innerLength": 15.0,
    "innerWidth": 10.0,
    "innerHeight": 8.0,
    "maxWeight": 2.0,
    "dimensionUnit": "cm",
    "weightUnit": "kg"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.5.5. Lưu danh sách món custom gift box (Cần auth)

```http
PUT /api/gift-boxes/{giftBoxId}/items
```

Gửi toàn bộ danh sách món thường đang chọn; request này thay thế các món thường hiện có trong cấu hình, nhưng giữ nguyên hộp và các component đã chọn. Đây là cấu hình hộp quà riêng, không phải cart; không yêu cầu số món tối thiểu khi lưu hoặc mua. Mỗi món cần là variant đang bán, đủ tồn kho, đủ điều kiện custom box và vừa sức chứa/khối lượng hộp. Thành phần như hộp, ruy-băng, giấy gói, thiệp được lưu qua API components riêng và tối đa một component cho mỗi loại.

**Request Body:**

```json
{
  "items": [
    { "productVariantId": "variant-uuid-1", "quantity": 2 },
    { "productVariantId": "variant-uuid-2", "quantity": 1 }
  ]
}
```

Gửi `items: []` để xóa các món thường khỏi cấu hình mà vẫn giữ hộp và component.

**Response (200):** Trả về `GiftBoxResponse` đã lưu, gồm hộp, components, danh sách món, ảnh và tổng giá.

Response cũng có `capacityEstimate` do backend tính theo cùng công thức mô tả ở mục **4.12 Gift Boxes**. FE hiển thị trực tiếp các giá trị này, không tự tính lại.

**Lỗi:** `400` nếu variant không phù hợp/không còn bán, số lượng vượt tồn kho, vượt sức chứa/khối lượng hoặc cấu hình không thỏa các ràng buộc; `404` nếu không tìm thấy hộp/variant.

---

#### 4.5.6. Mua hộp quà custom (Cần auth)

```http
POST /api/gift-boxes/{giftBoxId}/purchase
```

**Request Body:**

```json
{
  "addressId": "uuid",
  "quantity": 1,
  "visitorId": "<stable-anonymous-visitor-uuid>"
}
```

`visitorId` tùy chọn; gửi cùng ID mà FE dùng để ghi nhận lượt xem nếu muốn đo conversion. Endpoint tạo đơn trực tiếp từ cấu hình hộp đã lưu, độc lập với cart và không thêm/xóa cart item. Backend kiểm tra quyền sở hữu cấu hình, hộp và các component đã chọn, số lượng hộp, tồn kho, khối lượng và kích thước; không yêu cầu số món thường tối thiểu.

Sau khi tạo order thành công, cấu hình được đánh dấu đã mua và không còn xuất hiện trong danh sách draft; không thể mua hoặc chỉnh sửa cấu hình đó lần nữa. Backend vẫn giữ cấu hình cùng item để bảo toàn quan hệ lịch sử, còn order chứa snapshot riêng của từng thành phần. Nếu tạo order thất bại, cấu hình vẫn là draft.

Phí giao hàng giống checkout cart: `50.000` nếu có variant cồng kềnh (`isBulky`), dễ hỏng (`isPerishable`) hoặc không đổi trả (`NO_RETURN`), còn lại `35.000`. Hàng dễ hỏng/không đổi trả chỉ được giao tới địa chỉ TP. Hồ Chí Minh (mã tỉnh `79`); ngoài vùng trả `400` và order không được tạo. Với địa chỉ legacy không có `provinceCode`, backend nhận diện tên `city` TP.HCM sau khi bỏ dấu và ký tự phân cách; nên dùng mã danh mục cho địa chỉ mới. Client không gửi phí ship; response `OrderResponse` có `shippingFee` và `totalAmount` đã tính phí.

**Response (200):** Trả `OrderResponse`; `items` chứa một order item hộp custom với `giftBoxConfigId` và danh sách `components` snapshot.

---

### 4.6. Shopping Cart (Cần auth)

#### 4.6.1. Lấy giỏ hàng

```
GET /api/cart
```

**Response (200):**

```json
{
  "success": true,
  "message": "Cart retrieved successfully",
  "data": {
    "id": "uuid",
    "items": [
      {
        "id": "uuid",
        "productVariantId": "uuid",
        "productName": "Gấu bông Teddy",
        "price": 50000,
        "thumbnailUrl": "https://...",
        "quantity": 2
      }
    ],
    "subtotal": 100000,
    "totalItems": 2
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.6.2. Thêm vào giỏ hàng

```
POST /api/cart/items
```

**Request Body:**

```json
{
  "productVariantId": "uuid",
  "quantity": 1
}
```

Giỏ hàng chỉ nhận `productVariantId` của sản phẩm thường. Hộp quà custom được mua riêng qua `POST /api/gift-boxes/{giftBoxId}/purchase`, không được thêm vào hoặc checkout cùng giỏ hàng.

**Response (200):** Trả về `CartResponse` đã cập nhật.

**Lỗi:**
- `400` — Validation lỗi (quantity < 1)

---

#### 4.6.3. Cập nhật số lượng

```
PUT /api/cart/items/{itemId}
```

**Request Body:**

```json
{
  "quantity": 3
}
```

**Response (200):** Trả về `CartResponse` đã cập nhật.

---

#### 4.6.4. Xóa sản phẩm khỏi giỏ

```
DELETE /api/cart/items/{itemId}
```

**Response (200):** Trả về `CartResponse` đã cập nhật.

---

#### 4.6.5. Xóa toàn bộ giỏ hàng

```
DELETE /api/cart
```

**Response (200):**

```json
{
  "success": true,
  "message": "Cart cleared",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

### 4.7. Orders (Cần auth)

#### 4.7.1. Tạo đơn hàng

```
POST /api/orders
```

**Request Body:**

```json
{
  "addressId": "uuid",
  "visitorId": "<stable-anonymous-visitor-uuid>"
}
```

`visitorId` tùy chọn và phải khớp với ID đã dùng khi ghi nhận lượt xem để conversion attribution hoạt động. Phí giao hàng được tính ở backend: `50.000` nếu order có ít nhất một variant `isBulky`, `isPerishable` hoặc `returnPolicy=NO_RETURN`; còn lại `35.000`. Hàng dễ hỏng hoặc `NO_RETURN` chỉ giao tới TP. Hồ Chí Minh (mã tỉnh `79`) theo danh mục sau sáp nhập; ngoài vùng trả `400` và không tạo đơn. Với địa chỉ legacy không có `provinceCode`, backend nhận diện tên `city` TP.HCM sau khi bỏ dấu và ký tự phân cách; client không gửi `shippingFee`.

**Response (200):**

```json
{
  "success": true,
  "message": "Order created successfully",
  "data": {
    "id": "uuid",
    "orderNumber": "ORD-20261122-001",
    "subtotal": 100000,
    "shippingFee": 35000,
    "totalAmount": 135000,
    "status": "PENDING_CONFIRMATION",
    "orderedAt": "2026-11-22T17:00:00",
    "address": {
      "id": "uuid",
      "recipientName": "John Doe",
      "phone": "0839003848",
      "addressLine": "12 Đường Nguyễn Huệ, Thành phố Thủ Dầu Một",
      "ward": "Phường Thủ Dầu Một",
      "district": null,
      "city": "TP. Hồ Chí Minh",
      "provinceCode": "79",
      "provinceName": "TP. Hồ Chí Minh",
      "communeCode": "25747",
      "communeName": "Phường Thủ Dầu Một"
    },
    "items": [
      {
        "id": "uuid",
        "productVariantId": "uuid",
        "giftBoxConfigId": null,
        "itemName": "Gấu bông Teddy",
        "unitPrice": 50000,
        "quantity": 2,
        "subtotal": 100000,
        "components": []
      }
    ]
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

##### Mua một sản phẩm không qua giỏ hàng

Khách hàng có thể tạo đơn trực tiếp cho một variant mà không cần thêm vào giỏ. Endpoint này không đọc, xóa hoặc thay đổi các mặt hàng đang có trong giỏ.

```http
POST /api/orders/single-product
```

**Request Body:**

```json
{
  "productVariantId": "<variant-uuid>",
  "addressId": "<address-uuid>",
  "quantity": 2,
  "visitorId": "<stable-anonymous-visitor-uuid>"
}
```

`productVariantId`, `addressId` và `quantity` là bắt buộc; `quantity` phải từ 1 trở lên. `visitorId` tùy chọn để attribution conversion. Variant và sản phẩm phải đang `AVAILABLE`, tồn kho phải đủ, và địa chỉ phải thuộc người dùng hiện tại. Giá được lấy từ catalog, phí giao hàng/chính sách sản phẩm giống luồng tạo đơn từ giỏ hàng; tồn kho bị trừ khi tạo đơn. Request thành công trả cùng cấu trúc `OrderResponse` như `POST /api/orders` (HTTP `200`, message `Order created successfully`); request sai trả HTTP `400`, variant/địa chỉ không tồn tại trả HTTP `404`.

Đơn hộp quà custom được tạo độc lập qua endpoint mua hộp bên dưới; `giftBoxConfigId` và `components` trong order item lưu cấu hình cùng snapshot tên, SKU, loại, số lượng, giá và lời nhắn tại thời điểm đặt hàng. Tồn kho hộp và từng thành phần được trừ khi đặt hàng, hoàn lại khi hủy đơn.

---

#### 4.7.2. Lấy danh sách đơn hàng của tôi

```
GET /api/orders
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `cursor` | String | Không | Con trỏ phân trang |
| `pageSize` | int | Không | Số lượng (mặc định 20) |
| `keyword` | String | Không | Tìm gần đúng, không phân biệt hoa/thường trong tên sản phẩm và tên hộp/thành phần hộp custom đã lưu tại thời điểm đặt hàng |
| `date` | `YYYY-MM-DD` | Không | Lọc đúng một ngày (bao gồm cả ngày đó) |
| `fromDate`, `toDate` | `YYYY-MM-DD` | Không | Khoảng ngày; mỗi đầu mút tùy chọn và đều được tính bao gồm |
| `amount` | decimal | Không | Lọc đúng tổng tiền đơn (`totalAmount`, gồm phí giao hàng) |
| `minAmount`, `maxAmount` | decimal | Không | Khoảng tổng tiền, hai biên bao gồm; mỗi đầu mút tùy chọn |

`date` không được kết hợp với `fromDate`/`toDate`; `amount` không được kết hợp với `minAmount`/`maxAmount`. `fromDate` phải không muộn hơn `toDate`, `minAmount` không lớn hơn `maxAmount`, và giá trị tiền không được âm; request sai trả `400`. Search/date/amount có thể kết hợp với nhau và với cursor pagination; mọi kết quả luôn giới hạn theo user đăng nhập. Tên được tìm từ snapshot trong order nên không đổi khi catalog được đổi tên.

Ví dụ kết hợp tìm sản phẩm/hộp, lọc khoảng ngày và khoảng tiền:

```http
GET /api/orders?keyword=G%E1%BA%A5u%20b%C3%B4ng&fromDate=2026-11-01&toDate=2026-11-30&minAmount=100000&maxAmount=500000&pageSize=20
```

**Response (200):**

```json
{
  "success": true,
  "message": "Orders retrieved successfully",
  "data": {
    "orders": [ ... ],
    "nextCursor": "uuid",
    "hasMore": true,
    "totalSize": 20
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.7.3. Lấy chi tiết đơn hàng

```
GET /api/orders/{orderId}
```

**Response (200):** Trả về `OrderResponse`.

**Lỗi:**
- `404` — Đơn hàng không tồn tại
- `403` — Không phải đơn hàng của bạn

---

#### 4.7.4. Hủy đơn hàng

```
PUT /api/orders/{orderId}/cancel
```

**Response (200):** Trả về `OrderResponse` đã cập nhật status.

---

### 4.8. Reviews (GET công khai; thao tác cá nhân cần auth)

#### 4.8.1. Tạo đánh giá

```
POST /api/reviews
Content-Type: application/json
```

FE upload ảnh trực tiếp lên Cloudinary trước, sau đó gửi thông tin ảnh Cloudinary trong JSON. Backend không nhận file ảnh và không upload ảnh.

| Field | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `orderItemId` | UUID | Có | Dòng đơn hàng được đánh giá |
| `rating` | Integer | Có | Điểm đánh giá từ 1 đến 5 |
| `title` | String | Không | Tiêu đề đánh giá |
| `comment` | String | Không | Nội dung đánh giá |
| `images` | Array | Không | Tối đa 3 đối tượng, mỗi đối tượng gồm `publicId` và `secureUrl` từ Cloudinary |

**Request JSON:**

```json
{
  "orderItemId": "uuid",
  "rating": 5,
  "title": "Sản phẩm tuyệt vời!",
  "comment": "Chất lượng tốt, giao hàng nhanh.",
  "images": [
    {
      "publicId": "giftly/reviews/review-photo-1",
      "secureUrl": "https://res.cloudinary.com/demo/image/upload/v1730000000/giftly/reviews/review-photo-1.jpg"
    }
  ]
}
```

`images` có thể bỏ qua hoặc là mảng rỗng. Gửi từ 1 đến tối đa 3 ảnh đã upload thành công; mỗi phần tử cần cả `publicId` và `secureUrl`.

**Response (200):**

```json
{
  "success": true,
  "message": "Review created successfully",
  "data": {
    "id": "uuid",
    "userId": "uuid",
    "userEmail": "user@example.com",
    "product": {
      "id": "uuid",
      "name": "Gấu bông Teddy",
      "thumbnailUrl": "https://..."
    },
    "productVariantId": "uuid",
    "rating": 5,
    "title": "Sản phẩm tuyệt vời!",
    "comment": "Chất lượng tốt, giao hàng nhanh.",
    "imageUrls": ["https://..."],
    "createdAt": "2026-11-22T17:00:00",
    "updatedAt": "2026-11-22T17:00:00"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.8.2. Lấy đánh giá theo sản phẩm (phân trang)

```
GET /api/reviews/product/{productId}?page=0&size=20&sort=createdAt,desc&rating=5
```

Endpoint này **public, không cần Bearer token**. Danh sách review theo sản phẩm hỗ trợ phân trang trực tiếp; không cần thêm hậu tố `/paginated`. Response có cấu trúc ổn định `ApiResponse<PageResponse<ReviewResponse>>`, vì vậy danh sách nằm trong `data.content`.

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `rating` | Short | Không | Lọc theo sao (1-5) |
| `page` | int | Không | Trang (mặc định 0) |
| `size` | int | Không | Số lượng (mặc định 20) |
| `sort` | String | Không | Sắp xếp (mặc định `createdAt,desc`; ví dụ `rating,desc`) |

**Response (200):**

```json
{
  "success": true,
  "message": "Reviews retrieved successfully",
  "data": {
    "content": [{
      "id": "uuid",
      "rating": 5,
      "title": "Sản phẩm tuyệt vời!",
      "comment": "Chất lượng tốt, giao hàng nhanh.",
      "imageUrls": [],
      "createdAt": "2026-11-22T17:00:00"
    }],
    "page": 0,
    "size": 20,
    "totalElements": 42,
    "totalPages": 3,
    "first": true,
    "last": false
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.8.3. Lấy đánh giá của tôi

```
GET /api/reviews/me
```

Endpoint này cần Bearer token và chỉ trả review của user đang đăng nhập.

**Query Parameters:** `page`, `size`, `sort` (mặc định `createdAt,desc`).

**Response (200):** Trả về `ApiResponse<PageResponse<ReviewResponse>>`; danh sách review nằm trong `data.content`.

---

#### 4.8.4. Lấy đánh giá theo ID

```
GET /api/reviews/{reviewId}
```

Endpoint này **public, không cần Bearer token**.

**Response (200):** Trả về `ReviewResponse`.

---

#### 4.8.5. Xóa đánh giá của tôi

```
DELETE /api/reviews/{reviewId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Review deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

### 4.9. User Profile (Cần auth)

#### 4.9.1. Lấy thông tin cá nhân

```
GET /api/users/me
```

**Response (200):**

```json
{
  "success": true,
  "message": "User profile retrieved successfully",
  "data": {
    "id": "uuid",
    "email": "user@example.com",
    "fullName": "John Doe",
    "phone": "0839003848",
    "status": "ACTIVE",
    "roles": ["USER"],
    "createdAt": "2026-11-22T17:00:00"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

**Lưu ý:** Field `roles` trả về danh sách vai trò của user (ví dụ: `["USER"]`, `["ADMIN", "USER"]`). FE có thể dùng field này để xác định quyền admin mà không cần gọi thử `/api/admin/dashboard/stats`.

---

#### 4.9.2. Cập nhật thông tin cá nhân

```
PUT /api/users/me
```

**Request Body:**

```json
{
  "fullName": "John Doe Updated",
  "phone": "0901234567"
}
```

**Response (200):** Trả về `UserResponse` đã cập nhật.

---

#### 4.9.3. Cập nhật profile admin

```
PATCH /api/users/me
```

**Request Body:**

```json
{
  "secretCode": "123456",
  "fullName": "John Doe",
  "phone": "0901234567",
  "password": "NewSecurePass123!"
}
```

**Response (200):** Trả về `UserResponse` đã cập nhật.

---

### 4.10. Administrative directory and addresses

Danh mục được đóng gói trong backend, không cần gọi dịch vụ địa chỉ ngoài. Data source: HuyChuong, [Vietnam Administrative Units](https://github.com/HuyChuong/vietnam-administrative-units), CC BY 4.0; dữ liệu gốc hiện tại đến 20/09/2026, gồm 34 tỉnh/thành và 3.321 đơn vị cấp xã. Backend nạp/cập nhật dữ liệu khi khởi động sau migration V26. Giới hạn giao hàng TP.HCM hiện hiểu là toàn bộ địa giới mới của tỉnh/thành mã `79`, gồm các đơn vị được sáp nhập; nếu nghiệp vụ muốn giới hạn riêng khu vực nội thành cũ thì cần danh sách vùng giao hàng chi tiết hơn.

#### 4.10.1. Danh sách tỉnh/thành

```http
GET /api/locations/provinces
```

Public, không cần auth. Trả `200 ApiResponse<ProvinceResponse[]>`; mỗi phần tử có `code`, `name`, `fullName`, `type`, `communeCount`.

```json
{
  "success": true,
  "message": "Success",
  "data": [
    { "code": "79", "name": "TP. Hồ Chí Minh", "fullName": "Thành phố Hồ Chí Minh", "type": "Thành phố", "communeCount": 168 }
  ],
  "timestamp": "2026-11-30T15:00:00"
}
```

#### 4.10.2. Danh sách xã/phường/đặc khu

```http
GET /api/locations/provinces/{provinceCode}/communes
```

Public, không cần auth. Trả `200 ApiResponse<CommuneResponse[]>`; mỗi phần tử có `code`, `name`, `type`, `provinceCode`, `provinceName`, `postalCode`. Province không tồn tại trả `400`.

Ví dụ response:

```json
{
  "success": true,
  "message": "Success",
  "data": [
    {
      "code": "25747",
      "name": "Phường Thủ Dầu Một",
      "type": "Phường",
      "provinceCode": "79",
      "provinceName": "TP. Hồ Chí Minh",
      "postalCode": null
    }
  ],
  "timestamp": "2026-11-30T15:00:00"
}
```

#### 4.10.3. CRUD địa chỉ giao hàng (Cần auth)

Các endpoint CRUD địa chỉ đều cần user đăng nhập. Địa chỉ mới nên gửi mã từ API danh mục. `provinceCode` và `communeCode` phải gửi cùng nhau; backend xác minh xã/phường thuộc đúng tỉnh/thành rồi tự lưu `city`/`ward` tương ứng. `district` vẫn được chấp nhận cho tương thích với địa chỉ cũ, nhưng không thuộc cấu trúc hành chính mới. Payload legacy không gửi cả hai mã vẫn được chấp nhận nếu có `city`; `ward`/`district` là text tùy chọn. Nếu dùng mã hành chính thì gửi cả hai mã, không gửi đơn lẻ.

`POST` yêu cầu `recipientName`, `phone`, `addressLine`; `isDefault` tùy chọn, mặc định `false`. `PUT /api/addresses/{addressId}` là update (không phải partial PATCH): phải gửi `recipientName`, `phone`, `addressLine` và một trong hai kiểu location: cặp mã tỉnh/xã hoặc payload legacy có `city`. `ward`/`district` không gửi trong payload legacy sẽ thành `null`; endpoint update không nhận `isDefault`, hãy dùng `PUT /api/addresses/{addressId}/set-default` để đổi mặc định. Mọi `AddressResponse` có thêm `provinceCode`, `provinceName`, `communeCode`, `communeName`; với địa chỉ legacy, mã có thể là `null` và các tên được lấy từ `city`/`ward` đã lưu.

##### Tạo địa chỉ — `POST /api/addresses`

```
POST /api/addresses
```

**Request Body:**

```json
{
  "recipientName": "John Doe",
  "phone": "0839003848",
  "provinceCode": "79",
  "communeCode": "25747",
  "addressLine": "12 Đường Nguyễn Huệ, số nhà 12",
  "isDefault": true
}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Address created successfully",
  "data": {
    "id": "uuid",
    "recipientName": "John Doe",
    "phone": "0839003848",
    "addressLine": "12 Đường Nguyễn Huệ, số nhà 12",
    "ward": "Phường Thủ Dầu Một",
    "district": null,
    "city": "TP. Hồ Chí Minh",
    "isDefault": true,
    "provinceCode": "79",
    "provinceName": "TP. Hồ Chí Minh",
    "communeCode": "25747",
    "communeName": "Phường Thủ Dầu Một"
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

##### Cập nhật địa chỉ — `PUT /api/addresses/{addressId}`

```
PUT /api/addresses/{addressId}
```

**Request Body:**

```json
{
  "recipientName": "John Doe",
  "phone": "0839003848",
  "addressLine": "456 Đường XYZ",
  "provinceCode": "79",
  "communeCode": "25747"
}
```

**Response (200):** Trả về `ApiResponse<AddressResponse>` đã cập nhật. Cặp mã không tồn tại/không khớp tỉnh hoặc thiếu `city` trong payload legacy trả `400`. Địa chỉ không thuộc user hiện tại bị từ chối; địa chỉ không tồn tại trả `404`.

---

##### Đặt địa chỉ mặc định

```
PUT /api/addresses/{addressId}/set-default
```

**Response (200):** Trả `ApiResponse<AddressResponse>` đã cập nhật.

Endpoint này bỏ mặc định ở địa chỉ khác của cùng user. Không cần gửi request body.

---

##### Xóa địa chỉ

```
DELETE /api/addresses/{addressId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Address deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

##### Lấy danh sách địa chỉ của tôi

```
GET /api/addresses
```

**Response (200):** Trả `ApiResponse<List<AddressResponse>>`; mỗi địa chỉ có cùng schema `AddressResponse` được minh họa ở endpoint tạo.

---

##### Lấy địa chỉ theo ID

```
GET /api/addresses/{addressId}
```

**Response (200):** Trả `ApiResponse<AddressResponse>`; chỉ đọc được địa chỉ thuộc user hiện tại.

---

### 4.11. Payments (Cần auth)

#### 4.11.1. Tạo thanh toán

```
POST /api/payments
```

**Request Body:**

```json
{
  "orderId": "uuid",
  "paymentMethod": "COD"
}
```

`paymentMethod` chỉ nhận `COD` hoặc `ZALOPAY`.

**Response (201):**

```json
{
  "success": true,
  "message": "Payment created successfully",
  "data": {
    "id": "uuid",
    "orderId": "uuid",
    "paymentMethod": "COD",
    "paymentStatus": "PENDING",
    "paymentStage": "FULL_PAYMENT",
    "amount": 135000,
    "paidAt": null,
    "checkoutUrl": null
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

Với `ZALOPAY`, `checkoutUrl` sẽ chứa URL thanh toán.

---

#### 4.11.2. Lấy thanh toán theo đơn hàng

```
GET /api/payments/order/{orderId}
```

**Response (200):** Trả về `List<PaymentResponse>`.

---

#### 4.11.3. Lấy thanh toán theo ID

```
GET /api/payments/{paymentId}
```

**Response (200):** Trả về `PaymentResponse`.

---

#### 4.11.4. ZaloPay callback

```
POST /api/payments/{paymentId}/zalopay/callback?success=true
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `success` | boolean | Có | `true` = thành công, `false` = thất bại |

**Response (200):** Trả về `PaymentResponse` đã cập nhật.

---

### 4.12. Gift Boxes (Cần auth)

Mọi response `GiftBoxResponse` trong các API tạo/cập nhật/lấy/xóa item đều kèm `capacityEstimate`; FE dùng dữ liệu này làm nguồn chuẩn để hiển thị độ đầy, không tự cộng thể tích. Backend quy đổi kích thước về `cm`, tính `capacityVolumeCm3 = innerLength × innerWidth × innerHeight` và `occupiedVolumeCm3 = tổng(length × width × height × quantity)` của các món thường không phải phụ kiện đóng gói/thiệp. `fillPercentage = occupiedVolumeCm3 / capacityVolumeCm3 × 100`, làm tròn hai chữ số thập phân; giá trị không bị chặn ở 100%.

```json
"capacityEstimate": {
  "occupiedVolumeCm3": 200.00,
  "capacityVolumeCm3": 2000.00,
  "fillPercentage": 10.00,
  "complete": true
}
```

Nếu thiếu/kích thước không hợp lệ hoặc thiếu đơn vị của hộp hay bất kỳ món thường nào được tính, `complete` là `false` và `fillPercentage` là `null`; `occupiedVolumeCm3` cũng là `null` nếu thiếu kích thước món, còn `capacityVolumeCm3` là `null` nếu thiếu kích thước hộp. Khi `complete=false`, FE nên hiển thị trạng thái chưa đủ dữ liệu thay vì tự ước tính. Đây là ước tính theo tổng thể tích, không mô phỏng cách xếp món và không thay thế validation lọt kích thước/khối lượng khi lưu hoặc mua.

#### 4.12.1. Tạo hộp quà

```
POST /api/gift-boxes
```

**Request Body:**

```json
{
  "boxVariantId": "uuid",
  "components": [
    { "productVariantId": "ribbon-variant-uuid" },
    { "productVariantId": "card-variant-uuid" }
  ],
  "items": [
    {
      "productVariantId": "uuid",
      "quantity": 1
    },
    {
      "productVariantId": "uuid",
      "quantity": 2
    }
  ]
}
```

Chọn hộp sẽ tạo cấu hình draft được lưu trên backend ngay lập tức; có thể gửi `items: []` và bỏ `components` nếu chưa chọn món/phụ kiện. Hãy lưu `data.id` để tiếp tục autosave. Cấu hình vẫn còn sau khi đăng xuất/đăng nhập và chỉ bị xóa khi gọi DELETE.

**Response (200):**

```json
{
  "success": true,
  "message": "Gift box created successfully",
  "data": {
    "id": "uuid",
    "boxProduct": {
      "variantId": "uuid",
      "name": "Hộp quà cao cấp",
      "sku": "BOX-L",
      "price": 20000,
      "images": [ { "secureUrl": "https://...", "isPrimary": true } ]
    },
    "components": [
      {
        "variantId": "uuid",
        "componentType": "RIBBON",
        "name": "Ruy-băng lụa đỏ",
        "sku": "RIBBON-RED",
        "price": 5000,
        "images": [ { "secureUrl": "https://...", "isPrimary": true } ]
      }
    ],
    "items": [
      {
        "id": "uuid",
        "variantId": "uuid",
        "productName": "Gấu bông Teddy",
        "sku": "SM-RED",
        "price": 50000,
        "quantity": 1,
        "subtotal": 50000,
        "images": [ { "secureUrl": "https://...", "isPrimary": true } ]
      }
    ],
    "totalPrice": 75000,
    "capacityEstimate": {
      "occupiedVolumeCm3": 100.00,
      "capacityVolumeCm3": 6000.00,
      "fillPercentage": 1.67,
      "complete": true
    }
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.12.2. Cập nhật toàn bộ draft hộp quà

```
PUT /api/gift-boxes/{giftBoxId}
```

Thay thế hộp, toàn bộ component và toàn bộ món thường trong draft nhưng giữ nguyên `giftBoxId`. Gửi các mảng `components` và `items` kể cả khi rỗng; `items: []` xóa món thường, `components: []` bỏ hết phụ kiện/thiệp. Có thể đổi variant hộp bằng request này, không cần xóa rồi tạo cấu hình mới.

**Request Body:**

```json
{
  "boxVariantId": "box-variant-uuid",
  "components": [
    { "productVariantId": "ribbon-variant-uuid" },
    { "productVariantId": "card-variant-uuid" }
  ],
  "items": [
    { "productVariantId": "content-variant-uuid", "quantity": 2 }
  ]
}
```

Draft được phép lưu với bất kỳ số lượng món thường nào, kể cả danh sách rỗng; không có số món tối thiểu khi mua. Mỗi loại component chỉ nhận một lựa chọn. Backend kiểm tra variant đang bán, eligibility, tồn kho, sức chứa và khối lượng; request không hợp lệ sẽ rollback, giữ nguyên cấu hình trước đó.

**Response (200):** Trả `ApiResponse<GiftBoxResponse>` với cùng `id` và cấu hình mới đã lưu.

---

#### 4.12.3. Lấy danh sách hộp quà của tôi

```
GET /api/gift-boxes
```

Danh sách draft chưa mua của user hiện tại. Gọi endpoint này sau khi đăng nhập lại để khôi phục draft; draft không có thời hạn tự xóa. Sau khi mua thành công, cấu hình được loại khỏi danh sách này.

**Response (200):** Trả về `ApiResponse<List<GiftBoxResponse>>`.

---

#### 4.12.4. Lấy chi tiết hộp quà

```
GET /api/gift-boxes/{id}
```

**Response (200):** Trả về `ApiResponse<GiftBoxResponse>` nếu cấu hình vẫn là draft. Cấu hình đã mua trả `404` qua endpoint draft này; xem chi tiết hộp đã mua trong order tương ứng.

---

#### 4.12.5. Xóa hộp quà

```
DELETE /api/gift-boxes/{id}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Gift box deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

Không thể xóa cấu hình đã mua vì order còn tham chiếu cấu hình đó; backend trả `400` để bảo toàn lịch sử.

#### 4.12.6. Thêm/xóa thành phần custom

`POST /api/gift-boxes/{giftBoxId}/components` nhận `{ "productVariantId": "uuid" }`; backend lấy `customComponentType` từ product và từ chối nếu cấu hình đã có thành phần cùng loại. `DELETE /api/gift-boxes/{giftBoxId}/components/{componentType}` xóa lựa chọn theo loại (không thể xóa `BOX`). Ảnh, SKU và giá được trả kèm trong `GiftBoxResponse`.

---

#### 4.12.7. Xóa một món thường khỏi hộp đang gom

```http
DELETE /api/gift-boxes/{giftBoxId}/items/{itemId}
```

Cần Bearer token. `itemId` là `id` của phần tử trong `GiftBoxResponse.items[]` (không phải `variantId`). Không có request body. Endpoint chỉ xóa món thường; thành phần như ruy-băng/thiệp phải xóa qua `/components/{componentType}`, còn hộp bắt buộc không thể xóa riêng.

**Response (200):** `ApiResponse<GiftBoxResponse>` với danh sách món đã cập nhật. Trả `404` nếu không tìm thấy draft/món; trả `400` nếu món không thuộc hộp, không phải món thường, hoặc draft không thuộc người dùng hiện tại. Có thể dùng `PUT /api/gift-boxes/{giftBoxId}/items` với `{"items":[]}` để xóa toàn bộ món thường cùng lúc.

---

### 4.13. Admin APIs (Cần ADMIN role)

Tất cả API admin yêu cầu role `ADMIN` và JWT Bearer token.

#### 4.13.1. Dashboard

```
GET /api/admin/dashboard/stats
```

**Response (200):**

```json
{
  "success": true,
  "message": "Success",
  "data": {
    "totalProducts": 100,
    "totalCategories": 10,
    "totalOrders": 500,
    "totalUsers": 200,
    "totalReviews": 150,
    "totalRevenue": 50000000,
    "averageOrderValue": 250000,
    "paidOrderCount": 200,
    "pendingOrders": 25,
    "lowStockProducts": 5
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.13.2. Admin Analytics

Tất cả `/api/admin/analytics/**` yêu cầu `Authorization: Bearer <access_token>` của tài khoản có role `ADMIN`. Các request là `GET`, không có body; thành công trả HTTP `200` và dùng wrapper `ApiResponse<T>` như phần ví dụ. Các query `from`/`to` dùng định dạng `YYYY-MM-DD`, tính inclusive; mặc định `to` là hôm nay và `from` là 29 ngày trước đó (tổng cộng 30 ngày). `from` sau `to` trả `400`.

Các khoản doanh thu, payment, product sales và customer analytics lọc theo thời điểm thanh toán `paidAt` của payment `PAID`. Riêng `overview.totalOrderCount` và `overview.customerCount` đếm theo `orderedAt`; `overview.averageOrderValue` lấy tổng `order.totalAmount` của paid orders trong kỳ chia cho số paid order.

**Tổng quan — `GET /api/admin/analytics/overview?from=2026-11-01&to=2026-11-30`**

Response `data` có dạng:

```json
{
  "from": "2026-11-01",
  "to": "2026-11-30",
  "totalRevenue": 12500000.00,
  "averageOrderValue": 425000.00,
  "paidOrderCount": 28,
  "totalOrderCount": 34,
  "customerCount": 26
}
```

`totalRevenue` là tổng tiền payment đã thu; `averageOrderValue` dùng tổng giá trị đơn, không phải số tiền đã thu.

**Doanh thu từng ngày — `GET /api/admin/analytics/revenue/daily?from=2026-11-01&to=2026-11-03`**

`data` là danh sách liên tục theo ngày; ngày không có payment được trả với số liệu bằng 0.

```json
[
  { "date": "2026-11-01", "revenue": 800000.00, "paymentCount": 2, "paidOrderCount": 2 },
  { "date": "2026-11-02", "revenue": 0.00, "paymentCount": 0, "paidOrderCount": 0 },
  { "date": "2026-11-03", "revenue": 1250000.00, "paymentCount": 3, "paidOrderCount": 2 }
]
```

**So sánh kỳ — `GET /api/admin/analytics/revenue/comparison?period=MONTH`**

`period` tùy chọn, nhận `DAY`, `WEEK`, `MONTH`, `YEAR`; mặc định `MONTH`. Giá trị khác trả `400`. `DAY` so hôm nay với cùng thứ tuần trước; `WEEK` so từ thứ Hai đến hôm nay với cùng số ngày tuần trước; `MONTH` so đầu tháng đến hôm nay với đầu tháng trước đến ngày tương ứng (giới hạn theo số ngày của tháng trước); `YEAR` so đầu năm đến hôm nay với đầu năm trước đến ngày tương ứng.

```json
{
  "period": "MONTH",
  "currentFrom": "2026-11-01",
  "currentTo": "2026-11-30",
  "previousFrom": "2026-10-01",
  "previousTo": "2026-10-30",
  "revenue": 12500000.00,
  "previousRevenue": 10000000.00,
  "revenueGrowthPercent": 25.00,
  "netRevenue": 12500000.00,
  "grossProfit": 4200000.00,
  "grossProfitMarginPercent": 33.60,
  "costCoveragePercent": 100.00,
  "averageOrderValue": 425000.00,
  "paidOrderCount": 28
}
```

`revenue`/`previousRevenue` là tiền payment `PAID` đã thu; `netRevenue` hiện là tổng `order.subtotal` của đơn có payment PAID trong kỳ, chưa trừ discount/refund vì hệ thống chưa lưu các khoản này. `grossProfit` là `netRevenue` trừ giá vốn snapshot; `grossProfit` là `null` nếu thiếu giá vốn ở bất kỳ dòng hàng/component nào, còn margin là `null` nếu thiếu giá vốn hoặc `netRevenue` bằng 0. `revenueGrowthPercent` là `null` nếu doanh thu kỳ trước bằng 0 nhưng kỳ này lớn hơn 0; nếu cả hai kỳ bằng 0 thì trả 0.

**Doanh thu theo danh mục — `GET /api/admin/analytics/revenue/by-category?from=2026-11-01&to=2026-11-30`**

`data` là mảng `{categoryId, categoryName, revenue, unitsSold}`, sắp theo revenue giảm dần. Chỉ tính item mua trực tiếp qua product variant trong đơn có payment PAID; chưa phân bổ doanh thu hộp custom cho danh mục các component.

```json
[
  { "categoryId": "<category-uuid>", "categoryName": "Gấu bông", "revenue": 6200000.00, "unitsSold": 31 },
  { "categoryId": "<category-uuid>", "categoryName": "Đồ trang trí", "revenue": 1800000.00, "unitsSold": 9 }
]
```

**Doanh thu theo phương thức — `GET /api/admin/analytics/revenue/by-payment-method?from=2026-11-01&to=2026-11-30`**

`data` là mảng `{paymentMethod, revenue, paymentCount, paidOrderCount}`. Bao gồm mọi phương thức hiện được hỗ trợ (`COD`, `ZALOPAY`); phương thức không có giao dịch vẫn xuất hiện với giá trị 0.

```json
[
  { "paymentMethod": "COD", "revenue": 7500000.00, "paymentCount": 18, "paidOrderCount": 18 },
  { "paymentMethod": "ZALOPAY", "revenue": 5000000.00, "paymentCount": 12, "paidOrderCount": 10 }
]
```

**Hiệu suất sản phẩm — `GET /api/admin/analytics/products/performance?from=2026-11-01&to=2026-11-30&sortBy=REVENUE&limit=20`**

`sortBy` tùy chọn, nhận `REVENUE` (mặc định), `UNITS_SOLD`, `LOW_PERFORMING`, `CONVERSION`; `limit` mặc định 20, giới hạn 1–100. `sortBy` không hợp lệ hoặc `limit` ngoài khoảng trả `400`. `data` trả median doanh thu/số lượng, tổng giá trị tồn và metrics sản phẩm. Chỉ sản phẩm không ở trạng thái `DISCONTINUED` được xét; median dùng toàn bộ sản phẩm được xét, kể cả sản phẩm chưa bán.

```json
{
  "from": "2026-11-01",
  "to": "2026-11-30",
  "revenueMedian": 500000.00,
  "unitsSoldMedian": 4.00,
  "inventoryValue": 35000000.00,
  "inventoryCostCoveragePercent": 82.50,
  "products": [
    {
      "productId": "<product-uuid>",
      "productName": "Gấu bông Teddy",
      "categoryId": "<category-uuid>",
      "categoryName": "Gấu bông",
      "unitsSold": 31,
      "paidOrderCount": 24,
      "revenue": 6200000.00,
      "grossProfit": 2100000.00,
      "conversionRatePercent": 12.50,
      "uniqueVisitors": 200,
      "convertedVisitors": 25,
      "currentStock": 40,
      "inventoryValue": 4800000.00,
      "stockTurnoverRate": 1.0123,
      "sellThroughRate": 43.66,
      "performanceSegment": "STARS",
      "inventoryMetricsEstimated": true
    }
  ]
}
```

`performanceSegment` là `STARS`, `PREMIUM`, `POTENTIAL` hoặc `UNDERPERFORMERS`, phân loại theo median doanh thu và số lượng bán; sản phẩm không bán được luôn là `UNDERPERFORMERS`. `grossProfit`/`conversionRatePercent` có thể là `null` nếu thiếu cost snapshot/không có visitor. `inventoryValue` chỉ tính variant có `costPrice`; `inventoryCostCoveragePercent` là tỷ lệ lượng tồn đã khai báo giá vốn. `stockTurnoverRate` và `sellThroughRate` là ước tính (response đánh dấu `inventoryMetricsEstimated: true`) vì chưa có inventory movement ledger.

**Customer summary — `GET /api/admin/analytics/customers/summary?from=2026-11-01&to=2026-11-30`**

```json
{
  "from": "2026-11-01",
  "to": "2026-11-30",
  "newCustomers": 12,
  "returningCustomers": 16,
  "previousPeriodCustomers": 20,
  "retainedCustomers": 8,
  "retentionRatePercent": 40.00,
  "averageCustomerLifetimeValue": 1250000.00,
  "averagePurchaseFrequency": 3.25
}
```

New/returning và retention dựa trên khách có payment PAID trong kỳ; kỳ trước có cùng số ngày ngay trước `from`. Retention = khách kỳ trước quay lại kỳ hiện tại / khách kỳ trước; trả `null` nếu kỳ trước không có khách. CLV là tổng `order.totalAmount` trung bình suốt lịch sử của khách có ít nhất một payment PAID; purchase frequency là số paid order trung bình trên mỗi khách trong toàn lịch sử.

**RFM — `GET /api/admin/analytics/customers/rfm?asOf=2026-11-30&limit=100`**

`asOf` mặc định hôm nay; `limit` mặc định 100, giới hạn 1–500; `limit` ngoài khoảng trả `400`. Chỉ gồm khách có paid order. Score R/F/M nằm trong 1–5 và được tính theo percentile tương đối trên tập khách đó; segment là `CHAMPIONS`, `LOYAL_CUSTOMERS`, `AT_RISK`, `LOST_CUSTOMERS`, `POTENTIAL`. Response không chứa tên/email/PII.

```json
[
  {
    "customerId": "<customer-uuid>",
    "lastPurchaseAt": "2026-11-28T15:20:00",
    "recencyDays": 2,
    "frequency": 12,
    "monetary": 5600000.00,
    "recencyScore": 5,
    "frequencyScore": 5,
    "monetaryScore": 4,
    "segment": "CHAMPIONS"
  }
]
```

**Ghi nhận lượt xem sản phẩm — public, không cần đăng nhập**

```http
POST /api/products/{productId}/views
Content-Type: application/json
```

Request body bắt buộc `visitorId` (UUID ẩn danh ổn định do FE tạo/lưu):

```json
{ "visitorId": "<stable-anonymous-visitor-uuid>" }
```

Response HTTP `200`:

```json
{
  "success": true,
  "message": "Product view recorded",
  "data": null,
  "timestamp": "2026-11-30T15:00:00"
}
```

Backend lưu tối đa một lượt xem cho mỗi cặp product/visitor/ngày. Để tính conversion, gửi cùng `visitorId` trong body `POST /api/orders` (`{ "addressId": "<address-uuid>", "visitorId": "<stable-anonymous-visitor-uuid>" }`) hoặc `POST /api/gift-boxes/{giftBoxId}/purchase` (`{ "addressId": "<address-uuid>", "quantity": 1, "visitorId": "<stable-anonymous-visitor-uuid>" }`); field `visitorId` là tùy chọn ở hai API đặt hàng.

---

#### 4.13.3. Admin Products

**Lấy danh sách:**

```
GET /api/admin/products
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `categoryId` | UUID | Không | Lọc theo danh mục |
| `status` | ProductStatus | Không | Lọc theo trạng thái |
| `type` | ProductType | Không | Lọc theo loại |
| `page` | int | Không | Trang (mặc định 0) |
| `size` | int | Không | Số lượng (mặc định 20) |

**Response (200):** Trả về `Page<Product>` entity.

---

**Lấy theo ID:**

```
GET /api/admin/products/{productId}
```

**Response (200):** Trả về `Product` entity.

---

**Tạo sản phẩm:**

```
POST /api/admin/products
```

**Request Body:**

```json
{
  "categoryId": "uuid",
  "name": "Gấu bông Teddy 30cm",
  "description": "Gấu bông mềm mại, kích thước 30cm",
  "productType": "REGULAR",
  "customComponentType": null,
  "status": "AVAILABLE",
  "isCustomBoxEligible": true,
  "variants": [
    {
      "sku": "SM-RED",
      "price": 50000,
      "costPrice": 28000,
      "stockQuantity": 100,
      "length": 30.0,
      "width": 20.0,
      "height": 15.0,
      "dimensionUnit": "cm",
      "weight": 0.5,
      "weightUnit": "kg",
      "status": "AVAILABLE",
      "optionValueIds": ["uuid", "uuid"],
      "giftBoxDetail": {
        "innerLength": 35.0,
        "innerWidth": 25.0,
        "innerHeight": 20.0,
        "maxWeight": 1.0,
        "dimensionUnit": "cm",
        "weightUnit": "kg"
      },
      "variantPolicy": {
        "isPerishable": false,
        "isBulky": false,
        "shelfLifeHours": null,
        "returnPolicy": "RETURNABLE",
        "advancePaymentPercent": null
      },
      "images": [
        {
          "imageUrl": "http://res.cloudinary.com/...",
          "secureUrl": "https://res.cloudinary.com/...",
          "publicId": "giftly/products/...",
          "isPrimary": true,
          "displayOrder": 0
        }
      ]
    }
  ]
}
```

**Bắt buộc trong variant:** `sku`, `price`, `stockQuantity`, `status`.

`customComponentType` dùng để phân loại product có thể chọn trong hộp custom. `READY_MADE_GIFT_BOX` mặc định thành `BOX`, `GREETING_CARD` thành `GREETING_CARD`, còn `PACKAGING_ACCESSORY` mặc định thành `ACCESSORY`; hãy gửi rõ `WRAPPING`, `RIBBON` hoặc `FILLER` cho từng loại phụ kiện tương ứng.

**Response (201):** Trả về `Product` entity đã lưu.

---

**Cập nhật sản phẩm:**

```
PUT /api/admin/products/{productId}
```

**Request Body:**

```json
{
  "categoryId": "uuid",
  "name": "Gấu bông Teddy 30cm - Updated",
  "description": "Mô tả mới",
  "productType": "REGULAR",
  "customComponentType": null,
  "status": "AVAILABLE",
  "isCustomBoxEligible": true,
  "variants": [
    {
      "id": "variant-uuid",
      "sku": "NEW-SKU",
      "price": 99000,
      "costPrice": 54000,
      "stockQuantity": 50,
      "status": "ACTIVE",
      "variantPolicy": {
        "isBulky": true
      },
      "images": [
        {
          "imageUrl": "https://...",
          "secureUrl": "https://...",
          "publicId": "abc123",
          "isPrimary": true,
          "displayOrder": 0
        }
      ]
    }
  ]
}
```

Tất cả field đều tùy chọn, chỉ cập nhật field được cung cấp. `costPrice` là giá vốn một đơn vị, không âm; cập nhật giá vốn chỉ áp dụng cho giao dịch mới, các đơn cũ giữ snapshot. Trong `variants[].variantPolicy`, gửi `isBulky: true` để đánh dấu hàng cồng kềnh; khi update, field bỏ qua hoặc `null` không ghi đè policy hiện tại.

**Trường `variants` (Mới):** Cho phép cập nhật thông tin biến thể (SKU, giá, tồn kho, ảnh, kích thước, chính sách) của sản phẩm đã tồn tại. Mỗi variant trong danh sách phải có `id` để xác định variant cần cập nhật.

**Response (200):** Trả về `Product` entity đã cập nhật.

---

**Xóa sản phẩm:**

```
DELETE /api/admin/products/{productId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Product deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

**Xóa biến thể:**

```
DELETE /api/admin/products/{productId}/variants/{variantId}
```

Xóa một biến thể khỏi sản phẩm, đồng thời xóa các liên kết option values, policy, gift box detail và ảnh của variant đó.

**Response (200):**

```json
{
  "success": true,
  "message": "Variant deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

**Cập nhật biến thể:**

```
PUT /api/admin/variants/{variantId}
```

Cập nhật thông tin của một biến thể độc lập (SKU, giá, tồn kho, kích thước, trọng lượng, trạng thái, option values, ảnh, gift box detail, policy). Để đánh dấu hàng cồng kềnh, gửi `variantPolicy.isBulky: true`; field bị bỏ qua hoặc `null` không ghi đè policy hiện tại.

**Request Body:**

```json
{
  "sku": "NEW-SKU",
  "price": 99000,
  "costPrice": 54000,
  "stockQuantity": 50,
  "length": 30.0,
  "width": 20.0,
  "height": 15.0,
  "dimensionUnit": "cm",
  "weight": 0.5,
  "weightUnit": "kg",
  "status": "AVAILABLE",
  "optionValueIds": ["uuid", "uuid"],
  "giftBoxDetail": {
    "innerLength": 35.0,
    "innerWidth": 25.0,
    "innerHeight": 20.0,
    "maxWeight": 1.0,
    "dimensionUnit": "cm",
    "weightUnit": "kg"
  },
  "variantPolicy": {
    "isPerishable": false,
    "isBulky": false,
    "shelfLifeHours": null,
    "returnPolicy": "RETURNABLE",
    "advancePaymentPercent": null
  },
  "images": [
    {
      "imageUrl": "https://...",
      "secureUrl": "https://...",
      "publicId": "abc123",
      "isPrimary": true,
      "displayOrder": 0
    }
  ]
}
```

Tất cả field đều tùy chọn, chỉ cập nhật field được cung cấp.

**Response (200):** Trả về `ProductVariant` entity đã cập nhật.

---

#### 4.13.4. Admin Categories

**Lấy danh sách:**

```
GET /api/admin/categories
```

**Query Parameters:** `page`, `size` (mặc định 20).

**Response (200):** `ApiResponse<PageResponse<CategoryResponse>>`; mỗi category có `id`, `name`, `description`, `image` (null hoặc `{publicId, secureUrl}`).

---

**Lấy theo ID:**

```
GET /api/admin/categories/{categoryId}
```

**Response (200):** `ApiResponse<CategoryResponse>` với `image` là null hoặc metadata Cloudinary `{publicId, secureUrl}`.

---

**Tạo danh mục:**

```
POST /api/admin/categories
```

**Request Body:**

```json
{
  "name": "Gấu bông",
  "description": "Các loại gấu bông",
  "image": {
    "publicId": "giftly/categories/teddy",
    "secureUrl": "https://res.cloudinary.com/demo/teddy.jpg"
  }
}
```

FE upload ảnh trực tiếp lên Cloudinary và gửi metadata; backend không nhận file ảnh. **Response (201):** `ApiResponse<CategoryResponse>`.

---

**Cập nhật danh mục:**

```
PUT /api/admin/categories/{categoryId}
```

**Request Body:**

```json
{
  "name": "Gấu bông cao cấp",
  "description": "Gấu bông cao cấp nhập khẩu",
  "image": {
    "publicId": "giftly/categories/teddy-premium",
    "secureUrl": "https://res.cloudinary.com/demo/teddy-premium.jpg"
  },
  "removeImage": false
}
```

`image` không gửi lên nghĩa là giữ nguyên ảnh; gửi `removeImage: true` để xóa ảnh hiện có (không gửi đồng thời `image`). `removeImage` bị bỏ qua hoặc có giá trị `null`/`false` đều được hiểu là không xóa ảnh. Backend xóa asset cũ trên Cloudinary khi thay hoặc xóa ảnh. **Response (200):** `ApiResponse<CategoryResponse>`.

---

**Xóa danh mục:**

```
DELETE /api/admin/categories/{categoryId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Category deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.13.5. Admin Gift Box Requests

Admin CRUD yêu cầu hộp custom trên cấu hình do khách tạo; mọi endpoint cần role `ADMIN`.

- `POST /api/admin/gift-box-requests`: tạo cấu hình thay mặt khách, body gồm `customerId`, `boxVariantId`, `components` và `items`; trả `201` với `AdminGiftBoxRequestResponse`.
- `GET /api/admin/gift-box-requests?status=PENDING&page=0&size=20`: phân trang, mặc định mới nhất trước; `status` là tùy chọn.
- `GET /api/admin/gift-box-requests/{requestId}`: lấy request cùng customer ID/email, trạng thái duyệt và cấu hình hộp.
- `PUT /api/admin/gift-box-requests/{requestId}`: thay toàn bộ `boxVariantId`, `components`, `items`; dùng chung validator sức chứa, tồn kho và loại sản phẩm. Sau khi thay cấu hình, status trở về `PENDING` và xóa ghi chú duyệt.
- `PATCH /api/admin/gift-box-requests/{requestId}/review`: cập nhật trạng thái và ghi chú. Response có `data.request` và `data.order`; order là `null` nếu chưa duyệt `APPROVED`. Khi trạng thái là `APPROVED`, backend tự tạo một order cho khách với số lượng 1 và địa chỉ giao hàng mặc định; `data.order` trả đầy đủ thông tin order để client lấy ID/số đơn/trạng thái. Khách cần có địa chỉ mặc định hợp lệ và cấu hình phải vượt qua kiểm tra tồn kho/điều kiện mua. Nếu không tạo được order, toàn bộ thao tác duyệt bị rollback. Request đã được mua không thể chuyển về trạng thái review khác và duyệt lại trả order hiện có, không tạo order lặp.

```json
{
  "status": "REVISION_REQUIRED",
  "note": "Vui lòng chọn lại ruy-băng"
}
```

- `DELETE /api/admin/gift-box-requests/{requestId}`: xóa request chưa được dùng trong đơn hàng; nếu đã được tham chiếu bởi order item, backend từ chối để bảo toàn lịch sử.

Response chi tiết của create/get/update có dạng `ApiResponse<AdminGiftBoxRequestResponse>`; danh sách là `ApiResponse<PageResponse<AdminGiftBoxRequestResponse>>`. Riêng review trả `ApiResponse<AdminGiftBoxRequestReviewResponse>`:

```json
{
  "success": true,
  "message": "Gift box request review updated successfully",
  "data": {
    "request": {
      "id": "gift-box-request-uuid",
      "customerId": "customer-uuid",
      "customerEmail": "customer@example.com",
      "reviewStatus": "APPROVED",
      "reviewNote": "Looks good",
      "createdAt": "2026-12-10T11:59:00",
      "updatedAt": "2026-12-10T12:00:00",
      "configuration": {
        "id": "gift-box-request-uuid",
        "boxProduct": {
          "variantId": "box-variant-uuid",
          "name": "Gift box",
          "sku": "BOX-001",
          "price": 50000,
          "images": []
        },
        "components": [],
        "items": [],
        "totalPrice": 100000,
        "capacityEstimate": {
          "occupiedVolumeCm3": 1000,
          "capacityVolumeCm3": 2000,
          "fillPercentage": 50,
          "complete": true
        }
      }
    },
    "order": {
      "id": "order-uuid",
      "orderNumber": "ORD-20261210-001",
      "subtotal": 100000,
      "shippingFee": 5000,
      "totalAmount": 105000,
      "requiredAdvanceAmount": 0,
      "status": "PENDING_CONFIRMATION",
      "orderedAt": "2026-12-10T12:00:00",
      "address": {
        "id": "address-uuid",
        "recipientName": "Customer Name",
        "phone": "0900000000",
        "addressLine": "12 Example Street",
        "ward": "Example Ward",
        "district": "Example District",
        "city": "Example City",
        "provinceCode": "79",
        "provinceName": "Example Province",
        "communeCode": "00001",
        "communeName": "Example Commune"
      },
      "items": [
        {
          "id": "order-item-uuid",
          "productVariantId": null,
          "giftBoxConfigId": "gift-box-request-uuid",
          "itemName": "Custom gift box - Gift box",
          "unitPrice": 100000,
          "quantity": 1,
          "subtotal": 100000,
          "components": []
        }
      ]
    }
  },
  "timestamp": "2026-12-10T12:00:01"
}
```

Khách tự tạo cấu hình qua `POST /api/gift-boxes`.

---

#### 4.13.6. Admin Orders

**Lấy danh sách:**

```
GET /api/admin/orders
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `status` | OrderStatus | Không | Lọc theo trạng thái |
| `userId` | UUID | Không | Lọc theo user |
| `page` | int | Không | Trang (mặc định 0) |
| `size` | int | Không | Số lượng (mặc định 20) |

**Response (200):**

```json
{
  "success": true,
  "message": "Success",
  "data": {
    "content": [
      {
        "id": "uuid",
        "orderNumber": "ORD-20261122-001",
        "userId": "uuid",
        "userEmail": "user@example.com",
        "userFullName": "John Doe",
        "subtotal": 100000,
        "shippingFee": 35000,
        "totalAmount": 135000,
        "status": "PENDING_CONFIRMATION",
        "orderedAt": "2026-11-22T17:00:00",
        "address": {
          "id": "uuid",
          "recipientName": "John Doe",
          "phone": "0839003848",
          "addressLine": "12 Đường Nguyễn Huệ, số nhà 12",
          "ward": "Phường Thủ Dầu Một",
          "district": null,
          "city": "TP. Hồ Chí Minh"
        },
        "items": [
          {
            "id": "uuid",
            "productId": "uuid",
            "itemName": "Gấu bông Teddy",
            "unitPrice": 50000,
            "quantity": 2,
            "subtotal": 100000
          }
        ]
      }
    ],
    "totalElements": 500,
    "totalPages": 25,
    "size": 20,
    "number": 0
  },
  "timestamp": "2026-11-22T17:00:00"
}
```

---

**Lấy theo ID:**

```
GET /api/admin/orders/{orderId}
```

**Response (200):** Trả về `AdminOrderResponse`.

---

**Lấy theo số đơn hàng:**

```
GET /api/admin/orders/number/{orderNumber}
```

**Response (200):** Trả về `AdminOrderResponse`.

---

**Cập nhật trạng thái đơn hàng:**

```
PATCH /api/admin/orders/{orderId}/status
```

**Request Body:**

```json
{
  "status": "CONFIRMED"
}
```

**Response (200):** Trả về `AdminOrderResponse` đã cập nhật.

---

#### 4.13.7. Admin Reviews

**Lấy danh sách:**

```
GET /api/admin/reviews
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `productId` | UUID | Không | Lọc theo sản phẩm |
| `userId` | UUID | Không | Lọc theo user |
| `page` | int | Không | Trang (mặc định 0) |
| `size` | int | Không | Số lượng (mặc định 20) |
| `sort` | String | Không | Sắp xếp (mặc định createdAt) |

**Response (200):** Trả về `Page<ReviewResponse>`.

---

**Lấy theo ID:**

```
GET /api/admin/reviews/{reviewId}
```

**Response (200):** Trả về `ReviewResponse`.

---

**Xóa đánh giá:**

```
DELETE /api/admin/reviews/{reviewId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "Review deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

Ảnh liên quan sẽ bị xóa khỏi Cloudinary.

---

#### 4.13.8. Admin Users

**Lấy danh sách:**

```
GET /api/admin/users
```

**Query Parameters:** `page`, `size` (mặc định 20).

**Response (200):** Trả về `Page<User>`.

---

**Lấy theo ID:**

```
GET /api/admin/users/{userId}
```

**Response (200):** Trả về `User` entity.

---

**Lấy vai trò của user:**

```
GET /api/admin/users/{userId}/roles
```

**Response (200):** Trả về `List<UserRole>`.

---

**Cập nhật trạng thái user:**

```
PATCH /api/admin/users/{userId}/status
```

**Request Body:**

```json
{
  "status": "SUSPENDED"
}
```

**Response (200):** Trả về `User` entity đã cập nhật.

---

**Gán vai trò:**

```
POST /api/admin/users/roles/assign
```

**Request Body:**

```json
{
  "userId": "uuid",
  "roleName": "ADMIN"
}
```

**Response (200):** Trả về `UserRole` entity.

---

**Xóa vai trò:**

```
DELETE /api/admin/users/roles/remove?userId=uuid&roleName=ADMIN
```

**Query Parameters:**

| Tham số | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `userId` | UUID | Có | ID user |
| `roleName` | String | Có | Tên vai trò |

**Response (200):**

```json
{
  "success": true,
  "message": "Role removed successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

**Xóa user:**

```
DELETE /api/admin/users/{userId}
```

**Response (200):**

```json
{
  "success": true,
  "message": "User deleted successfully",
  "data": null,
  "timestamp": "2026-11-22T17:00:00"
}
```

---

#### 4.13.9. Admin Bundle Options

Quản lý bundle option groups và components cho gift box variants.

**Tạo bundle option group:**

```
POST /api/admin/bundle/option-groups
```

**Request Body:**

```json
{
  "bundleVariantId": "uuid",
  "name": "Thiệp chúc mừng",
  "groupType": "GREETING_CARD",
  "selectionType": "SINGLE",
  "minSelections": 1,
  "maxSelections": 1,
  "isRequired": true,
  "displayOrder": 1,
  "options": [
    {
      "productVariantId": "uuid",
      "pricingMode": "FREE",
      "fixedPrice": null
    },
    {
      "productVariantId": "uuid",
      "pricingMode": "FIXED_PRICE",
      "fixedPrice": 15000
    }
  ]
}
```

**Response (201):** Trả về `BundleOptionGroupResponse` với danh sách options.

---

**Cập nhật bundle option group:**

```
PUT /api/admin/bundle/option-groups/{groupId}
```

**Request Body:**

```json
{
  "name": "Thiệp chúc mừng cao cấp",
  "groupType": "GREETING_CARD",
  "selectionType": "SINGLE",
  "minSelections": 1,
  "maxSelections": 1,
  "isRequired": true,
  "displayOrder": 1,
  "options": [
    {
      "productVariantId": "uuid",
      "pricingMode": "FREE",
      "fixedPrice": null
    }
  ]
}
```

**Response (200):** Trả về `BundleOptionGroupResponse` đã cập nhật.

---

**Xóa bundle option group:**

```
DELETE /api/admin/bundle/option-groups/{groupId}
```

**Response (200):** Xóa group và tất cả options thuộc nó (cascade).

---

**Xóa bundle option:**

```
DELETE /api/admin/bundle/options/{optionId}
```

**Response (200):** Xóa option khỏi group.

---

**Tạo bundle component:**

```
POST /api/admin/bundle/components
```

**Request Body:**

```json
{
  "bundleVariantId": "uuid",
  "componentVariantId": "uuid",
  "componentRole": "BOX",
  "quantity": 1,
  "isRequired": true
}
```

**Response (201):** Trả về `BundleComponentResponse`.

Enum `ComponentRole`: `BOX`, `PRODUCT`, `ACCESSORY`, `GREETING_CARD`

---

**Xóa bundle component:**

```
DELETE /api/admin/bundle/components/{componentId}
```

**Response (200):** Xóa component khỏi bundle.

---

**Cập nhật bundle component:**

```
PUT /api/admin/bundle/components/{componentId}
```

**Request Body:**

```json
{
  "role": "ACCESSORY",
  "quantity": 2
}
```

Tất cả field đều tùy chọn, chỉ cập nhật field được cung cấp.

**Response (200):** Trả về `BundleComponentResponse` đã cập nhật.

---

**Liệt kê bundle option groups:**

```
GET /api/admin/bundle/option-groups
```

**Response (200):** Trả về danh sách tất cả bundle option groups.

---

**Liệt kê bundle option groups theo variant:**

```
GET /api/admin/bundle/variants/{variantId}/option-groups
```

**Response (200):** Trả về danh sách bundle option groups của variant chỉ định.

---

**Liệt kê bundle components:**

```
GET /api/admin/bundle/components
```

**Response (200):** Trả về danh sách tất cả bundle components.

---

**Liệt kê bundle components theo variant:**

```
GET /api/admin/bundle/variants/{variantId}/components
```

**Response (200):** Trả về danh sách bundle components của variant chỉ định.

---

#### 4.13.10. Ảnh chung sản phẩm (Common Images)

Khi tạo hoặc cập nhật sản phẩm, FE có thể gửi danh sách ảnh chung (`commonImages`) ở level product, riêng biệt với ảnh của từng variant.

**Tạo sản phẩm với ảnh chung:**

```json
{
  "categoryId": "uuid",
  "name": "Hộp quà Tết",
  "description": "Hộp quà Tết cao cấp",
  "productType": "READY_MADE_GIFT_BOX",
  "customComponentType": "BOX",
  "status": "AVAILABLE",
  "isCustomBoxEligible": true,
  "commonImages": [
    {
      "imageUrl": "https://example.com/product.jpg",
      "secureUrl": "https://secure.example.com/product.jpg",
      "publicId": "public-id-123",
      "isPrimary": true,
      "displayOrder": 0
    }
  ],
  "variants": [...]
}
```

**Cập nhật ảnh chung:**

```
PUT /api/admin/products/{productId}
```

Gửi trường `commonImages` trong request body để thay thế toàn bộ ảnh chung hiện tại.

**Response:** `ProductResponse.images` sẽ trả về common images (nếu có), nếu không có thì fallback vào ảnh của variant đầu tiên.

---

## 5. Mã Lỗi Thường Gặp

| HTTP Status | Mô tả | Nguyên nhân |
|---|---|---|
| `400` | Bad Request | Validation lỗi, tham số sai |
| `401` | Unauthorized | Chưa đăng nhập hoặc token hết hạn |
| `403` | Forbidden | Không có quyền truy cập |
| `404` | Not Found | Tài nguyên không tồn tại |
| `405` | Method Not Allowed | HTTP method không hỗ trợ |
| `409` | Conflict | Dữ liệu trùng lặp (email đã tồn tại) |
| `500` | Internal Server Error | Lỗi server |

---

## 6. Ví dụ gọi API

### Axios

```javascript
import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080',
  withCredentials: true, // Quan trọng: gửi cookie cross-origin
  headers: {
    'Content-Type': 'application/json'
  }
});

// Tự động attach token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Tự động refresh token khi 401
api.interceptors.response.use(
  response => response,
  async error => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        await api.post('/api/auth/refresh');
        return api(originalRequest);
      } catch (refreshError) {
        localStorage.removeItem('accessToken');
        window.location.href = '/login';
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);

// Đăng nhập
const login = async (phone, password) => {
  const response = await api.post('/api/auth/login', { phone, password });
  localStorage.setItem('accessToken', response.data.data.accessToken);
  return response.data;
};

// Lấy danh sách sản phẩm
const getProducts = async (categoryId, keyword, cursor, pageSize = 20) => {
  const params = {};
  if (categoryId) params.categoryId = categoryId;
  if (keyword) params.keyword = keyword;
  if (cursor) params.cursor = cursor;
  params.pageSize = pageSize;
  return api.get('/api/products', { params });
};

// Tạo đơn hàng
const createOrder = async (addressId) => {
  return api.post('/api/orders', { addressId });
};

// Tạo thanh toán COD
const createPayment = async (orderId) => {
  return api.post('/api/payments', { orderId, paymentMethod: 'COD' });
};

// Tạo đánh giá với ảnh
const createReview = async (orderItemId, rating, title, comment, imageFile) => {
  const formData = new FormData();
  formData.append('request', new Blob([JSON.stringify({
    orderItemId, rating, title, comment
  })], { type: 'application/json' }));
  if (imageFile) {
    formData.append('image', imageFile);
  }
  return api.post('/api/reviews', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};
```

### Fetch API

```javascript
// Đăng nhập
const login = async (phone, password) => {
  const response = await fetch('http://localhost:8080/api/auth/login', {
    method: 'POST',
    credentials: 'include', // Quan trọng: gửi cookie cross-origin
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ phone, password })
  });
  const data = await response.json();
  localStorage.setItem('accessToken', data.data.accessToken);
  return data;
};

// Lấy sản phẩm
const getProducts = async () => {
  const token = localStorage.getItem('accessToken');
  const response = await fetch('http://localhost:8080/api/products', {
    credentials: 'include',
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
  return response.json();
};
```

---

## 7. Ghi chú quan trọng

1. **Refresh token** được lưu trong HttpOnly cookie, không có trong response body.
2. Frontend **bắt buộc** phải cấu hình `withCredentials: true` (Axios) hoặc `credentials: 'include'` (Fetch).
3. CORS được cấu hình cho `http://localhost:5173` với credentials.
4. Access token hết hạn sau **1 giờ**, refresh token hết hạn sau **7 ngày**.
5. Khi access token hết hạn, gọi `POST /api/auth/refresh` để lấy token mới.
6. Product **không có** field `price` ở level product — price thuộc về ProductVariant.
7. Khi tạo sản phẩm, field `variants` là **bắt buộc** phải có trong request body.
8. `status` trong variant phải là `AVAILABLE`, `OUT_OF_STOCK`, hoặc `DISCONTINUED` (enum VariantStatus).
9. Payment methods hỗ trợ: `COD` và `ZALOPAY`.
10. Bundle APIs (`/api/bundles/**`) **không cần auth** — public access.
11. Review được tạo với status `PENDING` và cần admin duyệt.
12. Swagger UI có sẵn tại `http://localhost:8080/swagger-ui.html`.
