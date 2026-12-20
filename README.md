# Du-an-cong-nghe-2627I_INT3132_3
Ứng dụng đặt lịch khám bệnh trực tuyến

## 1. Công nghệ sử dụng

-   **Backend:** Java Spring Boot
-   **Frontend:** React
-   **Cơ sở dữ liệu:** PostgreSQL

## 2. Phạm vi hệ thống

Hệ thống được thiết kế để phục vụ **một bệnh viện hoặc phòng khám**.

## 3. Các vai trò người dùng

-   Khách (chưa đăng nhập)
-   Bệnh nhân
-   Bác sĩ
-   Nhân viên lễ tân
-   Quản trị viên (Admin)

## 4. Chức năng hệ thống

### 4.1. Khách (chưa đăng nhập)

-   Đăng ký tài khoản, đăng nhập.
-   Xem danh sách chuyên khoa và bác sĩ.
-   Xem lịch làm việc và các khung giờ còn trống (chỉ xem, không thể đặt
    lịch).

### 4.2. Bệnh nhân

#### Quản lý tài khoản và hồ sơ cá nhân

-   Đăng nhập, đăng xuất, đổi mật khẩu.
-   Cập nhật hồ sơ cá nhân.
-   Quản lý hồ sơ người thân (con, bố mẹ) trong cùng một tài khoản.

#### Đặt lịch khám

-   Xem danh sách chuyên khoa và bác sĩ.
-   Xem lịch trống và đặt lịch khám.
-   Xem danh sách lịch hẹn sắp tới và lịch sử lịch hẹn.
-   Hủy hoặc đổi lịch trong thời hạn cho phép.

#### Thanh toán

-   Thanh toán trực tuyến.
-   Hoàn tiền khi hủy lịch theo chính sách áp dụng.

#### Thông báo

-   Nhận thông báo xác nhận đặt lịch và nhắc lịch khám.

#### Hồ sơ y tế

-   Xem kết quả khám, chẩn đoán, đơn thuốc và tệp xét nghiệm.
-   Tải đơn thuốc và kết quả khám.

#### Đánh giá và tư vấn

-   Đánh giá bác sĩ sau khi khám.
-   Nhận tư vấn từ AI về chuyên khoa phù hợp dựa trên các triệu chứng
    cung cấp.

### 4.3. Bác sĩ

#### Quản lý lịch làm việc

-   Đăng ký ca làm việc và ngày nghỉ.
-   Xem lịch khám theo ngày hoặc tuần.

#### Xử lý lịch hẹn

-   Xem danh sách lịch hẹn được phân công.
-   Xác nhận hoặc từ chối lịch hẹn nếu hệ thống bật chế độ duyệt.
-   Đánh dấu lịch khám đã hoàn thành hoặc bệnh nhân không đến.

#### Khám và quản lý hồ sơ bệnh nhân

-   Xem hồ sơ và lịch sử khám của bệnh nhân đã hoặc đang có lịch hẹn với
    mình.
-   Ghi kết quả khám, bao gồm:
    -   Triệu chứng.
    -   Chẩn đoán.
    -   Đơn thuốc.
    -   Dặn dò.
    -   Ngày tái khám.
-   Đính kèm tệp xét nghiệm và hình ảnh.
-   Tạo lịch tái khám cho bệnh nhân.

#### Quản lý thông tin cá nhân

-   Đăng nhập, đăng xuất.
-   Cập nhật hồ sơ nghề nghiệp: chuyên khoa, kinh nghiệm và phần giới
    thiệu.
-   Xem đánh giá và phản hồi từ bệnh nhân.

### 4.4. Nhân viên lễ tân

#### Tài khoản

-   Đăng nhập, đăng xuất.

#### Quản lý lịch hẹn

-   Xem toàn bộ lịch hẹn; lọc theo bác sĩ, chuyên khoa, ngày và trạng
    thái.
-   Đặt, hủy hoặc đổi lịch hộ bệnh nhân khi bệnh nhân gọi điện hoặc đến
    trực tiếp.
-   Xác nhận hoặc từ chối lịch hẹn ở trạng thái `PENDING` nếu hệ thống
    bật chế độ duyệt.
