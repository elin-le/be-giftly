# Changelog — Giftly Backend

## 2026-12-07 — Gửi email khi admin xác nhận đơn hàng

- Khi admin chuyển đơn sang `CONFIRMED` qua luồng cập nhật trạng thái hợp lệ, backend phát `OrderConfirmedEvent`; listener gửi email sau khi transaction cập nhật đơn commit thành công. Các trạng thái khác không gửi email xác nhận.
- Email khách và admin có chủ đề/nội dung riêng; bản khách chỉ gửi khi tài khoản có email. Bản admin dùng `GIFTLY_ORDER_EMAIL_ADMIN_RECIPIENT`, mặc định fallback sang `ADMIN_DEFAULT_EMAIL`.
- Để gửi email thật, cần cấu hình SMTP (`SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_SMTP_AUTH` và `SPRING_MAIL_SMTP_STARTTLS_ENABLE`) cùng địa chỉ gửi hợp lệ `GIFTLY_ORDER_EMAIL_FROM`. Khi SMTP auth bật mà thiếu username/password, hoặc không có recipient hợp lệ, email bị bỏ qua và được ghi log.
- Email chỉ được gửi cho các đơn được xác nhận sau khi cập nhật này chạy; đơn đã ở trạng thái `CONFIRMED` không tự gửi lại.

## 2026-12-07 — Nhận trường phone khi đăng nhập

- `POST /api/auth/login` nhận trực tiếp `phone` cùng `password`; trường `email` vẫn được hỗ trợ để tương thích client cũ và cũng có thể chứa số điện thoại.
- Nếu request có cả hai trường, backend ưu tiên `email`; định danh số điện thoại được chuẩn hóa trước khi xác thực. Tài khoản không có email nhận response với `email: null` và số điện thoại trong `phone`.

## 2026-12-06 — Tạo đơn hàng trực tiếp cho một sản phẩm

- Bổ sung `POST /api/orders/single-product` để khách hàng đặt một `productVariantId` với `quantity` và địa chỉ giao hàng mà không cần tạo/đặt toàn bộ giỏ hàng.
- Request yêu cầu `productVariantId`, `addressId` và `quantity >= 1`; `visitorId` là tùy chọn. Backend xác thực quyền sở hữu địa chỉ, trạng thái variant/sản phẩm, tồn kho, giá catalog và chính sách phí giao hàng; trừ stock theo transaction.
- Response thành công dùng cấu trúc `OrderResponse` như `POST /api/orders`. Giỏ hàng không bị đọc hoặc thay đổi; xem request/response và constraints tại `docs/API_DOCUMENTATION.md` mục Orders.

## 2026-12-06 — Đăng ký và đăng nhập bằng số điện thoại khi không có email

- `POST /api/auth/register` chấp nhận `email` bị bỏ qua, `null` hoặc chuỗi rỗng; khi email không có giá trị, tài khoản dùng số điện thoại làm định danh đăng nhập. `phone`, `password` và `fullName` bắt buộc; phone được chuẩn hóa về chữ số trước khi lưu và phải là duy nhất.
- Nếu có email, email phải hợp lệ và tối đa 255 ký tự; email hoặc số điện thoại đã được tài khoản khác dùng trả HTTP `409`. Request không hợp lệ trả HTTP `400` thay vì lỗi tạo Spring Security user.
- `POST /api/auth/login` tiếp tục nhận trường `email` để tương thích request cũ, nhưng trường này có thể chứa email hoặc số điện thoại; số điện thoại được chuẩn hóa trước khi xác thực. Response `AuthResponse` có `accessToken`, `email`, `fullName`, `phone` (email là `null` với tài khoản không có email).
- Tài khoản không có email có thể sử dụng các API yêu cầu đăng nhập bằng JWT. Luồng đổi mật khẩu qua email yêu cầu tài khoản đã có email; nếu chưa có thì trả HTTP `400` và yêu cầu bổ sung email trước.

## 2026-12-06 — Cập nhật hồ sơ khách hàng và đổi mật khẩu qua email

Các API hồ sơ yêu cầu đăng nhập bằng `Authorization: Bearer <access_token>` và chỉ thao tác trên tài khoản hiện tại. Response thành công dùng HTTP `200` và envelope `ApiResponse<T>` gồm `success`, `message`, `data`, `timestamp`; response lỗi dùng cấu trúc exception handler (`timestamp`, `status`, `error`, `message`, `path`, có thể có `fieldErrors`), không dùng envelope thành công.

### Hồ sơ khách hàng

| Method & path | Request | Response |
|---|---|---|
| `GET /api/users/me` | Không body. | HTTP `200`, `ApiResponse<UserResponse>`. |
| `PUT /api/users/me` | JSON có thể chứa từng field `fullName`, `email`, `phone`; không gửi field nào thì giữ nguyên field đó. | HTTP `200`, `ApiResponse<UserResponse>` với thông tin sau cập nhật. |

Ví dụ request cập nhật hồ sơ:

```json
{
  "fullName": "Nguyễn An",
  "email": "an@example.com",
  "phone": "0901234567"
}
```

