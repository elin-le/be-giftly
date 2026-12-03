# Danh mục đơn vị hành chính

Backend lưu dữ liệu đơn vị hành chính Việt Nam trong resources để API tra cứu không phụ thuộc network lúc chạy:

- `src/main/resources/administrative-data/provinces.json`
- `src/main/resources/administrative-data/communes.json`

Nguồn dữ liệu: [HuyChuong — Vietnam Administrative Units](https://github.com/HuyChuong/vietnam-administrative-units), giấy phép CC BY 4.0. Bộ dữ liệu đang đóng gói được cập nhật đến ngày 20/09/2026, gồm 34 tỉnh/thành và 3.321 xã/phường/đặc khu.

Flyway V26 tạo bảng danh mục và metadata. `AdministrativeDataLoader` nạp danh mục lúc ứng dụng khởi động, thay toàn bộ các dòng danh mục trong một transaction khi version hoặc số lượng bản ghi khác; không cập nhật/xóa địa chỉ người dùng. Địa chỉ chỉ lưu mã tỉnh/xã cùng tên snapshot ở các cột `city`/`ward`, nên các địa chỉ cũ vẫn tồn tại và không được tự gán mã mới.

Khi cập nhật dữ liệu, thay JSON theo schema nguồn, xác minh `ma_tinh`, `ma_xa`, tên, loại và `ma_buu_chinh`, sau đó cập nhật mốc dữ liệu trong tài liệu này và chạy `AdministrativeDataLoaderTest`. Không sửa trực tiếp danh mục production bằng tay.

API tra cứu public:

- `GET /api/locations/provinces` — mã/tên tỉnh thành và số đơn vị cấp xã.
- `GET /api/locations/provinces/{provinceCode}/communes` — đơn vị cấp xã thuộc tỉnh đã chọn.

Vùng giao hàng dễ hỏng/không đổi trả hiện được nhận diện bằng mã tỉnh/thành `79`. Đây là toàn bộ địa giới TP. Hồ Chí Minh sau sáp nhập trong nguồn hiện tại; chưa có ranh giới riêng cho khu vực nội thành cũ.