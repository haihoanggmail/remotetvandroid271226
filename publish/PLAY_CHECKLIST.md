# Danh sách việc cần làm để đăng lên Google Play

## A. Chuẩn bị & ký bản phát hành (một lần)
1. Kiểm tra tên app (`app_name`), `applicationId`, email liên hệ và link chính sách quyền riêng tư trong app.
2. Đăng `publish/privacy-policy.md` lên HTTPS công khai (GitHub Pages hoặc domain riêng) và dán link vào Play Console.
3. Tạo khóa phát hành riêng (tuyệt đối **không** dùng `debug.keystore`):
   - Trên Windows: chạy `make-keystore.bat` → sinh `release.jks` và `keystore.properties` (đã loại trừ trong `.gitignore`).
   - Hoặc cấu hình biến môi trường CI: `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
   - **Sao lưu `release.jks` và mật khẩu ra nơi an toàn.**
4. Build file `.aab` bản public (tắt mặc định cơ chế khóa thiết bị):
   - Windows: chạy `build-release.bat` → lấy `release\app-release.aab`.
   - Hoặc dòng lệnh: `./gradlew bundleRelease -Pminify=true` (kiểm thử lại toàn bộ sau khi bật R8).
   - Lưu ý: cờ `-PinternalBuild=true` chỉ dành cho bản nội bộ cần tính năng khóa thiết bị (`ENABLE_DEVICE_LOCK=true`), **không** dùng khi nộp Google Play public.
5. Tạo tài khoản Google Play Console và bật **Play App Signing**.

## B. Rà soát kỹ thuật đã hoàn tất trong mã nguồn
- **Đã gỡ quyền `WRITE_SETTINGS`** khỏi `AndroidManifest.xml`; chức năng chiếu màn hình chuyển sang mở cài đặt hiển thị hệ thống (`Settings.ACTION_DISPLAY_SETTINGS`).
- **`network_security_config.xml`**: chỉ tin tưởng CA hệ thống, bắt buộc HTTPS (`cleartextTrafficPermitted="false"`) cho các tên miền công khai (`github.com`, `githubusercontent.com`, `play.google.com`, `google.com`, `hch.vn`). Giao tiếp LAN tới TV vẫn được kiểm soát bằng `LanUtils.isPrivateIpv4()` (RFC1918).
- **Tính năng khóa thiết bị (`DeviceLock` / `LockEnforcer`)**: bị tắt hoàn toàn ở bản public qua `BuildConfig.ENABLE_DEVICE_LOCK = false`.
- **Phần cứng hồng ngoại (`consumerir`)**: khai báo `android:required="false"`, tự ẩn nút bật/tắt IR trên điện thoại không có mắt hồng ngoại.
- **R8 / ProGuard (`proguard-rules.pro`)**: bổ sung luật giữ `brands.**`, mô hình `data.*`, `CertUtils`, `RemoteProto`, `DiscoveryCache`, OkHttp/Okio và lược bỏ `Log.v` / `Log.d`.
- **Cô lập phiên & chứng chỉ TLS**: tách `TvSessionManager`, chứng chỉ TLS lưu theo `device_<id>` (tự di trú từ khóa IP cũ).

## C. Khai báo trong Play Console
- **Chính sách quyền riêng tư:** dán link HTTPS của `publish/privacy-policy.md`.
- **Data safety:** ứng dụng không tạo tài khoản, không thu thập hay bán dữ liệu gửi về nhà phát triển. Micro do dịch vụ nhận diện giọng nói của hệ điều hành xử lý, ứng dụng không ghi âm/lưu trữ.
- **Quyền cần giải trình:**
  - `RECORD_AUDIO`: điều khiển TV bằng giọng nói (chỉ xin khi người dùng bấm nút micro).
  - `FOREGROUND_SERVICE_MEDIA_PLAYBACK`: giữ máy chủ phát media nội bộ trong mạng LAN khi đang cast và màn hình tắt.
  - `TRANSMIT_IR`: tùy chọn dự phòng trên điện thoại có mắt hồng ngoại (`required="false"`).
- **Phân loại nội dung:** ứng dụng tiện ích, không quảng cáo, không bạo lực.
- **Đối tượng:** mọi lứa tuổi / người trưởng thành, không nhắm riêng tới trẻ em.

## D. Nghiệm thu 4 kịch bản thực tế trước khi phát hành
Chạy trên bản release (ưu tiên bản `-Pminify=true` ký bằng `release.jks`) trên điện thoại thật:
1. **TV mới chưa ghép nối:** Quét LAN đa tầng (cache/mDNS → SSDP → sweep IP) → phát hiện TV → nhập mã PIN (Android TV) hoặc bấm Cho phép (Samsung/LG) → lưu chứng chỉ riêng theo `device_<id>`.
2. **TV đổi IP DHCP:** Khởi động lại router hoặc gán IP mới cho TV → quét LAN lại → ứng dụng đối chiếu vân tay thiết bị (`DiscoveryCache`) và tự cập nhật IP mà không mất chứng chỉ ghép nối cũ.
3. **Mất mạng giữa chừng:** Đang điều khiển thì tắt Wi-Fi điện thoại hoặc rút nguồn TV → UI không treo, hiện trạng thái ngắt kết nối + nút Chẩn đoán → khi có mạng lại tự kết nối lại theo backoff (hoặc chuyển sang IR nếu máy có mắt IR và không phải nút Nguồn).
4. **Điện thoại không có mắt hồng ngoại (IR):** Cài trên máy không có `ConsumerIrManager` → không lỗi khi mở app, mục cài đặt không hiện công tắc IR (chỉ hiện ghi chú gọn), hộp thoại Chẩn đoán báo rõ "Máy không có mắt IR — chỉ dùng Wi-Fi/LAN".

## E. Cập nhật phiên bản
- Mỗi bản mới: tăng `versionCode` và `versionName` trong `app/build.gradle.kts`, kiểm tra lại `update.json` (HTTPS) rồi tải `.aab` mới lên Play Console.
