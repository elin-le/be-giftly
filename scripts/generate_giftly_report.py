# -*- coding: utf-8 -*-
from pathlib import Path
from html.parser import HTMLParser
from typing import Optional
from xml.etree import ElementTree as ET
from zipfile import ZIP_DEFLATED, ZipFile


ROOT = Path(__file__).resolve().parents[1]
DOCX_PATH = ROOT / "docs" / "BAO_CAO_DO_AN_GIFTLY.docx"

REPORT = r'''<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<title>Báo cáo đồ án chuyên ngành - Giftly</title>
<style>
@page { size: A4; margin: 2.2cm 2.0cm 2.0cm 3.0cm; }
body { font-family: "Times New Roman", serif; font-size: 12pt; color: #202124; line-height: 1.35; }
h1 { color: #17365d; font-size: 18pt; margin-top: 20pt; page-break-before: always; }
h1.first { page-break-before: auto; }
h2 { color: #1f4e79; font-size: 14pt; margin-top: 16pt; }
h3 { color: #365f91; font-size: 12pt; margin-top: 12pt; }
p { text-align: justify; margin: 5pt 0 7pt; }
li { margin: 3pt 0; }
table { border-collapse: collapse; width: 100%; margin: 8pt 0 12pt; font-size: 10pt; }
th, td { border: 1px solid #8797a8; padding: 5pt; vertical-align: top; }
th { background: #d9eaf7; color: #17365d; }
.cover { text-align: center; page-break-after: always; padding-top: 30pt; }
.cover p { text-align: center; }
.cover .title { color: #17365d; font-size: 22pt; font-weight: bold; margin: 34pt 0 12pt; }
.cover .english { font-size: 14pt; font-style: italic; margin-bottom: 38pt; }
.cover .meta { margin-top: 35pt; line-height: 1.7; }
.small { font-size: 10pt; color: #555; }
.callout { border-left: 4px solid #4f81bd; background: #eef5fb; padding: 8pt 12pt; margin: 10pt 0; }
.diagram { border: 1px solid #789; background: #f5f8fb; padding: 10pt; font-family: "Courier New", monospace; font-size: 9pt; white-space: pre-wrap; }
.center { text-align: center; }
.no-break { page-break-inside: avoid; }
</style>
</head>
<body>
<section class="cover">
<p><b>[TÊN TRƯỜNG ĐẠI HỌC]</b></p>
<p><b>[TÊN KHOA / BỘ MÔN]</b></p>
<p style="margin-top:42pt; font-size:16pt"><b>BÁO CÁO ĐỒ ÁN CHUYÊN NGÀNH</b></p>
<p class="title">XÂY DỰNG HỆ THỐNG THƯƠNG MẠI ĐIỆN TỬ KINH DOANH QUÀ TẶNG VỚI CHỨC NĂNG TÙY CHỈNH HỘP QUÀ VÀ ĐỊNH HƯỚNG KHẢ NĂNG MỞ RỘNG HỆ THỐNG</p>
<p class="english">Development of a Gift E-commerce System with Customizable Gift Box Functionality and Scalability-Oriented Architecture</p>
<div class="meta">
<p><b>Sinh viên thực hiện:</b> [HỌ VÀ TÊN]</p>
<p><b>Mã sinh viên:</b> [MÃ SINH VIÊN]</p>
<p><b>Giảng viên hướng dẫn:</b> [HỌ VÀ TÊN GIẢNG VIÊN]</p>
<p style="margin-top:40pt">[ĐỊA ĐIỂM], tháng 12 năm 2026</p>
</div>
</section>

<h1 class="first">LỜI NÓI ĐẦU</h1>
<p>Báo cáo trình bày quá trình xây dựng Giftly, tập trung vào nghiệp vụ thương mại điện tử quà tặng, khả năng tùy chỉnh hộp quà và các bước tối ưu hiệu năng có thể kiểm chứng. Hệ thống đã hình thành nền tảng backend theo module, có luồng đặt hàng và lưu snapshot, đồng thời ghi nhận kết quả thử tải catalog trước và sau khi gom truy vấn theo lô. Các kết quả được diễn giải trong đúng phạm vi môi trường thử nghiệm và làm cơ sở cho lộ trình phát triển tiếp theo.</p>
<div class="callout"><b>Hoàn thiện trước khi nộp:</b> điền thông tin trường, sinh viên và giảng viên trên trang bìa; bổ sung ảnh giao diện thực tế nếu có từ dự án frontend. Để tăng độ tin cậy của phần thực nghiệm, có thể lặp benchmark trong môi trường cô lập, mở rộng sang luồng giao dịch và thu metrics liên tục theo endpoint/connection pool.</div>

<h2>TÓM TẮT</h2>
<p>Đề tài xây dựng Giftly, hệ thống backend thương mại điện tử cho cửa hàng quà tặng, tập trung vào quản lý danh mục theo biến thể, giỏ hàng, đặt hàng, thanh toán, quản trị và chức năng lưu cấu hình hộp quà cá nhân hóa. Backend được tổ chức theo kiến trúc phân lớp trong một ứng dụng Spring Boot, chia package theo miền nghiệp vụ; PostgreSQL lưu dữ liệu và Flyway quản lý thay đổi schema. Khách hàng có thể lưu bản nháp hộp quà, kiểm tra điều kiện cấu hình và mua trực tiếp thành đơn hàng. Đơn hàng lưu thông tin và giá snapshot để lịch sử không phụ thuộc hoàn toàn vào catalog hiện tại.</p>
<p>Báo cáo phân tích kiến trúc, mô hình dữ liệu, tối ưu truy vấn, cache, giao dịch đồng thời và kiểm thử hiệu năng của Giftly. Backend sử dụng Spring Boot, PostgreSQL, JWT stateless và API phân trang; các module hỗ trợ catalog, giỏ hàng, đơn hàng, thanh toán, quản trị và hộp quà cá nhân hóa. Sau khi gom truy vấn biến thể và đánh giá theo trang sản phẩm, kịch bản k6 đọc catalog ở 500 VU ghi nhận 221,64 request/giây, thời gian trung bình 41,19 ms, p95 172,58 ms và không phát sinh request lỗi; lần đo baseline trước đó đạt 118,14 request/giây và p95 2,57 giây. Bộ kiểm thử có 241 test, không có lỗi, line coverage 81,05% và branch coverage 66,13%. Redis, queue và triển khai nhiều instance là các hướng mở rộng phù hợp cho giai đoạn tiếp theo; số liệu tải hiện tại là kết quả cục bộ cho workload đọc catalog.</p>
<p><b>Từ khóa:</b> thương mại điện tử, hộp quà tùy chỉnh, modular monolith, Spring Boot, PostgreSQL, khả năng mở rộng, kiểm thử tải.</p>

<h2>ABSTRACT</h2>
<p>This report presents Giftly, a gift-shop e-commerce backend with product variants, cart and order workflows, administration, payments, and customizable gift-box drafts. The application uses a modular Spring Boot structure, PostgreSQL, stateless JWT authentication, and order snapshots. After batching variant and review reads for product pages, one local read-only k6 run at 500 VUs recorded 221.64 requests/s, 41.19 ms average latency, 172.58 ms p95, and no failed requests; the earlier baseline recorded 118.14 requests/s and 2.57 s p95. The test suite contains 241 tests, with 81.05% line coverage and 66.13% branch coverage. These catalog measurements provide a useful baseline for future transaction-focused tests, repeated benchmarks, caching experiments, and multi-instance deployment.</p>
<p><b>Keywords:</b> e-commerce, gift customization, modular monolith, scalability, database, load testing.</p>

<h1>MỤC LỤC NỘI DUNG</h1>
<p>PHẦN I. TỔNG QUAN ĐỀ TÀI</p><p>Chương 1. Giới thiệu đề tài</p>
<p>PHẦN II. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ</p><p>Chương 2. Cơ sở lý thuyết · Chương 3. Công nghệ sử dụng</p>
<p>PHẦN III. PHÂN TÍCH YÊU CẦU HỆ THỐNG</p><p>Chương 4. Phân tích nghiệp vụ và yêu cầu</p>
<p>PHẦN IV. THIẾT KẾ HỆ THỐNG</p><p>Chương 5. Thiết kế kiến trúc, dữ liệu và giải pháp mở rộng</p>
<p>PHẦN V. XÂY DỰNG VÀ TRIỂN KHAI</p><p>Chương 6. Hiện thực hệ thống</p>
<p>PHẦN VI. KIỂM THỬ VÀ ĐÁNH GIÁ</p><p>Chương 7. Kiểm thử chức năng và đánh giá hiệu năng</p>
<p>PHẦN VII. KẾT LUẬN</p><p>Chương 8. Kết luận và hướng phát triển</p>
<p>PHẦN VIII–XI. Sơ đồ, định hướng triển khai, câu hỏi nghiên cứu và tài liệu tham khảo</p>
<p class="small">Số trang sẽ thay đổi theo phiên bản Word, khổ giấy và định dạng cuối cùng.</p>

<h1>PHẦN I. TỔNG QUAN ĐỀ TÀI</h1>
<h2>CHƯƠNG 1. GIỚI THIỆU ĐỀ TÀI</h2>
<h3>1.1. Lý do chọn đề tài</h3>
<p>Thương mại điện tử giúp cửa hàng tiếp cận khách hàng không phụ thuộc hoàn toàn vào địa điểm bán. Với mặt hàng quà tặng, quyết định mua còn gắn với người nhận, dịp tặng, cách trình bày và thông điệp cá nhân. Mô hình chỉ bán từng sản phẩm có sẵn không đáp ứng tốt nhu cầu phối hợp nhiều món hàng, kiểu hộp, phụ kiện và lời chúc trong cùng một món quà.</p>
<p>Chức năng hộp quà tùy chỉnh tạo một luồng nghiệp vụ có nhiều ràng buộc: sản phẩm phải phù hợp với hộp, còn tồn kho, đúng loại phụ kiện, giá được tính nhất quán và cấu hình phải được bảo toàn khi đặt hàng. Khi lưu lượng tăng vào dịp lễ, các truy vấn catalog, kiểm tra tồn kho, ghi đơn và kết nối cơ sở dữ liệu có thể trở thành điểm nghẽn. Vì vậy, đề tài không chỉ xây dựng nghiệp vụ bán hàng mà còn xem xét cách đo và cải thiện khả năng mở rộng.</p>
<p>Các câu hỏi dẫn dắt gồm: giá trị của cấu hình quà tặng cá nhân hóa là gì; hệ thống nào chịu tải trước khi lượng truy cập tăng; làm thế nào duy trì tính nhất quán tồn kho và giá; và giải pháp nào có thể chứng minh hiệu quả bằng phép đo tái lập?</p>

<h3>1.2. Mục tiêu đề tài</h3>
<table><tr><th>Nhóm</th><th>Mục tiêu</th><th>Kết quả và định hướng</th></tr>
<tr><td>Nghiệp vụ</td><td>Catalog và biến thể; giỏ hàng; đặt hàng; thanh toán; quản lý đơn; quản trị danh mục, sản phẩm, người dùng; đánh giá; cấu hình hộp quà.</td><td>Backend API có các module tương ứng; mức độ hoàn thiện từng tích hợp được nêu riêng tại Chương 6.</td></tr>
<tr><td>Kỹ thuật</td><td>Kiến trúc có ranh giới module; schema có migration; xác thực và phân quyền; snapshot đơn hàng; kiểm thử nghiệp vụ.</td><td>Đã có layered modular monolith, JWT/RBAC, PostgreSQL/Flyway và test suite.</td></tr>
<tr><td>Nghiên cứu</td><td>Đánh giá truy vấn, cache, đồng thời và tải tăng; xác định bottleneck dựa trên metric.</td><td>Đã so sánh baseline và build batch ở 100/300/500 VU, lấy mẫu JVM/PostgreSQL; đây là cơ sở để mở rộng sang workload giao dịch và thí nghiệm cache.</td></tr></table>

<h3>1.3. Đối tượng và phạm vi nghiên cứu</h3>
<ul>
<li><b>Đối tượng:</b> backend bán hàng trực tuyến, quản lý biến thể sản phẩm, cấu hình hộp quà, giao dịch đơn hàng và kiến trúc ứng dụng có thể mở rộng.</li>
<li><b>Phạm vi nghiệp vụ:</b> mô hình một cửa hàng; không bao gồm marketplace nhiều nhà bán, quản lý vận tải phức tạp hoặc điều phối kho đa chi nhánh.</li>
<li><b>Phạm vi hiện thực:</b> repository được khảo sát tập trung vào backend Java/Spring Boot; giao diện React/TypeScript được xem là thành phần tích hợp riêng.</li>
<li><b>Phạm vi triển khai:</b> cấu hình phát triển sử dụng PostgreSQL qua Docker Compose và ứng dụng Spring Boot. Redis, Nginx và nhiều backend instance được xem là các lựa chọn mở rộng theo nhu cầu.</li>
<li><b>Thanh toán:</b> luồng COD được hiện thực; tích hợp ZaloPay được xác định là bước hoàn thiện tiếp theo trước khi triển khai thanh toán trực tuyến thực tế.</li>
</ul>

<h3>1.4. Phương pháp nghiên cứu</h3>
<p>Phương pháp gồm khảo sát mã nguồn và migration, kiểm chứng nghiệp vụ bằng unit test, phân tích `EXPLAIN ANALYZE` cho truy vấn trang sản phẩm, gom truy vấn biến thể/review theo trang và so sánh k6 read-only trước/sau thay đổi. Phép đo có lấy mẫu CPU/RAM/JVM/PostgreSQL; các bước tiếp theo là lặp benchmark trong môi trường cô lập, bổ sung luồng mua hàng, kiểm thử cạnh tranh tồn kho và đánh giá cache.</p>

<h3>1.5. Kết quả đạt được và định hướng tiếp theo</h3>
<p>Giftly đã hiện thực các API catalog/biến thể, giỏ hàng, hộp quà tùy chỉnh, đơn hàng/thanh toán, quản trị, review, analytics, Cloudinary và email xác nhận. Truy vấn danh sách sản phẩm được tối ưu bằng batch loading variants/review và Hibernate batch fetching; truy vấn mặc định trên 100 sản phẩm có execution time 0,069 ms trong phép đo `EXPLAIN ANALYZE`. Kịch bản k6 build mới đạt 221,64 req/s, p95 172,58 ms tại 500 VU và không có request lỗi. Hướng phát triển gồm lặp benchmark trên môi trường cô lập, mở rộng sang giao dịch, kiểm thử concurrency và thử cache khi có số liệu hỗ trợ.</p>

<h1>PHẦN II. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ</h1>
<h2>CHƯƠNG 2. CƠ SỞ LÝ THUYẾT</h2>
<h3>2.1. Hệ thống thương mại điện tử</h3>
<p>Một hệ thống bán hàng trực tuyến thường gồm giao diện người dùng, API nghiệp vụ, cơ sở dữ liệu, dịch vụ thanh toán/thông báo và khu vực quản trị. Luồng cơ bản là duyệt sản phẩm → chọn biến thể → giỏ hàng → xác nhận địa chỉ và phí giao → tạo đơn → thanh toán → theo dõi trạng thái. Các thuộc tính quan trọng gồm an toàn thông tin, xác thực quyền, tính toàn vẹn dữ liệu, khả năng phục hồi và thời gian đáp ứng.</p>

<h3>2.2. Tùy chỉnh sản phẩm và hộp quà</h3>
<p>Tùy chỉnh sản phẩm cho phép khách hàng chọn một tập cấu phần hợp lệ thay vì mua một SKU duy nhất. Với Giftly, bản nháp hộp quà được lưu theo người dùng; khách chọn biến thể hộp, nội dung và thành phần tùy chọn. Hệ thống kiểm tra trạng thái biến thể, tính đủ một hộp, tính hợp lệ/duy nhất của loại thành phần, khả năng đưa sản phẩm vào hộp, tồn kho, kích thước trong lòng hộp và giới hạn khối lượng khi có dữ liệu cấu hình.</p>
<p>Giá được tổng hợp từ giá của hộp và các cấu phần; một số phụ kiện đóng gói được tính 0 đồng khi đi kèm theo quy tắc hiện thực. Giá vận chuyển được backend tính dựa vào địa chỉ và chính sách sản phẩm, không nhận trực tiếp từ client như dữ liệu tin cậy. Khi mua, hệ thống tạo order item/component snapshots để lưu tên, SKU, giá và thông tin cấu hình tại thời điểm giao dịch. Giá trên bản nháp có thể phản ánh catalog hiện thời; snapshot đơn là căn cứ lịch sử sau khi mua.</p>

<h3>2.3. Kiến trúc phần mềm</h3>
<table><tr><th>Mô hình</th><th>Ưu điểm</th><th>Lưu ý khi áp dụng</th></tr>
<tr><td>Layered</td><td>Tách tiếp nhận HTTP, nghiệp vụ, truy cập dữ liệu và entity; dễ tổ chức trách nhiệm.</td><td>Duy trì ranh giới phụ thuộc rõ giữa các tầng.</td></tr>
<tr><td>Monolith</td><td>Đơn giản triển khai, gọi nội bộ nhanh, giao dịch trong cùng ứng dụng thuận tiện.</td><td>Khi tải tăng, có thể mở rộng tài nguyên cho toàn ứng dụng.</td></tr>
<tr><td>Modular Monolith</td><td>Một tiến trình/deployment nhưng phân ranh giới theo miền; giảm overhead phân tán, giữ đường tách module về sau.</td><td>Duy trì ranh giới module và quyền sở hữu dữ liệu nhất quán.</td></tr>
<tr><td>Microservices</td><td>Có thể triển khai/scale độc lập theo năng lực và nhóm.</td><td>Phù hợp khi nhu cầu scale độc lập đủ rõ để cân đối thêm vận hành, quan sát và phối hợp dữ liệu.</td></tr></table>
<p>Giftly lựa chọn layered modular monolith: một ứng dụng Spring Boot được tổ chức theo lớp và phân package theo miền nghiệp vụ. Cách tiếp cận này phù hợp với phạm vi hiện tại, đồng thời tạo ranh giới để cân nhắc tách dịch vụ khi có nhu cầu độc lập. Mở rộng dọc tăng CPU/RAM cho một máy; mở rộng ngang tăng số instance và phân phối tải. Horizontal scaling phát huy hiệu quả khi ứng dụng stateless và dữ liệu phiên được chia sẻ hoặc đưa ra ngoài tiến trình.</p>

<h3>2.4. Khả năng mở rộng và chỉ số</h3>
<p><b>Scalability</b> là khả năng xử lý tăng tải bằng cách bổ sung tài nguyên mà vẫn giữ mức dịch vụ chấp nhận được. <b>Virtual user (VU)</b> trong k6 là luồng thực thi mô phỏng; không đồng nghĩa với tài khoản hay số người đang hoạt động cùng một thời điểm. <b>Throughput</b> là lượng xử lý mỗi đơn vị thời gian; <b>latency/response time</b> là thời gian phản hồi; <b>P95/P99</b> mô tả phần đuôi phân phối; <b>error rate</b> là tỷ lệ thao tác lỗi. Bottleneck có thể ở CPU, bộ nhớ, I/O, mạng, pool kết nối, truy vấn hoặc dịch vụ ngoài. Các mục này phải được đo đồng thời để phân biệt nguyên nhân.</p>

<h3>2.5. Tối ưu hiệu năng cơ sở dữ liệu</h3>
<p>Index giảm phạm vi tìm kiếm khi phù hợp với điều kiện và thứ tự truy vấn nhưng làm tăng dung lượng và chi phí ghi. Query plan/`EXPLAIN ANALYZE` cần được xem trên dữ liệu đại diện. Pagination giới hạn kết quả; keyset/cursor pagination giảm chi phí bỏ qua nhiều dòng ở một số luồng. N+1 phát sinh khi tải từng quan hệ theo vòng lặp. Connection pooling tái sử dụng kết nối nhưng cần cân bằng tổng kết nối của mọi instance với giới hạn DB. Transaction ACID cung cấp nguyên tử, nhất quán, cô lập và bền vững trong phạm vi database transaction; riêng transaction không tự giải quyết mọi race condition nếu thao tác đọc-sửa-ghi không được khóa hoặc cập nhật nguyên tử. Optimistic/pessimistic locking là các lựa chọn phải đo và chọn theo contention.</p>

<h3>2.6. Caching</h3>
<p>Cache-aside đọc cache trước, khi miss mới truy vấn database; sau thay đổi dữ liệu, cache được làm mới hoặc hết hạn theo TTL. Catalog ít đổi, cấu hình trang chủ và danh mục là ứng viên phù hợp để thử nghiệm. Giá checkout, tồn kho chốt giao dịch, trạng thái thanh toán và quyền truy cập tiếp tục được xác nhận từ nguồn dữ liệu chính. Lộ trình có thể bắt đầu với Redis cho endpoint đọc nhiều, đồng thời theo dõi cache hit ratio, latency và tính nhất quán sau cập nhật.</p>

<h3>2.7. Xử lý bất đồng bộ</h3>
<p>Background job/message queue là lựa chọn để tách gửi mail, thông báo hoặc tạo báo cáo khỏi request nghiệp vụ khi cần mở rộng. Giftly phát event xác nhận đơn sau commit, giúp chỉ gửi thông báo cho giao dịch đã được lưu thành công. Ở giai đoạn tiếp theo, transactional outbox cùng worker, idempotency và retry có giới hạn có thể tăng khả năng quan sát và phục hồi khi lượng thông báo tăng.</p>

<h3>2.8. Kiểm thử hiệu năng</h3>
<p>Functional test xác nhận quy tắc; load test mô phỏng tải mục tiêu; stress test tăng tới khi suy giảm; spike test tăng tải đột ngột; endurance test kiểm tra ổn định dài hạn. Báo cáo nên ghi thời gian chạy, dữ liệu, cấu hình máy, phiên bản phần mềm, số VU, ramp-up, think time và tỷ lệ lỗi. Metric tối thiểu gồm throughput, median/P95/P99, error rate, CPU/RAM, DB connections, query latency và pool utilization. Kết quả cần lặp lại và có đối chứng.</p>

<h2>CHƯƠNG 3. CÔNG NGHỆ SỬ DỤNG</h2>
<table><tr><th>Công nghệ</th><th>Vai trò / trạng thái</th></tr>
<tr><td>Java 21; Spring Boot 4.1.2</td><td>Runtime và khung ứng dụng backend, phiên bản lấy từ build.gradle.kts.</td></tr>
<tr><td>Spring MVC/Web, Spring Data JPA, Hibernate</td><td>REST API, persistence và ánh xạ entity.</td></tr>
<tr><td>Spring Security, JWT</td><td>Xác thực stateless, phân quyền USER/ADMIN. Access token 1 giờ; refresh token 7 ngày theo API docs.</td></tr>
<tr><td>PostgreSQL 15+, Flyway</td><td>Database chính và migration; schema hiện có migration đến V28, 31 bảng theo tài liệu DB.md.</td></tr>
<tr><td>H2, JUnit 5, Mockito, JaCoCo</td><td>Test suite và báo cáo độ bao phủ; đa số test tích hợp dùng H2.</td></tr>
<tr><td>Cloudinary</td><td>Lưu ảnh ngoài ứng dụng; backend lưu metadata/tham chiếu ảnh.</td></tr>
<tr><td>SMTP / Spring Mail</td><td>Email đơn hàng sau khi admin xác nhận, cấu hình theo environment.</td></tr>
<tr><td>Gradle, Docker Compose</td><td>Build qua wrapper; Compose có PostgreSQL cho môi trường phát triển.</td></tr>
<tr><td>MapStruct, Lombok, SpringDoc</td><td>Mapping, giảm boilerplate và tài liệu OpenAPI/Swagger.</td></tr>
<tr><td>React/TypeScript, Redis, Prometheus/Grafana, Nginx</td><td>Các thành phần có thể tích hợp theo lộ trình: giao diện, cache, giám sát và phân phối tải.</td></tr>
<tr><td>k6</td><td>Image k6 v2.4.0 dùng để so sánh tải đọc catalog trước/sau tối ưu; không phải thành phần runtime của ứng dụng.</td></tr></table>

<h1>PHẦN III. PHÂN TÍCH YÊU CẦU HỆ THỐNG</h1>
<h2>CHƯƠNG 4. PHÂN TÍCH NGHIỆP VỤ VÀ YÊU CẦU</h2>
<h3>4.1. Mô tả bài toán</h3>
<p>Giftly cung cấp API cho một cửa hàng quà tặng. Khách có thể duyệt và tìm sản phẩm/biến thể, tạo giỏ hàng, lưu hộp quà tùy chỉnh, đặt hàng và theo dõi trạng thái. Quản trị viên cập nhật sản phẩm/danh mục/biến thể, xử lý đơn, người dùng, yêu cầu hộp quà, review, thanh toán và xem analytics. Các dịch vụ tích hợp gồm Cloudinary và SMTP; ZaloPay là hướng phát triển cho thanh toán trực tuyến.</p>

<h3>4.2. Tác nhân</h3>
<table><tr><th>Actor</th><th>Vai trò</th><th>Ghi chú phạm vi</th></tr>
<tr><td>Guest</td><td>Duyệt danh mục, sản phẩm và dữ liệu địa chỉ công khai.</td><td>Không cần JWT cho các API public được cấu hình.</td></tr>
<tr><td>Customer</td><td>Đăng ký/đăng nhập, hồ sơ/địa chỉ, giỏ, hộp quà, đơn, thanh toán, review.</td><td>API bảo vệ bằng JWT và kiểm tra quyền sở hữu.</td></tr>
<tr><td>Admin</td><td>Quản trị catalog, đơn hàng, khách hàng, review, thanh toán và báo cáo.</td><td>Role ADMIN và method/url authorization.</td></tr>
<tr><td>Payment Gateway</td><td>Nhận/hoàn tất thanh toán trực tuyến.</td><td>Luồng COD đã có; ZaloPay là hướng tích hợp trực tuyến tiếp theo.</td></tr>
<tr><td>Email Service</td><td>SMTP chuyển thông báo đơn hàng.</td><td>Email khách bỏ qua khi tài khoản thiếu địa chỉ email; admin có recipient riêng/fallback.</td></tr></table>

<h3>4.3. Nhóm chức năng</h3>
<ul><li><b>Khách hàng:</b> đăng ký/đăng nhập và refresh token; quản lý hồ sơ/địa chỉ; tra cứu tỉnh/xã; xem/tìm kiếm/lọc sản phẩm; cart; tạo/cập nhật/xóa bản nháp hộp quà; mua hộp trực tiếp; tạo đơn từ cart hoặc một sản phẩm; xem/hủy đơn theo điều kiện; xem/tạo payment; tạo review và ảnh.</li>
<li><b>Quản trị:</b> CRUD sản phẩm, category, option, variant, bundle; xử lý đơn và payment; quản lý user/role; kiểm duyệt review; xử lý yêu cầu hộp quà; dashboard và analytics.</li>
<li><b>Hạ tầng/API:</b> response/error envelope, validation DTO, exception mapping, JWT filter, OpenAPI/Swagger, Flyway migrations và ghi nhận lượt xem sản phẩm có chống trùng theo sản phẩm/khách/ngày.</li></ul>

<h3>4.4. Phân tích chức năng tùy chỉnh hộp quà</h3>
<ol><li>Chọn biến thể hộp quà (một hộp cho mỗi cấu hình).</li><li>Chọn sản phẩm nội dung phù hợp và số lượng.</li><li>Chọn thành phần tùy chỉnh như bao bì/phụ kiện theo loại đã cấu hình; loại component bị trùng được từ chối.</li><li>Nhập nội dung cá nhân hóa nếu trường/loại component hỗ trợ.</li><li>Lưu cấu hình nháp; backend kiểm tra quyền sở hữu và cập nhật lựa chọn trong transaction.</li><li>Kiểm tra tình trạng khả dụng, tồn kho hiện tại, điều kiện tương thích kích thước/khối lượng khi dữ liệu được khai báo, giá và phí giao.</li><li>Mua trực tiếp bản nháp thành đơn; lưu snapshot thành phần và đánh dấu cấu hình đã mua để không chỉnh sửa/mua lặp.</li></ol>
<p>Quy tắc thể hiện trong mã gồm: đúng một biến thể loại hộp; không đưa hộp/bộ quà thành phẩm vào nội dung hộp tùy chỉnh; sản phẩm regular phải cho phép vào custom box; hộp có giới hạn thành phần/khối lượng/kích thước theo metadata; thành phần được kiểm tra status và stock. Cấu hình nháp đã mua được giữ để tham chiếu lịch sử, loại khỏi danh sách nháp đang hoạt động. Khi hủy order trước khi admin xác nhận, tồn kho tương ứng được cộng lại; draft đã mua không được mở lại.</p>
<p>Để phù hợp hơn với vận hành thực tế, chủ cửa hàng có thể xác nhận thêm số lượng tối đa của sản phẩm trong hộp, chính sách chọn trùng sản phẩm, nội dung thiệp, giá phụ kiện và cách áp dụng thay đổi giá cho bản nháp. Các quy tắc này có thể được điều chỉnh theo chính sách kinh doanh và cấu hình dữ liệu.</p>

<h3>4.5. Yêu cầu phi chức năng và cách đo</h3>
<table><tr><th>Nhóm</th><th>Yêu cầu</th><th>Phương pháp xác minh</th></tr>
<tr><td>Performance</td><td>Luồng đọc và mua có thời gian đáp ứng phù hợp với tải thử đã xác định.</td><td>Đo median/P95/P99, throughput và lỗi trên cùng môi trường; xác lập ngưỡng từ dữ liệu thực nghiệm.</td></tr>
<tr><td>Scalability</td><td>Duy trì mức dịch vụ mục tiêu khi lượng tải tăng.</td><td>So sánh tải tăng dần; ghi cấu hình máy và tài nguyên.</td></tr>
<tr><td>Reliability / Availability</td><td>Giao dịch lỗi không tạo trạng thái đơn/kho không nhất quán; phụ thuộc ngoài có thông báo lỗi phù hợp.</td><td>Mở rộng kiểm thử rollback, SMTP/payment, health/logs và xác lập SLO khi triển khai thực tế.</td></tr>
<tr><td>Security</td><td>Chỉ chủ sở hữu truy cập dữ liệu cá nhân; admin endpoints được phân quyền; bí mật không được đưa vào báo cáo/commit.</td><td>Negative tests, review cấu hình và kiểm thử phân quyền.</td></tr>
<tr><td>Consistency</td><td>Giá/snapshot đơn và stock sau đặt/hủy không âm, không bán vượt mức.</td><td>Transaction tests và test đồng thời trên PostgreSQL thật.</td></tr>
<tr><td>Maintainability</td><td>Module, API, migration và test dễ thay đổi có kiểm soát.</td><td>Review ranh giới module, migration và coverage theo package.</td></tr></table>

<h3>4.6. Kịch bản tăng trưởng người dùng</h3>
<table><tr><th>Kịch bản giả định</th><th>Tải gợi ý</th><th>Trạng thái</th></tr>
<tr><td>Cơ bản</td><td>100 VUs</td><td>Build batch: 44,56 request/s, p95 56,96 ms; baseline: 43,79 request/s, p95 123,83 ms; 0% lỗi.</td></tr>
<tr><td>Tăng trưởng</td><td>300 VUs</td><td>Build batch: 135,57 request/s, p95 43,20 ms; baseline: 108,77 request/s, p95 969,82 ms; 0% lỗi.</td></tr>
<tr><td>Tải cao</td><td>500 VUs</td><td>Build batch: 221,64 request/s, p95 172,58 ms; baseline: 118,14 request/s, p95 2,57 giây; 0% lỗi.</td></tr></table>
<p>VU là số luồng mô phỏng có thể đang hoạt động đồng thời trong bài test; số request đang xử lý tại một khoảnh khắc còn phụ thuộc thời gian think/wait. Cần tránh nhầm VUs với số tài khoản hoặc tổng lượt truy cập.</p>

<h3>4.7. Cơ hội tối ưu và chỉ số theo dõi</h3>
<table><tr><th>Thành phần</th><th>Nền tảng hiện có và hướng phát triển</th><th>Chỉ số theo dõi</th></tr>
<tr><td>Backend/API</td><td>Đã gom truy vấn biến thể và review theo trang sản phẩm, đồng thời bật Hibernate lazy batch fetching. Có thể tiếp tục theo dõi truy vấn trên dataset lớn hơn.</td><td>p95/p99 theo endpoint, CPU, thread/heap, request rate.</td></tr>
<tr><td>PostgreSQL</td><td>Truy vấn trang sản phẩm mặc định trên 100 dòng có execution 0,069 ms và 13 shared buffer hits. Dataset lớn hơn sẽ giúp đánh giá thêm kế hoạch truy vấn và index phù hợp.</td><td>Query latency, buffer/cache, locks, active connections, slow query.</td></tr>
<tr><td>Stock transaction</td><td>Đơn hàng được xử lý trong transaction; kiểm thử cạnh tranh trên PostgreSQL sẽ giúp lựa chọn chính xác giữa cập nhật nguyên tử và locking.</td><td>Số đơn chấp nhận so với stock ban đầu, lỗi, deadlock, thời gian lock.</td></tr>
<tr><td>Email/Payment</td><td>Email xác nhận được phát sau commit; outbox/worker và tích hợp cổng thanh toán là các bước phát triển để tăng khả năng quan sát và phục hồi.</td><td>Thời gian gửi, lỗi SMTP, timeout và độ trễ request admin.</td></tr>
<tr><td>Ảnh</td><td>Cloudinary đảm nhiệm lưu trữ ảnh; có thể đánh giá thêm CDN và cách tải ảnh khi tích hợp frontend.</td><td>Thời gian tải ảnh/CDN.</td></tr>
<tr><td>Cache/scale out</td><td>Redis và load balancer là phương án mở rộng cho dữ liệu đọc nhiều và tăng lượng truy cập.</td><td>Cache hit/miss, DB QPS, throughput mỗi instance, error rate.</td></tr></table>

<h1>PHẦN IV. THIẾT KẾ HỆ THỐNG</h1>
<h2>CHƯƠNG 5. THIẾT KẾ KIẾN TRÚC VÀ CƠ SỞ DỮ LIỆU</h2>
<h3>5.1. Lựa chọn kiến trúc</h3>
<p>Đề xuất phù hợp với hiện trạng là modular monolith kết hợp layered architecture. Một ứng dụng Spring Boot triển khai gọn hơn hệ microservices cho một cửa hàng, giữ giao dịch đồng bộ và giảm chi phí vận hành; các package `auth`, `product`, `cart`, `giftbox`, `order`, `payment`, `review`, `user`, `admin` cung cấp ranh giới miền để bảo trì. Khi có số liệu chứng minh một miền cần scale độc lập, có thể tách sau khi xác định quyền sở hữu dữ liệu và giao thức tích hợp.</p>
<h3>5.2. Sơ đồ kiến trúc hiện tại và đích</h3>
<p><b>Hiện tại theo mã nguồn và cấu hình:</b></p>
<div class="diagram">Trình duyệt / API client (frontend tích hợp riêng)
                 │ HTTPS/REST, JWT
                 ▼
┌──────────────────────────────────────────────┐
│ Spring Boot REST API - một ứng dụng          │
│ Security → Controller → Service → Repository │
│ Modules: auth, catalog, cart, giftbox, order, │
│ payment, review, user, admin                 │
└───────────┬───────────────┬──────────────────┘
            │ JDBC/Flyway   ├── Cloudinary (tham chiếu ảnh)
            ▼               └── SMTP (email đơn)
       PostgreSQL                 ZaloPay: hướng tích hợp online</div>
<p><b>Lộ trình kiến trúc mở rộng:</b></p>
<div class="diagram">Client → Load Balancer → N backend instances stateless
                              │                 │
                              ├── PostgreSQL (nguồn dữ liệu giao dịch)
                              ├── Redis (cache dữ liệu đọc phù hợp)
                              └── Queue/worker (email, tác vụ nền)
CDN cho ảnh tĩnh; metrics/logs/alerts cho từng thành phần</div>
<p>Sơ đồ hiện trạng cho thấy cấu trúc đang vận hành; sơ đồ mở rộng thể hiện các bước có thể bổ sung theo nhu cầu. JWT stateless tạo nền tảng thuận lợi cho nhiều backend instance, đi cùng cấu hình secret đồng nhất, database/pool phù hợp, health check và quan sát tập trung.</p>

<h3>5.3. Thiết kế dữ liệu và ERD khái niệm</h3>
<p>Schema theo migrations đến V28 có 31 bảng, khóa chính UUID và naming snake_case. Các nhóm chính và quan hệ nghiệp vụ:</p>
<table><tr><th>Nhóm</th><th>Thực thể / quan hệ quan trọng</th></tr>
<tr><td>Người dùng</td><td>`user` ↔ `role` qua `user_role`; `user` có nhiều `address`, `cart`, `order`, review và hộp quà cấu hình. Email tùy chọn; phone unique khi có.</td></tr>
<tr><td>Catalog</td><td>`category` và `product`; một `product` có nhiều `product_variant`; option/value ánh xạ vào variant; ảnh và chính sách gắn sản phẩm/biến thể.</td></tr>
<tr><td>Bundle/hộp sẵn</td><td>Variant hộp/bộ quà liên kết component và nhóm lựa chọn; chính sách biến thể chứa thông tin vận chuyển/đổi trả.</td></tr>
<tr><td>Custom gift box</td><td>`gift_box_config` thuộc user; một cấu hình có nhiều `gift_box_config_item`; `purchased_at` tách draft hoạt động và cấu hình đã được order tham chiếu.</td></tr>
<tr><td>Cart</td><td>`cart` có nhiều `cart_item`; item tham chiếu variant và lựa chọn option theo mô hình hiện hành.</td></tr>
<tr><td>Order/payment</td><td>`order` thuộc user và address; có `order_item`, các `order_item_component` snapshot và payment; đơn lưu số tiền và trạng thái tại thời điểm mua.</td></tr>
<tr><td>Analytics/review</td><td>`product_view_event` chống trùng theo product/visitor/day; review gắn user/product và order item theo các ràng buộc.</td></tr></table>
<p>Đây là sơ đồ quan hệ khái niệm rút gọn; migrations tại `src/main/resources/db/migration/` là nguồn đối chiếu chính xác khi xây dựng ERD vật lý hoặc triển khai schema.</p>

<h3>5.4. Thiết kế API</h3>
<table><tr><th>Miền</th><th>Endpoint minh họa</th><th>Quy tắc</th></tr>
<tr><td>Auth</td><td>`POST /api/auth/register`, `POST /api/auth/login`</td><td>JWT; refresh token qua HttpOnly cookie.</td></tr>
<tr><td>Catalog</td><td>`GET /api/products`, `GET /api/categories`</td><td>Tìm kiếm/lọc/phân trang theo API; dữ liệu public.</td></tr>
<tr><td>Hộp quà</td><td>`POST /api/gift-boxes`, `PUT /api/gift-boxes/{id}`, `POST /api/gift-boxes/{id}/purchase`</td><td>Xác thực user, kiểm tra cấu hình và ownership; mua tạo order.</td></tr>
<tr><td>Đơn hàng</td><td>`POST /api/orders`, `GET /api/orders/...`</td><td>Tạo đơn từ cart; trả response trong envelope; có filter/cursor.</td></tr>
<tr><td>Quản trị</td><td>`/api/admin/**`</td><td>Role ADMIN; chuyển trạng thái đơn theo transition hợp lệ.</td></tr>
<tr><td>Địa chỉ</td><td>`GET /api/locations/provinces` và communes</td><td>Địa chỉ tỉnh/xã được kiểm tra phía server; phí giao do server tính.</td></tr></table>
<p>Request DTO dùng validation; response API bọc theo ApiResponse; lỗi có HTTP status, message, path và field errors khi phù hợp. Swagger UI/OpenAPI mô tả API hiện hành.</p>

<h3>5.5. Cơ chế tối ưu cơ sở dữ liệu</h3>
<p>Migration hiện có index cho các khóa tra cứu thường dùng, gồm quan hệ item, variant/product, trigram tìm kiếm và partial index cho draft. Phân tích `EXPLAIN (ANALYZE, BUFFERS)` trên query mặc định `searchProductsCursor`, `LIMIT 21` với 100 sản phẩm ghi nhận Seq Scan 0,003–0,017 ms, top-N heapsort, 13 shared buffer hits, execution 0,069 ms và planning 0,164 ms. Với quy mô dữ liệu thử này, kế hoạch hiện tại đáp ứng nhanh; bước tiếp theo là tăng dataset để đánh giá index và chi phí ghi. Một cải tiến đã áp dụng trong `ProductService` là gộp tải variants/review theo trang, giảm các truy vấn lặp thành một truy vấn batch cho mỗi loại dữ liệu; Hibernate `default_batch_fetch_size=32` hỗ trợ thêm các quan hệ lazy trong mapper.</p>

<h3>5.6. Thiết kế cache (định hướng)</h3>
<p>Redis có thể được thử nghiệm theo cache-aside cho danh mục và sản phẩm ít thay đổi, với key thể hiện bộ lọc/locale/version và TTL phù hợp. Khi admin cập nhật dữ liệu, làm mới hoặc invalidation cache liên quan; giá và tồn kho trong giao dịch tiếp tục được xác nhận từ database. So sánh cache hit ratio, latency, DB QPS và tính nhất quán sau cập nhật sẽ giúp quyết định phạm vi cache có lợi nhất.</p>

<h3>5.7. Xử lý truy cập đồng thời và tồn kho</h3>
<p>Luồng tạo order đã đặt trong transaction, kiểm tra stock, tạo snapshot đơn rồi cập nhật số lượng biến thể; khi hủy đơn trước xác nhận, stock được cộng lại. Đây là nền tảng nghiệp vụ quan trọng. Bước nghiên cứu tiếp theo là đo hành vi khi nhiều khách cùng đặt sản phẩm có tồn kho thấp, sau đó lựa chọn cơ chế cập nhật nguyên tử hoặc locking phù hợp với kết quả kiểm thử.</p>
<p>Một hướng kiểm soát có thể đánh giá là cập nhật nguyên tử `UPDATE product_variant SET stock_quantity = stock_quantity - :qty WHERE id = :id AND stock_quantity >= :qty`, xác nhận số dòng được cập nhật và thực hiện cùng transaction tạo order. Với đơn có nhiều SKU, toàn bộ transaction nên rollback khi một cập nhật không thành công; bài test đồng thời sẽ xác nhận stock cuối và số đơn được chấp nhận.</p>

<h3>5.8. Xử lý bất đồng bộ</h3>
<p>Sự kiện xác nhận đơn được xử lý sau commit; nội dung email khách và admin được cá nhân hóa theo người nhận, và bản khách được bỏ qua khi tài khoản chưa có email. Khi lượng thông báo tăng hoặc cần retry bền vững, có thể mở rộng bằng outbox/worker, idempotency theo event/order, retry/backoff và trạng thái gửi có thể quan sát.</p>

<h3>5.9. Khả năng mở rộng</h3>
<ol><li>Tiếp tục đánh giá batch loading variants/reviews trên dataset lớn để xác nhận hiệu quả truy vấn.</li><li>Mở rộng quan sát với metrics theo endpoint, JVM, connection pool và PostgreSQL.</li><li>Thử Redis trên dữ liệu đọc nhiều, đo lợi ích và hoàn thiện chính sách invalidation.</li><li>Triển khai nhiều backend stateless sau load balancer khi có nhu cầu, kèm cấu hình dùng chung và ngân sách kết nối phù hợp.</li><li>Đưa email/báo cáo sang queue khi cần cải thiện khả năng xử lý nền và retry.</li><li>Cân nhắc CDN ảnh, read replica hoặc autoscaling theo kết quả benchmark và yêu cầu nhất quán dữ liệu.</li></ol>

<h1>PHẦN V. XÂY DỰNG VÀ TRIỂN KHAI</h1>
<h2>CHƯƠNG 6. HIỆN THỰC HỆ THỐNG</h2>
<h3>6.1. Tổ chức backend</h3>
<p>Mỗi module thường có controller, DTO, service, repository và entity. Controller tiếp nhận REST, DTO xác thực dữ liệu, service phối hợp nghiệp vụ và transaction, repository truy cập dữ liệu. `common` giữ response/enums/utilities; `config` chứa security, OpenAPI, JPA và MVC. Cấu trúc này giúp giới hạn thay đổi theo miền, đồng thời vẫn dùng một deployment.</p>

<h3>6.2. Các luồng nghiệp vụ đã hiện thực</h3>
<ul>
<li><b>Đăng nhập:</b> xác thực thông tin, phát access token và refresh cookie; request bảo vệ qua JWT filter, sau đó controller → service → repository.</li>
<li><b>Đặt hàng từ cart:</b> kiểm tra cart, quyền sở hữu địa chỉ, trạng thái variant, tồn kho, tính phí giao và advance policy; lưu order/order items với snapshot; trừ stock và xóa cart trong transaction.</li>
<li><b>Mua hộp quà:</b> cấu hình nháp tồn tại trong database; validator kiểm tra lựa chọn; purchase tạo order item/component snapshot và đánh dấu cấu hình đã mua.</li>
<li><b>Ảnh:</b> client tải ảnh lên Cloudinary và gửi metadata URL/public ID; backend lưu tham chiếu thay vì nhận file ảnh trong luồng review.</li>
<li><b>Email:</b> khi admin chuyển order hợp lệ sang CONFIRMED, event được xử lý sau commit; hai mẫu riêng cho khách/admin, log lỗi để chẩn đoán.</li>
<li><b>Analytics:</b> lượt xem theo visitor và ngày được insert idempotent nhờ `ON CONFLICT DO NOTHING`; báo cáo admin kết hợp payment/order snapshot và dữ liệu view.</li>
</ul>

<h3>6.3. Triển khai và cấu hình</h3>
<p>Tài liệu phát triển yêu cầu JDK 21, PostgreSQL 15+ và Gradle wrapper. `docker compose up -d postgres` khởi chạy database phát triển; ứng dụng chạy bằng `./gradlew bootRun` ở cổng 8080, Swagger tại `/swagger-ui.html`, OpenAPI tại `/api-docs`. Flyway tự áp dụng migration lúc startup. Khi chuyển sang môi trường thực tế, credential nên được cấp qua environment/secrets manager và quy trình vận hành có thể mở rộng thêm HTTPS/reverse proxy, secret rotation, backup/restore, log/metrics tập trung, health checks, giới hạn tài nguyên và migration rollout an toàn.</p>

<h1>PHẦN VI. KIỂM THỬ VÀ ĐÁNH GIÁ KHẢ NĂNG MỞ RỘNG</h1>
<h2>CHƯƠNG 7. KIỂM THỬ HỆ THỐNG VÀ ĐÁNH GIÁ HIỆU NĂNG</h2>
<h3>7.1. Kiểm thử chức năng</h3>
<p>Test được tổ chức theo feature: auth, cart, giftbox, order và filters, product search/views, reviews, admin workflow, migration, email và danh mục địa chỉ. Kịch bản nghiệp vụ cần bao gồm dữ liệu hợp lệ, validation sai, quyền sở hữu, tồn kho thiếu, hủy đơn, cấu hình hộp sai, người dùng không có email, SMTP lỗi, và ranh giới trạng thái payment/order.</p>

<h3>7.2. Kiểm thử API</h3>
<p>Swagger/OpenAPI và API_DOCUMENTATION.md mô tả endpoint, payload, response envelope và authentication. Kiểm tra API tập trung vào status code, schema, validation, authentication/authorization và bảo vệ dữ liệu người dùng. Khi tích hợp ZaloPay thực tế, cần bổ sung xác minh chữ ký và kiểm thử callback theo tài liệu của cổng thanh toán.</p>

<h3>7.3. Kết quả kiểm thử và coverage</h3>
<table><tr><th>Chỉ số</th><th>Kết quả lần chạy gần nhất ngày 08/12/2026</th><th>Diễn giải</th></tr>
<tr><td>Automated tests</td><td>241 tests; 0 failures; 0 errors; 1 skipped/disabled</td><td>Lần chạy đầy đủ có thêm regression test xác nhận batch loading danh sách sản phẩm.</td></tr>
<tr><td>JaCoCo line coverage</td><td>81,05% (3284/4052 lines)</td><td>Vượt mục tiêu 80%; cung cấp baseline đo lường độ bao phủ mã nguồn.</td></tr>
<tr><td>JaCoCo branch coverage</td><td>66,13% (1058/1600 branches)</td><td>Vượt mốc 65%; đây là baseline định lượng để tiếp tục mở rộng kiểm thử theo nhánh nghiệp vụ.</td></tr>
<tr><td>Application context</td><td>`GiftlyApplicationTests.contextLoads()`</td><td>Tạm thời được tắt trong suite H2 do migration sử dụng đặc thù PostgreSQL; hướng kiểm chứng là startup test PostgreSQL-backed.</td></tr>
<tr><td>k6 catalog read-only</td><td>Sau tối ưu: 100 VU 44,56 req/s, p95 56,96 ms; 300 VU 135,57 req/s, p95 43,20 ms; 500 VU 221,64 req/s, p95 172,58 ms; 0% lỗi.</td><td>Kết quả một lần chạy cục bộ/mức, khoảng 60 giây; workload đọc sản phẩm/danh mục, là baseline cho thử nghiệm giao dịch tiếp theo.</td></tr></table>
<p>Test suite hiện bao phủ các luồng auth, cart, giftbox, order, product, review, admin, email và địa chỉ. Line coverage vượt 80%; các bước tiếp theo tập trung vào kiểm thử HTTP-level, startup PostgreSQL, concurrency và tích hợp ngoài để làm phong phú thêm độ bao phủ. Hầu hết test hiện chạy với H2 in-memory; báo cáo coverage có thể được cập nhật bằng `./gradlew test` khi chuẩn bị phiên bản nộp cuối.</p>

<h3>7.4. Kịch bản kiểm thử tải</h3>
<ol><li>Kịch bản k6 mô phỏng đọc danh sách sản phẩm `pageSize=20` và danh mục, có think time hai giây; dữ liệu không bị thay đổi trong quá trình chạy.</li><li>Mỗi lần chạy ramp 15 giây, giữ 30 giây, ramp xuống 15 giây; sử dụng k6 v2.4.0, Spring Boot local và PostgreSQL 16 container trên macOS 10 CPU/24 GiB RAM.</li><li>Build tối ưu được đo ở 100/300/500 VU; đồng thời lấy 16 mẫu JVM, host, PostgreSQL, RAM và `pg_stat_activity` cách nhau khoảng bốn giây. Ở 500 VU, p95 đạt 172,58 ms; mẫu JVM CPU cao nhất 153%, PostgreSQL 118,89%.</li><li>Thử nghiệm cung cấp cái nhìn đồng thời về latency, throughput và tài nguyên; các lần đo kế tiếp có thể tách riêng từng endpoint, chạy nhiều lượt và mở rộng sang luồng giao dịch.</li><li>Lộ trình kiểm thử tiếp theo gồm mua hàng/hộp quà, cạnh tranh tồn kho, cache, nhiều backend instance, spike và endurance.</li></ol>
<p>Các lần thử được thực hiện trên dữ liệu và môi trường phát triển, phù hợp để quan sát xu hướng ban đầu. Benchmark lặp trong môi trường cô lập và dùng workload gần thực tế sẽ giúp xác lập mục tiêu hiệu năng chắc chắn hơn.</p>

<h3>7.5. Thiết kế thực nghiệm tối ưu trước/sau</h3>
<table><tr><th>Thực nghiệm</th><th>Biến kiểm soát và cách làm</th><th>Chỉ số / kết quả hiện tại</th></tr>
<tr><td>Index/query</td><td>Chọn query catalog/order đại diện; dùng snapshot DB; thêm index dựa trên plan và latency.</td><td>`EXPLAIN (ANALYZE, BUFFERS)` query mặc định, 100 rows, LIMIT 21: Seq Scan + top-N sort, 13 buffer hits, execution 0,069 ms. Kết quả là baseline tham chiếu; batch-loading variants/reviews đã được áp dụng.</td></tr>
<tr><td>Batch loading</td><td>Gom biến thể và summary review theo toàn trang; đo cùng script và dataset trước/sau.</td><td>Ở 100/300/500 VU, p95 build mới lần lượt 56,96/43,20/172,58 ms; baseline là 123,83/969,82/2.570 ms. Kết quả tạo cơ sở để benchmark lặp trong môi trường cô lập.</td></tr>
<tr><td>Redis cache</td><td>Cùng request mix/data; đối chứng DB-only với cache-aside; kiểm tra invalidation sau admin update.</td><td>Thí nghiệm đề xuất cho giai đoạn tối ưu tiếp theo; ghi nhận cache hit ratio, latency và DB QPS.</td></tr>
<tr><td>Đồng thời stock</td><td>Stock ban đầu K; nhiều giao dịch cùng đặt; so sánh số đơn chấp nhận, stock cuối và lỗi.</td><td>Thí nghiệm PostgreSQL-backed tiếp theo để xác nhận tính nhất quán và lựa chọn atomic update/locking.</td></tr>
<tr><td>Scale backend</td><td>So một và nhiều instance qua load balancer; giới hạn tổng connection DB như nhau.</td><td>Hướng mở rộng để đánh giá khả năng phân phối tải khi nhu cầu tăng.</td></tr></table>

<h3>7.6. Kết quả baseline và build tối ưu</h3>
<table><tr><th>Build</th><th>VU</th><th>Req/s</th><th>Trung bình</th><th>p95</th><th>p99</th><th>Lỗi</th></tr>
<tr><td>Baseline</td><td>50</td><td>22,06</td><td>66,87 ms</td><td>111,24 ms</td><td>Chưa ghi</td><td>0%</td></tr>
<tr><td>Baseline</td><td>100</td><td>43,79</td><td>54,68 ms</td><td>123,83 ms</td><td>Chưa ghi</td><td>0%</td></tr>
<tr><td>Baseline</td><td>300</td><td>108,77</td><td>440,26 ms</td><td>969,82 ms</td><td>Chưa ghi</td><td>0%</td></tr>
<tr><td>Baseline</td><td>500</td><td>118,14</td><td>1.590 ms</td><td>2.570 ms</td><td>2.610 ms</td><td>0%</td></tr>
<tr><td>Batch</td><td>100</td><td>44,56</td><td>25,61 ms</td><td>56,96 ms</td><td>88,23 ms</td><td>0%</td></tr>
<tr><td>Batch</td><td>300</td><td>135,57</td><td>17,92 ms</td><td>43,20 ms</td><td>69,80 ms</td><td>0%</td></tr>
<tr><td>Batch</td><td>500</td><td>221,64</td><td>41,19 ms</td><td>172,58 ms</td><td>300,60 ms</td><td>0%</td></tr></table>
<p>Ở 500 VU, baseline ghi nhận 7.244 requests, 118,14 req/s, average 1,59 s và p95 2,57 s; build batch ghi nhận 13.662 requests, 221,64 req/s, average 41,19 ms và p95 172,58 ms. Đây là kết quả quan sát trong một lần chạy trên máy local, với cùng script và hai app cùng chia sẻ host/database; benchmark cô lập, lặp lại sẽ giúp đánh giá mức cải thiện ổn định hơn.</p>

<h4>Tài nguyên quan sát được trên build batch</h4>
<table><tr><th>VU</th><th>JVM CPU / RSS</th><th>PostgreSQL CPU / RAM</th><th>Active / total connections</th><th>CPU idle máy thấp nhất</th></tr>
<tr><td>100</td><td>30,7% / 470 MiB</td><td>24,9% / 90 MiB</td><td>2 / 21</td><td>29,8%</td></tr>
<tr><td>300</td><td>73,5% / 469 MiB</td><td>59,4% / 91 MiB</td><td>2 / 21</td><td>34,5%</td></tr>
<tr><td>500</td><td>153,0% / 467 MiB</td><td>118,9% / 90 MiB</td><td>2 / 21</td><td>13,9%</td></tr></table>
<p>Giá trị CPU/RAM là mức cao nhất trong 16 mẫu cách nhau khoảng bốn giây; CPU process có thể vượt 100% khi dùng nhiều core. Tổng kết nối DB gồm cả hai tiến trình app local, giới hạn PostgreSQL là 100; cao nhất ghi nhận 2 active trên 21 tổng. Ở 500 VU, CPU là chỉ số đáng theo dõi tiếp; tách tài nguyên và lặp benchmark sẽ giúp xác định rõ cơ hội tối ưu tiếp theo.</p>

<h3>7.7. Đánh giá kết quả và bước kiểm chứng tiếp theo</h3>
<p>Trong lần đo build batch, p95 đạt 56,96/43,20/172,58 ms tại 100/300/500 VU, không có HTTP failure; baseline tại 300/500 VU lần lượt là 969,82 ms/2,57 s. Throughput ở 500 VU đạt 221,64 req/s so với baseline 118,14 req/s. Kết quả ghi nhận tín hiệu tích cực sau khi gom truy vấn theo lô, đồng thời cho thấy CPU là tài nguyên cần theo dõi khi tải cao. Vì phép đo hiện tại dùng workload đọc, chạy một lần/mức và chia sẻ host/DB giữa hai app, bước tiếp theo là cô lập k6/server/DB, lặp nhiều lần, bổ sung telemetry endpoint/pool và thử luồng giao dịch để đánh giá toàn diện hơn.</p>

<h1>PHẦN VII. KẾT LUẬN</h1>
<h2>CHƯƠNG 8. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN</h2>
<h3>8.1. Kết quả đạt được</h3>
<p>Giftly đã xây dựng nền tảng backend thương mại điện tử theo module trên Spring Boot và PostgreSQL/Flyway, với JWT, cart/order, hộp quà tùy chỉnh, payment state, review và email. Batch loading variants/review cùng Hibernate batch fetch là bước tối ưu catalog đã được kiểm chứng bằng regression test và k6. Bộ test đạt 241 test, 81,05% line và 66,13% branch coverage. Ở 100/300/500 VU, p95 lần lượt là 56,96/43,20/172,58 ms; mức 500 VU đạt 221,64 req/s và 0% lỗi. Những kết quả này tạo nền tảng tốt để tiếp tục kiểm thử giao dịch, quan sát tài nguyên và mở rộng kiến trúc theo nhu cầu.</p>

<h3>8.2. Phạm vi hiện tại và cơ hội hoàn thiện</h3>
<p>Đề tài hiện tập trung vào backend và các luồng đọc catalog; các kết quả phản ánh đúng phạm vi triển khai và môi trường thử nghiệm hiện có. Những bước phát triển tiếp theo có thể ưu tiên: tích hợp frontend và ZaloPay thực tế; kiểm thử PostgreSQL cho startup và cạnh tranh tồn kho; lặp benchmark với telemetry liên tục và workload mua hàng; sau đó đánh giá Redis, queue và nhiều backend instance. Đây là lộ trình mở rộng tự nhiên để tăng độ tin cậy và khả năng phục vụ khi quy mô sử dụng tăng.</p>

<h3>8.3. Hướng phát triển theo ưu tiên</h3>
<ol><li><b>Giao dịch tin cậy:</b> bổ sung PostgreSQL-backed test và kiểm thử cạnh tranh stock; lựa chọn atomic update/locking, retry và idempotency dựa trên kết quả.</li><li><b>Đo lường rõ ràng:</b> lặp benchmark 100/300/500 VU trong môi trường tách k6/app/DB; thu CPU/JVM/pool/DB metrics liên tục, p95 theo endpoint và luồng mua hàng.</li><li><b>Tối ưu có căn cứ:</b> tăng kích thước dataset để đánh giá query/index, sau đó thử Redis trên endpoint đọc nhiều và hoàn thiện invalidation.</li><li><b>Xử lý nền:</b> cân nhắc transactional outbox/queue và worker cho email khi cần thêm khả năng retry, quan sát và tách tải.</li><li><b>Mở rộng triển khai:</b> bổ sung load balancer, nhiều instance stateless, connection budgeting, backup/restore và CDN; cân nhắc tách microservice khi có nhu cầu scale độc lập.</li></ol>

<h1>PHẦN VIII. DANH MỤC SƠ ĐỒ VÀ HÌNH ẢNH</h1>
<p>Bản thảo đã có sơ đồ kiến trúc hiện tại và kiến trúc mục tiêu ở Chương 5, cùng mô tả ERD khái niệm và quy trình hộp quà. Các hình cần bổ sung trong phiên bản hoàn chỉnh:</p>
<table><tr><th>Hình</th><th>Nội dung dự kiến</th><th>Ghi chú</th></tr>
<tr><td>Hình 1</td><td>Use case Guest/Customer/Admin</td><td>Vẽ từ API và phân quyền đang có.</td></tr>
<tr><td>Hình 2–3</td><td>Activity mua hàng và cấu hình hộp quà</td><td>Thể hiện validation, stock, snapshot và nhánh lỗi.</td></tr>
<tr><td>Hình 4</td><td>Sequence tạo đơn/checkout</td><td>Phân biệt cart checkout với custom box direct purchase.</td></tr>
<tr><td>Hình 5</td><td>ERD schema hiện hành</td><td>Đối chiếu migration V28, không dùng sơ đồ lịch sử.</td></tr>
<tr><td>Hình 6–8</td><td>Module, deployment hiện tại, kiến trúc mở rộng</td><td>Dùng nét liền cho hiện trạng, nét đứt cho đề xuất.</td></tr>
<tr><td>Hình 9</td><td>Giao diện thực tế</td><td>Bổ sung từ ứng dụng frontend khi hoàn thiện bộ hồ sơ.</td></tr>
<tr><td>Hình 10–13</td><td>Response time, throughput, error rate, CPU/RAM</td><td>Đã có số liệu baseline/batch và resource samples; cần lặp nhiều lần trước khi kết luận.</td></tr></table>

<h1>PHẦN IX. ĐỊNH HƯỚNG TRIỂN KHAI THỰC TẾ</h1>
<table><tr><th>Mức ưu tiên</th><th>Thành phần</th><th>Quyết định cho Giftly</th></tr>
<tr><td>Bắt buộc</td><td>Backend modular monolith, PostgreSQL, migration, validation, kiểm soát quyền và luồng nghiệp vụ hộp quà/order.</td><td>Đã có nền tảng; bước tiếp theo là kiểm thử integration và xác minh stock concurrency.</td></tr>
<tr><td>Bắt buộc cho nghiên cứu</td><td>Load test, metric, bottleneck analysis và số liệu trước/sau.</td><td>Đã có baseline/batch 100–500 VU cùng CPU/RAM sampling; có thể tăng độ tin cậy bằng benchmark cô lập và workload giao dịch.</td></tr>
<tr><td>Nên có</td><td>Query tuning, cache-aside Redis, observability, background mail.</td><td>Chỉ triển khai nếu đo được lợi ích và có chính sách invalidation/retry.</td></tr>
<tr><td>Mở rộng</td><td>Load balancer/multiple instances, queue, read replica, CDN, autoscaling.</td><td>Kiến trúc đích; không bắt buộc cho giai đoạn một cửa hàng trước khi có benchmark.</td></tr></table>
<p>Lộ trình triển khai đề xuất là củng cố tính nhất quán giao dịch, mở rộng quan sát, xác lập baseline, tối ưu database, thử cache và mở rộng ngang. Mỗi thành phần mới được lựa chọn dựa trên giả thuyết, metric và lợi ích vận hành phù hợp với quy mô cửa hàng.</p>

<h1>PHẦN X. TRẢ LỜI CÂU HỎI NGHIÊN CỨU</h1>
<h2>Nhóm 1: Scalability</h2>
<ol><li><b>Khi lượng người dùng tăng gấp 10 lần, cần theo dõi gì trước?</b> Trong workload đọc catalog đã đo, CPU là chỉ số nổi bật: host idle thấp nhất 13,85%, PostgreSQL đạt mẫu CPU 118,89% tại 500 VU. Đo riêng checkout/stock sẽ cho biết đặc tính của workload giao dịch.</li><li><b>Phân biệt giới hạn CPU/RAM/DB/network thế nào?</b> Kết hợp p95, CPU/RAM process và container, pool wait, slow query/lock của database và network latency; telemetry liên tục sẽ giúp xác định nguyên nhân nhanh hơn.</li><li><b>Khi nào chọn vertical/horizontal?</b> Vertical phù hợp khi tăng tài nguyên cho máy hiện tại đáp ứng được tải với chi phí hợp lý; horizontal phù hợp khi ứng dụng stateless có thể chia tải và database được cân đối tương ứng.</li><li><b>Vì sao thiết kế stateless?</b> JWT giảm phụ thuộc session memory của một node và giúp request được phân phối linh hoạt; secret và dữ liệu persistent cần được chia sẻ nhất quán.</li><li><b>Nhiều backend có thể duy trì dữ liệu nhất quán không?</b> Có, khi database là nguồn dữ liệu chính, transaction/stock được bảo vệ tại database, cấu hình đồng nhất và các kịch bản cạnh tranh được kiểm thử.</li></ol>
<h2>Nhóm 2: Database</h2>
<ol><li>Batch loading variants/reviews đã giảm truy vấn lặp theo từng sản phẩm; query danh sách mặc định trên 100 dòng có execution 0,069 ms. Profiling thêm trên dữ liệu lớn sẽ hoàn thiện bức tranh hiệu năng.</li><li>Chọn index theo điều kiện join/filter/order thực tế; Giftly đã có index cho search, order, variant và view, có thể tiếp tục đánh giá bằng query plan trên dữ liệu đại diện.</li><li>Order history, admin analytics, catalog filtering và quan hệ item là các luồng nên theo dõi khi dữ liệu tăng.</li><li>Redis có thể giảm lượt đọc lặp vào database khi cache hit; giá và tồn kho chốt đơn tiếp tục xác nhận từ transaction/database.</li><li>Atomic conditional update hoặc row locking trong transaction là các lựa chọn để kiểm soát cạnh tranh; bài test nhiều request có thể xác nhận stock cuối và số lượng đơn được chấp nhận.</li></ol>
<h2>Nhóm 3: Backend Architecture</h2>
<ol><li>Modular monolith phù hợp phạm vi một cửa hàng, giảm chi phí vận hành phân tán và vẫn duy trì ranh giới code.</li><li>Các module dùng chung CPU/DB pool; đo từng endpoint và tách tác vụ nền khi cần giúp cân bằng tài nguyên toàn ứng dụng.</li><li>Gửi mail sau commit giúp thông báo gắn với giao dịch đã lưu; outbox/queue là hướng mở rộng để hỗ trợ retry và tách tải.</li><li>Spring MVC xử lý request theo thread/task model của cấu hình runtime; theo dõi thread pool, DB pool và blocking I/O giúp tối ưu khi tải tăng.</li><li>Email, notification, báo cáo và đồng bộ ngoài là các ứng viên background worker, cùng retry/idempotency/outbox khi phù hợp.</li></ol>
<h2>Nhóm 4: Custom Gift Box</h2>
<ol><li>Tính tổng giá từ tập variant hợp lệ trong một lần validate; cache danh mục tham chiếu có thể được cân nhắc nếu phù hợp, còn stock giao dịch luôn lấy từ nguồn dữ liệu chính.</li><li>API hỗ trợ request tạo/cập nhật cấu hình với tập lựa chọn; frontend có thể gom thay đổi thành request phù hợp với trải nghiệm người dùng.</li><li>Gửi cấu hình sau khi người dùng hoàn tất lựa chọn và dùng debounce ở giao diện giúp hạn chế các lần gọi validate dư thừa.</li><li>`gift_box_config` và items được lưu theo user; quyền sở hữu được kiểm tra tại backend để khách có thể tiếp tục quản lý bản nháp.</li><li>Order item/component snapshots lưu cấu hình và giá tại thời điểm mua, giúp lịch sử đơn hàng ổn định khi catalog được cập nhật.</li></ol>
<h2>Nhóm 5: Performance Testing</h2>
<ol><li>k6 mô phỏng VU với dữ liệu riêng, ramp-up và think time; Giftly đã có baseline đọc catalog đến 500 VU.</li><li>Kết hợp benchmark endpoint với flow mua hàng sẽ cung cấp bức tranh gần hơn với hành vi sử dụng thực tế; đây là bước mở rộng của kế hoạch thử nghiệm.</li><li>Sau tối ưu, p95 là 56,96/43,20/172,58 ms tại 100/300/500 VU, tỷ lệ request lỗi 0%; ở 500 VU đạt 221,64 req/s.</li><li>Resource sampling giúp nhận diện CPU là chỉ số nên ưu tiên quan sát khi tải cao; telemetry JVM/pool liên tục sẽ hỗ trợ xác định cơ hội tối ưu.</li><li>Kết quả hiện tại là baseline tích cực; lặp lại trên máy cô lập với cùng hardware/data/script và báo cáo độ phân tán sẽ tăng độ tin cậy.</li></ol>

<h1>PHẦN XI. TÀI LIỆU THAM KHẢO VÀ NGUỒN ĐỐI CHIẾU</h1>
<ol>
<li>Giftly, <i>README.md</i>, <i>docs/ARCHITECTURE.md</i>, <i>docs/API_DOCUMENTATION.md</i>, <i>docs/DB.md</i>, <i>docs/DEVELOPMENT.md</i>; repository khảo sát, mốc 08/12/2026.</li>
<li>Spring Boot Reference Documentation, https://docs.spring.io/spring-boot/reference/</li>
<li>Spring Security Reference, https://docs.spring.io/spring-security/reference/</li>
<li>PostgreSQL Documentation, https://www.postgresql.org/docs/</li>
<li>Redis Documentation, https://redis.io/docs/latest/</li>
<li>Docker Documentation, https://docs.docker.com/</li>
<li>Grafana k6 Documentation, https://grafana.com/docs/k6/latest/</li>
<li>Prometheus Documentation, https://prometheus.io/docs/</li>
<li>Microservices.io, patterns and architecture reference, https://microservices.io/</li>
<li>Martin Kleppmann, <i>Designing Data-Intensive Applications</i>, O’Reilly Media, 2017.</li>
</ol>
<p class="small">Nguồn trực tuyến cần được kiểm tra lại ngày truy cập và chuẩn hóa định dạng trích dẫn theo quy định của cơ sở đào tạo khi hoàn thiện báo cáo.</p>

<h1>KẾT LUẬN</h1>
<p>Báo cáo tổng kết nền tảng Giftly, chức năng hộp quà tùy chỉnh, các lựa chọn kiến trúc và kết quả tối ưu catalog đã đo được. Build batch ghi nhận latency và throughput tích cực ở 100–500 VU trong workload đọc; đây là điểm xuất phát để tiếp tục kiểm chứng bằng benchmark cô lập, giao dịch thực tế và concurrency test. Với lộ trình từng bước gồm quan sát, tối ưu database, cache và mở rộng ngang, Giftly có cơ sở rõ ràng để phát triển theo nhu cầu sử dụng.</p>
</body>
</html>'''


