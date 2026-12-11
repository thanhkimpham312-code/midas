# MIDAS — Lời Nguyền Hoàng Kim v0.5.0

**Minecraft Java 1.21.11 • Fabric Loader 0.19.5 • Fabric API 0.141.6+1.21.11**

## Cách dùng
1. Chế tạo Găng Tay Midas, đặt vào **ô tay phụ** (phím F).
2. Không cần cầm ở tay chính: găng tay **ẩn khi nhân vật cầm**, nhưng vẫn có biểu tượng trong túi đồ/ô phụ.
3. **Đi trên mặt đất:** hàng khối dưới chân và ngay phía trước biến thành vàng **rộng đúng 3 khối** theo hướng di chuyển.
4. **Đi trên không:** tự tạo cầu vàng rộng **3 khối**.
5. **Nhảy lên:** tự tạo sàn vàng dưới chân để đáp xuống rồi nhảy tiếp, leo lên cao liên tục.
6. **Chuột phải** với găng tay ở ô phụ:
   - Nhắm khối bình thường (bao gồm khối có đồ như rương) → biến thành khối vàng. Đồ chứa trong rương sẽ rơi ra ngoài.
   - Nhắm vào nước/lava → thay khối chất lỏng bằng vàng.
   - Nhắm động vật, quái vật, người chơi (khi PvP cho phép), thuyền hoặc vật thể → biến thành khối vàng. Các sinh vật trở thành **khối vàng**, chưa phải tượng giữ nguyên hình.
   - Nhắm vào không khí → tạo một khối vàng mới.
7. **Không giới hạn số lần sử dụng** và không mất độ bền.

### Giới hạn an toàn
- Không thay bedrock và những khối bất hoại, không vượt bảo vệ vùng đất/quyền máy chủ.
- Đường vàng tự động không thay rương hoặc các khối có block entity để tránh mất đồ.
- Người chơi Creative/Spectator được bảo vệ khỏi chuyển hóa; PvP phải được bật.
- Bản build được kiểm tra biên dịch tự động nhưng tính năng gameplay cần thử trực tiếp trong Minecraft.

## Chế tạo
G = khối vàng, N = Nether Star.
```
GGG
GNG
GGG
```

Lệnh thử: `/give @s midas:midas_gauntlet`.

## Build
Dùng Java 25 và Gradle 9.7.1: `gradle clean build --no-daemon`.
JAR: `build/libs/midas-fabric-0.5.0.jar`.
Trên GitHub: Actions → Build Midas Fabric Mod → lần build thành công → Artifacts.
