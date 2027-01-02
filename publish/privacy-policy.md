# Chính sách quyền riêng tư — {{APP_NAME}}
Cập nhật: {{DATE}} · Liên hệ: {{EMAIL}}

## 1. Tóm tắt
{{APP_NAME}} điều khiển TV / TV box trong **mạng Wi-Fi nội bộ** của bạn. Chúng tôi **không tạo tài khoản, không thu thập, không bán và không chia sẻ dữ liệu cá nhân**. Ứng dụng không chứa quảng cáo hay công cụ theo dõi.

## 2. Dữ liệu lưu trên điện thoại của bạn
Danh sách TV đã lưu (tên, địa chỉ IP, thông tin nhận diện mạng nội bộ để tự tìm lại khi TV đổi IP), chứng chỉ ghép nối TLS (tách riêng theo từng TV), lịch hẹn, kịch bản, kênh yêu thích, nhật ký thao tác và cài đặt được lưu **chỉ trên điện thoại**. Bạn có thể xóa toàn bộ bằng cách xóa dữ liệu ứng dụng hoặc gỡ ứng dụng. Tính năng khóa/quản trị thiết bị không được bật trong bản phát hành công khai trên Google Play.

## 3. Kết nối mạng
- Ứng dụng giao tiếp trực tiếp với TV trong mạng LAN riêng (RFC1918: `10.x`, `172.16–31.x`, `192.168.x`) để quét thiết bị, ghép nối và gửi lệnh. Dữ liệu này không đi ra internet.
- Khi bạn dùng chức năng phát ảnh / video / nhạc, điện thoại tạm thời chạy một máy chủ nhỏ trong mạng nội bộ để TV tải tệp bạn chọn.
- Mọi kết nối tới tên miền công khai (chẳng hạn kiểm tra cập nhật qua HTTPS) đều bắt buộc dùng HTTPS và chỉ tin tưởng chứng chỉ hệ thống. Máy chủ cập nhật có thể thấy địa chỉ IP của bạn như mọi trang web thông thường; không có dữ liệu cá nhân nào được gửi kèm.

## 4. Quyền truy cập và mục đích
| Quyền | Mục đích |
|---|---|
| Micro (`RECORD_AUDIO`) | Điều khiển bằng giọng nói. Âm thanh được xử lý bởi dịch vụ nhận diện giọng nói của hệ điều hành; ứng dụng không ghi âm hay lưu âm thanh. |
| Mạng, Wi-Fi, multicast | Tìm và điều khiển TV trong mạng nội bộ. |
| Thông báo, dịch vụ nền (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`) | Hiển thị trạng thái khi đang phát tệp lên TV. |
| Hồng ngoại (`TRANSMIT_IR`, tùy chọn) | Chỉ dùng trên điện thoại có mắt hồng ngoại để gửi phím dự phòng khi mất Wi-Fi. |
| Rung (`VIBRATE`) | Phản hồi khi bấm nút. |

Ứng dụng **không** yêu cầu quyền sửa đổi cài đặt hệ thống (`WRITE_SETTINGS`), quyền truy cập bộ nhớ rộng hay vị trí.

## 5. Báo lỗi
Nếu ứng dụng đóng đột ngột, bạn được hỏi có muốn gửi báo lỗi qua email hay không. Báo lỗi chỉ gồm thông tin kỹ thuật (phiên bản ứng dụng, Android, mẫu máy, nhật ký lỗi; không bao gồm mã PIN ghép nối) và **chỉ gửi khi bạn đồng ý**.

## 6. Trẻ em
Ứng dụng không nhắm tới việc thu thập thông tin của trẻ em và không thu thập dữ liệu cá nhân của bất kỳ ai.

## 7. Thay đổi chính sách
Khi có thay đổi, chúng tôi cập nhật trang này và ngày cập nhật ở đầu trang.

## 8. Liên hệ
{{EMAIL}}

---

# Privacy Policy — {{APP_NAME}}
Updated: {{DATE}} · Contact: {{EMAIL}}

{{APP_NAME}} controls your TV / TV box over your **local Wi-Fi network**. We **do not create accounts and do not collect, sell or share personal data**. The app contains no ads and no analytics.

**Stored on your phone only:** saved TVs (name, IP address, and local discovery fingerprint used to relink a TV if its DHCP IP changes), per-TV TLS pairing certificates, schedules, scenes, favorites, action logs and settings. Clear the app data or uninstall to delete everything. Device-lock / management features are disabled in the public Google Play build.

**Network:** TV communication stays strictly inside private RFC1918 LAN addresses (`10.x`, `172.16–31.x`, `192.168.x`). When you cast photos / videos / music, the phone temporarily runs a small local server so the TV can fetch the files you chose. Connections to public domains (such as optional update checks) require HTTPS with system trust anchors only; no personal data is transmitted.

**Permissions:** Microphone (`RECORD_AUDIO`, voice commands handled by the system speech-recognition service; no audio is recorded or stored by the app) · Network / Wi-Fi / multicast (local TV discovery and control) · Notifications & foreground media playback service (status while casting files) · Infrared (`TRANSMIT_IR`, optional fallback only on phones with an IR blaster) · Vibration (haptic feedback). The app does **not** request `WRITE_SETTINGS`, broad storage, or location permissions.

**Crash reports:** if the app closes unexpectedly you are asked whether to email a technical report (app version, Android version, device model, error log without pairing PINs). It is sent **only with your consent**.

**Children:** the app does not knowingly collect any personal data, including from children.

**Contact:** {{EMAIL}}