`fullName` tối đa 255 ký tự, `email` phải đúng định dạng email và tối đa 255 ký tự, `phone` tối đa 50 ký tự. Các field đều tùy chọn; `null` hoặc không gửi nghĩa là giữ nguyên. Hiện `fullName`/`phone` không bắt buộc khác rỗng nên chuỗi rỗng được chấp nhận; email rỗng bị từ chối nếu gửi để thay đổi. Email đã được tài khoản khác sử dụng trả HTTP `409`; email mới được cập nhật ngay, không có bước xác minh email. Mật khẩu không được cập nhật qua endpoint này.

Ví dụ response hồ sơ (GET/PUT; `data` có cùng cấu trúc):

```json
{
  "success": true,
  "message": "User profile updated successfully",
  "data": {
    "id": "<user-uuid>",
    "email": "an@example.com",
    "fullName": "Nguyễn An",
    "phone": "0901234567",
    "status": "ACTIVE",
    "roles": ["USER"],
    "createdAt": "2026-12-06T09:00:00"
  },
  "timestamp": "2026-12-06T09:30:00"
}
```

Thông điệp response của `GET` là `User profile retrieved successfully`.

### Đổi mật khẩu có xác nhận email

1. `POST /api/users/me/password-change/verification-code` nhận mật khẩu hiện tại và mật khẩu mới. Backend kiểm tra mật khẩu hiện tại, từ chối nếu mật khẩu mới trùng mật khẩu đang dùng, sau đó gửi mã xác nhận đến email đã đăng ký. Mật khẩu chưa được đổi ở bước này.

```json
{
  "currentPassword": "current-password",
  "newPassword": "new-password-123"
}
```

`currentPassword` không được để trống. `newPassword` bắt buộc dài 8–72 ký tự và phải khác mật khẩu hiện tại. Thành công trả HTTP `200`:

```json
{
  "success": true,
  "message": "Verification code sent to your registered email",
  "data": null,
  "timestamp": "2026-12-06T09:30:00"
}
```

2. `POST /api/users/me/password-change/confirm` nhận mã đã gửi qua email. Mã phải gồm đúng 6 chữ số; khi xác nhận thành công, mật khẩu mới đã yêu cầu ở bước 1 được lưu và trả HTTP `200`:

```json
{
  "code": "042731"
}
```

```json
{
  "success": true,
  "message": "Password updated successfully",
  "data": null,
  "timestamp": "2026-12-06T09:32:00"
}
```

Mỗi mã có hiệu lực 10 phút, chỉ dùng một lần; mỗi lần yêu cầu mã mới phải cách lần gửi trước ít nhất 60 giây khi challenge trước còn hiệu lực. Sau 5 lần nhập sai, challenge bị hủy và phải yêu cầu mã mới. Mã không tồn tại, hết hạn, sai, đã dùng hoặc đang trong cooldown trả HTTP `400`. Sai mật khẩu hiện tại, mật khẩu mới trùng mật khẩu hiện tại và request không hợp lệ cũng trả `400`.

Gửi email cần cấu hình SMTP bằng `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_SMTP_AUTH`, `SPRING_MAIL_SMTP_STARTTLS_ENABLE`; địa chỉ gửi lấy từ `GIFTLY_ORDER_EMAIL_FROM`. Khi SMTP auth bật mà thiếu username/password hoặc gửi mail thất bại, API trả HTTP `500`. Challenge hiện được lưu trong bộ nhớ của từng instance: khởi động lại sẽ làm mất challenge đang chờ, và triển khai nhiều instance cần lưu/chia sẻ challenge bằng một kho dùng chung để luồng xác nhận hoạt động ổn định.

### Cập nhật hồ sơ admin

`PATCH /api/users/me` chỉ dành cho role `ADMIN` và vẫn yêu cầu `secretCode`; hỗ trợ cập nhật `fullName`/`phone` (cùng giới hạn độ dài như trên), không hỗ trợ đổi email. Mật khẩu không được đổi qua endpoint này: nếu `password` có giá trị khác rỗng, request bị từ chối HTTP `400` và phải dùng luồng xác minh email phía trên. Người không có role `ADMIN` nhận HTTP `403`; thiếu đăng nhập nhận HTTP `401`.

## 2026-12-04 — Bỏ số lượng món tối thiểu khi mua hộp custom

- `POST /api/gift-boxes/{giftBoxId}/purchase` không còn yêu cầu tối thiểu 3 món thường; cấu hình chỉ cần hộp bắt buộc và có thể mua với ít hơn 3 món, kể cả không có món thường.
- Các giới hạn khác vẫn áp dụng: hộp hợp lệ, variant/component đang bán, tồn kho, eligibility, kích thước/khối lượng và địa chỉ giao hàng. `PUT /api/gift-boxes/{giftBoxId}/items` tiếp tục nhận `items: []` để xóa toàn bộ món thường.
- Cập nhật test hồi quy và `docs/API_DOCUMENTATION.md`; request/response không thay đổi.

## 2026-12-04 — Search và filter đơn hàng của customer

