# MIDAS — Lời Nguyền Hoàng Kim v0.6.1

**Minecraft Java 1.21.11 • Fabric Loader 0.19.5 • Fabric API 0.141.6+1.21.11**

## Cách chơi
1. Đặt **Găng Tay Midas** vào ô tay phụ (phím F). Găng tay ẩn trên tay nhân vật, nhưng vẫn có biểu tượng trong túi đồ.
2. **Đi trên đất:** mặt đất tự biến thành đường vàng **rộng 3 block**.
3. **Khối không đầy đủ:** Khi đi trên slab, cầu thang, thảm, tuyết mỏng... cũng chuyển thành vàng nguyên khối. Nhân vật được nâng lên mặt vàng khi có đủ không gian để không bị kẹt trong khối. Chuột phải vào các khối mỏng bằng cách nhắm vào cả ô khối, kể cả khi tia nhìn đi qua phần trống của chúng.\n4. **Đi trên không:** vàng xuất hiện thành cầu rộng **3 block** dưới chân.
4. **Nhảy:** vàng xuất hiện ở dưới để bạn liên tục nhảy lên cao.
5. **Giữ Shift + tiến lên tại mép đường vàng:** Midas tạo một hàng vàng thấp hơn **1 block**, chuyển bạn xuống đúng vị trí bậc đó; tiếp tục đi để xuống từng bậc. Thả Shift để đi ngang trở lại. Bậc rộng 3 block.
6. **Rơi khỏi cầu:** khi rơi ngoài ý muốn và vẫn đeo Midas, một sàn vàng rộng 3 block xuất hiện bên dưới để đỡ, đồng thời giảm nguy cơ nhận sát thương rơi.
7. **Chuột phải:** hóa vàng khối, chất lỏng, sinh vật/vật thể hoặc không khí (theo quyền tương tác và luật PvP của máy chủ).
8. Tất cả năng lực **không tốn độ bền, không giới hạn lượt dùng**.

**Lưu ý:** Người chơi xuống bậc tự động bằng dịch chuyển nhỏ một block vì Shift trong Minecraft gốc ngăn bước qua mép. Để tránh vô tình đào xuyên địa hình, chế độ xuống chỉ hoạt động khi đang đứng trên **khối vàng**, phía trước trống hoặc là cầu vàng trên không vừa được chính mod tạo. Không xuyên tường, không phá khối bất hoại, không vượt quyền xây dựng.

## Chế tạo
G = khối vàng, N = Nether Star:
```
GGG
GNG
GGG
```

Lệnh thử: `/give @s midas:midas_gauntlet`.

## Biên dịch
Java 25, Gradle 9.7.1: `gradle clean build --no-daemon`.
File JAR: `build/libs/midas-fabric-0.6.1.jar`.
GitHub Actions: Build Midas Fabric Mod → successful run → Artifacts.

*Build thành công không đồng nghĩa đã xác nhận hành vi trong Minecraft; nên thử trên thế giới sao lưu trước.*
