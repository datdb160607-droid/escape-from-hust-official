# Escape from HUST

Game chạy-bắn và đánh boss kiểu Cuphead, lấy bối cảnh Đại học Bách khoa Hà Nội. Ba màn là ba môn thi: Nhập môn Lập trình, Giải tích 1 và Vật lý đại cương. Thiết kế ở [docs/DESIGN.md](docs/DESIGN.md), tiến độ ở [PROGRESS.md](PROGRESS.md).

## Chạy game

Cần JDK 17 trở lên. Chạy lệnh trong thư mục gốc của dự án (thư mục có `src` và `assets`).

Windows (PowerShell):

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out Main
```

macOS / Linux:

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out Main
```

### Mở bằng IDE

Mở đúng thư mục gốc của dự án (nếu giải nén file zip từ GitHub mà ra thư mục lồng nhau thì mở thư mục bên trong).

- VS Code: cài Extension Pack for Java, mở thư mục, bấm Run trên cấu hình "Escape from HUST". Cấu hình nguồn có sẵn trong `.vscode`. Nếu vẫn thấy lỗi đỏ, chạy lệnh "Java: Clean Java Language Server Workspace".
- IntelliJ IDEA: Open thư mục, chọn JDK 17+ khi được hỏi, chạy cấu hình "Escape from HUST".

Các file đặt ở default package nhưng chia theo thư mục cho gọn, nên mỗi thư mục con của `src` là một thư mục nguồn riêng. Đừng thêm dòng `package` vào đầu file.

Chạy kiểm tra: `.\tools\run-tests.ps1`.

Game mở vào màn tiêu đề → menu → chọn môn thi → chọn trang bị. Trước khi vào thi, chọn hai trong bốn vũ khí có sẵn. Tiến độ, Điểm cộng đã nhặt, trang bị và cài đặt được lưu trong `save.json` cạnh thư mục chạy (xóa file này để chơi lại từ đầu).

Tham số cho người phát triển: `--windowed` chạy trong cửa sổ, `--level1` vào thẳng màn 1, `--level2` vào thẳng màn 2, `--level3` vào thẳng màn 3, `--boss` vào thẳng trận boss, `--easy` mức Thường. F11 bật/tắt toàn màn hình.

## Đóng gói thành một file .exe

```powershell
.\tools\package.ps1 -Version 1.3.0
```

Tạo `dist\EscapeFromHUST-1.3.0.exe` (khoảng 36 MB, đã kèm Java và toàn bộ ảnh trong `assets`): bấm đúp là chơi, không cần cài. Lần mở đầu tiên tự giải nén khoảng 20 giây. Tiến độ lưu ở `%APPDATA%\EscapeFromHUST\save.json`. Script cần JDK 25 và warp-packer đặt trong thư mục `tools` cạnh dự án.

## Hình ảnh (`assets/art`)

Toàn bộ hình ảnh trong game (phông nền parallax, quái, boss, hiệu ứng, truyện tranh và cảnh kết) được lưu sẵn dưới dạng PNG trong `assets/art` (gồm các sprite sheet kèm file `.txt` chỉ tọa độ và khung hoạt ảnh 60 fps). Game chỉ tải ảnh từ thư mục này khi chạy, không vẽ lại bằng code.

## Phím

| Phím | Việc |
|---|---|
| ← → | chạy |
| ↑ / V | khi chạy và bắn, giữ ↑ để bắn chéo lên hoặc V để bắn thẳng lên |
| ↓ | cúi người trên mặt đất, kể cả khi đang bắn. Trên không hoặc khi giữ C để khóa hướng, dùng ↓ + Z để bắn xuống. Thêm ← hoặc → để bắn chéo xuống. Dùng ↓ + Space để nhảy xuyên bục |
| Space | nhảy (giữ lâu nhảy cao hơn) |
| Shift | dash (1 lần trên không) |
| Z / C / X / Tab | bắn / khóa hướng / chiêu / đổi vũ khí |
| Esc | tạm dừng |

Đổi phím trong Cài đặt → Đổi phím.

Khi đang trong màn, phím `1` đến `6` nhảy tới từng khu, `F3` hiện tọa độ và FPS.