- Mở rộng `GET /api/orders` (Bearer auth) với `keyword` tìm gần đúng, không phân biệt hoa/thường trên tên sản phẩm, tên hộp custom và tên các thành phần trong snapshot order; không tìm tên catalog đã đổi sau khi đặt.
- Hỗ trợ lọc ngày `date=YYYY-MM-DD` hoặc khoảng `fromDate`/`toDate` (bao gồm hai đầu mút); lọc đúng tổng tiền qua `amount`, hoặc khoảng tiền qua `minAmount`/`maxAmount` (bao gồm biên, tính cả phí giao hàng).
- Ví dụ: `/api/orders?keyword=G%E1%BA%A5u%20b%C3%B4ng&fromDate=2026-11-01&toDate=2026-11-30&minAmount=100000&maxAmount=500000&pageSize=20`; có thể kết hợp với `cursor` để tiếp tục phân trang trong cùng bộ lọc.
- Cấm kết hợp `date` với `fromDate`/`toDate` hoặc `amount` với `minAmount`/`maxAmount`; trả `400` khi khoảng ngày/tiền sai hoặc số tiền âm. Response giữ cấu trúc `ApiResponse<PaginatedOrdersResponse>` hiện có.

## 2026-12-03 — Backend trả ước tính độ đầy hộp custom

- Bổ sung `capacityEstimate` vào mọi `GiftBoxResponse`, bao gồm create/update/GET và response sau thao tác thêm/xóa món; FE dùng trường này trực tiếp thay vì tự tính.
- Contract: `occupiedVolumeCm3`, `capacityVolumeCm3`, `fillPercentage`, `complete`. Backend chuẩn hóa đơn vị sang `cm³`, nhân thể tích món với quantity, bỏ qua hộp và phụ kiện/thiệp; percentage làm tròn 2 số và có thể lớn hơn 100%.
- Khi thiếu kích thước/đơn vị hợp lệ, `complete=false`, `fillPercentage=null`; tài liệu API mô tả cách hiển thị và giới hạn đây là ước tính tổng thể tích, không thay thế kiểm tra xếp món.

## 2026-12-03 — Xóa món hộp custom và đóng draft sau khi mua

- `DELETE /api/gift-boxes/{giftBoxId}/items/{itemId}` (Bearer auth, không body): xóa một món thường theo `id` trong `GiftBoxResponse.items[]`; trả HTTP `200` với `ApiResponse<GiftBoxResponse>` đã cập nhật (`id`, `boxProduct`, `components`, `items`, `totalPrice`, `capacityEstimate`). Không dùng `variantId`; component xóa bằng `/components/{componentType}`, BOX không thể xóa riêng. Có thể xóa toàn bộ món thường bằng `PUT /api/gift-boxes/{giftBoxId}/items` với `{"items":[]}`.
- `POST /api/gift-boxes/{giftBoxId}/purchase` (Bearer auth): body `{"addressId":"<uuid>","quantity":1,"visitorId":"<uuid, optional>"}`; trả HTTP `200` với `ApiResponse<OrderResponse>`. Khi order được tạo thành công, draft được đánh dấu đã mua và không còn trong `GET /api/gift-boxes`; không thể xem như draft, sửa, xóa hoặc mua lại qua API gift-box. Lỗi tạo order không tiêu thụ draft.
- Thêm migration `V27__track_purchased_custom_gift_boxes.sql` cho `gift_box_config.purchased_at` và index draft active theo user. Cấu hình đã mua cùng các item được giữ để order tiếp tục tham chiếu; order có snapshot riêng của hộp và các thành phần.

## 2026-12-02 — Seed demo mới và ảnh Cloudinary

- Làm mới database local bằng seed V26: 100 sản phẩm/191 variant, 100 khách hàng/200 địa chỉ, 15 cấu hình custom và 360 order. Trong đó 216 `COMPLETED`, 72 `DELIVERED`, các trạng thái còn lại ít hơn; 12 order custom tách khỏi cart và lưu 84 component snapshots.
- Seed đồng bộ 360 payment `COD`/`ZALOPAY`, giá vốn và snapshot, 276 review/138 review image, 912 lượt xem, phí ship theo policy và địa chỉ hành chính; reset giữ admin và danh mục tỉnh/xã.
- Thêm `scripts/upload_demo_images.py` dùng unsigned preset `giftly`, tải 100 ảnh sản phẩm và 8 ảnh danh mục lên Cloudinary rồi lưu `public_id`/`secure_url` trong `scripts/demo_cloudinary_assets.sql`.
- Thêm `scripts/run_dev_seed.py`; `--reset` là lựa chọn tường minh để xóa dữ liệu ứng dụng trước khi nạp lại. Cập nhật `docs/DEMO_DATA.md`, workbook và các test case theo luồng custom riêng, review public.

## 2026-11-30 — Analytics, danh mục địa chỉ & phí giao hàng

