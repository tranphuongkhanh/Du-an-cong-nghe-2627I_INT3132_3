# Demo trợ lý chọn chuyên khoa

Chatbot phục vụ bài tập với tình huống giả lập. Không dùng để chẩn đoán, kê đơn hay phân loại cấp cứu thực tế. Nút **Gọi 115 (mô phỏng)** chỉ hiển thị thông báo trong cửa sổ trò chuyện.

## Chạy thử

1. Dùng PostgreSQL riêng cho bản demo. Chạy backend theo hướng dẫn chung của dự án. Flyway tạo hai bảng `ai_conversation` và `ai_message` trong V12. Cơ sở dữ liệu mới cần hỗ trợ `btree_gist` theo V1.
2. Tạo tài khoản bệnh nhân mẫu và hai hồ sơ giả lập. Trong khu vực quản trị, chuẩn bị khoa đang hoạt động, dịch vụ và bác sĩ thuộc khoa. Tạo ca làm việc có giờ trống tương lai. Nên có ít nhất hai bác sĩ trong một khoa để thử thứ tự.
3. Đặt các biến dưới đây ở môi trường backend hoặc file `.env` tại thư mục gốc. Không đưa khóa vào mã nguồn hoặc biến `VITE_*`. Dùng danh sách ID hồ sơ giả lập đã kiểm tra. Để trống danh sách nếu chỉ demo bằng tin nhắn.
4. Khởi động lại backend bằng `.\mvnw.cmd spring-boot:run` trong `backend`. Chạy `npm run dev` trong `frontend`. Đăng nhập bằng tài khoản bệnh nhân, mở **Tư vấn AI** ở góc dưới bên phải.

