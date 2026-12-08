# Tiến độ

Chi tiết lối chơi xem [docs/DESIGN.md](docs/DESIGN.md).

## Màn 1

- [x] Engine 960×540, camera cuộn ngang, 5 lớp nền parallax vẽ bằng code.
- [x] Map màn 1 dài 13 700, đi theo đường thật trong trường. 3 tầng bục, hố sửa đường, 3 bảng Điểm danh, 5 Điểm cộng đặt ở chỗ phải leo trèo.
- [x] Chạy, nhảy giữ phím, nhảy đôi, dash, cúi, nhảy xuống bục.
- [x] Bắn 8 hướng, khóa hướng, parry, thẻ Định lý và 4 vũ khí có sẵn để chọn trước mỗi màn.
- [x] Màn hướng dẫn trong giảng đường, có bài parry riêng. Màn 1 có 18 vật hồng xếp thành chuỗi để parry.
- [x] 5 loại quái và mini-boss Ma trận 3×3.
- [x] Boss TV CRT, 4 phase. Đòn ngoặc { } thành cái lồng khép lại, thoát ra bằng 2 vật hồng.

## Giao diện và hệ thống

- [x] Tiêu đề, menu, chọn môn thi, chọn trang bị, tạm dừng, bảng điểm, cài đặt, đổi phím.
- [x] Âm thanh và 4 bản nhạc chiptune tổng hợp bằng code.
- [x] Lưu tiến độ ngay khi nhặt Điểm cộng, qua màn hay đổi cài đặt.
- [x] Cảnh cáo thay mạng: 3 lần hồi sinh, mỗi lần một tiếng chuông. Lần thứ tư là quyết định đuổi học.
- [x] Điểm danh và Điểm tích cực hồi 1 tim. Cảnh chết có hồn ma bay lên.
- [x] 7 nội tại thay cho bùa. "Học bá" và "Quan hệ hơn tiền tệ" phải qua cả 3 màn mới mở.
- [x] Truyện tranh: mở đầu mỗi màn, gọi điện cho bố, về quê trồng rau nuôi cá.
- [x] Kết ẩn: trận thầy GOAT và lễ nhậm chức hiệu phó.
- [x] Dev setting: mở khóa hết, nút thử kết ẩn.
- [x] Đóng gói thành 1 file exe chạy luôn, không cần cài.

## Màn 2

- [x] Map đêm mưa dài khoảng 13 400, có chớp và sấm.
- [x] Bục đồ thị sin, bục lim, dây phơi, vũng nước trơn.
- [x] 5 loại quái giải tích, mini-boss Chuỗi Taylor, boss Casio fx-570 4 phase.

## Màn 3

- [x] Map lúc bình minh dài 13 600: sân trường, 2 phòng thí nghiệm, hành lang, mái nhà.
- [x] Băng chuyền, lò xo, con lắc, nam châm, phòng trọng lực ngược, gió.
- [x] 5 loại quái vật lý, mini-boss Con lắc Newton.
- [x] Boss Cây táo Newton có ba pha gồm Táo rơi, Trọng lực đảo và Gió thu.
- [x] Lễ tốt nghiệp sau khi qua màn.

## Cân bằng lại mini-boss

- [x] Mini-boss Màn 2 và Màn 3 dời lên giữa màn, cách boss xa hơn.
- [x] Con lắc Newton chạy trên thanh ray, thả bi, dây giãn, quét cả ray.
- [x] Chuỗi Taylor lao thẳng vào người chơi, đốt đứt văng ra; đầu cuối bắn nốt hoặc giẫm lên.

## Kiểm tra

Bot tự chơi và bài kiểm tra menu nằm trong `tests/`, chạy bằng `.\tools\run-tests.ps1`.