Mở rộng analytics admin và ghi nhận product view để FE tích hợp. Tất cả endpoint `/api/admin/analytics/**` yêu cầu `Authorization: Bearer <access_token>` với role `ADMIN`; GET không có request body, trả HTTP `200` và bọc dữ liệu trong `ApiResponse<T>` (`success`, `message`, `data`, `timestamp`). Query date dùng `YYYY-MM-DD`, tính inclusive; mặc định `to` là hôm nay, `from` là 29 ngày trước đó. Trả `400` nếu `from > to`.

### Danh mục hành chính, địa chỉ và phí giao hàng — hợp đồng tích hợp

Tất cả response thành công dưới đây dùng envelope `ApiResponse<T>`: `{ "success": true, "message": "...", "data": ..., "timestamp": "..." }`. Danh mục địa chỉ là public; CRUD địa chỉ, checkout và API admin cần `Authorization: Bearer <access_token>`. UUID trong ví dụ cần được thay bằng ID thật.

#### Tra cứu tỉnh/thành và xã/phường

| Method & path | Request | Response `data` |
|---|---|---|
| `GET /api/locations/provinces` | Không auth, không query/body. | Mảng `{code, name, fullName, type, communeCount}`. HTTP `200`. |
| `GET /api/locations/provinces/{provinceCode}/communes` | Không auth; path `provinceCode` lấy từ API trên. | Mảng `{code, name, type, provinceCode, provinceName, postalCode}`. HTTP `200`; mã tỉnh không tồn tại trả `400`. |

Ví dụ response tỉnh/thành:

```json
{
  "success": true,
  "message": "Success",
  "data": [
    {
      "code": "79",
      "name": "TP. Hồ Chí Minh",
      "fullName": "Thành phố Hồ Chí Minh",
      "type": "Thành phố",
      "communeCount": 168
    }
  ],
  "timestamp": "2026-11-30T15:00:00"
}
```

Ví dụ response xã/phường (các field đều là string hoặc `null` nếu `postalCode` chưa có):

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

Dữ liệu hiện đóng gói gồm 34 tỉnh/thành và 3.321 đơn vị cấp xã, cập nhật đến 20/09/2026. FE nên gọi danh sách tỉnh trước, sau đó tải xã/phường theo tỉnh đã chọn.

#### CRUD địa chỉ giao hàng

Tất cả endpoint cần user đăng nhập. Địa chỉ mới nên gửi `provinceCode` và `communeCode` cùng nhau, lấy từ các API danh mục; backend xác minh xã/phường thuộc đúng tỉnh và tự điền tên vào `city`/`ward`. `district` không còn là cấp hành chính trong danh mục mới. Để tương thích dữ liệu cũ, nếu không gửi cả hai mã thì phải gửi `city`; `ward`, `district` vẫn là text tùy chọn. Không được chỉ gửi một trong hai mã. `PUT` là cập nhật các field địa chỉ (không phải PATCH): `recipientName`, `phone`, `addressLine` phải có; `isDefault` chỉ đặt lúc tạo hoặc qua endpoint riêng.

| Method & path | Request | Response |
|---|---|---|
| `POST /api/addresses` | JSON tạo địa chỉ bên dưới; `isDefault` tùy chọn, mặc định `false`. | HTTP `200`, `ApiResponse<AddressResponse>`. |
| `GET /api/addresses` | Không body. | HTTP `200`, `ApiResponse<AddressResponse[]>` của user hiện tại. |
| `GET /api/addresses/{addressId}` | Không body. | HTTP `200`, `ApiResponse<AddressResponse>`. |
| `PUT /api/addresses/{addressId}` | JSON cập nhật địa chỉ; bắt buộc đủ `recipientName`, `phone`, `addressLine`, cùng cặp mã tỉnh/xã hoặc payload legacy có `city`. | HTTP `200`, `ApiResponse<AddressResponse>`. |
| `PUT /api/addresses/{addressId}/set-default` | Không body. Bỏ mặc định ở địa chỉ khác của user. | HTTP `200`, `ApiResponse<AddressResponse>`. |
| `DELETE /api/addresses/{addressId}` | Không body. | HTTP `200`, `ApiResponse<Void>` với `data: null`. |

Ví dụ body `POST` tạo theo danh mục mới (`PUT` nhận cùng field địa chỉ nhưng bỏ `isDefault`; đặt mặc định riêng qua endpoint `set-default`):

```json
{
  "recipientName": "Nguyễn An",
  "phone": "0901234567",
  "addressLine": "12 Nguyễn Huệ",
  "provinceCode": "79",
  "communeCode": "25747",
  "isDefault": true
}
```

Ví dụ `data` cho response địa chỉ (mọi API trả địa chỉ gồm các field này):

```json
{
  "id": "<address-uuid>",
  "recipientName": "Nguyễn An",
  "phone": "0901234567",
  "addressLine": "12 Nguyễn Huệ",
  "ward": "Phường Thủ Dầu Một",
  "district": null,
  "city": "TP. Hồ Chí Minh",
  "isDefault": true,
  "provinceCode": "79",
  "provinceName": "TP. Hồ Chí Minh",
  "communeCode": "25747",
  "communeName": "Phường Thủ Dầu Một"
}
```

