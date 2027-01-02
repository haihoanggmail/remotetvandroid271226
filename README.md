# HCH Remote (Android) — v2.4.7

Ứng dụng điều khiển Smart TV & TV Box **chạy trực tiếp trên điện thoại Android** (viết lại từ bản Python/Web `haihoanggmail/remotetvcode`), **không cần máy tính hay server trung gian**. Mọi giao tiếp đều giới hạn trong mạng Wi-Fi / LAN riêng (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`).

## Tính năng chính
- **Android TV Remote v2 (TLS 6466 / 6467)**: Ghép nối bằng mã PIN 6 ký tự (tự sinh chứng chỉ X.509 ngay trên điện thoại), gửi phím điều khiển, nhập văn bản, mở link/app, theo dõi trạng thái bật/tắt và âm lượng.
- **TCL Legacy (TCP 4123)**: Gửi phím XML `TR_KEY_*`, phòng thí nghiệm kiểm thử 83 phím và chẩn đoán 22 cổng + UPnP + DIAL, xuất báo cáo TXT/JSON.
- **Google Cast (TLS 8009)**: Máy chủ HTTP/1.1 hỗ trợ Range request tích hợp sẵn trên điện thoại để chiếu ảnh, video, nhạc nội bộ (hàng đợi, trình chiếu lặp lại) hoặc Cast trực tiếp URL/HLS.
- **Quét mạng LAN đa kênh**: Kết hợp `NsdManager` (mDNS), SSDP multicast/unicast, quét TCP 16 cổng, nhận dạng hãng/model/OS, hỗ trợ thêm dải CIDR bổ sung và xuất báo cáo CSV/JSON.
- **Tự động hóa cục bộ (SQLite)**: Lịch hẹn theo ngày/thứ với chuỗi thao tác nhiều bước, kênh yêu thích, kịch bản 1 chạm, hẹn giờ tắt TV và khóa trẻ em PIN (PBKDF2-HMAC-SHA256).
- **Giao diện thích ứng Material 3**: Remote kiểu FPT/Android TV và TCL Legacy (vỏ Đen / Xám), D-Pad hoặc touchpad trượt, bàn phím số, điều khiển giọng nói (`SpeechRecognizer`), song ngữ Việt/Anh, 5 chế độ giao diện (Ban ngày / Ban đêm / Bình minh / Hoàng hôn / Tự động).

## Ghi chú
- Samsung Tizen, LG webOS, Roku và Sony Bravia hiện ở trạng thái *Dự kiến* (chưa có driver), giữ nguyên như bản gốc.
- Các công cụ phụ thuộc máy tính (`.bat`, `.exe`, khay hệ thống, máy chủ QR cho điện thoại khác) đã được lược bỏ vì app chạy độc lập trên điện thoại Android.
- Cần kết nối điện thoại và TV vào cùng một mạng Wi-Fi nội bộ; mọi dữ liệu lưu hoàn toàn cục bộ trên máy.

---

## Bản mở rộng: Samsung / LG / Roku / Sony

Thêm trong `app/src/main/java/com/hch/remote/brands/`:

| Hãng | Giao thức | Chuẩn bị trên TV |
|---|---|---|
| Samsung Tizen | WebSocket wss :8002 | Bấm "Cho phép" khi TV hỏi lần đầu |
| LG webOS | WebSocket wss :3001 (dự phòng ws :3000) | Bật LG Connect Apps, chấp nhận popup |
| Roku | HTTP ECP :8060 | Network > Control by mobile apps |
| Sony Bravia | IRCC-IP :80 | Settings > Network > IP Control > Pre-Shared Key = `0000` |

Thêm thiết bị: chọn đúng "Giao thức điều khiển" trong hộp thoại thêm thiết bị.

## Build nhanh trên Windows
Bấm đúp `build.bat` -> ra `HchRemote.apk` (lần đầu tự tải JDK 21 + Android SDK vào `C:\hch-build`).
Hoặc đẩy lên GitHub và chạy workflow **Build APK**.

## Cấu hình trước khi phát hành (bắt buộc)
Trong `app/src/main/java/com/hch/remote/data/Strings.kt`:
- `SUPPORT_EMAIL`: email nhận góp ý/báo lỗi của khách (nút "Gửi góp ý / Báo lỗi" mở app email với thông tin máy điền sẵn).
- `UPDATE_JSON_URL`: link https tới file JSON như `update.json` ở thư mục gốc. Mỗi lần ra bản mới, tăng `versionCode` trong `update.json` lớn hơn bản đang chạy; app sẽ báo "Có bản mới" và mở link tải. Để trống = tắt kiểm tra cập nhật.
- Đổi `applicationId` trong `app/build.gradle.kts` (hiện đang là `com.aistudio.smartremote.hchvnm`).

Giao diện: Ban ngày / Ban đêm / Bình minh / Hoàng hôn / Tự động theo giờ / **Theo hệ thống** (mặc định, theo chế độ tối của điện thoại). Ngôn ngữ: Tiếng Việt và English (Cài đặt).

## Trạng thái kiểm tra (bản cuối)
- Đã biên dịch kiểm tra bằng Kotlin 2.2.10 thật (cùng android.jar API 33): toàn bộ logic ngoài giao diện — driver Samsung/LG/Roku/Sony, Android TV Remote v2 (ghép nối PIN, TLS), ViewModel, hẹn giờ, kiểm tra cập nhật, báo lỗi.
- Phần giao diện Compose (màn hình, thẻ cập nhật/chiếu màn hình, remote vừa màn hình, đèn trạng thái) đã đọc rà kỹ nhưng chưa biên dịch được ngoài Android Studio/Gradle.
- Chưa thử trên TV thật: Samsung, LG, Roku, Sony; điều khiển FPT Play 650 cần xác nhận lại sau khi ghép nối PIN.

## Cơ chế an toàn
- Báo lỗi tự động: nếu app đóng đột ngột, lần mở sau hỏi người dùng có gửi báo lỗi qua email không (không gửi ngầm).
- Chỉ nói chuyện với IP LAN riêng; chứng chỉ tự ký chỉ được chấp nhận cho các IP đó.
- Mất kết nối: banner đỏ ghi rõ lý do + tự kết nối lại tối đa 4 lần; gửi phím lỗi tự kết nối lại 1 lần.
- Đèn trạng thái trên remote: xanh / vàng / đỏ.

## Phát hành
1. `rebrand.bat` → đổi tên, applicationId, email, link chính sách, logo.
2. `make-keystore.bat` → tạo khóa ký (1 lần, nhớ sao lưu).
3. `build-release.bat` → `release\app-release.aab` (đăng Google Play) và `release\app-release.apk`.
Chi tiết: thư mục `publish/` (chính sách quyền riêng tư, nội dung trang cửa hàng, danh sách việc cần làm).

## Tính năng mới
- **Chẩn đoán kết nối:** nút "Chẩn đoán" trên banner đỏ "Thiết bị chưa kết nối" kiểm tra Wi-Fi, cùng mạng, các cổng của TV và trạng thái ghép nối, rồi nói thẳng nguyên nhân; có nút gửi kết quả cho hỗ trợ.
- **Gửi lên TV từ app khác:** trong YouTube / Chrome... bấm Chia sẻ → chọn app này → link mở trên TV đang chọn (chỉ có chữ thì tìm trên YouTube của TV).
- **Hướng dẫn lần đầu:** 4 bước ngắn hiện một lần khi mở app lần đầu; xem lại trong Cài đặt.
- **Phím âm lượng điều khiển TV:** bật trong Cài đặt; khi app đang mở và đã chọn TV, phím âm lượng cứng của điện thoại chỉnh âm lượng TV.
- **Khóa giờ theo từng TV:** (tab Tự động hóa) mỗi TV / TV box một khung giờ, ngày áp dụng và lời nhắn riêng; đến giờ TV hiện thông báo lớn có hình ổ khóa qua Google Cast (gỡ khi hết giờ), tùy chọn tự tắt TV Android. Sửa cấu hình cần PIN phụ huynh nếu đã đặt. Không chặn được remote vật lý của TV. Điện thoại cần ở nhà, nối Wi-Fi, cho app chạy nền (Cài đặt pin: Không hạn chế). Có tự khởi động lại sau khi khởi động máy.
