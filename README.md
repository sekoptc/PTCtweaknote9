# PTCtweaknote9 (v1.0.0)

Ứng dụng tối ưu hóa viết riêng cho **Samsung Galaxy Note9 (`SM-N960N` / `crownlte`, Exynos 9810)** chạy **DuhanROM V5.3 (One UI 8.0 / Android 16)**, kernel **`4.9.337-DS-ACK-V1.16-N960N-KSU`** và **KernelSU Next 3.4.2**.

## Tính năng chính
- **Khóa sáng chống hạ nhiệt (`BrightnessGuardService`):** giữ nguyên độ sáng thủ công để tránh xanh màn dù máy nóng, **tự động nhả khóa khi pin ≤ 5%**.
- **Mở nhanh `SDHMS Thermal Limit`:** 1 chạm mở thẳng trang hệ thống Samsung để tắt *Brightness Limit*.
- **Lớp phủ đen (`DimmerOverlayService`):** phủ đen 0–85% dịu mắt ban đêm khi giữ sáng phần cứng cao + nút nhanh **Quick Settings Tile** (`Lớp phủ đen`, `Khóa sáng Note9`).
- **Tối ưu Exynos 9810 + One UI 8.0 (6GB RAM):** 3 profile (*Cân bằng & Pin*, *Siêu tiết kiệm pin*, *Chơi game nhẹ*), kiềm xung nhân M3, tối ưu GPU Mali-G72, VM/zRAM 6GB, Deep Doze, GMS wake lock, animation 0.5x, TCP BBR, DNS Cloudflare, dọn RAM, ART `bg-dexopt-job`, `fstrim`.
- **Tự dò kernel (`KernelProbe`)**, **tự áp lại khi khởi động lại (`BootReceiver`)**, **song ngữ Việt/Anh**, và **sao lưu gốc + nút Hoàn tác về mặc định**.

## Cách tự build file APK bằng GitHub Actions (không cần máy tính mạnh)
1. Đăng nhập GitHub và tạo một repo mới (để **Private** hay **Public** đều được).
2. Giải nén file `PTCtweaknote9-v1.0.0.zip` ra máy tính hoặc điện thoại.
3. Trong repo GitHub mới tạo, chọn **Add file → Upload files**, tải toàn bộ file & thư mục bên trong `PTCtweaknote9/` lên (bao gồm cả thư mục `.github/workflows/build.yml`) rồi bấm **Commit changes**.
4. Chuyển sang tab **Actions** trên GitHub → chọn workflow **Build PTCtweaknote9 APK** (đợi khoảng 1 phút cho hiện dấu tích xanh ✓).
5. Bấm vào lượt build vừa xong → kéo xuống mục **Artifacts** → tải **`PTCtweaknote9-v1.0.0`** về, giải nén lấy file `.apk` rồi cài vào máy và cấp quyền trong **KernelSU Next**!