Mã xã không tồn tại/không thuộc tỉnh đã chọn, thiếu một mã trong cặp, hoặc payload legacy thiếu `city` trả HTTP `400`. Địa chỉ không thuộc user hiện tại bị từ chối; địa chỉ không tồn tại trả `404`. Với payload legacy không có `provinceCode`, `city` được bỏ dấu, chuyển chữ thường và bỏ dấu câu/khoảng trắng; các tên được nhận diện là `Ho Chi Minh`, `Ho Chi Minh City`, `Thanh pho Ho Chi Minh`, `TP Ho Chi Minh`, `TPHCM`, `HCM`, `Saigon`. FE nên chuyển sang mã danh mục để tránh phụ thuộc text.

#### Checkout và phí vận chuyển

| Method & path | Request | Kết quả |
|---|---|---|
| `POST /api/orders` | `{"addressId":"<address-uuid>","visitorId":"<visitor-uuid>"}`; `visitorId` tùy chọn, `addressId` bắt buộc. Mua nội dung cart hiện tại. | HTTP `200`, `ApiResponse<OrderResponse>`; response có `shippingFee`, `subtotal`, `totalAmount` và snapshot địa chỉ. |
| `POST /api/gift-boxes/{giftBoxId}/purchase` | `{"addressId":"<address-uuid>","quantity":1,"visitorId":"<visitor-uuid>"}`; `visitorId` tùy chọn. Mua cấu hình custom đã lưu, độc lập với cart. | HTTP `200`, `ApiResponse<OrderResponse>`; response có cùng các trường phí/tổng tiền. |

Client **không gửi phí ship**. Backend tính `shippingFee` là `50.000 VND` nếu đơn có ít nhất một variant `isBulky=true`, `isPerishable=true` hoặc `returnPolicy="NO_RETURN"`; các đơn khác là `35.000 VND`. Nếu có mặt hàng dễ hỏng hoặc không đổi trả, địa chỉ phải ở tỉnh/thành mã `79`; nếu không, trả HTTP `400` và không tạo order. Hiện mã `79` bao trùm toàn bộ địa giới TP. Hồ Chí Minh sau sáp nhập, chưa phân biệt nội thành cũ. Payload legacy không có mã tỉnh được đối chiếu theo tên `city`, nhưng địa chỉ có mã tỉnh khác `79` sẽ không được coi là TP.HCM.

#### Cờ hàng cồng kềnh trong policy variant

Admin có thể khai báo `isBulky` trong `variants[].variantPolicy` khi `POST /api/admin/products`, `PUT /api/admin/products/{productId}`, hoặc `variantPolicy` của `PUT /api/admin/variants/{variantId}`. Ví dụ:

```json
{
  "variantPolicy": {
    "isPerishable": false,
    "isBulky": true,
    "returnPolicy": "RETURNABLE"
  }
}
```

Khi tạo policy, `isBulky` bỏ trống/null được xem là `false`; khi cập nhật policy, chỉ ghi đè field được gửi khác `null`. Public product variant và `GET /api/bundles/variants/{variantId}/policy` trả policy có `isPerishable`, `isBulky`, `returnPolicy` để FE hiển thị. `isBulky` chỉ làm tăng phí; tự nó không giới hạn vùng giao hàng.

Migration **V26** tạo bảng danh mục tỉnh/xã cùng metadata nguồn, thêm `province_code`/`commune_code` nullable vào `address`, và thêm `product_variant_policy.is_bulky NOT NULL DEFAULT FALSE`. Nguồn dữ liệu HuyChuong, CC BY 4.0; xem `docs/ADMINISTRATIVE_DATA.md`.

### API analytics — request và response

