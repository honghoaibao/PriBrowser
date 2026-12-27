# PriBrowser

Trình duyệt Android ưu tiên tốc độ, riêng tư và bảo mật.

- **Engine:** GeckoView
- **Chặn quảng cáo:** uBlock Origin đóng gói sẵn, quản lý danh sách lọc trong menu "Cài đặt chặn quảng cáo"
- **UI:** Kotlin, Jetpack Compose

## Tính năng

- Thanh nút ở dưới, trang chủ có lối tắt, gợi ý địa chỉ từ lịch sử và dấu trang trên máy
- Công tắc bật/tắt chặn quảng cáo
- Giao diện sáng/tối theo hệ thống, chuyển cảnh mượt, ảnh xem trước thẻ (trừ thẻ ẩn danh)
- Nhiều thẻ, thẻ ẩn danh (chặn chụp màn hình), khôi phục thẻ khi mở lại
- Dấu trang, lịch sử, tìm trong trang, chế độ trang cho máy tính, chia sẻ
- Tải tệp (có hỏi trước), tải file lên, hộp thoại và menu chọn của trang web
- Quyền vị trí, camera, micro: hỏi từng lần
- Video toàn màn hình, đặt làm trình duyệt mặc định
- Chọn công cụ tìm kiếm: DuckDuckGo, Brave, Startpage, Google

## Mặc định riêng tư và bảo mật

- Chế độ chỉ HTTPS (tắt được trong Cài đặt)
- Chống theo dõi mức Strict, cô lập cookie bên thứ ba theo từng trang
- Gửi tín hiệu Global Privacy Control
- Chặn popup không do người dùng bấm, từ chối quyền thông báo
- Tắt sao lưu và chuyển dữ liệu ứng dụng, tắt gỡ lỗi từ xa và `about:config`

## Hạn chế

- Tệp đang tải sẽ dừng nếu Android tắt hẳn ứng dụng; chưa có trình quản lý tải xuống.
- Chưa hỗ trợ video có bản quyền (DRM).
- Chưa đồng bộ, chưa có gợi ý khi gõ địa chỉ, chưa hỗ trợ thông báo web.

## Tải và cài

Vào tab **Actions**, mở lần chạy mới nhất, tải `PriBrowser-arm64` (đa số điện thoại) trong
mục **Artifacts**. Khi đã có khóa ký, bản phát hành nằm ở mục **Releases**.

Dung lượng chủ yếu đến từ engine GeckoView.

## Khóa ký và phát hành

Không có khóa ký, mỗi lần CI chạy sẽ ký bằng khóa tạm nên phải gỡ bản cũ trước khi cài.
Tạo khóa một lần (ví dụ trong Termux, sau `pkg install openjdk-17`):

```
keytool -genkeypair -v -keystore pribrowser.jks -alias pribrowser -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 pribrowser.jks
```

Thêm vào **Settings → Secrets and variables → Actions**:

| Secret | Giá trị |
| --- | --- |
| `PRIBROWSER_KEYSTORE_BASE64` | kết quả lệnh `base64` |
| `PRIBROWSER_KEYSTORE_PASSWORD` | mật khẩu kho khóa |
| `PRIBROWSER_KEY_ALIAS` | `pribrowser` |
| `PRIBROWSER_KEY_PASSWORD` | mật khẩu khóa (thường trùng mật khẩu kho) |

Giữ file `.jks` và mật khẩu ở nơi an toàn, **không commit vào repo**. Mất khóa thì người
dùng không cập nhật đè được nữa. Để phát hành, tạo tag `v0.4.0` và đẩy lên.

## Build trên máy

Cần JDK 17 và Android SDK 37.2:

```
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Cấu trúc

```
app/src/main/java/io/github/honghoaibao/pribrowser/
  engine/   GeckoRuntime, thiết lập riêng tư, cài uBlock Origin
  browser/  Thẻ, yêu cầu từ trang web, xử lý địa chỉ
  data/     Dấu trang, lịch sử, cài đặt
  downloads/ Lưu tệp tải về
  ui/       Giao diện Compose
```

## Giấy phép

PriBrowser được phát hành theo [GPL-3.0](LICENSE).

| Thành phần | Giấy phép | Mã nguồn |
| --- | --- | --- |
| uBlock Origin 1.78.2 | GPL-3.0 | https://github.com/gorhill/uBlock/tree/1.78.2 |
| GeckoView | MPL-2.0 | https://github.com/mozilla-firefox/firefox |