-   Xử lý trường hợp bác sĩ nghỉ đột xuất bằng cách dời lịch hoặc đổi
    bác sĩ; hệ thống tự động gửi thông báo cho bệnh nhân bị ảnh hưởng.

#### Check-in và quản lý hàng chờ

-   Check-in khi bệnh nhân đến.
-   Xem hàng chờ theo từng bác sĩ trong ngày và cấp số thứ tự.
-   Đánh dấu bệnh nhân không đến khám.

#### Hồ sơ hành chính bệnh nhân

-   Tạo nhanh hồ sơ cho bệnh nhân vãng lai chưa có tài khoản.
-   Tìm kiếm bệnh nhân.
-   Cập nhật thông tin hành chính của bệnh nhân.

### 4.5. Quản trị viên (Admin)

#### Quản lý danh mục

-   Quản lý chuyên khoa.
-   Quản lý tài khoản bác sĩ và lễ tân: tạo tài khoản, khóa/mở khóa và
    đặt lại mật khẩu.
-   Quản lý bảng giá dịch vụ.

#### Quản lý người dùng

-   Xem, tìm kiếm và khóa/mở khóa tài khoản bệnh nhân.
-   Gán và thu hồi vai trò (role).

#### Quản lý lịch hẹn

-   Xem toàn bộ lịch hẹn; lọc theo bác sĩ, chuyên khoa, trạng thái và
    ngày.
-   Điều chỉnh lịch làm việc khi bác sĩ nghỉ đột xuất và thông báo cho
    bệnh nhân bị ảnh hưởng.

#### Báo cáo và giám sát

-   Dashboard thống kê số lịch hẹn theo ngày, trạng thái và chuyên khoa;
    tỷ lệ hủy lịch và vắng mặt.
-   Cấu hình hệ thống, bao gồm thời điểm nhắc lịch và thời hạn được phép
    hủy/đổi lịch.
-   Xem audit log, ghi nhận ai đã truy cập hồ sơ nào và vào thời điểm
    nào.

## 5. Thiết kế API

### 1. Xác thực và tài khoản

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| POST | /auth/register | Công khai | Đăng ký với email, phone, fullName, password. Tạo account PATIENT trạng thái PENDING_VERIFY, hồ sơ SELF và gửi email xác thực |
| POST | /auth/verify-email | Công khai | Xác thực email bằng token |
| POST | /auth/resend-verification | Công khai | Gửi lại email xác thực |
| POST | /auth/login | Công khai | Body identifier (email hoặc số điện thoại) và password. Trả access token, đặt cookie refresh token |
| POST | /auth/refresh | Công khai (cookie) | Xoay vòng refresh token, trả access token mới |
| POST | /auth/logout | Đăng nhập | Thu hồi refresh token của phiên hiện tại |
| POST | /auth/logout-all | Đăng nhập | Thu hồi mọi phiên của tài khoản |
| POST | /auth/forgot-password | Công khai | Gửi link đặt lại mật khẩu qua email; luôn trả 202 để không lộ email có tồn tại hay không |
| POST | /auth/reset-password | Công khai | Đặt mật khẩu mới bằng token, đồng thời thu hồi mọi refresh token |
| POST | /auth/change-password | Đăng nhập | Đổi mật khẩu, cần mật khẩu cũ |
| GET | /me | Đăng nhập | Thông tin tài khoản và role |
| PATCH | /me | Đăng nhập | Cập nhật fullName. Đổi email hoặc số điện thoại phải xác thực lại và vẫn đảm bảo UNIQUE |

### 2. Tra cứu công khai

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET | /specialties | Công khai | Danh sách chuyên khoa đang hoạt động |
| GET | /specialties/{id} | Công khai | Chi tiết chuyên khoa |
| GET | /services | Công khai | Bảng giá dịch vụ, lọc theo specialtyId |
| GET | /doctors | Công khai | Tìm bác sĩ theo specialtyId, q (tên), có phân trang; kèm ratingAvg, ratingCount |
| GET | /doctors/{id} | Công khai | Hồ sơ nghề nghiệp của bác sĩ |
| GET | /doctors/{id}/slots | Công khai | Slot trống theo from, to (mặc định 14 ngày tới). Chỉ trả slot AVAILABLE và chưa qua giờ |
| GET | /doctors/{id}/reviews | Công khai | Đánh giá của bệnh nhân, có phân trang |