| Method & path | Request | Response `data` (HTTP 200) |
|---|---|---|
| `GET /api/admin/analytics/overview?from=2026-11-01&to=2026-11-30` | Query `from`, `to` tùy chọn; không body. | `{from, to, totalRevenue, averageOrderValue, paidOrderCount, totalOrderCount, customerCount}`. `totalRevenue` là payment đã thu; AOV dùng `order.totalAmount`. |
| `GET /api/admin/analytics/revenue/daily?from=2026-11-01&to=2026-11-30` | Query `from`, `to` tùy chọn; không body. | Mảng `{date, revenue, paymentCount, paidOrderCount}`; trả đủ mỗi ngày trong range, ngày không có giao dịch là 0. |
| `GET /api/admin/analytics/revenue/comparison?period=MONTH` | Query `period`: `DAY`, `WEEK`, `MONTH`, `YEAR`; tùy chọn, mặc định `MONTH`; không body. | `{period, currentFrom, currentTo, previousFrom, previousTo, revenue, previousRevenue, revenueGrowthPercent, netRevenue, grossProfit, grossProfitMarginPercent, costCoveragePercent, averageOrderValue, paidOrderCount}`. |
| `GET /api/admin/analytics/revenue/by-category?from=2026-11-01&to=2026-11-30` | Query `from`, `to` tùy chọn; không body. | Mảng `{categoryId, categoryName, revenue, unitsSold}`, sắp revenue giảm dần. |
| `GET /api/admin/analytics/revenue/by-payment-method?from=2026-11-01&to=2026-11-30` | Query `from`, `to` tùy chọn; không body. | Mảng `{paymentMethod, revenue, paymentCount, paidOrderCount}`; có cả `COD`/`ZALOPAY` với số 0 nếu không phát sinh. |
| `GET /api/admin/analytics/products/performance?from=2026-11-01&to=2026-11-30&sortBy=REVENUE&limit=20` | `from`/`to` tùy chọn; `sortBy`: `REVENUE` (default), `UNITS_SOLD`, `LOW_PERFORMING`, `CONVERSION`; `limit` mặc định 20, từ 1–100. Giá trị sai trả `400`. Không body. | `{from, to, revenueMedian, unitsSoldMedian, inventoryValue, inventoryCostCoveragePercent, products:[{productId, productName, categoryId, categoryName, unitsSold, paidOrderCount, revenue, grossProfit, conversionRatePercent, uniqueVisitors, convertedVisitors, currentStock, inventoryValue, stockTurnoverRate, sellThroughRate, performanceSegment, inventoryMetricsEstimated}]}`. |
| `GET /api/admin/analytics/customers/summary?from=2026-11-01&to=2026-11-30` | Query `from`, `to` tùy chọn; không body. | `{from, to, newCustomers, returningCustomers, previousPeriodCustomers, retainedCustomers, retentionRatePercent, averageCustomerLifetimeValue, averagePurchaseFrequency}`. |
| `GET /api/admin/analytics/customers/rfm?asOf=2026-11-30&limit=100` | `asOf` tùy chọn, mặc định hôm nay; `limit` mặc định 100, từ 1–500. Không body. | Mảng `{customerId, lastPurchaseAt, recencyDays, frequency, monetary, recencyScore, frequencyScore, monetaryScore, segment}`; không trả PII. |

Ví dụ response đầy đủ cho revenue comparison:

```json
{
  "success": true,
  "message": "Success",
  "data": {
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
  },
  "timestamp": "2026-11-30T15:00:00"
}
```

Revenue/payment, product sales, customer summary/RFM lọc theo `paidAt` của payment `PAID`. Riêng `overview.totalOrderCount` và `customerCount` lọc theo `orderedAt`. `DAY` so hôm nay với cùng thứ tuần trước; `WEEK` từ thứ Hai đến hôm nay so cùng số ngày tuần trước; `MONTH` từ đầu tháng đến hôm nay so đến ngày tương ứng tháng trước; `YEAR` YTD so đến ngày tương ứng năm trước. `netRevenue` hiện là subtotal của đơn có payment PAID, chưa trừ discount/refund do chưa lưu dữ liệu đó; AOV dùng `order.totalAmount`. `grossProfit`/margin là `null` nếu thiếu bất kỳ cost snapshot nào; growth là `null` nếu kỳ trước bằng 0 và kỳ hiện tại lớn hơn 0. Revenue theo category/product dựa trên item mua trực tiếp qua variant, chưa phân bổ doanh thu hộp custom cho component.

### Product view tracking — public API

- `POST /api/products/{productId}/views` không cần auth, request `Content-Type: application/json`, body: `{"visitorId":"<stable-anonymous-visitor-uuid>"}`. `visitorId` là UUID ẩn danh ổn định do FE tạo/lưu; một product/visitor chỉ được tính tối đa một lần mỗi ngày.
- Trả HTTP `200`, `ApiResponse<Void>`: `{"success":true,"message":"Product view recorded","data":null,"timestamp":"2026-11-30T15:00:00"}`.
- Để attribution, truyền cùng visitor ID ở request đặt đơn: `POST /api/orders` body `{"addressId":"<address-uuid>","visitorId":"<stable-anonymous-visitor-uuid>"}` hoặc `POST /api/gift-boxes/{giftBoxId}/purchase` body `{"addressId":"<address-uuid>","quantity":1,"visitorId":"<stable-anonymous-visitor-uuid>"}`. `visitorId` tùy chọn; response vẫn là `ApiResponse<OrderResponse>`.

### Product performance, giá vốn và giới hạn diễn giải

- Admin thêm/cập nhật `costPrice` (tùy chọn, `>= 0`) trong variant của `POST /api/admin/products` (body `variants[].costPrice`, HTTP `201`, `ApiResponse<Product>`), `PUT /api/admin/products/{productId}` (body `variants[].costPrice`, HTTP `200`, `ApiResponse<Product>`) hoặc `PUT /api/admin/variants/{variantId}` (body có thể là `{"costPrice":54000}`, HTTP `200`, `ApiResponse<ProductVariant>`). Khi có giá vốn, server lưu snapshot vào order item/component lúc đặt hàng; không backfill lịch sử. Public product response không cần gửi/nhận giá vốn.
- Product performance trả median trên sản phẩm không `DISCONTINUED`, gồm sản phẩm chưa bán; `performanceSegment` là `STARS`, `PREMIUM`, `POTENTIAL`, `UNDERPERFORMERS`. `grossProfit` có thể `null` nếu thiếu cost snapshot; `conversionRatePercent` có thể `null` nếu chưa có view. `inventoryValue` chỉ tính variant có cost; coverage là tỷ lệ lượng tồn có giá vốn.
- `stockTurnoverRate` và `sellThroughRate` là ước tính vì chưa có inventory movement ledger; response có `inventoryMetricsEstimated: true`. Conversion chỉ tính visitor đã xem và có order PAID chứa chính product đó.

