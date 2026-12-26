# PriBrowser

Trình duyệt Android ưu tiên tốc độ, riêng tư và bảo mật.

- **Engine:** GeckoView
- **Chặn quảng cáo:** uBlock Origin đóng gói sẵn, quản lý danh sách lọc trong menu "Cài đặt chặn quảng cáo"
- **UI:** Kotlin, Jetpack Compose

## Mặc định riêng tư và bảo mật

- Chế độ chỉ HTTPS
- Chống theo dõi mức Strict, cô lập cookie bên thứ ba theo từng trang
- Gửi tín hiệu Global Privacy Control
- Tắt sao lưu và chuyển dữ liệu ứng dụng
- Tắt gỡ lỗi từ xa và `about:config`
- Tìm kiếm bằng DuckDuckGo

## Chưa hỗ trợ

Nhiều tab, bookmark, lịch sử, tải tệp, chọn tệp để tải lên, hộp thoại của trang web
(`alert`, `confirm`, đăng nhập HTTP), cấp quyền camera/micro/vị trí.

## Build

APK được build bởi GitHub Actions: vào tab **Actions**, mở lần chạy mới nhất và tải
`PriBrowser-arm64` (đa số điện thoại) trong mục **Artifacts**.

Build trên máy (cần JDK 17 và Android SDK 37.2):

```
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Đây là bản debug: không dùng để đo hiệu năng. Mỗi lần CI chạy sẽ ký bằng khóa debug
mới, nên cần gỡ bản cũ trước khi cài bản mới.

## Cấu trúc

```
app/src/main/java/io/github/honghoaibao/pribrowser/
  engine/   GeckoRuntime, thiết lập riêng tư, cài uBlock Origin
  browser/  Trạng thái tab, xử lý địa chỉ
  ui/       Giao diện Compose
```

## Giấy phép

PriBrowser được phát hành theo [GPL-3.0](LICENSE).

| Thành phần | Giấy phép | Mã nguồn |
| --- | --- | --- |
| uBlock Origin 1.78.2 | GPL-3.0 | https://github.com/gorhill/uBlock/tree/1.78.2 |
| GeckoView | MPL-2.0 | https://github.com/mozilla-firefox/firefox |