### 3. Bệnh nhân

#### 3.1. Hồ sơ người thân

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET | /me/profiles | PATIENT | Danh sách hồ sơ dưới tài khoản (bản thân và người thân) |
| POST | /me/profiles | PATIENT | Thêm hồ sơ người thân: relationship, fullName, dob, gender, phone... |
| GET | /me/profiles/{id} | PATIENT | Chi tiết một hồ sơ của mình |
| PUT | /me/profiles/{id} | PATIENT | Cập nhật hồ sơ |
| DELETE | /me/profiles/{id} | PATIENT | Chỉ xóa được hồ sơ chưa có lịch hẹn hoặc bệnh án (409 nếu đã có); không xóa hồ sơ SELF |

#### 3.2. Đặt, hủy, đổi lịch

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| POST | /appointments | PATIENT | Tạo lịch cho hồ sơ mình quản lý |
| GET | /me/appointments | PATIENT | Lịch sắp tới và lịch sử, lọc status, profileId, from, to |
| GET | /appointments/{id} | PATIENT | Chi tiết lịch (chỉ lịch của mình) |
| POST | /appointments/{id}/cancel | PATIENT | Hủy lịch. Kiểm tra hạn hủy; nếu đã thanh toán thì tạo refund theo chính sách |
| POST | /appointments/{id}/reschedule | PATIENT | Đổi lịch |

Sau khi thanh toán thành công lịch chuyển CONFIRMED. Nếu bật require_doctor_confirm thì lịch giữ PENDING cho tới khi bác sĩ hoặc lễ tân xác nhận.

#### 3.3. Thanh toán

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| POST | /appointments/{id}/payments | PATIENT | Chuẩn bị thanh toán SePay. Trình duyệt gửi form POST chứa `checkoutFields` đã ký tới `paymentUrl`. |
| GET | /payments/{id} | PATIENT | Trạng thái giao dịch; frontend gọi lại sau khi người dùng quay về từ cổng |
| GET | /me/payments | PATIENT | Lịch sử thanh toán và hoàn tiền |

Browser return: `GET /payments/callback/sepay/success`, `/payments/callback/sepay/error`, `/payments/callback/sepay/cancel` (chỉ redirect về frontend, không cập nhật trạng thái). IPN server-to-server: `POST /payments/ipn/sepay` nhận JSON và xác thực `X-Secret-Key`, mã hóa đơn, số tiền, tiền tệ và trạng thái giao dịch trước khi cập nhật. Cấu hình IPN URL này trong merchant SePay.

#### 3.4. Hồ sơ y tế, đánh giá, thông báo, tư vấn AI

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET | /me/medical-records | PATIENT | Danh sách kết quả khám, lọc theo profileId |
| GET | /medical-records/{id} | PATIENT | Chẩn đoán, đơn thuốc, danh sách file; chỉ hồ sơ thuộc tài khoản |
| GET | /medical-records/{id}/prescription | PATIENT | Tải đơn thuốc dạng PDF |
| GET | /attachments/{id}/download | PATIENT, DOCTOR | Tải file xét nghiệm; kiểm tra quyền rồi trả stream hoặc link ký có hạn |
| POST | /appointments/{id}/review | PATIENT | Đánh giá bác sĩ (rating 1 đến 5, comment). Chỉ khi lịch COMPLETED và chưa đánh giá |
| GET | /me/notifications | Đăng nhập | Danh sách thông báo trong app, lọc unread |
| GET | /me/notifications/unread-count | Đăng nhập | Số thông báo chưa đọc |
| POST | /me/notifications/{id}/read | Đăng nhập | Đánh dấu đã đọc |
| POST | /me/notifications/read-all | Đăng nhập | Đánh dấu đọc tất cả |
| POST | /ai/specialty-advice | PATIENT | Gửi symptoms và requestId (UUID). Lượt đầu có thể kèm profileId mẫu. Lượt sau dùng conversationId và version. Trả trạng thái, tin nhắn, khoa, emergencyWarning và giờ trống. |
| GET | /me/ai/profiles | PATIENT | Liệt kê hồ sơ mẫu thuộc tài khoản và được phép dùng cho AI. |
| GET | /me/ai/conversations?page=0 | PATIENT | Lịch sử theo tài khoản, 20 cuộc mỗi trang, mới nhất trước. |
| GET | /me/ai/conversations/{id} | PATIENT | Xem tin nhắn, số lượt hỏi và các lựa chọn còn trống. |
| GET | /me/ai/conversations/{id}/availability | PATIENT | Cập nhật lịch trống cho khoa đã gợi ý. |
| DELETE | /me/ai/conversations/{id} | PATIENT | Xóa cuộc trò chuyện của chính mình cùng tin nhắn. Giữ nguyên lịch khám. |

