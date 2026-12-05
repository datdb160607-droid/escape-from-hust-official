# Escape from HUST

Game chạy-bắn và đánh boss kiểu Cuphead, lấy bối cảnh Đại học Bách khoa Hà Nội. Ba màn là ba môn thi: Nhập môn Lập trình, Giải tích 1 và Vật lý đại cương. Thiết kế ở [docs/DESIGN.md](docs/DESIGN.md), tiến độ ở [PROGRESS.md](PROGRESS.md).

## Chạy game

Cần JDK 25 (dự án dùng bản portable ở `..\tools\jdk-25.0.5.1+2`).

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out Main
```

Chạy kiểm tra: `.\tools\run-tests.ps1`.

Game mở vào màn tiêu đề → menu → chọn môn thi. Tiến độ, Điểm cộng, đồ đã mua và cài đặt được lưu trong `save.json` cạnh thư mục chạy (xóa file này để chơi lại từ đầu).

Tham số cho người phát triển: `--windowed` chạy trong cửa sổ, `--level1` vào thẳng màn 1, `--level2` vào thẳng màn 2, `--level3` vào thẳng màn 3, `--boss` vào thẳng trận boss, `--easy` mức Thường, `--talent` chế độ Lớp tài năng. F11 bật/tắt toàn màn hình.

## Đóng gói thành một file .exe

```powershell
.\tools\package.ps1 -Version 1.3.0
```

Tạo `dist\EscapeFromHUST-1.3.0.exe` (khoảng 29 MB, đã kèm Java): bấm đúp là chơi, không cần cài. Lần mở đầu tiên tự giải nén khoảng 20 giây. Tiến độ lưu ở `%APPDATA%\EscapeFromHUST\save.json`. Script cần JDK 25 và warp-packer đặt trong thư mục `tools` cạnh dự án.

## Phím

| Phím | Việc |
|---|---|
| ← → | chạy |
| ↓ | cúi; ↓ + Z: nhảy xuống xuyên bục |
| Z | nhảy (giữ lâu nhảy cao hơn) |
| Shift | dash (1 lần trên không) |
| X / C / V / Tab | bắn / khóa hướng / chiêu / đổi vũ khí |
| Esc | tạm dừng |

Đổi phím trong Cài đặt → Đổi phím.

Khi đang trong màn, phím `1` đến `6` nhảy tới từng khu, `F3` hiện tọa độ và FPS.
