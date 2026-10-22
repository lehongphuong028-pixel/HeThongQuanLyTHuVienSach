# ĐỒ ÁN LẬP TRÌNH MẠNG MÁY TÍNH
## HỆ THỐNG QUẢN LÝ MƯỢN / TRẢ SÁCH THƯ VIỆN TRƯỜNG HỌC
### CÔNG NGHỆ: JAVA RMI (REMOTE METHOD INVOCATION) + SERIALIZATION + CONCURRENCY LOCK

---

## 1. TỔNG QUAN ĐỀ TÀI

Hệ thống Quản lý Thư viện Trường học là ứng dụng mạng phân tán theo mô hình **Client - Server**. Hệ thống cho phép sinh viên, độc giả và thủ thư thực hiện các tác vụ quản lý sách từ xa thông qua mạng máy tính:
- **Tra cứu sách**: Tìm kiếm theo tên sách, tác giả, thể loại, mã ISBN, và lọc sách còn bản mượn.
- **Đăng ký mượn sách**: Sinh viên nhập thông tin mã sinh viên, họ tên, thời hạn mượn. Server tự động tạo phiếu mượn và trừ số lượng khả dụng.
- **Trả sách**: Cập nhật trạng thái phiếu mượn và tự động hoàn trả số lượng khả dụng vào kho.
- **Quản lý danh mục (Thủ thư)**: Thêm mới, cập nhật, xóa sách khỏi hệ thống.
- **Giám sát máy chủ (Server Dashboard)**: Hiển thị log thời gian thực mọi thao tác từ các máy trạm và thống kê tình trạng sách/phiếu mượn.

---

## 2. KIẾN TRÚC VÀ CÔNG NGHỆ ÁP DỤNG

### 2.1. Java RMI (Remote Method Invocation)
- **RMI Registry**: Hoạt động trên cổng mặc định `1099`.
- **Remote Interface (`ILibraryService`)**: Kế thừa `java.rmi.Remote`, định nghĩa giao ước truyền thông giữa Client và Server.
- **Remote Object (`LibraryServiceImpl`)**: Kế thừa `java.rmi.server.UnicastRemoteObject`, xử lý toàn bộ logic nghiệp vụ phía máy chủ.

### 2.2. Java Serialization (Tuần tự hóa đối tượng)
- **Truyền nhận dữ liệu mạng**: Tất cả các đối tượng truyền nhận (`Book`, `BorrowRecord`, `ServiceResponse`, `LibraryData`) đều cài đặt giao diện `java.io.Serializable`.
- **Lưu trữ dữ liệu bền vững (Persistence Layer)**: Dữ liệu được ghi ra file nhị phân `data/library_data.dat` bằng `ObjectOutputStream` và nạp lại khi khởi động máy chủ bằng `ObjectInputStream`, đảm bảo toàn vẹn dữ liệu ngay cả khi khởi động lại hệ thống.

### 2.3. Kiểm soát tương tranh & Chống Race Condition
> **Yêu cầu cốt lõi**: *"Server đảm bảo không cho 2 người mượn trùng 1 quyển cùng lúc khi chỉ còn 1 bản."*

- **Vấn đề tranh chấp (Race Condition)**: Nếu không xử lý đồng bộ, khi sách chỉ còn 1 bản, nếu 2 độc giả gửi yêu cầu `borrowBook()` tại cùng một mili-giây, cả 2 luồng đều đọc thấy `availableQuantity = 1`, dẫn tới cả 2 đều mượn thành công, số lượng khả dụng bị âm (`-1`) và sinh ra 2 phiếu mượn cho cùng 1 cuốn sách.
- **Giải pháp triển khai trong đồ án**:
  1. Sử dụng cơ chế khóa phân đoạn theo từng quyển sách (**Per-Book Lock**): Mỗi mã sách (`bookId`) có một đối tượng khóa riêng biệt trong `ConcurrentHashMap<String, Object>`.
  2. Khối **`synchronized (bookLock)`** bao bọc toàn bộ thao tác kiểm tra tồn kho (`availableQuantity > 0`) và trừ tồn kho:
     ```java
     Object bookLock = getLockForBook(bookId);
     synchronized (bookLock) {
         Book book = storage.getBookById(bookId);
         if (book.getAvailableQuantity() <= 0) {
             return ServiceResponse.failure("Sách hiện đã hết bản có sẵn hoặc vừa được người khác mượn trước!");
         }
         book.setAvailableQuantity(book.getAvailableQuantity() - 1);
         // Tạo phiếu mượn và lưu file tuần tự hóa...
         return ServiceResponse.success("Mượn sách thành công!", record);
     }
     ```
  3. **Kết quả**: Chỉ duy nhất 1 Client chiếm được khóa và mượn thành công; Client còn lại nhận được thông báo từ chối an toàn. Dữ liệu kho sách được bảo toàn tuyệt đối.