### Migration và kiểm chứng

- Migration **V25** thêm `product_variant.cost_price`, cost snapshots trên order item/component, `order.visitor_id` và bảng `product_view_event`.
- Cập nhật `API_DOCUMENTATION.md`, database/architecture docs; thêm regression tests analytics và view tracking. Giá vốn lịch sử không được backfill nên các chỉ số gross profit chỉ đầy đủ cho đơn hàng có cost snapshot.

## 2026-11-28

Các endpoint admin bên dưới cần `Authorization: Bearer <token>` của tài khoản có role `ADMIN`. Các ví dụ response lược bớt field không liên quan; response thành công dùng wrapper `{ "success": true, "message": "...", "data": ..., "timestamp": "..." }`.

### Category image và API danh mục

FE upload ảnh trực tiếp lên Cloudinary, sau đó gửi metadata `image: { "publicId": "...", "secureUrl": "https://..." }` cho backend; không gửi file/multipart.

- Public đọc danh mục: `GET /api/categories` (không cần auth, `200 OK`). `data` là mảng category `{ id, name, description, image }`; `image` là `null` hoặc `{ publicId, secureUrl }`.
- Admin đọc danh sách: `GET /api/admin/categories?page=0&size=20` trả `200 OK` và `ApiResponse<PageResponse<CategoryResponse>>`; đọc chi tiết: `GET /api/admin/categories/{categoryId}` trả `200 OK` và `ApiResponse<CategoryResponse>`.
- Tạo: `POST /api/admin/categories` — trả `201 Created`.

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

- Sửa: `PUT /api/admin/categories/{categoryId}` — trả `200 OK`. Bỏ `image` để giữ ảnh hiện tại; gửi metadata mới để thay ảnh; gửi `removeImage: true` (không gửi đồng thời `image`) để xóa ảnh. Ví dụ body: `{"name":"Gấu bông cao cấp","description":"Gấu bông nhập khẩu","image":{"publicId":"giftly/categories/premium","secureUrl":"https://res.cloudinary.com/demo/premium.jpg"},"removeImage":false}`.
- Xóa: `DELETE /api/admin/categories/{categoryId}` — trả `200 OK`, `data: null`.

Response category có dạng:

```json
{
  "success": true,
  "message": "Category created successfully",
  "data": {
    "id": "<category-uuid>",
    "name": "Gấu bông",
    "description": "Các loại gấu bông",
    "image": {
      "publicId": "giftly/categories/teddy",
      "secureUrl": "https://res.cloudinary.com/demo/teddy.jpg"
    }
  },
  "timestamp": "2026-11-28T10:00:00"
}
```

Product response cũng trả category summary có `image` cùng cấu trúc này.

### Admin CRUD yêu cầu custom gift box

Các route dưới `/api/admin/gift-box-requests` quản lý cấu hình hộp quà gắn với khách hàng; cấu trúc variant/component/item được trả trong `configuration` (`id`, `boxProduct`, `components`, `items`, `totalPrice`).

- `POST /api/admin/gift-box-requests` — tạo thay mặt khách, trả `201 Created` và `ApiResponse<AdminGiftBoxRequestResponse>`.
- `GET /api/admin/gift-box-requests?status=PENDING&page=0&size=20` — `200 OK`; lọc trạng thái tùy chọn, phân trang mặc định `page=0`, `size=20`, mới nhất trước; `status` nhận `PENDING`, `APPROVED`, `REJECTED`, `REVISION_REQUIRED`.
- `GET /api/admin/gift-box-requests/{requestId}` — lấy chi tiết, `200 OK`.
- `PUT /api/admin/gift-box-requests/{requestId}` — thay toàn bộ cấu hình, `200 OK`; cần gửi đủ `boxVariantId`, `components`, `items`. Thành công đặt lại trạng thái review thành `PENDING` và xóa ghi chú cũ.
- `PATCH /api/admin/gift-box-requests/{requestId}/review` — cập nhật trạng thái/ghi chú, `200 OK`.
- `DELETE /api/admin/gift-box-requests/{requestId}` — xóa request chưa được dùng trong order; trả `200 OK` và `data: null`. Request đã được order tham chiếu không thể xóa.

Body tạo/cập nhật cấu hình:

```json
{
  "customerId": "<customer-uuid>",
  "boxVariantId": "<box-variant-uuid>",
  "components": [
    { "productVariantId": "<ribbon-variant-uuid>" },
    { "productVariantId": "<card-variant-uuid>" }
  ],
  "items": [
    { "productVariantId": "<product-variant-uuid>", "quantity": 2 }
  ]
}
```

`customerId` chỉ dùng ở `POST`; với `PUT`, gửi body gồm `boxVariantId`, `components`, `items` (không gửi `customerId`). Gửi mảng rỗng nếu muốn bỏ hết component/item tương ứng.