WORD_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
XML_NS = "http://www.w3.org/XML/1998/namespace"
ET.register_namespace("w", WORD_NS)
ET.register_namespace("r", REL_NS)


def w(tag: str) -> str:
    return f"{{{WORD_NS}}}{tag}"


def make_run(text: str, bold: bool = False, italic: bool = False) -> ET.Element:
    run = ET.Element(w("r"))
    if bold or italic:
        props = ET.SubElement(run, w("rPr"))
        if bold:
            ET.SubElement(props, w("b"))
        if italic:
            ET.SubElement(props, w("i"))
    for index, line in enumerate(text.split("\n")):
        if index:
            ET.SubElement(run, w("br"))
        if line:
            node = ET.SubElement(run, w("t"))
            if line[:1].isspace() or line[-1:].isspace():
                node.set(f"{{{XML_NS}}}space", "preserve")
            node.text = line
    return run


def make_paragraph(runs=None, style: str = "Normal", alignment: Optional[str] = None,
                   page_break_before: bool = False, page_break_after: bool = False,
                   indent: Optional[int] = None) -> ET.Element:
    paragraph = ET.Element(w("p"))
    props = ET.SubElement(paragraph, w("pPr"))
    if style != "Normal":
        ET.SubElement(props, w("pStyle"), {w("val"): style})
    if alignment:
        ET.SubElement(props, w("jc"), {w("val"): alignment})
    if page_break_before:
        ET.SubElement(props, w("pageBreakBefore"))
    if page_break_after:
        ET.SubElement(props, w("pageBreakAfter"))
    if indent is not None:
        ET.SubElement(props, w("ind"), {w("left"): str(indent)})
    for run in runs or []:
        paragraph.append(make_run(*run))
    return paragraph


