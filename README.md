# KHÁNH DỊCH GAME — Android starter v1.0

Ứng dụng Android thử nghiệm: nút nổi chụp màn hình game, OCR chữ và dịch từ tiếng Anh sang tiếng Việt, sau đó đọc bản dịch bằng Android Text-to-Speech.

## Trạng thái
Đây là **mã nguồn khởi đầu (starter project)**, chưa phải APK đã kiểm thử/phát hành. Cần mở bằng Android Studio, đồng bộ Gradle, build và kiểm thử trên thiết bị thật.

## Công nghệ
- Kotlin / Android
- MediaProjection để xin phép chụp màn hình
- Android overlay để hiển thị nút nổi
- ML Kit Text Recognition (Latin) để nhận diện chữ tiếng Anh
- MyMemory Translation API với cặp ngôn ngữ cố định English → Vietnamese (dịch vụ công cộng, có giới hạn và không bảo đảm chất lượng/độ chính xác)
- Android Text-to-Speech để đọc tiếng Việt

## Cách mở và build
1. Cài Android Studio bản ổn định và Android SDK Platform 35.
2. Mở thư mục `Khanh_Dich_Game` bằng Android Studio.
3. Chờ Gradle Sync hoàn tất.
4. Chọn Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Cài APK debug trên điện thoại Android để thử.

## Cách sử dụng
1. Mở KHÁNH DỊCH GAME.
2. Bấm **BẬT NÚT DỊCH NỔI**.
3. Cấp quyền “Hiển thị trên ứng dụng khác”.
4. Quay lại app và bấm nút bật lần nữa.
5. Android hỏi quyền chia sẻ/chụp màn hình; chọn bắt đầu.
6. Mở game, chạm nút KHÁNH để nhận diện, dịch và đọc.

## Giới hạn quan trọng của bản 1.0
- Bản này chỉ dành cho game có chữ tiếng Anh và dịch sang tiếng Việt. Không hỗ trợ dịch tiếng Nhật, Trung, Hàn hoặc ngôn ngữ khác.
- Dịch vụ MyMemory là endpoint công cộng, có giới hạn sử dụng, có thể thay đổi hoặc từ chối yêu cầu. Không gửi thông tin riêng tư qua đó.
- Kết quả phụ thuộc chất lượng ảnh, font game, hiệu ứng, độ phân giải và ngôn ngữ.
- Một số game/app chặn chụp màn hình bằng cờ bảo mật; khi đó overlay không thể đọc nội dung.
- Android có thể yêu cầu cấp lại quyền chụp màn hình sau khi khởi động lại dịch vụ.
- Đây là bản thử nghiệm, chưa có kiểm thử tương thích trên mọi máy/game.

## Quyền riêng tư
Ứng dụng chỉ bắt đầu chụp màn hình sau khi người dùng chủ động cấp quyền MediaProjection. Văn bản OCR được gửi qua Internet đến dịch vụ dịch công cộng để dịch. Hãy tránh dịch màn hình có thông tin cá nhân, mật khẩu hoặc nội dung nhạy cảm.

## GitHub
Tạo repository mới trên GitHub, ví dụ `khanh-dich-game`, rồi upload toàn bộ nội dung thư mục này. Không đưa API key cá nhân hoặc dữ liệu riêng tư vào repository.


## Build APK automatically with GitHub Actions (without installing Android Studio)
1. Create a new GitHub repository and upload the contents of this project folder (not the ZIP file itself).
2. Open the repository's **Actions** tab.
3. Select **Build KHANH DICH GAME APK** and press **Run workflow**, or push to the `main` branch.
4. When the workflow finishes successfully, open its run page and download the artifact named `Khanh-Dich-Game-debug-apk`.
5. Extract the artifact ZIP; it contains `app-debug.apk`.

The workflow creates a debug APK for testing. It is not a Play Store release or a signed production APK.