---

## 3. CẤU TRÚC THƯ MỤC DỰ ÁN

```
d:\Đồ án lập trình mạng máy tính\
│
├── 1_BIEN_DICH.bat                     # Chạy 1-click để biên dịch toàn bộ dự án
├── 2_CHAY_SERVER.bat                   # Chạy 1-click để mở Máy chủ RMI (Server Dashboard)
├── 3_CHAY_CLIENT.bat                   # Chạy 1-click để mở Client đồ họa (Swing GUI)
├── 4_CHAY_KIEM_THU_TRANH_CHAP.bat      # Chạy 1-click bài test tự động mượn trùng đồng thời
│
├── src\com\library\
│   ├── common\                         # Gói chung chia sẻ giữa Client và Server
│   │   ├── model\
│   │   │   ├── Book.java               # Thực thể Sách (Serializable)
│   │   │   ├── BorrowRecord.java       # Thực thể Phiếu mượn (Serializable)
│   │   │   ├── LibraryData.java        # Dữ liệu đóng gói lưu file (Serializable)
│   │   │   └── ServiceResponse.java    # Đối tượng kết quả phản hồi (Serializable)
│   │   └── service\
│   │       └── ILibraryService.java    # Giao diện RMI từ xa (Remote Interface)
│   │
│   ├── server\                         # Mã nguồn phía Máy chủ
│   │   ├── ServerMain.java             # Khởi tạo RMI Registry & bind dịch vụ
│   │   ├── gui\
│   │   │   └── ServerMonitorFrame.java # Dashboard giám sát log và thống kê thời gian thực
│   │   ├── service\
│   │   │   └── LibraryServiceImpl.java # Logic nghiệp vụ & Khóa đồng bộ chống mượn trùng
│   │   └── storage\
│   │       └── DataStorage.java        # Tầng lưu trữ file nhị phân bằng Serialization
│   │
│   ├── client\                         # Mã nguồn phía Máy trạm
│   │   ├── ClientMain.java             # Điểm khởi chạy Client kết nối RMI
│   │   ├── gui\
│   │   │   ├── LibraryClientFrame.java # Giao diện đồ họa Swing đầy đủ chức năng
│   │   │   └── BookTableModel.java     # TableModel hiển thị bảng sách
│   │   └── cli\
│   │       └── ClientCLI.java          # Giao diện dòng lệnh Terminal/Console
│   │
│   └── test\
│       └── ConcurrencyTest.java        # Kiểm thử tự động đa luồng tranh chấp
│
├── data\                               # Thư mục chứa file dữ liệu Serialization
│   └── library_data.dat
│
├── bin\                                # Thư mục chứa các file .class đã biên dịch
└── scripts\                            # Các script thực thi chi tiết
```

---

## 4. HƯỚNG DẪN MỞ VÀ CHẠY DỰ ÁN TRÊN MỌI PHIÊN BẢN NETBEANS (8.2 -> 25+)

Dự án đã được chuẩn hóa theo định dạng **Chuẩn NetBeans Ant Project** (`nbproject/` + `build.xml`) kết hợp tương thích bytecode **Java 8 (1.8)** và bảng mã **UTF-8**. Bạn có thể mở và chạy dự án này trực tiếp trên **bất kỳ phiên bản NetBeans nào** (từ NetBeans 8.0, 8.2 trên máy tính trường học cho tới Apache NetBeans 11, 12, 17, 20, 21, 24, 25 mới nhất).

