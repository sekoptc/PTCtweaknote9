# PTCtweaknote9 v3.0.0 — Cosmic AMOLED (Exynos 9810 / DuhanROM V5.3)

Ứng dụng tối ưu hóa chuyên biệt cho **Samsung Galaxy Note9 (`SM-N960N` / `crownlte`)** chạy **DuhanROM V5.3 (One UI 8.0 / Android 16)**, kernel **`4.9.337-DS-ACK-V1.16-N960N-09.12.2026-KSU`**, hỗ trợ cả **Root (KernelSU Next)** và **ADB Shizuku**.

## Điểm mới ở v3.0.0
- **Giao diện Cosmic AMOLED + Chế độ Sáng/Tối**: Sửa lỗi header đè thanh trạng thái (`WindowInsets` trên Android 16) và thay công tắc mặc định bằng **`NeonToggle` tương phản cao**.
- **Logo & Splash tím Lavender**: Mặt lưng Galaxy Note9 màu tím lavender kèm cụm camera ngang, cảm biến vân tay, điểm nhấn S Pen và chữ **PTC**.
- **Thanh tiến độ trực tiếp (%)**: Cho dọn RAM sâu, quét & dọn rác hệ thống, biên dịch ART, TRIM UFS, áp Profile, bật/tắt công tắc và Hoàn tác mặc định.
- **System Monitor nâng cấp**: Nhiệt CPU, nhiệt & % pin, **mức tiêu thụ/sạc (`mA` / `W`)**, RAM khả dụng, **% tải CPU**, **% tải GPU Mali-G72** và xung nhịp A55/M3.
- **Tối ưu sâu & tách riêng mục `[Mạnh tay]`**:
  - Chế độ **Cân bằng & Pin (mặc định)** giữ mức vừa phải, mượt MXH/giải trí và tiết kiệm pin.
  - Tắt hẳn AOD + tắt thông báo % sạc màn hình khóa + tối ưu sạc nhanh (bảo vệ tuyệt đối **Báo thức**).
  - Giảm độ phân giải từng app (`cmd game set --mode 2 --downscale`) để giảm tải GPU/CPU.
  - Quét Bloatware thực tế trên máy (tự động bảo vệ **Báo thức**, **Galaxy Store**, **Good Lock**, Camera & Notes).

## Cách cập nhật & build APK trên GitHub (không lỗi file cũ)
1. Vào repo GitHub của bạn (`sekoptc/PTCtweaknote9`).
2. **Giữ nguyên thư mục `.github/workflows/build.yml`** (hoặc cập nhật nếu muốn đổi tên file xuất).
3. Mở thư mục `app` cũ → nhấn biểu tượng `...` → **Delete directory** → Commit để xóa sạch file v2 cũ (tránh lỗi `javac`).
4. Giải nén `PTCtweaknote9-v3.0.0.zip` trên máy tính → kéo thả thư mục **`app/`** mới (và `build.gradle`, `gradle.properties`, `settings.gradle`, `README.md`) lên repo → Commit.
5. Vào tab **Actions** → chọn workflow mới chạy xong → tải **`PTCtweaknote9-v3.0.0.apk`** trong mục Artifacts.