**Trợ lý chọn khoa cho đồ án.** Xem [hướng dẫn cấu hình và kiểm thử chatbot](docs/ai-chatbot-demo.md). Chỉ dùng tình huống giả lập. Đặt `GROQ_API_KEY` ở backend,đăng nhập bằng tài khoản bệnh nhân. Nếu muốn chọn hồ sơ mẫu, khai báo thêm `AI_DEMO_PROFILE_IDS`.

### 4. Bác sĩ

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET | /doctor/me | DOCTOR | Hồ sơ nghề nghiệp của mình |
| PUT | /doctor/me | DOCTOR | Cập nhật specialtyId, experienceYears, bio, avatarUrl |
| GET | /doctor/schedules | DOCTOR | Ca làm việc theo from, to |
| POST | /doctor/schedules | DOCTOR | Đăng ký ca với workDate, shiftStart, shiftEnd, slotMinutes; hệ thống sinh slot |
| PUT | /doctor/schedules/{id} | DOCTOR | Sửa ca; 409 nếu đã có lịch hẹn trong ca |
| DELETE | /doctor/schedules/{id} | DOCTOR | Hủy ca; 409 nếu đã có lịch hẹn |
| POST | /doctor/schedules/day-off | DOCTOR | Đăng ký ngày nghỉ với workDate, note. Đóng các slot trống; nếu đã có lịch hẹn thì trả danh sách lịch bị ảnh hưởng để lễ tân hoặc Admin xử lý |
| GET | /doctor/appointments | DOCTOR | Lịch khám theo ngày hoặc tuần (date, view, status) |
| POST | /doctor/appointments/{id}/confirm | DOCTOR | Xác nhận lịch (khi bật chế độ duyệt) |
| POST | /doctor/appointments/{id}/reject | DOCTOR | Từ chối lịch, body reason; hoàn tiền nếu đã thanh toán |
| POST | /doctor/appointments/{id}/start | DOCTOR | Bắt đầu khám, chuyển IN_PROGRESS |
| PUT | /doctor/appointments/{id}/medical-record | DOCTOR | Tạo hoặc cập nhật kết quả khám: triệu chứng, chẩn đoán, dặn dò, ngày tái khám, danh sách đơn thuốc |
| POST | /doctor/appointments/{id}/complete | DOCTOR | Hoàn thành khám; yêu cầu đã có bệnh án |
| GET | /doctor/patients/{profileId}/appointments | DOCTOR | Lịch sử lịch hẹn của hồ sơ; chỉ trả dữ liệu nếu hồ sơ từng có lịch với bác sĩ đang đăng nhập |
| POST | /doctor/appointments/{id}/no-show | DOCTOR | Đánh dấu bệnh nhân không đến |
| POST | /doctor/appointments/{id}/follow-up | DOCTOR | Tạo lịch tái khám với slotId cho cùng hồ sơ bệnh nhân |
| POST | /doctor/medical-records/{id}/attachments | DOCTOR | Tải file lên (multipart), chỉ nhận PDF, JPG, PNG, giới hạn dung lượng |
| DELETE | /doctor/attachments/{id} | DOCTOR | Xóa file đính kèm do mình tải lên |
| GET | /doctor/patients/{profileId} | DOCTOR | Hồ sơ và tiền sử của bệnh nhân; chỉ khi giữa hai bên có lịch hẹn |
| GET | /doctor/patients/{profileId}/medical-records | DOCTOR | Lịch sử khám của bệnh nhân đó |
| GET | /doctor/reviews | DOCTOR | Đánh giá của bệnh nhân về mình |