Body duyệt request:

```json
{
  "status": "REVISION_REQUIRED",
  "note": "Vui lòng chọn lại ruy-băng"
}
```

Ví dụ response của `POST` (các field trong `data` giống với response chi tiết từ `GET`, `PUT`, `PATCH`):

```json
{
  "success": true,
  "message": "Gift box request created successfully",
  "data": {
    "id": "<request-uuid>",
    "customerId": "<customer-uuid>",
    "customerEmail": "khach@example.test",
    "reviewStatus": "PENDING",
    "reviewNote": null,
    "createdAt": "2026-11-28T10:00:00",
    "updatedAt": "2026-11-28T10:00:00",
    "configuration": {
      "id": "<gift-box-uuid>",
      "boxProduct": { "variantId": "<box-variant-uuid>", "name": "Hộp quà", "sku": "BOX-01", "price": 50000, "images": [] },
      "components": [],
      "items": [],
      "totalPrice": 50000
    }
  },
  "timestamp": "2026-11-28T10:00:00"
}
```

Danh sách dùng cùng envelope, nhưng `data` là `PageResponse` với `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.

### Admin analytics

Hai endpoint cần ADMIN; `from`/`to` tùy chọn theo `YYYY-MM-DD`, tính inclusive. Mặc định là 30 ngày tính đến hôm nay; nếu `from > to` trả lỗi request. Doanh thu chỉ tính payment `PAID` theo `paidAt`; AOV là trung bình `totalAmount` của các đơn có payment thành công.

- `GET /api/admin/analytics/overview?from=2026-11-01&to=2026-11-28` trả `data` gồm `from`, `to`, `totalRevenue`, `averageOrderValue`, `paidOrderCount`, `totalOrderCount`, `customerCount`.
- `GET /api/admin/analytics/revenue/daily?from=2026-11-01&to=2026-11-28` trả `data` là mảng `{ date, revenue, paymentCount, paidOrderCount }`; ngày không có giao dịch vẫn xuất hiện với các số bằng `0`.

```json
{
  "success": true,
  "message": "Success",
  "data": [
    { "date": "2026-11-01", "revenue": 1250000, "paymentCount": 3, "paidOrderCount": 3 },
    { "date": "2026-11-02", "revenue": 0, "paymentCount": 0, "paidOrderCount": 0 }
  ],
  "timestamp": "2026-11-28T10:00:00"
}
```

```json
{
  "success": true,
  "message": "Success",
  "data": {
    "from": "2026-11-01",
    "to": "2026-11-28",
    "totalRevenue": 1250000,
    "averageOrderValue": 375000,
    "paidOrderCount": 3,
    "totalOrderCount": 8,
    "customerCount": 6
  },
  "timestamp": "2026-11-28T10:00:00"
}
```

### Catalog sorting và payment methods

- `GET /api/products` không cần auth; ví dụ lọc kết hợp: `/api/products?keyword=gau%20bong&type=REGULAR&minPrice=50000&maxPrice=300000&categoryId=<uuid>&cursor=<uuid>&pageSize=20`. Hỗ trợ thêm `customComponentType`; keyword tìm gần đúng/theo từ và không phân biệt dấu. `type` hỗ trợ `CUSTOM`, `REGULAR`/`RETAIL`, `SET`, `BOX` hoặc enum `ProductType`. Giá biên inclusive và sản phẩm phải có ít nhất một variant phù hợp. Mặc định/luôn sắp mới nhất trước (`createdAt DESC`, `id DESC`); response `data` có `{ products, nextCursor, hasMore, totalSize }`, cursor là UUID sản phẩm cuối trang.
- Tạo payment cần user auth: `POST /api/payments` nhận `{"orderId":"<order-uuid>","paymentMethod":"COD"}` hoặc `{"orderId":"<order-uuid>","paymentMethod":"ZALOPAY"}`; code hiện trả `200 OK`. `data` có `{ id, orderId, paymentMethod, paymentStatus, paymentStage, amount, paidAt, checkoutUrl }`; `checkoutUrl` chứa link thanh toán cho ZaloPay. Mọi phương thức khác `COD`/`ZALOPAY` không còn hợp lệ.

Ví dụ response payment:

```json
{
  "success": true,
  "message": "Payment created successfully",
  "data": {
    "id": "<payment-uuid>",
    "orderId": "<order-uuid>",
    "paymentMethod": "ZALOPAY",
    "paymentStatus": "PENDING",
    "paymentStage": "FULL_PAYMENT",
    "amount": 130000,
    "paidAt": null,
    "checkoutUrl": "https://zalopay.example/checkout/<token>"
  },
  "timestamp": "2026-11-28T10:00:00"
}
```

### Migration và kiểm thử

- **V24** — Thêm Cloudinary metadata cho category và giới hạn `payment_method` trong `COD`/`ZALOPAY`.
- Cập nhật demo seed, API/database/architecture docs và regression tests cho các thay đổi trên.
- `./gradlew test` thành công; `git diff --check` sạch.