### 4.1. Cách mở dự án trong NetBeans
1. Khởi động phần mềm **NetBeans**.
2. Trên thanh menu, chọn: **`File` -> `Open Project...`** (hoặc tổ hợp phím `Ctrl + Shift + O`).
3. Điều hướng đến thư mục: **`d:\Đồ án lập trình mạng máy tính`**.
   *(Bạn sẽ thấy thư mục này hiển thị kèm biểu tượng chiếc cốc cà phê Java của NetBeans).*
4. Chọn thư mục và bấm **`Open Project`**.

### 4.2. Cách biên dịch (Clean & Build)
- Chuột phải vào tên dự án **`DoAnLapTrinhMang`** ở khung Projects bên trái -> chọn **`Clean and Build`** (hoặc phím `Shift + F11`).
- Quá trình biên dịch sẽ hoàn tất trong 1-3 giây với thông báo `BUILD SUCCESSFUL`. File thực thi `.jar` độc lập sẽ được đóng gói sẵn trong thư mục `dist/DoAnLapTrinhMang.jar`.

### 4.3. Cách chạy chương trình trong NetBeans

#### 👉 Cách 1: Chạy trực tiếp từng file (Khuyên dùng - Nhanh nhất)
1. **Chạy Server**: Mở cây thư mục `Source Packages` -> `com.library.server` -> Chuột phải vào **`ServerMain.java`** -> Chọn **`Run File`** (hoặc phím tắt **`Shift + F6`**). Cửa sổ Giám sát Server sẽ hiển thị.
2. **Chạy Client**: Mở `com.library.client` -> Chuột phải vào **`ClientMain.java`** -> Chọn **`Run File`** (hoặc **`Shift + F6`**). Giao diện độc giả sẽ kết nối tới Server. *(Có thể mở nhiều Client cùng lúc để thử nghiệm).*
3. **Chạy Kiểm thử tranh chấp mượn trùng**: Mở `com.library.test` -> Chuột phải vào **`ConcurrencyTest.java`** -> Chọn **`Run File`** (hoặc **`Shift + F6`**).
4. **Chạy Kiểm thử tích hợp toàn bộ**: Mở `com.library.test` -> Chuột phải vào **`IntegrationTest.java`** -> Chọn **`Run File`** (hoặc **`Shift + F6`**).

#### 👉 Cách 2: Chọn cấu hình trên thanh công cụ NetBeans
Trên thanh công cụ (Toolbar) của NetBeans có ô thả xuống chọn Cấu hình (Configuration):
- Chọn **`1. Chay May Chu (Server GUI)`** rồi bấm nút **Run (F6)** để bật Server.
- Chọn **`2. Chay Giao Dien Doc Gia (Client GUI)`** rồi bấm nút **Run (F6)** để bật Client.
- Chọn **`3. Chay Kiem Thu Tranh Chap (Concurrency Test)`** rồi bấm nút **Run (F6)** để chạy kiểm thử tương tranh.

#### 👉 Cách 3: Chạy qua Ant Build Target
Chuột phải vào file **`build.xml`** -> chọn **`Run Target`** -> chọn một trong các mục:
- `run-server`: Khởi động Server RMI.
- `run-client`: Khởi động Client RMI đồ họa.
- `run-concurrency-test`: Khởi động kịch bản test chống mượn trùng.
- `run-integration-test`: Khởi động kiểm thử tích hợp 100% nghiệp vụ.

---

## 5. HƯỚNG DẪN CHẠY BẰNG BATCH SCRIPT HOẶC DÒNG LỆNH

### Cách 1: Sử dụng các file chạy nhanh 1-Click (.bat)
1. **Bước 1**: Nhấp đúp vào **`1_BIEN_DICH.bat`** để biên dịch toàn bộ mã nguồn sang `bin` và `build\classes`.
2. **Bước 2**: Nhấp đúp vào **`2_CHAY_SERVER.bat`** để khởi động máy chủ RMI. Cửa sổ **Server Dashboard** sẽ xuất hiện, ghi nhận cổng `1099` đã sẵn sàng.
3. **Bước 3**: Nhấp đúp vào **`3_CHAY_CLIENT.bat`** để mở giao diện Client đồ họa (có thể mở nhiều Client cùng lúc).
4. **Bước 4 (Tùy chọn)**: Nhấp đúp vào **`4_CHAY_KIEM_THU_TRANH_CHAP.bat`** để kiểm thử tự động khả năng chống mượn trùng.

