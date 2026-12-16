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
- **Lọc nhanh, Sắp xếp & Nhãn (Tags / Sort / Filter)**: Chạm thẻ danh mục để lọc, kết hợp thanh tìm kiếm theo tiêu đề/ghi chú/tags, tuỳ chọn sắp xếp (Ưu tiên, Giờ, Tên), lọc theo mức độ ưu tiên, ẩn việc đã xong và gắn nhãn (`Tags`) cho từng công việc.
- **Công việc quá hạn & Lưu trữ (Overdue Reschedule & Archive)**: Tự động gom nhóm các công việc quá hạn chưa hoàn thành để dời lịch nhanh sang hôm nay (hỗ trợ hoàn tác), đồng thời hỗ trợ lưu trữ (`Archive`) / khôi phục công việc cũ.
- **Thêm nhanh (Quick Add Bottom Sheet)**: Bấm nút `+` để mở `QuickAddBottomSheet` nhập nhanh tiêu đề, danh mục, ngày/giờ và ưu tiên, hoặc mở rộng sang màn hình chi tiết.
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

### 4. 📆 Sắp tới & Thống kê (Upcoming & Stats)
- **Sắp tới & Tìm kiếm toàn cục (`UpcomingFragment`)**: Xem công việc trong 7 ngày tới, toàn bộ công việc sắp tới hoặc việc chưa hẹn giờ; hỗ trợ tìm kiếm toàn cục theo tiêu đề, ghi chú và `tags`.
- **Thống kê tiến độ (`StatsFragment`)**: Tổng hợp số lượng công việc hoàn thành, đang chờ, quá hạn, tiến độ theo từng danh mục và biểu đồ 7 ngày gần nhất.

### 5. 🔔 Nhắc nhở cục bộ, Giờ yên lặng & Giao diện tối (Reminders, Quiet Hours & Dark Mode)
- **Thông báo nhắc nhở cục bộ & Hành động nhanh**: Sử dụng `AlarmManager` và `TaskReminderReceiver` gửi thông báo trước giờ bắt đầu (tuỳ chọn 0/5/15/30 phút, xin quyền `POST_NOTIFICATIONS` trên Android 13+), tích hợp nút **Hoàn thành (Done)** và **Báo lại (Snooze)** ngay trên thông báo; tự động huỷ khi hoàn thành hoặc bị xoá.
- **Giờ yên lặng (Quiet Hours)**: Tuỳ chỉnh khung giờ không làm phiền trong `SettingsActivity`; các thông báo rơi vào khung giờ yên lặng được tự động dời sang thời điểm kết thúc Quiet Hours.
- **Hỗ trợ Dark Mode (`values-night`)**: Giao diện tự động thích ứng sáng/tối theo hệ thống với `Theme.MaterialComponents.DayNight.NoActionBar` và bảng màu riêng trong `res/values-night/`.

