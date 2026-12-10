# MIDAS — Lời Nguyền Hoàng Kim v0.4.0

**Minecraft Java 1.21.11 • Fabric Loader 0.19.5 • Fabric API 0.141.6+1.21.11**

Mod Fabric độc lập với **Găng Tay Midas** dùng vô hạn.

## Tính năng
- **Cầm găng tay và nhảy:** tự tạo khối vàng dưới chân khi nhảy đủ cao. Đáp xuống rồi nhảy tiếp để leo lên bằng tháp vàng.
- **Cầm găng tay đi ra mép vực:** tự tạo cầu vàng phía trước dưới chân, giúp đi trên không.
- Chuột phải vào khối thường: biến thành khối vàng (không phá rương, bedrock, chất lỏng).
- Chuột phải vào sinh vật sống: biến sinh vật thành khối vàng; với người chơi khác phải được phép PvP. Người chơi Creative/Spectator được bảo vệ.
- Chuột phải vào không khí: tạo vàng lơ lửng phía trước; Shift + chuột phải khi nhảy ưu tiên tạo khối dưới chân.
- Không mất độ bền, không tốn nguyên liệu; các thao tác chuột phải có hồi chiêu ngắn để tránh vô tình bấm liên tục.

**Lưu ý:** Sinh vật hóa thành *khối vàng*, chưa phải tượng giữ nguyên hình dạng.

## Chế tạo
G = khối vàng; N = Nether Star.
```
GGG
GNG
GGG
```

Lệnh thử: `/give @s midas:midas_gauntlet`

## Build
Dùng Java 25 và Gradle 9.7.1: `gradle clean build --no-daemon`.
Tệp đầu ra: `build/libs/midas-fabric-0.4.0.jar`.

Trên GitHub, vào **Actions → Build Midas Fabric Mod → lần chạy thành công → Artifacts** để lấy JAR.

**Trạng thái:** Đang chờ GitHub Actions xác thực biên dịch và chạy thử trong Minecraft.