### 5. Nhân viên lễ tân

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET | /reception/appointments | RECEPTIONIST | Toàn bộ lịch hẹn, lọc doctorId, specialtyId, date, status, q |
| POST | /reception/appointments | RECEPTIONIST | Đặt lịch hộ bệnh nhân (qua điện thoại hoặc tại quầy) với patientProfileId, slotId, serviceId, reason |
| POST | /reception/appointments/{id}/cancel | RECEPTIONIST | Hủy hộ |
| POST | /reception/appointments/{id}/reschedule | RECEPTIONIST | Đổi lịch hộ với newSlotId |
| POST | /reception/appointments/{id}/confirm | RECEPTIONIST | Xác nhận lịch PENDING |
| POST | /reception/appointments/{id}/reject | RECEPTIONIST | Từ chối lịch PENDING |
| POST | /reception/appointments/{id}/payments/cash | RECEPTIONIST | Ghi nhận thanh toán tiền mặt tại quầy |
| POST | /reception/appointments/{id}/check-in | RECEPTIONIST | Check-in, cấp queueNumber, chuyển CHECKED_IN |
| POST | /reception/appointments/{id}/no-show | RECEPTIONIST | Đánh dấu bệnh nhân không đến |
| GET | /reception/queue | RECEPTIONIST | Hàng chờ theo doctorId và date |
| GET | /reception/doctors/{doctorId}/affected-appointments | RECEPTIONIST | Lịch bị ảnh hưởng khi bác sĩ nghỉ đột xuất vào date |
| POST | /reception/appointments/{id}/reassign | RECEPTIONIST | Đổi bác sĩ hoặc dời giờ với newDoctorId, newSlotId; tự gửi thông báo cho bệnh nhân |
| GET | /reception/patients | RECEPTIONIST | Tìm hồ sơ theo tên, số điện thoại, mã hồ sơ (q) |
| POST | /reception/patients | RECEPTIONIST | Tạo nhanh hồ sơ cho bệnh nhân vãng lai (không có tài khoản) |
| GET | /reception/patients/{id} | RECEPTIONIST | Thông tin hành chính của hồ sơ |
| PUT | /reception/patients/{id} | RECEPTIONIST | Cập nhật thông tin hành chính |

Các API của lễ tân chỉ trả thông tin hành chính của bệnh nhân (DTO hành chính), không trả chẩn đoán, đơn thuốc hay kết quả xét nghiệm.

### 6. Quản trị viên

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET, POST | /admin/specialties | ADMIN | Danh sách, thêm chuyên khoa |
| PUT, PATCH | /admin/specialties/{id} | ADMIN | Sửa chuyên khoa, bật hoặc tắt active |
| GET, POST | /admin/services | ADMIN | Danh sách, thêm dịch vụ và giá |
| PUT, PATCH | /admin/services/{id} | ADMIN | Sửa dịch vụ, đổi giá, bật hoặc tắt active |
| GET | /admin/users | ADMIN | Tìm tài khoản theo role, status, q |
| GET | /admin/doctors | ADMIN | Danh sách bác sĩ, lọc specialtyId, keyword, active; phân trang với page (bắt đầu từ 0), size (mặc định 10), sắp xếp ID giảm dần |
| POST | /admin/doctors | ADMIN | Tạo tài khoản bác sĩ cùng hồ sơ bác sĩ trong một transaction |
| PUT | /admin/doctors/{id} | ADMIN | Sửa hồ sơ bác sĩ, kích hoạt hoặc ẩn khỏi danh sách |
| POST | /admin/staff | ADMIN | Tạo tài khoản lễ tân hoặc Admin |
| PATCH | /admin/users/{id}/status | ADMIN | Khóa hoặc mở khóa tài khoản (khóa thì thu hồi mọi refresh token) |
| POST | /admin/users/{id}/reset-password | ADMIN | Đặt lại mật khẩu cho tài khoản |
| PUT | /admin/users/{id}/role | ADMIN | Gán hoặc thu hồi role |
| GET | /admin/appointments | ADMIN | Xem toàn bộ lịch hẹn, lọc doctorId, specialtyId, status, from, to; phân trang bằng page, size (tối đa 100 bản ghi/trang) |
| POST | /admin/doctors/{id}/day-off | ADMIN | Điều chỉnh lịch khi bác sĩ nghỉ đột xuất: đóng slot, trả danh sách lịch bị ảnh hưởng, gửi thông báo |
| PUT | /admin/schedules/{id} | ADMIN | Sửa ca làm việc của bất kỳ bác sĩ nào |
| GET | /admin/refunds | ADMIN | Danh sách yêu cầu hoàn tiền, lọc status; phân trang page, size |
| GET | /admin/dashboard | ADMIN | Dữ liệu tổng hợp: số lịch hẹn, tỷ lệ hủy/vắng, theo trạng thái/chuyên khoa, doanh thu và hoàn tiền; lọc from, to |
| GET | /admin/config | ADMIN | Danh sách cấu hình hệ thống |
| PUT | /admin/config/{key} | ADMIN | Sửa cấu hình (thời điểm nhắc, hạn hủy hoặc đổi lịch, thời gian giữ slot, chính sách hoàn tiền) |
| GET | /admin/audit-logs | ADMIN | Tra cứu theo accountId, patientProfileId, action, from, to; phân trang page, size, mới nhất trước |

