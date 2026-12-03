# Bộ dữ liệu demo

`scripts/dev_seed.sql` nạp dữ liệu phục vụ phát triển và kiểm thử giao diện/API. Đây không phải Flyway migration; schema phải chạy tới Flyway V26. Seed chạy trong một transaction, dùng ID ổn định và có assertion về số lượng, tổng tiền, phí giao hàng, vùng giao và snapshot custom trước khi commit.

## Nội dung

- 100 sản phẩm đa dạng (hoa tươi, nến, túi cà phê, gấu bông, đồ dùng, set/hộp quà, phụ kiện, thiệp), 191 variant, giá vốn, chính sách vận chuyển và 100 ảnh sản phẩm Cloudinary.
- 8 danh mục có ảnh Cloudinary; 100 khách hàng có email `.test`, 200 địa chỉ đầy đủ mã tỉnh/xã, 100 giỏ chỉ chứa product variant.
- 15 cấu hình hộp custom (12 `APPROVED`, 3 `PENDING`); custom được mua riêng, không gộp vào cart.
- 360 order: 216 `COMPLETED` (60%), 72 `DELIVERED` (20%), 72 order thuộc các trạng thái còn lại; có 12 order custom (3,3%), 1.056 order item và 84 snapshot component.
- 360 payment chỉ dùng `COD`/`ZALOPAY`; 276 review, 138 review image và 912 product-view event để demo analytics.
- Workbook có tab cho toàn bộ bảng, tab `Schema`, `README` và 38 case API/UI tích cực, âm tính, biên.

Tên, địa chỉ và số điện thoại là dữ liệu giả lập; email dùng domain dành riêng `.test` và không nhận thư. Giá trị đơn, snapshot giá vốn, trạng thái thanh toán, ảnh và chính sách vận chuyển được tạo đồng bộ để hỗ trợ demo dashboard và checkout.

## Nạp dữ liệu vào database local

Từ thư mục gốc dự án, trước tiên tải ảnh nguồn vào Cloudinary bằng unsigned preset `giftly` (không cần truyền API secret). Cloud name lấy từ cấu hình Cloudinary của môi trường:

```bash
python3 scripts/upload_demo_images.py --cloud-name <CLOUDINARY_CLOUD_NAME> --preset giftly
```

Lệnh upload tạo `scripts/demo_cloudinary_assets.sql` chứa `public_id` và `secure_url` thực tế cho 100 ảnh sản phẩm/8 ảnh danh mục; chạy lại sẽ tái sử dụng các asset đã có trong manifest. Sau khi xác nhận đang trỏ tới database local đúng, chạy:

```bash
python3 scripts/run_dev_seed.py --reset
```

`--reset` xóa dữ liệu ứng dụng hiện tại và toàn bộ user không có role admin, sau đó seed bộ mới. Tài khoản `ADMIN`/`ROLE_ADMIN`, bảng role, dữ liệu tỉnh/xã và Flyway history được giữ lại. Lệnh không có `--reset` chỉ upsert dữ liệu demo theo ID ổn định, không xóa dữ liệu khác. Đổi container/user/database bằng `--container`, `--db-user`, `--database` hoặc các biến môi trường `GIFTLY_DB_CONTAINER`, `GIFTLY_DB_USER`, `GIFTLY_DB_NAME`. Không chạy trên production.

## Workbook dữ liệu và test cases

Sau khi nạp seed, tạo/cập nhật workbook `docs/giftly_demo_sheets.xlsx`:

```bash
python3 scripts/export_demo_sheets.py
```

Exporter đọc schema và dữ liệu từ database local, không cần cài thư viện Python bổ sung. Có một tab cho mỗi bảng public (kể cả bảng chưa có bản ghi demo), tab `Schema`, `README` và `Test Cases`. File chỉ chứa dữ liệu demo; cột mật khẩu được thay bằng `[REDACTED]`, còn bảng `flyway_schema_history` chỉ chứa metadata migration. Workbook được cập nhật theo dữ liệu mới nhất khi xuất.

Các case là checklist manual để QA ghi kết quả; chúng không tự chạy API và mặc định có trạng thái `Chưa chạy`.

## Tài khoản đăng nhập demo

Các khách hàng trong file seed có thể đăng nhập bằng email tương ứng và cùng mật khẩu:

```text
GiftlyDemo!2026
```

Ví dụ email: `minhanh.nguyen01@example.test`, `ngochan.tran02@example.test`. Tài khoản admin hiện có không bị thay đổi.