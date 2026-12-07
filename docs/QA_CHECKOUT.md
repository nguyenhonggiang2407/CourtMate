# Kiểm tra luồng thanh toán tại sân

Bản vá dựa trên nhánh 2.5. Chỉ áp dụng cho ứng dụng Android và SQLite cục bộ. QR nội bộ giúp đối chiếu phiên và số tiền; không chuyển khoản và không xác minh giao dịch ngân hàng.

## Kiểm thử tự động trên Android

```sh
bash ./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.courtmatepickleballcourtmanager.data.CheckoutFlowTest
```

Chạy với thiết bị/máy ảo Android đã kết nối. Mỗi ca tạo cơ sở dữ liệu SQLite riêng trong bộ nhớ. Các ca đi từ tạo lịch đến mở phiên và ghi sổ thanh toán, kiểm tra xác nhận lặp, QR có số tiền cũ, và khôi phục trạng thái khi ghi sổ thất bại.

## Kiểm tra giao diện

1. Tạo lịch hôm nay, mở **Phiên sân & order dịch vụ** rồi chọn lịch để bắt đầu phiên.
2. Chọn **Kết thúc phiên → Thanh toán → Tiền mặt**. Kiểm tra số tiền, xác nhận, mở hóa đơn PDF. Lịch vẫn ở lịch sử nhưng không còn trong danh sách lịch để mở phiên.
3. Lặp với lịch khác và chọn **QR nội bộ**. Kiểm tra số tiền trên QR, bấm **Đã nhận tiền** một lần. Kiểm tra hóa đơn và sổ thanh toán có cùng số tiền.
4. Nếu tiền dịch vụ hoặc ưu đãi đã thay đổi kể từ lúc màn hình mở, lần xác nhận cũ phải bị từ chối; đối chiếu số tiền được tải lại trước khi xác nhận.
