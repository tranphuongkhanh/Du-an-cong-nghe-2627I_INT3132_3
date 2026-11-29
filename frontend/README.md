# Frontend phòng khám

Giao diện web desktop cho đăng nhập, đăng ký, xác thực email và khôi phục mật khẩu.

## Cấu trúc mã nguồn

```text
src/
├── assets/       # Logo và tài nguyên tĩnh
├── components/   # UI dùng lại
├── pages/        # Các màn hình xác thực
├── layouts/      # Khung trang xác thực
├── hooks/        # Hook phiên đăng nhập và hiển thị mật khẩu
├── context/      # Trạng thái phiên xác thực
├── services/     # HTTP client và API xác thực
├── utils/        # Kiểm tra dữ liệu, xử lý lỗi API
├── constants/    # Đường dẫn và thông tin dùng chung
├── routes/       # Cấu hình route
├── styles/       # CSS toàn cục
├── App.tsx
└── main.tsx
```

## Chạy local

```bash
npm install
npm run dev
```

Vite chạy tại `http://localhost:5173` và chuyển tiếp `/api/*` sang backend tại `http://localhost:8080`. Đặt `VITE_API_BASE_URL` nếu backend dùng địa chỉ khác (ví dụ `http://localhost:8080`).

Tài khoản mới cần xác thực email trước khi đăng nhập. Nếu SMTP chưa cấu hình, backend hiện ghi email xác thực ở log chế độ mock.
