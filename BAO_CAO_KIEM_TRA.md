# Báo cáo kiểm tra bản AI Studio (remotetvandroid 271226) và các chỗ đã sửa

## Cách kiểm tra
- Biên dịch toàn bộ phần logic (không gồm giao diện Compose) bằng Kotlin 2.2.10 thật: **không lỗi cú pháp/kiểu**.
- Dựng "TV giả" chạy đúng giao thức Android TV Remote v2 (dùng thư viện chuẩn androidtvremote2 làm chuẩn đối chiếu) và chạy
  app thật qua toàn bộ luồng: chưa ghép nối → ghép nối PIN → điều khiển → nhận phím. 11/11 kiểm tra đạt sau khi vá.
- Đối chiếu mã bí mật ghép nối với thư viện chuẩn trên 5 cặp chứng chỉ ngẫu nhiên: trùng 100%.
- **Chưa kiểm tra được:** giao diện Compose (FptPlayRemotePad, màn hình...), chạy trên TV thật, các hãng ngoài Android TV.

## Lỗi đã sửa
| # | Mức | Lỗi | Sửa |
|---|---|---|---|
| 1 | Cao | **Thiếu quyền `TRANSMIT_IR`** trong manifest (ghi chú trong code nói "không cần quyền" là sai). Hồng ngoại không bao giờ gửi được, lỗi bị nuốt im lặng. | Thêm quyền, sửa ghi chú. |
| 2 | Cao | **TV từ chối chứng chỉ bị che đi**: bắt tay TLS 1.2 lỗi thì tự thử lại TLS 1.3; ở TLS 1.3 lỗi chỉ lộ sau khi bắt tay xong nên app báo "đã kết nối" rồi rớt ngay (đúng triệu chứng FPT Play Box S). | Chỉ thử lại khi TV không hỗ trợ TLS 1.2. Lỗi chứng chỉ báo thẳng "chưa ghép nối". |
| 3 | Cao | `TvSessionManager` đặt trạng thái CONNECTED ngay sau khi nối, **trước khi TV chấp nhận**. | Chờ gói tin đầu tiên của TV (tối đa 2,5 s); nếu TV đóng ngay → báo "InvalidAuth: chưa ghép nối", không tự nối lại vô ích. |
| 4 | Cao | **Kết nối tự động (mở lại app, tự nối lại, bấm phím) hủy phiên ghép nối PIN** đang chờ người dùng nhập mã. | Kết nối "im lặng" không được phá phiên ghép nối đang mở. |
| 5 | Cao | Kho chứng chỉ **âm thầm tạo chứng chỉ mới** nếu giải mã Android Keystore lỗi (hay gặp ngẫu nhiên ở một số máy) → mất ghép nối mà không báo. | Lưu trực tiếp trong bộ nhớ riêng của app, ghi nguyên tử, kiểm tra khóa khớp chứng chỉ, tự chuyển dữ liệu cũ. Giữ thiết kế `certKey` theo mã thiết bị của AI Studio. |
| 6 | TB | Bấm PIN lại rồi hủy giữa chừng **ghi đè chứng chỉ đang dùng được**. | Chứng chỉ mới chỉ được lưu sau khi ghép nối thành công; ghi nhận thời điểm ghép nối. |
| 7 | TB | Chứng chỉ máy khách không có BasicConstraints/SAN như các client Remote v2 chuẩn; tên dịch vụ ghép nối khác chuẩn. | Thêm các trường đó, đổi tên dịch vụ thành `atvremote`. |
| 8 | TB | Chẩn đoán ghép nối **tự tạo chứng chỉ mới** khi chạy, và chỉ báo "TLS thất bại" chung chung. | Không tạo mới; báo rõ "chưa từng ghép nối" hay "đã ghép nối lúc … nhưng TV quên". |
| 9 | TB | Mã IR "NEC chung" cho box Android TV/TCL là **mã đoán mò** (trùng bảng mã của TV LG nên có thể điều khiển nhầm TV LG trong phòng). Sony chỉ gửi 1 khung (TV thường bỏ qua). | IR chỉ cho Samsung, LG, Sony (có bảng mã công bố); Sony lặp 3 khung cách ~45 ms. |
| 10 | TB | `BrandSessions` dùng `mutableMapOf` từ nhiều luồng (có thể lỗi đồng thời). | Dùng `ConcurrentHashMap`. |
| 11 | TB | Hisense (MQTT): không gửi PINGREQ nên sau ~90 s nhàn rỗi TV đóng kết nối, **phím đầu tiên bị mất âm thầm**; đọc CONNACK có thể thiếu byte. | Kết nối lại nếu nhàn rỗi > 40 s; đọc đủ 4 byte. |