| Biến | Ý nghĩa |
| --- | --- |
| `GROQ_API_KEY` | Khóa từ [Groq Console](https://console.groq.com/keys). Khi thiếu khóa, có thể đặt lịch thủ công. |
| `GROQ_MODEL` | Mặc định `openai/gpt-oss-20b`. Mô hình phải hỗ trợ [JSON theo cấu trúc nghiêm ngặt](https://console.groq.com/docs/structured-outputs). |
| `GROQ_TIMEOUT_SECONDS` | Thời gian chờ mỗi lần gọi, mặc định 25 giây. |
| `AI_DEMO_PROFILE_IDS` | Danh sách ID phân cách bằng dấu phẩy, chẳng hạn `12,15` nếu đó là hồ sơ mẫu đã kiểm tra. Máy chủ còn kiểm tra chủ sở hữu. |

## Luồng dữ liệu

React gửi tin nhắn đến Spring Boot. Backend kiểm tra quyền, giới hạn câu hỏi và các dấu hiệu khẩn cấp mẫu. Với lượt cần AI, backend gọi trực tiếp Groq theo ngữ cảnh cuộc trò chuyện hiện tại và danh mục khoa đang hoạt động. Nếu có hồ sơ mẫu, chỉ thêm tuổi tính từ ngày sinh, giới tính, dị ứng và tiền sử. Ngày 01/01/2000 có thể là giá trị mặc định khi đăng ký, nên bản demo bỏ qua tuổi trong trường hợp đó.

Không nhập tên thật, thông tin liên hệ, số giấy tờ hoặc bệnh sử thật. Bộ lọc văn bản chỉ xử lý được một số mẫu nhận diện. Nội dung nhập được lưu trong PostgreSQL đến khi chủ tài khoản xóa. Xóa lịch sử trong ứng dụng không điều khiển [chính sách lưu dữ liệu của Groq](https://console.groq.com/docs/your-data).

| Trạng thái | Hành vi |
| --- | --- |
| `ASK` | Hỏi thêm một câu. Khi tiếp tục cuộc tư vấn, gửi lại `conversationId` và `version` gần nhất. |
| `RECOMMEND` | Backend xác minh mã khoa rồi chọn tối đa ba bác sĩ theo giờ trống sớm nhất toàn khoa. |
| `INSUFFICIENT` | Hướng dẫn liên hệ nhân viên y tế. Không có câu hỏi thứ tư. |
| `EMERGENCY` | Dừng hỏi, chỉ hiện cảnh báo và thao tác mô phỏng. Quy tắc minh họa có thể bỏ sót hoặc nhận diện nhầm. |

Mỗi lượt có một `requestId` UUID. Khi thử lại cùng tin nhắn sau lỗi kết nối, dùng cùng mã. Lịch sử có thể tiếp tục khi đang hỏi dở. Dùng **Tư vấn mới** khi đổi người. Lịch trống được lấy lại khi mở kết quả cũ. Chỉ khi xác nhận trên biểu mẫu, quy trình đặt lịch hiện có mới giữ chỗ và chuyển sang bước thanh toán.

## Khi gửi tin nhắn bị lỗi

Trình duyệt giữ nguyên nội dung chưa gửi thành công. Có thể nhấn gửi lại cùng tin nhắn. Máy chủ dùng lại mã yêu cầu để tránh ghi trùng và chỉ tăng bộ đếm câu hỏi khi ghi thành công.

Trong console Spring Boot, tìm dòng `Groq HTTP` tại thời điểm xảy ra lỗi. Dòng này ghi trạng thái HTTP, mã lỗi và số lần thử, không ghi khóa hoặc nội dung trao đổi. Đối chiếu với [mã lỗi của Groq](https://console.groq.com/docs/errors).

- Với 401 hoặc 403, kiểm tra khóa và quyền dùng mô hình ở backend. Sau khi sửa biến môi trường, khởi động lại Spring Boot.
- Với 429, kiểm tra hạn mức và chờ trước khi gửi lại. Với 413, rút gọn nội dung.
- Với 422, lỗi `json_validate_failed`, `tool_use_failed` hoặc một số lỗi máy chủ tạm thời, ứng dụng thử lại tối đa một lần nếu còn đủ thời gian và Groq không yêu cầu chờ. Nếu chưa thành công, có thể gửi lại sau hoặc đặt lịch thủ công.

**Lỗi 400 sau nhiều lượt hỏi.** Khi mô hình cố gọi công cụ ngoài yêu cầu, Groq có thể trả về `tool_use_failed`. Backend đặt [`tool_choice`](https://console.groq.com/docs/api-reference) thành `none` và gửi lịch sử dưới dạng một bản ghi có thứ tự trong dữ liệu đầu vào. Nếu mô hình hỏi lại điều đã trả lời, máy chủ yêu cầu kết luận với số lượt hỏi còn lại bằng 0. Nếu vẫn chưa đủ thông tin, chatbot hướng dẫn liên hệ nhân viên y tế.

## Kiểm thử lặp lại

Trong `frontend`, chạy `npm run build`. Trong `backend`, chạy `.\mvnw.cmd clean test` với cấu hình cơ sở dữ liệu thử nghiệm. Bộ test tích hợp AI chỉ bật khi chủ động đặt `AI_TEST_DATABASE=disposable`. Hãy dùng một database PostgreSQL thử nghiệm riêng, đã cấu hình được Flyway và không có dữ liệu thật. Không dùng cờ đó trên database làm việc.

Đặt `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` trỏ vào database tạm. Đặt `AI_DEMO_PROFILE_IDS=810001` cho bộ dữ liệu trong `backend/src/test/resources/ai-demo.sql`. Mỗi bài kiểm thử tích hợp tự tạo dữ liệu và hoàn tác giao dịch sau khi chạy. Chỉ bật thêm `AI_TEST_LIVE=true` nếu muốn gửi tình huống giả lập đến Groq bằng khóa đã cấu hình. Kết quả mô hình có thể thay đổi, kiểm thử thật có thể tiêu tốn hạn mức.

## Kịch bản trình bày

| Thao tác | Kết quả cần kiểm tra |
| --- | --- |
| Bỏ qua hồ sơ, nhập tình huống giả lập | Trò chuyện ngay. Biểu mẫu yêu cầu chọn người trước khi xác nhận. |
| Chọn hồ sơ mẫu rồi nhấn **Đặt lịch ngay** | Hiện đúng người, khoa, bác sĩ, ngày, giờ. Vẫn đổi được trước khi gửi. |
| Cung cấp thông tin mơ hồ | Hỏi tối đa ba lượt kể cả khi mở lại từ lịch sử. |
| Gõ “Đột ngột khó nói” ở đầu hoặc cuối | Thấy cảnh báo. Nút mô phỏng không mở ứng dụng gọi điện. |
| Tài khoản khác đặt mất giờ đã gợi ý | Tải lại giờ, thông báo thay đổi và cho phép chọn lại. |
| Xóa hội thoại rồi đăng nhập lại | Hội thoại đã xóa không xuất hiện. Lịch khám vẫn còn. |
| Thiếu khóa, mất mạng hoặc Groq hết hạn mức | Báo lỗi rõ ràng. Có thể chuyển sang đặt lịch thủ công. |

## Kết quả kiểm tra khi triển khai

- Maven chạy thành công 30 bài kiểm thử, gồm 18 bài cho chatbot. Kiểm thử tích hợp dùng PostgreSQL 16 tạm và chạy đủ 12 migration. Hai tình huống dùng Groq thật với dữ liệu giả lập gồm trả lời “không” sau hai câu hỏi và nhận gợi ý để đặt lịch.
- Bản build React qua TypeScript và Vite. Vite cảnh báo gói JavaScript chính vượt 500 kB. Mã chatbot được tải dưới dạng gói riêng.
- Trên Chrome, tài khoản thử nghiệm chọn hồ sơ mẫu, nhận gợi ý từ Groq và mở biểu mẫu với bác sĩ thứ 31 có giờ sớm nhất. Backend tạo lịch thử thành công. Mở lại lịch sử cho thấy giờ đã giữ không còn trong danh sách.
- Kiểm thử giao diện với API giả lập xác nhận trường hợp bỏ qua hồ sơ, giờ vừa hết, xem và xóa lịch sử, cùng cảnh báo mô phỏng ở kích thước 390 × 844. Đây là kiểm thử chức năng phần mềm với dữ liệu giả lập, chưa đánh giá độ chính xác y khoa.