### Cách 2: Chạy qua Maven (Nếu sử dụng IntelliJ / VS Code / Maven NetBeans)
```bash
# Biên dịch và đóng gói JAR
mvn clean package

# Chạy Server
mvn exec:java@run-server

# Chạy Client
mvn exec:java@run-client
```

### Cách 3: Chạy trực tiếp từ cửa sổ dòng lệnh (Terminal / PowerShell / CMD)
```powershell
# Di chuyển vào thư mục dự án
cd "d:\Đồ án lập trình mạng máy tính"

# 1. Khởi động Máy chủ RMI
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.server.ServerMain

# 2. Mở Máy trạm Client GUI (ở một cửa sổ dòng lệnh mới)
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.client.ClientMain

# Hoặc mở Client dạng dòng lệnh (CLI):
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.client.ClientMain --cli

# 3. Chạy kịch bản kiểm thử tranh chấp đa luồng:
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.test.ConcurrencyTest
```

---

## 5. KỊCH BẢN THỬ NGHIỆM VÀ ĐÁNH GIÁ

### Kịch bản 1: Kiểm thử chức năng Tra cứu & Tìm kiếm
- Tại ô tìm kiếm của Client, nhập từ khóa: `Mạng`, `Java`, `B001` hoặc chọn thể loại `Mạng máy tính`.
- Bấm **"Tìm kiếm"**: Bảng hiển thị chính xác các sách tương ứng.
- Trên giao diện **Server Dashboard**, mục nhật ký hiển thị ngay lập tức sự kiện `TRA CỨU SÁCH` cùng kết quả trả về.

### Kịch bản 2: Mượn và Trả sách
- Chọn cuốn sách `[B001] Lập trình mạng với Java` (ban đầu còn 5 bản).
- Nhấn **"ĐĂNG KÝ MƯỢN QUYỂN SÁCH ĐÃ CHỌN"**.
- Nhập thông tin: Mã SV: `SV202401`, Họ tên: `Nguyễn Văn An`, Thời hạn: `14 ngày`.
- Bấm Xác nhận -> Hệ thống thông báo thành công và cấp mã phiếu mượn (Ví dụ: `PM00001`).
- Số lượng khả dụng của sách trên bảng tự động giảm xuống `4`.
- Chuyển sang Tab **"📋 Quản lý Mượn - Trả sách"**: Thấy phiếu mượn vừa tạo.
- Chọn phiếu mượn và nhấn **"TRẢ CUỐN SÁCH THEO PHIẾU ĐÃ CHỌN"**: Sách được thu hồi thành công, trạng thái chuyển sang `Đã trả`, số lượng khả dụng ở Tab 1 tự động tăng lại thành `5`.

### Kịch bản 3: Kiểm thử Chống mượn trùng (Race Condition Test)
- Trong hệ thống có cuốn sách **`[B008] Chuyên đề Lập trình phân tán & RMI`** với số lượng tồn kho chỉ có **1 cuốn duy nhất**.
- Chạy chương trình kiểm thử **`ConcurrencyTest`**:
  - Khởi tạo 2 luồng Client song song đại diện cho Sinh viên `SV001 (Nguyễn Văn A)` và `SV002 (Trần Thị B)`.
  - Sử dụng `CountDownLatch` để kích hoạt 2 luồng gọi RMI `borrowBook("B008")` đồng thời vào cùng một mili-giây.
- **Kết quả thực nghiệm**:
  - Luồng 1: Nhận kết quả `[THÀNH CÔNG]`, được cấp mã phiếu mượn.
  - Luồng 2: Nhận kết quả `[THẤT BẠI]` với thông báo: *"Sách hiện đã hết bản có sẵn hoặc vừa được độc giả khác mượn trước!"*.
  - Kiểm tra tồn kho sách sau kiểm thử: `availableQuantity = 0` (chính xác tuyệt đối, không xảy ra lỗi dữ liệu âm).