## Còn lại, cần bạn quyết định / thử trên thiết bị thật
1. **Tắt TV bằng phím POWER (26) là phím bật/tắt luân phiên**: nếu app tin nhầm trạng thái, lệnh "tắt" có thể bật TV lên, và vòng kiểm soát khóa trẻ em gửi lệnh mỗi 15 s. Nên thử `KEYCODE_SLEEP` (223) cho Android TV/FPT (tắt dứt khoát, không bao giờ bật).
2. **Hisense**: chủ đề MQTT có thể cần hậu tố `$normal` sau mã máy khách, và firmware VIDAA mới yêu cầu mã ghép nối (chưa có luồng này). Chưa kiểm chứng.
3. **Vizio**: chưa có giao diện ghép nối lấy token nên chưa dùng được; mã phím HOME (4,15) cần kiểm tra.
4. **Ký bản phát hành**: `build.gradle.kts` vẫn tự dùng khóa debug nếu thiếu keystore. Google Play sẽ từ chối. Luôn dùng `make-keystore.bat` + `build-release.bat` (script đã chặn trường hợp này).
5. `applicationId` vẫn là `com.aistudio.smartremote.hchvnm` và còn thương hiệu HCH: chạy `rebrand.bat`.
6. **Không có kiểm thử tự động** trong dự án (thư mục test trống). Nên thêm kiểm thử cho: tính giờ khóa, ghép nối/giao thức, chọn driver theo hãng.
7. `RemoteViewModel` (>1500 dòng) và `FptPlayRemotePad` (>1100 dòng) quá lớn, nên tách nhỏ để dễ sửa và ít lỗi.

## Điểm tốt của bản AI Studio
- Gắn chứng chỉ theo **mã thiết bị** thay vì IP (đổi IP không phải ghép nối lại).
- Tách `TvSessionManager`, `DiscoveryCache`; thêm nhiều hãng (Philips, Panasonic, Kodi, Xiaomi, Sharp, Samsung đời cũ...).
- Bỏ quyền `WRITE_SETTINGS` (dễ bị Google từ chối) và đặt tính năng khóa theo TV sau cờ `ENABLE_DEVICE_LOCK`.
- `allowBackup=false`, `network_security_config` rõ ràng, chỉ cho IP mạng nội bộ.

---

## Cập nhật: quét thiết bị và lỗi SSL sau khi quét

| Vấn đề | Nguyên nhân | Đã sửa |
|---|---|---|
| Quét nhiều lúc không ra TV | `NsdManager` (mDNS) chỉ phân giải **một dịch vụ mỗi lần**; code gọi song song nên các lần sau thất bại âm thầm (`FAILURE_ALREADY_ACTIVE`). Mô phỏng: cách cũ chỉ tìm thấy 1/8 dịch vụ. | Xếp hàng và phân giải lần lượt, thử lại 4 lần; nghe mDNS 4,5 s + chờ hàng đợi xử lý nốt. Kiểm thử mô phỏng: 8/8. |
| Multicast SSDP hay rơi gói trên Wi-Fi | Chỉ gửi 1 lượt | Gửi 3 lượt (mỗi lượt nghe ~0,9 s). |
| Box ngủ Wi-Fi trả lời chậm hơn 0,45 s nên bị bỏ sót | Chỉ quét cổng một lượt, thời gian chờ ngắn | Gửi gói UDP "làm nóng" ARP trước khi quét cổng; nếu không thấy thiết bị điều khiển nào thì **tự quét lại sâu** (cổng chính, chờ 1,2 s). |
| Không thấy gì mà không biết vì sao | Không có gợi ý | Kết quả trống sẽ hiện hướng dẫn: bật TV/box, cùng Wi-Fi, tắt VPN. |
| Quét ra box nhưng báo lỗi SSL | Box Android TV **chưa ghép nối** nên từ chối chứng chỉ (`CERTIFICATE_UNKNOWN`); lỗi hiện thô. | Báo "chưa ghép nối" rõ ràng và **tự mở hộp nhập PIN** khi thêm hoặc bấm kết nối một TV. |