class WordHtmlParser(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.blocks: list[ET.Element] = []
        self.paragraph: Optional[ET.Element] = None
        self.paragraph_style = "Normal"
        self.paragraph_align: Optional[str] = None
        self.paragraph_class = ""
        self.paragraph_runs: list[tuple[str, bool, bool]] = []
        self.bold_depth = 0
        self.italic_depth = 0
        self.in_head = False
        self.in_body = False
        self.in_cover = False
        self.in_table = False
        self.table_rows: list[list[dict]] = []
        self.table_row: Optional[list[dict]] = None
        self.table_cell: Optional[dict] = None
        self.list_stack: list[dict] = []
        self.list_item = False
        self.list_counter = 0

    def handle_starttag(self, tag: str, attrs) -> None:
        attributes = dict(attrs)
        css_class = attributes.get("class", "")
        if tag == "head":
            self.in_head = True
            return
        if tag == "body":
            self.in_body = True
            return
        if self.in_head or not self.in_body:
            return
        if tag == "section":
            self.in_cover = "cover" in css_class.split()
        elif tag in {"b", "strong"}:
            self.bold_depth += 1
        elif tag in {"i", "em"}:
            self.italic_depth += 1
        elif tag in {"h1", "h2", "h3", "p", "div"}:
            if self.in_table:
                return
            style = {"h1": "Heading1", "h2": "Heading2", "h3": "Heading3"}.get(tag, "Normal")
            if tag == "div" and "diagram" in css_class.split():
                style = "CodeBlock"
            elif tag == "div" and "callout" in css_class.split():
                style = "Callout"
            elif tag == "p" and "title" in css_class.split():
                style = "CoverTitle"
            elif tag == "p" and "english" in css_class.split():
                style = "CoverSubtitle"
            alignment = "center" if self.in_cover else None
            page_before = tag == "h1" and not ("first" in css_class.split())
            self.paragraph_style = style
            self.paragraph_align = alignment
            self.paragraph_class = css_class
            self.paragraph_runs = []
            self.paragraph = make_paragraph(
                style=style,
                alignment=alignment,
                page_break_before=page_before,
            )
            self.blocks.append(self.paragraph)
        elif tag in {"ul", "ol"}:
            self.list_stack.append({"kind": tag, "counter": 0})
        elif tag == "li":
            if self.list_stack and not self.in_table:
                current = self.list_stack[-1]
                current["counter"] += 1
                marker = "• " if current["kind"] == "ul" else f"{current['counter']}. "
                self.paragraph = make_paragraph(indent=360)
                self.paragraph.append(make_run(marker, bold=False))
                self.blocks.append(self.paragraph)
                self.paragraph_style = "Normal"
                self.list_item = True
        elif tag == "table":
            self.in_table = True
            self.table_rows = []
            self.blocks.append(ET.Element(w("tbl")))
        elif tag == "tr" and self.in_table:
            self.table_row = []
        elif tag in {"td", "th"} and self.table_row is not None:
            self.table_cell = {"runs": [], "header": tag == "th"}
        elif tag == "br":
            if self.table_cell is not None:
                self.table_cell["runs"].append(("\n", bool(self.bold_depth), bool(self.italic_depth)))
            elif self.paragraph is not None:
                self.paragraph.append(make_run("\n"))

    def handle_endtag(self, tag: str) -> None:
        if tag == "head":
            self.in_head = False
            return
        if tag == "body":
            self.in_body = False
            return
        if self.in_head or not self.in_body:
            return
        if tag == "section":
            if self.in_cover:
                self.blocks.append(make_paragraph(page_break_after=True))
            self.in_cover = False
        elif tag in {"b", "strong"}:
            self.bold_depth = max(0, self.bold_depth - 1)
        elif tag in {"i", "em"}:
            self.italic_depth = max(0, self.italic_depth - 1)
        elif tag in {"h1", "h2", "h3", "p", "div"}:
            if not self.in_table:
                self.paragraph = None
        elif tag == "li":
            self.paragraph = None
            self.list_item = False
        elif tag in {"ul", "ol"}:
            if self.list_stack:
                self.list_stack.pop()
        elif tag in {"td", "th"} and self.table_cell is not None:
            self.table_row.append(self.table_cell)
            self.table_cell = None
        elif tag == "tr" and self.table_row is not None:
            self.table_rows.append(self.table_row)
            self.table_row = None
        elif tag == "table" and self.in_table:
            self._finish_table()
            self.in_table = False

    def handle_data(self, data: str) -> None:
        if self.in_head or not self.in_body:
            return
        if self.table_cell is not None:
            if data:
                self.table_cell["runs"].append((data, bool(self.bold_depth), bool(self.italic_depth)))
        elif self.paragraph is not None and data:
            if self.paragraph_style == "CoverTitle":
                bold = True
            else:
                bold = bool(self.bold_depth)
            italic = bool(self.italic_depth) or self.paragraph_style == "CoverSubtitle"
            self.paragraph.append(make_run(data, bold=bold, italic=italic))

    def _finish_table(self) -> None:
        if not self.table_rows:
            return
        table = self.blocks[-1]
        properties = ET.SubElement(table, w("tblPr"))
        ET.SubElement(properties, w("tblW"), {w("w"): "9000", w("type"): "dxa"})
        ET.SubElement(properties, w("tblLayout"), {w("type"): "fixed"})
        borders = ET.SubElement(properties, w("tblBorders"))
        for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
            ET.SubElement(borders, w(edge), {w("val"): "single", w("sz"): "5", w("space"): "0", w("color"): "8293A5"})
        column_count = max(len(row) for row in self.table_rows)
        width = 9000 // max(1, column_count)
        grid = ET.SubElement(table, w("tblGrid"))
        for _ in range(column_count):
            ET.SubElement(grid, w("gridCol"), {w("w"): str(width)})
        for row in self.table_rows:
            word_row = ET.SubElement(table, w("tr"))
            for index in range(column_count):
                cell = row[index] if index < len(row) else {"runs": [], "header": False}
                word_cell = ET.SubElement(word_row, w("tc"))
                cell_props = ET.SubElement(word_cell, w("tcPr"))
                ET.SubElement(cell_props, w("tcW"), {w("w"): str(width), w("type"): "dxa"})
                ET.SubElement(cell_props, w("vAlign"), {w("val"): "top"})
                if cell["header"]:
                    ET.SubElement(cell_props, w("shd"), {w("fill"): "D9EAF7", w("val"): "clear"})
                paragraph = ET.SubElement(word_cell, w("p"))
                paragraph_props = ET.SubElement(paragraph, w("pPr"))
                ET.SubElement(paragraph_props, w("spacing"), {w("after"): "40"})
                for text, bold, italic in cell["runs"]:
                    paragraph.append(make_run(text, bold=bold or cell["header"], italic=italic))


def make_styles() -> bytes:
    styles = ET.Element(w("styles"))
    normal = ET.SubElement(styles, w("style"), {w("type"): "paragraph", w("default"): "1", w("styleId"): "Normal"})
    ET.SubElement(normal, w("name"), {w("val"): "Normal"})
    normal_props = ET.SubElement(normal, w("rPr"))
    ET.SubElement(normal_props, w("rFonts"), {w("ascii"): "Times New Roman", w("hAnsi"): "Times New Roman", w("eastAsia"): "Times New Roman"})
    ET.SubElement(normal_props, w("sz"), {w("val"): "24"})
    normal_paragraph = ET.SubElement(normal, w("pPr"))
    ET.SubElement(normal_paragraph, w("jc"), {w("val"): "both"})
    ET.SubElement(normal_paragraph, w("spacing"), {w("after"): "120", w("line"): "300", w("lineRule"): "auto"})
    for style_id, name, size, color in (
        ("Heading1", "heading 1", "36", "17365D"),
        ("Heading2", "heading 2", "28", "1F4E79"),
        ("Heading3", "heading 3", "24", "365F91"),
        ("CoverTitle", "Cover Title", "34", "17365D"),
        ("CoverSubtitle", "Cover Subtitle", "28", "333333"),
        ("CodeBlock", "Code Block", "18", "333333"),
        ("Callout", "Callout", "22", "333333"),
    ):
        style = ET.SubElement(styles, w("style"), {w("type"): "paragraph", w("styleId"): style_id})
        ET.SubElement(style, w("name"), {w("val"): name})
        if style_id.startswith("Heading"):
            ET.SubElement(style, w("basedOn"), {w("val"): "Normal"})
            ET.SubElement(style, w("next")).set(w("val"), "Normal")
            ET.SubElement(style, w("uiPriority"), {w("val"): str(int(style_id[-1]) + 1)})
            ET.SubElement(style, w("qFormat"))
        props = ET.SubElement(style, w("rPr"))
        ET.SubElement(props, w("rFonts"), {w("ascii"): "Times New Roman", w("hAnsi"): "Times New Roman", w("eastAsia"): "Times New Roman"})
        ET.SubElement(props, w("b"))
        ET.SubElement(props, w("sz"), {w("val"): size})
        ET.SubElement(props, w("color"), {w("val"): color})
        if style_id in {"Heading1", "Heading2", "Heading3"}:
            ppr = ET.SubElement(style, w("pPr"))
            ET.SubElement(ppr, w("keepNext"))
            ET.SubElement(ppr, w("spacing"), {w("before"): "260", w("after"): "120"})
        if style_id == "CodeBlock":
            ET.SubElement(props, w("rFonts"), {w("ascii"): "Courier New", w("hAnsi"): "Courier New"})
    return ET.tostring(styles, encoding="utf-8", xml_declaration=True)


def make_header_footer() -> tuple[bytes, bytes]:
    header = ET.Element(w("hdr"))
    paragraph = ET.SubElement(header, w("p"))
    ppr = ET.SubElement(paragraph, w("pPr"))
    ET.SubElement(ppr, w("jc"), {w("val"): "right"})
    run = ET.SubElement(paragraph, w("r"))
    props = ET.SubElement(run, w("rPr"))
    ET.SubElement(props, w("i"))
    ET.SubElement(props, w("sz"), {w("val"): "18"})
    text = ET.SubElement(run, w("t"))
    text.text = "BÁO CÁO ĐỒ ÁN CHUYÊN NGÀNH · GIFTLY"

    footer = ET.Element(w("ftr"))
    paragraph = ET.SubElement(footer, w("p"))
    ppr = ET.SubElement(paragraph, w("pPr"))
    ET.SubElement(ppr, w("jc"), {w("val"): "center"})
    run = ET.SubElement(paragraph, w("r"))
    ET.SubElement(run, w("t")).text = "Trang "
    field = ET.SubElement(paragraph, w("fldSimple"), {w("instr"): "PAGE"})
    field_run = ET.SubElement(field, w("r"))
    ET.SubElement(field_run, w("t")).text = "1"
    return (
        ET.tostring(header, encoding="utf-8", xml_declaration=True),
        ET.tostring(footer, encoding="utf-8", xml_declaration=True),
    )


def build_document() -> bytes:
    parser = WordHtmlParser()
    parser.feed(REPORT)
    document = ET.Element(w("document"))
    body = ET.SubElement(document, w("body"))
    for block in parser.blocks:
        body.append(block)
    section = ET.SubElement(body, w("sectPr"))
    ET.SubElement(section, w("headerReference"), {w("type"): "default", f"{{{REL_NS}}}id": "rId2"})
    ET.SubElement(section, w("footerReference"), {w("type"): "default", f"{{{REL_NS}}}id": "rId3"})
    ET.SubElement(section, w("pgSz"), {w("w"): "11906", w("h"): "16838"})
    ET.SubElement(section, w("pgMar"), {w("top"): "1247", w("right"): "1134", w("bottom"): "1134", w("left"): "1701", w("header"): "567", w("footer"): "567", w("gutter"): "0"})
    return ET.tostring(document, encoding="utf-8", xml_declaration=True)


def main() -> None:
    DOCX_PATH.parent.mkdir(parents=True, exist_ok=True)
    content_types = b'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>
<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>
<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
</Types>'''
    package_rels = b'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>'''
    document_rels = b'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>
</Relationships>'''
    core = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
<dc:title>Báo cáo đồ án chuyên ngành - Giftly</dc:title><dc:subject>Hệ thống thương mại điện tử quà tặng và hộp quà tùy chỉnh</dc:subject><dc:language>vi-VN</dc:language>
</cp:coreProperties>'''.encode("utf-8")
    app = b'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes"><Application>Giftly report generator</Application></Properties>'''
    header, footer = make_header_footer()
    with ZipFile(DOCX_PATH, "w", ZIP_DEFLATED) as archive:
        archive.writestr("[Content_Types].xml", content_types)
        archive.writestr("_rels/.rels", package_rels)
        archive.writestr("word/_rels/document.xml.rels", document_rels)
        archive.writestr("word/document.xml", build_document())
        archive.writestr("word/styles.xml", make_styles())
        archive.writestr("word/header1.xml", header)
        archive.writestr("word/footer1.xml", footer)
        archive.writestr("docProps/core.xml", core)
        archive.writestr("docProps/app.xml", app)
    print(f"Created {DOCX_PATH}")


if __name__ == "__main__":
    main()