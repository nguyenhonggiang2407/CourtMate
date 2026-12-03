# CourtMate Android CI và APK demo — 03/12/2026

## Bản được kiểm tra

Source `bd2cb27ec132fdc88eb16e1e284c69964cb71cd4`, nhánh `main`, Android
`2.2.0-demo` / versionCode 5, package `com.example.courtmatepickleballcourtmanager`.
Giữ nguyên source ứng dụng, lịch sử, tác giả và giấy phép hiện có. Các nhánh nâng
cấp 2.3–2.5 và nhánh sửa checkout vẫn là công việc riêng, chưa được nhập vào APK này.

## Nguyên nhân và bản sửa

Run main cũ 44061014571 dừng ở setup SDK với `Failed to find package 'tools'`.
Action v3 mặc định yêu cầu package cũ đã bị gỡ; cấu hình còn chỉ định sai package
platform/build-tools. Dùng lại bản sửa đã có trên `upgrade/v2.3` (`d035071`):
setup-android v4, packages `platform-tools`, platform `android-37.0`, build-tools
`36.0.0`; giữ Java 25 theo AGP 9.4.1/Gradle 9.6.0 của dự án. Không hạ framework
hoặc bỏ test để làm CI xanh. Workflow kiểm tra chữ ký APK và lưu XML unit test.

Kiểm tra Windows cũng tái hiện 16 lỗi import FastAPI do thiếu IANA timezone data.
Đã khai báo `tzdata>=2025.1,<2027; sys_platform == "win32"`; cài lại requirements
và chạy toàn bộ test thành công. [Python giải thích nguồn dữ liệu zoneinfo](https://docs.python.org/3/library/zoneinfo.html#data-sources).

## Kết quả thực tế

- [CI 47061285822](https://github.com/nguyenhonggiang2407/CourtMate/actions/runs/47061285822)
  đạt cả Android và FastAPI tại đúng source trên.
- **39/39 unit test Android**, 0 failure/error/skip trong 5 XML suites lấy từ artifact;
  `testDebugUnitTest assembleDebug` và kiểm tra chữ ký v2 đạt.
- **16/16 test FastAPI** trên CI Linux/Python 3.12, và trên Windows/Python 3.12.14
  với tzdata 2026.6. `compileall` và `pip check` đạt. Có một deprecation warning
  TestClient/httpx; không bỏ qua lỗi test.
- Dùng đúng APK tải từ CI: 7.896.864 byte, SHA-256
  `c106664dc2a3b87a1247e9516c3bcfbb2416aea36334b70028ee88f9a7ac6862`.
  Kiểm tra chữ ký lại tại máy, cài thành công trên AVD mới Android 15/API 35 x86_64.
- Mở bằng launcher: màn hình tạo Admin lần đầu hiển thị ổn định; chưa thấy crash
  của package trong crash buffer của AVD này. Không tạo tài khoản, không nhập mật
  khẩu thật hoặc sửa dữ liệu sản xuất.

[XML suite summary](evidence/android-unit-20261203.json) ·
[CI/emulator record](evidence/ci-emulator-20261203.json) ·
[Windows backend record](evidence/backend-windows-20261203.json)

![Ảnh nguyên bản từ CourtMate đang chạy trên emulator API 35](screenshots/android-first-launch-api35-20261203.jpg)

Ảnh JPEG nguyên bản từ cửa sổ emulator đang chạy, không phải mockup hay ảnh tạo
bằng AI. Hai ô tài khoản đang trống; ảnh không chứng minh đã đăng nhập hoặc hoàn
thành nghiệp vụ. Phạm vi emulator là **cài đặt và mở màn thiết lập lần đầu**.

## Cài bản tải thử

[Release Android demo 2.2.0](https://github.com/nguyenhonggiang2407/CourtMate/releases/tag/android-demo-2.2.0-20261203)
gồm APK, INSTALL.md, SHA256SUMS.txt và verification.json. Tag giữ đúng source
`bd2cb27`; cả bốn tệp đã tải lại công khai và khớp checksum.
[Public download proof](evidence/apk-release-public-20261203.json).

Tag push kích hoạt thêm [run 47062777454](https://github.com/nguyenhonggiang2407/CourtMate/actions/runs/47062777454).
Lần đầu dừng trước test vì không resolve được plugin Foojay 1.0.0; lần chạy lại
cùng source/lệnh build đã đạt cả Android và FastAPI.
[Lịch sử lần thử và kết quả retry](evidence/tag-ci-followup-20261203.json).
APK Release lấy từ run main 47061285822 đã thử trên emulator; không thay asset
hoặc di chuyển tag sau retry.

APK debug khai báo minSdk 24/Android 7.0, chỉ runtime API 35 đã được thử; chưa phát hành
Google Play. Tải APK và checksum từ GitHub Release, mở trên thiết bị thử để cài;
Android có thể yêu cầu người dùng cho phép nguồn cài đó. Không tắt bảo vệ toàn hệ thống.
Với emulator đã có Android SDK:

```sh
adb -s <serial-emulator-thu> install CourtMate-2.2.0-demo-debug.apk
```

Chọn biểu tượng CourtMate, tự tạo Admin riêng khi chạy lần đầu (mật khẩu tối thiểu
10 ký tự). Không có Admin/mật khẩu mặc định. Bản debug dùng chữ ký CI; nâng cấp
đè từ bản ký khác hoặc versionCode cao hơn chưa được thử. Dùng emulator trống;
sao lưu trước khi xử lý bản đã chứa dữ liệu, không tự xóa database đang dùng thật.

## Giới hạn

Chưa thử điện thoại thật, nhiều phiên bản Android hoặc instrumentation/E2E cho
đăng nhập, lịch sân, checkout/hoàn tiền, restore/migration và cloud. Unit test và
smoke khởi động không thay thế các kiểm tra đó. Offline SQLite và lịch cloud của
2.2 còn tách rời; không có thanh toán ngân hàng thật. Chỉ dùng dữ liệu demo.
Các báo cáo bàn giao cũ được giữ làm lịch sử; số kiểm thử và kết quả build mới nằm
ở báo cáo này. Chưa có host cloud mới được triển khai trong lượt sửa CI này.
