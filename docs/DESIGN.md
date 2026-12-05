# Escape from HUST: thiết kế

Game platform chạy-bắn và đánh boss, lối chơi giống Cuphead, lấy bối cảnh Đại học Bách khoa Hà Nội. Viết bằng Java Swing, 1 người chơi, giao diện tiếng Việt. Khung hình logic 960×540, pixel art vẽ bằng code.

## Nhân vật

Sinh viên mặc áo khoác Bách Khoa đỏ `#CD1628`, huy hiệu đỏ vàng (`#F3C309`) ở bắp tay, quần thể thao đen 2 sọc trắng. Sprite ở `assets/hero/`.

- 3 tim (nội tại có thể đổi). Bắn 8 hướng, giữ C để đứng khóa hướng, dash có bất tử ngắn, nhảy đôi.
- Bấm Z trên không là parry: chạm vật màu hồng thì nảy lên, được 1 thẻ và hồi lại nhảy đôi.
- Ba tầng: mặt đất, tầng 2 (cao 100, nhảy một lần là tới), tầng 3 (cao 206, phải đi từ tầng 2 lên). Nhảy đơn cao khoảng 115, nhảy đôi thêm khoảng 77. Bồn cây, ô tô, bàn chắn ngang; mái, ban công, kệ là bục một chiều.
- Thanh 5 thẻ "Định lý" nạp bằng bắn trúng và parry. Mỗi vũ khí có 1 chiêu: tốn 1 thẻ cho bản thường, đủ 5 thẻ (hoặc 3 thẻ với nội tại "Học hành khoa học") cho bản mạnh.

| Vũ khí | Bắn thường | Chiêu |
|---|---|---|
| `+` Cộng (có sẵn) | thẳng, nhanh | dấu cộng khổng lồ xuyên mục tiêu |
| `×` Nhân (có sẵn) | tỏa 3 tia tầm ngắn | bom nổ chéo |
| `∫` Tích phân (mua) | đạn tự tìm | vùng sát thương bám mục tiêu |
| `π` (mua) | vòng ra rồi quay về | vòng tròn quay quanh người chặn đạn |
| `Σ` Tổng (mua) | giữ bắn lâu thì mỗi loạt thêm viên, tối đa 4 | quạt đạn hoặc mưa Σ |

Trước mỗi màn chọn 2 vũ khí (Tab để đổi) và 1 nội tại. Phím mặc định: mũi tên để chạy và ngắm, Z nhảy và parry, X bắn, Shift dash, C khóa hướng, V chiêu, Tab đổi vũ khí, Esc tạm dừng. Đổi phím được trong Cài đặt.

## Nội tại

| Nội tại | Hiệu ứng | Cách có |
|---|---|---|
| 1 Đêm là đủ | trúng đòn: 50% không mất máu, 25% mất 1 tim, 25% mất 2 tim | mua |
| XTTN 1.3 | 4 tim, sát thương giảm 10% | mua |
| Học hành khoa học | 6 ô thẻ, chiêu mạnh chỉ tốn 3 | mua |
| Học sinh nghèo vượt khó | 5 tim, sát thương +25%, chỉ 1 lần hồi sinh | mua |
| Năm đầu, cứ chơi đi | thêm 1 lần hồi sinh, lần thua đầu chỉ "trượt 7 tín" | mua |
| Học bá | parry được mọi loại đạn, chỉ 2 tim | qua cả 3 màn ở mức Khó |
| Quan hệ hơn tiền tệ | ???? (mở đường tới kết ẩn) | qua cả 3 màn ở mức Khó mà không chết lần nào |

## Luật chung

- Mỗi màn có 3 lần hồi sinh ở bảng "Điểm danh" gần nhất, mỗi lần chết là một mức cảnh cáo. Chết lần thứ tư thì bị đuổi học.
- Chạm bảng Điểm danh lần đầu hồi 1 tim. Hạ mini-boss hay boss thì hiện bảng "Điểm tích cực", chạm vào hồi 1 tim.
- Mỗi màn giấu 5 Điểm cộng, qua màn lần đầu được thêm 2. Điểm cộng dùng để mua đồ ở Căng tin và không mất khi chết.
- Ba mức, mức nào boss cũng đủ phase:
  - Thường: boss và mini-boss chậm hơn 15%, nhận thêm 20% sát thương.
  - Khó: đúng như thiết kế.
  - Lớp tài năng (mở khi qua cả 3 màn ở mức Khó): boss và mini-boss trâu hơn khoảng 35%, nhanh hơn 10%. Ở phase cuối, mỗi boss có thêm một đòn riêng: TV "Ctrl + Alt + Del" (ba phím khổng lồ đập xuống, phím Del hồng parry thì TV đơ máy), Casio "Chia cho 0" (laser chạy theo hình số 8), Cây táo "Vạn vật hấp dẫn" (hút người chơi lại gần, táo bay vòng quanh, parry táo vàng để tắt), thầy GOAT "Quyết định đuổi học" (ba tờ quyết định đóng dấu xuống, parry con dấu hồng thì xé hết).