### 7. Callback thanh toán và job nền

Callback từ cổng thanh toán không dùng JWT mà xác thực bằng chữ ký của cổng:

| Method | Đường dẫn | Vai trò | Mô tả |
| --- | --- | --- | --- |
| GET, POST | /payments/callback/{gateway} | Công khai (xác thực chữ ký) | Nhận kết quả giao dịch. Xử lý idempotent theo txn_ref, kiểm tra số tiền khớp, PAID thì lịch chuyển CONFIRMED, slot BOOKED và tạo thông báo |

Các job chạy nền, không có endpoint:

| Job | Chu kỳ | Việc làm |
| --- | --- | --- |
| Nhả slot quá hạn thanh toán | Mỗi phút | Lịch PENDING quá hold_expires_at chuyển CANCELLED (PAYMENT_TIMEOUT), slot về AVAILABLE |
| Nhắc lịch | Mỗi 5 phút | Gửi thông báo tới hạn theo reminder_hours_before (24 giờ và 2 giờ), tránh gửi trùng nhờ ràng buộc UNIQUE |
| Sinh slot | Hằng ngày | Sinh slot cho khoảng 30 ngày tới từ work_schedule |
| Gửi email | Liên tục (async) | Gửi thông báo EMAIL có thử lại khi lỗi |
| Dọn token | Hằng ngày | Xóa refresh_token và verification_token đã hết hạn |

### Cấu hình SePay Sandbox

Thiết lập `SEPAY_CHECKOUT_URL` (mặc định `https://pay-sandbox.sepay.vn/v1/checkout/init`), `SEPAY_MERCHANT_ID`, `SEPAY_SECRET_KEY`, `SEPAY_IPN_SECRET_KEY`, `SEPAY_SUCCESS_URL`, `SEPAY_ERROR_URL`, `SEPAY_CANCEL_URL` và `SEPAY_IPN_URL` qua biến môi trường. Hoàn tiền tự động cần thêm `SEPAY_API_BASE_URL` (mặc định `https://userapi-sandbox.sepay.vn/v2`), `SEPAY_API_TOKEN`, `SEPAY_BANK_ACCOUNT_ID` và tùy chọn `SEPAY_REFUND_POLL_MS` (mặc định 30000). Lấy API token trong SePay Test Mode và ID tài khoản từ API tài khoản ngân hàng SePay. Hệ thống tự gửi các yêu cầu REQUESTED và đối soát PROCESSING. URL IPN và callback phải truy cập công khai từ Internet; dùng tunnel khi phát triển local. Không commit secret vào repository.

Backend cũng đọc file `.env` khi chạy từ thư mục gốc hoặc `backend`. Trong cấu hình IPN của SePay Sandbox, chọn `SECRET_KEY`, nhập URL công khai tới `/payments/ipn/sepay` và đặt `SEPAY_IPN_SECRET_KEY` bằng khóa đã cấu hình ở SePay. Các URL thành công, lỗi và hủy có thể trỏ tới `/payments/callback/sepay/success`, `/payments/callback/sepay/error` và `/payments/callback/sepay/cancel` trên backend công khai. Backend chuyển trình duyệt về frontend qua `APP_FRONTEND_URL` (mặc định `http://localhost:5173`). Khởi động lại backend sau khi cập nhật cấu hình.