### 6. 💾 Lưu trữ dữ liệu Offline bền vững (SQLite v3 & JSON Backup)
- Cơ sở dữ liệu cục bộ SQLite (`todo_app.db`, `DATABASE_VERSION = 3`) lưu trữ toàn bộ dữ liệu offline an toàn với khoá ngoại `ON DELETE CASCADE`, hỗ trợ các trường `priority`, `notes`, `repeat_rule`, `next_occurrence_id`, `tags`, `is_archived` và tự động bổ sung cột qua `ensureTaskColumns()`, điều phối qua `AppExecutors`.
- Tự động khởi tạo 16 công việc mẫu tiếng Việt (gồm việc hôm nay, quá hạn, sắp tới, lặp lại, subtasks, tags) khi lần đầu mở ứng dụng.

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
  - `TodoApplication.java` (khởi tạo theme lưu sẵn qua `AppPreferences`), `model` (`Task`, `Subtask`, `Category`, `Priority`, `RepeatRule`), `ui` (`MainActivity`, `TodayFragment`, `UpcomingFragment`, `CalendarFragment`, `StatsFragment`, `QuickAddBottomSheet`, `TaskDetailActivity`, `SettingsActivity`), `adapter` (`TaskAdapter`, `TimelineAdapter`, `WeekDayAdapter`), `database` (`DatabaseHelper` Singleton v3), `receiver` (`TaskReminderReceiver`, `BootReceiver`), và `util` (`AppExecutors`, `AppPreferences`, `DateUtils`, `ReminderScheduler`, `TaskBackupManager`, `UiUtils`).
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
│   │   │   │   │   ├── CalendarFragment.java     # Tab lịch: DatePicker, 14-day strip, timeline 24h, việc chưa hẹn giờ
│   │   │   │   │   ├── MainActivity.java         # Điều hướng BottomNav, khôi phục Fragment, QuickAdd FAB (+), EXTRA_INITIAL_DATE
│   │   │   │   │   ├── QuickAddBottomSheet.java  # BottomSheet thêm nhanh công việc mới
│   │   │   │   │   ├── SettingsActivity.java     # Cài đặt theme, nhắc sớm, Quiet Hours & xuất/nhập JSON
│   │   │   │   │   ├── StatsFragment.java        # Tab thống kê tổng quan, danh mục & biểu đồ 7 ngày
│   │   │   │   │   ├── TaskDetailActivity.java   # Thêm mới/chỉnh sửa task, subtasks, tags, archive & cảnh báo chưa lưu
│   │   │   │   │   ├── TodayFragment.java        # Tab hôm nay: thống kê, lọc/sắp xếp, overdue, archive, vuốt xoá + Undo
│   │   │   │   │   └── UpcomingFragment.java     # Tab sắp tới: lọc 7 ngày/tất cả/chưa hẹn giờ & tìm kiếm toàn cục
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
│   │   │   ├── FunctionalityUnitTest.java        # 7 JVM unit tests cho logic 24h timeline & ReminderScheduler
│   │   │   └── OfflineFeaturesTest.java          # 14 JVM unit tests cho Priority, RepeatRule, Tags, Quiet Hours & DateUtils
│   │   └── androidTest/java/com/hiennd325/btl_android/
│   │       ├── DatabaseHelperInstrumentedTest.java # 21 instrumented tests CRUD/Search/Archive/Upcoming/Stats/Backup/Boot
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
        TEXT tags "Danh sách nhãn (phân tách bằng dấu phẩy)"
        INTEGER is_archived "0: Hoạt động, 1: Đã lưu trữ"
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
- **JVM Unit Tests (31 ca kiểm thử)**:
  - `ExampleUnitTest` (3 test): Kiểm tra `Task`, `Subtask`, `Category.fromString()` và metadata màu sắc/icon.
  - `FunctionalityUnitTest` (7 test): Kiểm tra giá trị mặc định, chuẩn hoá `durationHours`, edge cases `hasSubtasks()`, trạng thái subtask, nhóm sự kiện timeline 24h (`0..23`), guard clauses của `ReminderScheduler`, và định dạng ngày.
  - `DateUtilsUnitTest` (7 test): Kiểm tra `formatDbDate`, `parseDbDate` (kể cả chuỗi rỗng/lỗi), `formatHeaderDate`, `formatDisplayDate`, `formatDayName`, `formatDayNumber`.
  - `OfflineFeaturesTest` (14 test): Kiểm tra `Priority.fromLevel`/`fromString`, `RepeatRule.fromString` (kể cả `Locale.ROOT`), `DateUtils.getNextRepeatDate`, `DatabaseHelper.parseTags`/`serializeTags`, `AppPreferences.normalizeLeadMinutes`/`normalizeQuietMinutes`, `ReminderScheduler` null guards (`rescheduleAllReminders`, `cancelReminders`, `adjustForQuietHours`) và `DateUtils.parseDbDate` biên/không hợp lệ.
- **Android Instrumented Tests (22 ca kiểm thử)**:
  - `DatabaseHelperInstrumentedTest` (21 test): Kiểm tra CRUD, `ON DELETE CASCADE`, `getTasks` (lọc ngày, danh mục, ưu tiên, tìm kiếm Unicode/wildcard), `getScheduledTasksForDate`, `getCategoryCounts`, toggle trạng thái, `seedSampleDataIfEmpty`, `createNextOccurrenceIfRecurring`, `getOverdueTasks` & reschedule, `setTaskArchived`/`getArchivedTasks`, `getUpcomingOrSearchTasks`, `getStatsSummary`, `TaskBackupManager` (round-trip & sanitize JSON), `AppPreferences` và `BootReceiver`.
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