- Bảng điểm sau màn chấm thang 10 theo thời gian, tim còn lại, số lần parry, số thẻ đã dùng và độ khó (Thường 1 điểm, Khó và Lớp tài năng 2 điểm).

## Màn 1: Nhập môn Lập trình

Ban ngày, từ cổng Trần Đại Nghĩa qua đường phượng, khu D, thư viện Tạ Quang Bửu và hồ, dãy C, tới quảng trường C1.

- Quái: số 0 lăn, dấu "+" phi tiêu, phân số ½ (bắn vỡ thành số 1 và số 2), biến "x" nhảy cóc, tháp pháo "÷".
- Mini-boss Ma trận 3×3: 9 ô số bắn riêng từng ô.
- Boss TV CRT (1950 máu). Phase 1 Biên dịch: dòng code bay theo làn, lồng ngoặc { } khép lại (parry vật hồng để thoát), bọ BUG. Phase 2 Runtime Error: cửa sổ lỗi thành bục tạm, vòng lặp bit 0/1, cột stack overflow. Phase 3 màn hình xanh: tia quét, con trỏ chuột, phích cắm "404". Phase 4 FORMAT C: sàn nứt.

## Màn 2: Giải tích 1

Đêm mưa trước kỳ thi, từ cổng Parabol qua hồ Tiền, sân vận động, ký túc xá tới nhà thi đấu.

- Bục đồ thị y = sin x, bục "lim" co lại rồi hiện lại, dây phơi đồ, bậc khán đài, vũng nước làm trượt.
- Quái: lim → (lao tới rồi phanh trước mặt), bầy ε, ∪ nhảy theo parabol, dy/dx bắn theo tiếp tuyến, 0/0.
- Mini-boss Chuỗi Taylor ở sân vận động, giữa màn: con rắn e^x = 1 + x + x²/2 + … bò vòng quanh khán đài, thỉnh thoảng lao thẳng vào người chơi (có vạch báo trước). Chỉ bắn được đốt cuối (màu vàng), đạn trúng chỗ khác thì bật ra. Đốt đứt ra văng về phía người chơi rồi nhảy theo. Còn trơ đầu O(x^n) thì bắn nốt hoặc nhảy giẫm lên đầu.
- Boss Casio fx-570 (2200 máu): COMP, SHIFT SOLVE (laser vẽ đồ thị), Math ERROR (chữ rơi xuống làm bục), Hết pin (đấu trường tối).

## Màn 3: Vật lý đại cương

Môn cuối, lúc bình minh: sân trường, phòng thí nghiệm Cơ học, phòng thí nghiệm Điện từ (mini-boss ngay đầu phòng, rồi tới phòng trọng lực ngược), hành lang rồi lên mái.

- Cơ chế: băng chuyền, lò xo bật, bục treo trên con lắc, nam châm hút hoặc đẩy, phòng trọng lực ngược (đi trên trần), gió ngược trên mái.
- Quái: vector nảy tường, nguyên tử (vỡ hạt nhân thì electron văng ra), lò xo đấm, lăng kính bắn 3 tia phản xạ, ampe kế phóng xung điện dọc sàn.
- Mini-boss Con lắc Newton: 5 quả bi treo trên xe chạy dọc thanh ray trần. Các đòn: lắc va chạm trong lúc xe trượt theo người chơi (cuối lượt đứt dây, bi lăn dọc sàn); thả bi xuống chỗ người chơi đứng (có bóng đỏ báo trước), bi nảy 3 lần; dây giãn cho bi quét sát sàn; nửa máu sau thả 3 bi một lúc và chạy cả thanh ray từ đầu này sang đầu kia. Xe chạy tới đâu thì kệ ở đó cũng không an toàn. Parry quả bi hồng thì cả hàng đứng yên một lúc.
- Boss Cây táo Newton (2600 máu): Táo rơi, Trọng lực đảo (cả mái lật ngược), Gió thu (cành quét, lá xoắn ốc), Đề cuối kỳ (dùng lại đòn của TV và Casio, đáp án A/B/C/D).
- Qua màn: lễ tốt nghiệp, xếp loại theo điểm trung bình 3 màn.

## Kết ẩn

Đeo "Quan hệ hơn tiền tệ" mà dùng hết lần hồi sinh thì có truyện gọi điện cho bố, rồi đấu thầy GOAT trong phòng riêng (3600 máu, 2 phase, thua là đuổi học). Thắng thì có cảnh lễ nhậm chức hiệu phó.

## Giao diện

Tiêu đề, menu chính (Chơi, Hướng dẫn, Cài đặt, Thoát), chọn môn thi bằng 3 thẻ màn, máy bán hàng "Căng tin" ở dưới. Màn hướng dẫn đặt trong giảng đường. Mỗi màn mở đầu bằng một truyện tranh ngắn (Esc để bỏ qua). Âm thanh và nhạc chiptune tổng hợp bằng code. Có 1 ô lưu (`save.json`).
