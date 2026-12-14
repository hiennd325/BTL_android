# 📱 To-Do App - Ứng Dụng Quản Lý Công Việc & Lịch Trình Cá Nhân

Ứng dụng quản lý công việc (To-Do & Schedule Planner) được xây dựng trên nền tảng **Android (Java)**, mang phong cách giao diện hiện đại **Material Design**, tối giản và trực quan. Ứng dụng hỗ trợ người dùng phân loại công việc theo danh mục, chia nhỏ việc cần làm với các đầu việc con (subtasks), theo dõi tiến độ và lập thời gian biểu chi tiết theo dạng dòng thời gian (Timeline).

---

## 📑 Mục lục
- [Tính năng nổi bật](#-tính-năng-nổi-bật)
- [Giao diện & Ảnh chụp màn hình](#-giao-diện--ảnh-chụp-màn-hình)
- [Kiến trúc & Công nghệ sử dụng](#-kiến-trúc--công-nghệ-sử-dụng)
- [Cấu trúc mã nguồn](#-cấu-trúc-mã-nguồn)
- [Thiết kế Cơ sở dữ liệu](#-thiết-kế-cơ-sở-dữ-liệu)
- [Kiểm thử tự động](#-kiểm-thử-tự-động)
- [Hướng dẫn cài đặt & Khởi chạy](#-hướng-dẫn-cài-đặt--khởi-chạy)

---

## ✨ Tính năng nổi bật

### 1. 📋 Quản lý công việc hàng ngày (Today View)
- **Thống kê theo danh mục trực quan**: 4 thẻ màu phân loại tương ứng với các nhóm công việc:
  - 🩺 **Health**: Sức khỏe, tập luyện, thói quen sống lành mạnh.
  - 💼 **Work**: Học tập, công việc, dự án.
  - 🧘 **Mental Health**: Thư giãn, thiền, đọc sách, nhật ký.
  - 📁 **Others**: Các công việc sinh hoạt cá nhân khác.
- **Lọc nhanh công việc & Tìm kiếm thời gian thực (Real-time Search)**: Chạm vào bất kỳ thẻ danh mục nào để lọc danh sách công việc (chạm lại để huỷ lọc), kết hợp thanh tìm kiếm theo tiêu đề không phân biệt hoa thường cùng nút xoá nhanh từ khoá.
- **Tự động cập nhật ngày (Auto-refresh Date)**: Tự động đồng bộ ngày hiện tại trong `onResume()` khi ứng dụng chuyển sang ngày mới.
- **Đánh dấu hoàn thành tức thì**: Tích chọn checkbox để chuyển trạng thái công việc kèm hiệu ứng gạch ngang tiêu đề và huỷ/lập lịch lại thông báo nhắc nhở tương ứng.
- **Tiến độ công việc con (Subtasks Progress)**: Thanh tiến trình (`ProgressBar`) cùng bộ đếm `x/y` hiển thị tỷ lệ hoàn thành các đầu việc con trực tiếp trên từng thẻ công việc.
- **Xoá nhanh bằng cử chỉ vuốt & Hoàn tác (Swipe to Delete + Undo)**: Vuốt sang trái để xoá công việc với nền đỏ/nhãn `Delete`, kèm thanh `Snackbar` cho phép bấm **Undo** để khôi phục cả công việc, subtasks và lịch nhắc nhở.

### 2. 📅 Lịch tuần & Dòng thời gian biểu (Calendar & Timeline View)
- **Thanh chọn ngày 14 ngày & DatePickerDialog**: Hiển thị dải lịch ngang 14 ngày liên tiếp; chạm vào phần tiêu đề ngày để mở `DatePickerDialog` nhảy tới bất kỳ ngày nào trong năm.
- **Dòng thời gian 24 giờ (`0:00 - 23:00`)**:
  - Tự động sắp xếp công việc đã hẹn giờ vào đúng khung giờ, cuộn tới công việc sớm nhất trong ngày (mặc định `6:00`).
  - Thẻ sự kiện co giãn chiều cao theo thời lượng (`1h` - `4h`), hiển thị chấm màu phân biệt theo danh mục và tích hợp checkbox đánh dấu hoàn thành ngay trên timeline.
  - Chạm vào thẻ sự kiện trên timeline để mở màn hình chi tiết chỉnh sửa.
- **Danh sách việc chưa hẹn giờ & Trạng thái trống**: Hiển thị thanh tóm tắt số công việc chưa đặt giờ trong ngày (chạm để mở hộp thoại xem và chọn chỉnh sửa nhanh) và trạng thái trống khi ngày chưa có lịch hẹn.
- **Tạo mới theo ngày đang chọn**: Bấm nút `+` từ tab Calendar tự động truyền `EXTRA_INITIAL_DATE` sang màn hình tạo mới.

### 3. ✍️ Thêm mới & Chỉnh sửa công việc (Task Detail)
- **Tiêu đề, Danh mục & Chọn ngày**: Nhập tiêu đề, chọn danh mục bằng `ChipGroup`, chọn ngày qua `DatePickerDialog`.
- **Lập lịch thời gian 24 giờ (Schedule)**:
  - Chọn giờ bắt đầu (*No time schedule* hoặc `0:00` - `23:00`).
  - Chọn thời lượng ước tính (`1` đến `4` giờ); tự động vô hiệu hoá và làm mờ bộ chọn thời lượng khi công việc chưa hẹn giờ.
- **Quản lý danh sách việc con (Subtasks)**:
  - Thêm mới, chạm vào tên subtask để chỉnh sửa nội dung, tích chọn hoàn thành hoặc xoá từng subtask.
- **Bảo vệ dữ liệu & Xác nhận an toàn**:
  - Kiểm tra thay đổi chưa lưu (*Unsaved changes guard*) khi bấm nút đóng hoặc nút Back hệ thống, hiển thị hộp thoại xác nhận trước khi huỷ thay đổi.
  - Hộp thoại xác nhận (`AlertDialog`) trước khi xoá công việc.

### 4. 🔔 Nhắc nhở cục bộ & Giao diện tối (Reminders & Dark Mode)
- **Thông báo nhắc nhở cục bộ (Local Notification Reminders)**: Sử dụng `AlarmManager` và `TaskReminderReceiver` gửi thông báo trước giờ bắt đầu **15 phút** (kèm xin quyền `POST_NOTIFICATIONS` trên Android 13+); tự động huỷ thông báo khi công việc hoàn thành hoặc bị xoá.
- **Hỗ trợ Dark Mode (`values-night`)**: Giao diện tự động thích ứng sáng/tối theo hệ thống với `Theme.MaterialComponents.DayNight.NoActionBar` và bảng màu riêng trong `res/values-night/`.

### 5. 💾 Lưu trữ dữ liệu Offline bền vững (SQLite v3 & JSON Backup)
- Cơ sở dữ liệu cục bộ SQLite (`todo_app.db`, `DATABASE_VERSION = 3`) lưu trữ toàn bộ dữ liệu offline an toàn với khoá ngoại `ON DELETE CASCADE`, hỗ trợ các trường `priority`, `notes`, `repeat_rule`, `next_occurrence_id` và tự động bổ sung cột qua `ensureTaskColumns()`, điều phối qua `AppExecutors`.
- Tự động khởi tạo 28 công việc mẫu khi lần đầu mở ứng dụng.

---

## 📸 Giao diện & Ảnh chụp màn hình

| 1. Màn hình chính "Today" | 2. Lọc theo Danh mục |
| :---: | :---: |
| <img src="screenshots/01_today_screen.png" width="360" alt="Màn hình chính Today" /> | <img src="screenshots/02_filter_category.png" width="360" alt="Lọc công việc theo danh mục" /> |
| *Tổng quan công việc hôm nay, 4 thẻ thống kê và danh sách task kèm tiến độ* | *Chạm vào thẻ danh mục (ví dụ Work) để lọc nhanh công việc liên quan* |

| 3. Lịch tuần & Timeline | 4. Tạo mới công việc |
| :---: | :---: |
| <img src="screenshots/05_calendar_timeline.png" width="360" alt="Lịch tuần & Timeline" /> | <img src="screenshots/06_create_task.png" width="360" alt="Tạo mới công việc" /> |
| *Dòng thời gian 24 giờ hiển thị các event đã lên lịch và dải chọn ngày 14 ngày* | *Giao diện nhập tiêu đề, chọn danh mục Chip, chọn ngày, khung giờ & subtasks* |

| 5. Chỉnh sửa chi tiết & Subtasks | 6. Hộp thoại thêm Subtask |
| :---: | :---: |
| <img src="screenshots/03_task_detail_edit.png" width="360" alt="Chỉnh sửa chi tiết công việc" /> | <img src="screenshots/04_add_subtask_dialog.png" width="360" alt="Thêm Subtask" /> |
| *Chỉnh sửa task hiện có, theo dõi checklist việc con và nút xoá công việc* | *Dialog nhập nhanh tên công việc phụ cần thêm vào task chính* |

| 7. Hộp thoại xác nhận xoá |
| :---: |
| <img src="screenshots/07_delete_confirmation.png" width="360" alt="Xác nhận xoá công việc" /> |
| *Xác nhận an toàn trước khi xoá vĩnh viễn công việc khỏi cơ sở dữ liệu* |

---

## 🛠 Kiến trúc & Công nghệ sử dụng

- **Ngôn ngữ**: Java 11
- **Nền tảng**: Android SDK (Min SDK: 24 `Android 7.0`, Target SDK: 36, Compile SDK: 36)
- **Kiến trúc phần mềm**: MVC (Model - View - Controller / Helper pattern) kết hợp `AppExecutors` xử lý bất đồng bộ
  - `TodoApplication.java` (khởi tạo theme lưu sẵn qua `AppPreferences`), `model` (`Task`, `Subtask`, `Category`, `Priority`, `RepeatRule`), `ui` (`MainActivity`, `TodayFragment`, `CalendarFragment`, `TaskDetailActivity`, `SettingsActivity`), `adapter` (`TaskAdapter`, `TimelineAdapter`, `WeekDayAdapter`), `database` (`DatabaseHelper` Singleton v3), `receiver` (`TaskReminderReceiver`, `BootReceiver`), và `util` (`AppExecutors`, `AppPreferences`, `DateUtils`, `ReminderScheduler`, `TaskBackupManager`, `UiUtils`).
  - Hỗ trợ xuất/nhập bản sao lưu JSON (hỗ trợ gộp hoặc ghi đè) qua `TaskBackupManager` trong `SettingsActivity` và khôi phục lịch nhắc sau khởi động lại qua `BootReceiver`.
- **Thư viện UI & Hỗ trợ**:
  - `androidx.appcompat:appcompat:1.8.0`
  - `com.google.android.material:material:1.14.0` (`BottomNavigationView`, Material `ChipGroup`, `CardView`, `Snackbar`, `Theme.MaterialComponents.DayNight.NoActionBar`)
  - `androidx.recyclerview:recyclerview` & `ItemTouchHelper` (Vuốt xoá danh sách với `Canvas` custom vẽ background & text)
  - `AlarmManager` + `NotificationCompat` (Thông báo nhắc việc trước 15 phút)

---

## 📂 Cấu trúc mã nguồn

```text
BTL_android/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/hiennd325/btl_android/
│   │   │   │   ├── adapter/
│   │   │   │   │   ├── TaskAdapter.java          # Adapter danh sách task kèm thanh tiến độ subtask x/y
│   │   │   │   │   ├── TimelineAdapter.java      # Adapter dòng thời gian 24h (0:00 - 23:00) & checkbox
│   │   │   │   │   └── WeekDayAdapter.java       # Adapter dải chọn ngày ngang 14 ngày
│   │   │   │   ├── database/
│   │   │   │   │   └── DatabaseHelper.java       # Quản lý SQLite v3 (CRUD, search, repeat, import, seed)
│   │   │   │   ├── model/
│   │   │   │   │   ├── Category.java             # Enum 4 danh mục công việc kèm màu sắc, icon, badge
│   │   │   │   │   ├── Priority.java             # Enum mức độ ưu tiên (NONE, LOW, MEDIUM, HIGH)
│   │   │   │   │   ├── RepeatRule.java           # Enum chu kỳ lặp lại (NONE, DAILY, WEEKLY, MONTHLY)
│   │   │   │   │   ├── Subtask.java              # Lớp dữ liệu công việc con
│   │   │   │   │   └── Task.java                 # Lớp dữ liệu công việc chính
│   │   │   │   ├── receiver/
│   │   │   │   │   ├── BootReceiver.java         # Khôi phục lịch nhắc sau BOOT_COMPLETED / MY_PACKAGE_REPLACED
│   │   │   │   │   └── TaskReminderReceiver.java # BroadcastReceiver nhận báo thức & tạo Notification
│   │   │   │   ├── ui/
│   │   │   │   │   ├── MainActivity.java         # Điều hướng BottomNav, khôi phục Fragment, FAB (+), EXTRA_INITIAL_DATE
│   │   │   │   │   ├── TodayFragment.java        # Tab hôm nay: thống kê, lọc, tìm kiếm, vuốt xoá + Undo
│   │   │   │   │   ├── CalendarFragment.java     # Tab lịch: DatePicker, 14-day strip, timeline 24h, việc chưa hẹn giờ
│   │   │   │   │   ├── TaskDetailActivity.java   # Thêm mới/chỉnh sửa task, subtasks, nhắc nhở & cảnh báo chưa lưu
│   │   │   │   │   └── SettingsActivity.java     # Cài đặt theme, thời gian nhắc sớm & xuất/nhập JSON
│   │   │   │   └── util/
│   │   │   │       ├── AppExecutors.java         # Điều phối SingleThreadExecutor (diskIO) & MainThread Handler
│   │   │   │       ├── AppPreferences.java       # Lưu trữ tuỳ chọn theme, lead time & trạng thái seed
│   │   │   │       ├── DateUtils.java            # Định dạng & phân tích ngày thread-safe (ThreadLocal) + lặp lại
│   │   │   │       ├── ReminderScheduler.java    # Lập lịch & huỷ AlarmManager nhắc trước giờ bắt đầu
│   │   │   │       ├── TaskBackupManager.java    # Xuất/nhập & kiểm thực bản sao lưu JSON
│   │   │   │       └── UiUtils.java              # Quy đổi đơn vị dpToPx / spToPx
│   │   │   │   └── TodoApplication.java          # Khởi tạo cấu hình theme cấp ứng dụng
│   │   │   └── res/
│   │   │       ├── color/                        # bottom_nav_color.xml
│   │   │       ├── drawable/                     # Các shape, icon vector và selector tuỳ chỉnh
│   │   │       ├── layout/                       # Giao diện XML các màn hình và item RecyclerView
│   │   │       ├── menu/                         # Bottom navigation menu
│   │   │       ├── values/                       # colors.xml, strings.xml, themes.xml (Light mode)
│   │   │       └── values-night/                 # colors.xml, themes.xml (Dark mode)
│   │   ├── test/java/com/hiennd325/btl_android/
│   │   │   ├── DateUtilsUnitTest.java            # 7 JVM unit tests cho DateUtils
│   │   │   ├── ExampleUnitTest.java              # 3 JVM unit tests cho Task, Subtask, Category
│   │   │   └── FunctionalityUnitTest.java        # 7 JVM unit tests cho logic 24h timeline & ReminderScheduler
│   │   └── androidTest/java/com/hiennd325/btl_android/
│   │       ├── DatabaseHelperInstrumentedTest.java # 8 instrumented tests CRUD/Search/Cascade/Seed SQLite
│   │       └── ExampleInstrumentedTest.java      # Kiểm tra package context trên Android Runtime
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
├── screenshots/                                  # Thư mục chứa 7 ảnh chụp màn hình minh hoạ
├── generate_doc.py                               # Script Python sinh báo cáo Word (.docx)
├── Bao_Cao_Bai_Tap_Lon_Android.docx              # Báo cáo bài tập lớn hoàn chỉnh
└── README.md
```

---

## 🗄 Thiết kế Cơ sở dữ liệu

Ứng dụng sử dụng SQLite với 2 bảng liên kết khoá ngoại (Foreign Key):

```mermaid
erDiagram
    TASKS ||--o{ SUBTASKS : "chứa (CASCADE DELETE)"
    TASKS {
        INTEGER id PK "AUTOINCREMENT"
        TEXT title "Tiêu đề công việc"
        TEXT category "HEALTH | WORK | MENTAL_HEALTH | OTHERS"
        TEXT date "Định dạng YYYY-MM-DD"
        INTEGER start_hour "Giờ bắt đầu (-1 nếu không hẹn giờ, 0-23)"
        INTEGER duration_hours "Thời lượng công việc (1-4h)"
        INTEGER is_completed "0: Chưa xong, 1: Hoàn thành"
        INTEGER priority "Mức ưu tiên (0-3)"
        TEXT notes "Ghi chú chi tiết"
        TEXT repeat_rule "NONE | DAILY | WEEKLY | MONTHLY"
        INTEGER next_occurrence_id "ID bản ghi lặp kế tiếp (0 nếu chưa có)"
    }
    SUBTASKS {
        INTEGER id PK "AUTOINCREMENT"
        INTEGER task_id FK "Khoá ngoại tham chiếu tasks(id)"
        TEXT title "Tên công việc phụ"
        INTEGER is_completed "0: Chưa xong, 1: Hoàn thành"
    }
```

---

## 🧪 Kiểm thử tự động

Dự án bao gồm bộ kiểm thử đơn vị JVM và kiểm thử thiết bị Android:
- **JVM Unit Tests (27 ca kiểm thử)**:
  - `ExampleUnitTest` (3 test): Kiểm tra `Task`, `Subtask`, `Category.fromString()` và metadata màu sắc/icon.
  - `FunctionalityUnitTest` (7 test): Kiểm tra giá trị mặc định, chuẩn hoá `durationHours`, edge cases `hasSubtasks()`, trạng thái subtask, nhóm sự kiện timeline 24h (`0..23`), guard clauses của `ReminderScheduler`, và định dạng ngày.
  - `DateUtilsUnitTest` (7 test): Kiểm tra `formatDbDate`, `parseDbDate` (kể cả chuỗi rỗng/lỗi), `formatHeaderDate`, `formatDisplayDate`, `formatDayName`, `formatDayNumber`.
  - `OfflineFeaturesTest` (10 test): Kiểm tra `Priority.fromLevel`/`fromString`, `RepeatRule.fromString` (kể cả `Locale.ROOT`), `DateUtils.getNextRepeatDate`, `AppPreferences.normalizeLeadMinutes`, `ReminderScheduler` null guards và `DateUtils.parseDbDate` biên/không hợp lệ.
- **Android Instrumented Tests (9 ca kiểm thử)**:
  - `DatabaseHelperInstrumentedTest` (8 test): Kiểm tra `insertTask`, `updateTask` (thay thế subtasks), `deleteTask` (`ON DELETE CASCADE`), `getTasks` (lọc theo ngày, danh mục và tìm kiếm không phân biệt hoa thường), `getScheduledTasksForDate`, `getCategoryCounts`, toggle trạng thái hoàn thành, và `seedSampleDataIfEmpty` (28 bản ghi, idempotent).
  - `ExampleInstrumentedTest` (1 test): Kiểm tra `targetContext.getPackageName()`.

Chạy kiểm thử qua dòng lệnh:
```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

---

## 🚀 Hướng dẫn cài đặt & Khởi chạy

### 1. Yêu cầu môi trường
- **Android Studio**: Android Studio Ladybug (2024.2+) hoặc Jellyfish/Koala trở lên.
- **JDK**: Java Development Kit 11 hoặc 17.
- **Android SDK**: Cài đặt Android SDK Platform 36 (hoặc tương thích Min SDK 24+).
- **Thiết bị**: Máy ảo Android Emulator (Android 7.0+) hoặc thiết bị Android thật bật chế độ *USB Debugging*.

### 2. Các bước khởi chạy
1. Clone repository về máy tính:
   ```bash
   git clone <URL_REPOSITORY>
   cd BTL_android
   ```

2. Mở dự án trong Android Studio:
   - Chọn **File** -> **Open...** và duyệt tới thư mục `BTL_android`.
   - Đợi Android Studio đồng bộ Gradle và tải dependencies hoàn tất.

3. Khởi chạy ứng dụng:
   - Chọn thiết bị máy ảo hoặc thiết bị thật trên thanh công cụ.
   - Bấm nút **Run** (biểu tượng ▶ hoặc phím tắt `Shift + F10`).

4. Hoặc biên dịch & cài đặt trực tiếp qua dòng lệnh:
   ```bash
   ./gradlew installDebug
   ```

---

## 👨‍💻 Tác giả
- **Đề tài**: Bài tập lớn Lập trình ứng dụng di động Android
- **Repository**: [BTL_android](https://github.com/hiennd325/BTL_android)
