# 📋 Bảng Phân Công Nhiệm Vụ & Hướng Dẫn Tự Học (Nhóm 7 — 5 Thành Viên)

> **Dự án:** To-Do App — Ứng dụng Quản lý Công việc & Lịch trình Cá nhân (Android / Java)  
> **Học phần:** Phát triển ứng dụng trên thiết bị di động (`20261IT6029003` | Khóa 18)  
> **Giảng viên hướng dẫn:** Lê Nguyên Khôi  
> **Quy mô nhóm:** Nhóm 7 (5 thành viên)  
> **Mục tiêu tài liệu:** Giúp từng thành viên biết chính xác mình phụ trách phần nào, cần đọc file nào trước, cần nắm kiến thức Android gì và chuẩn bị trả lời câu hỏi gì khi bảo vệ.

---

## 1. Bảng tổng hợp phân công & tỷ lệ đóng góp

| STT | Thành viên (Họ tên - MSSV) | Vai trò chính | Module / Phạm vi phụ trách | Tỷ lệ |
| :-: | :--- | :--- | :--- | :-: |
| 1 | **Nguyễn Đức Hiền** — `2023605872` | **Nhóm trưởng** — Core UI & Today | Kiến trúc tổng thể, `AndroidManifest`, `TodoApplication`, `MainActivity`, màn hình `Today`, `TaskAdapter`, `UiUtils`, lọc/sắp xếp, Swipe + Undo | 20% |
| 2 | **Trần Hoàng Nam** — `2023605929` | **Lịch, Sắp tới & Thêm nhanh** | Màn hình `Calendar` (14 ngày + Timeline 24h + `DatePickerDialog`), `Upcoming` & tìm kiếm toàn cục, `QuickAdd`, `DateUtils` | 20% |
| 3 | **Đặng Hải Nam** — `2023605947` | **Chi tiết Task, Subtasks & Lặp lại** | Models (`Task`, `Subtask`, `Priority`, `RepeatRule`), `TaskDetailActivity` (ViewBinding, `TaskDetailDialogs`, `TaskDetailFormHelper`), Subtasks, `Archive` | 20% |
| 4 | **Lê Trung Kiên** — `2023604735` | **Database SQLite (DAO) & Backup JSON** | `DatabaseHelper` & các lớp DAO (`TaskDao`, `CategoryDao`, `TagDao`, `SubtaskDao`), `AppExecutors`, Export/Import JSON, `DatabaseHelperInstrumentedTest` | 20% |
| 5 | **Đinh Thế Long** — `2023605549` | **Nhắc nhở, Cài đặt, Thống kê & Dark Mode** | `AppPreferences`, `ReminderScheduler` (`AlarmManager`, `Quiet Hours`), `TaskReminderReceiver` (Done/Snooze), `BootReceiver`, `Settings`, `Stats` & `StatsDao`, Dark Mode, Unit Test | 20% |

---

## 2. Chi tiết nhiệm vụ, cần học gì & đọc ở đâu

> 💡 **Mẹo chung cho cả 5 bạn trước khi đọc code:**
> - Mở project bằng **Android Studio**, bật chế độ xem **Project** hoặc **Android**.
> - Đọc `README.md` trước (5 phút) để hiểu toàn cảnh app làm được gì.
> - Khi đọc 1 màn hình, luôn mở **file XML giao diện** (`app/src/main/res/layout/...`) song song với **file Java** (`app/src/main/java/com/hiennd325/btl_android/...`) để biết nút nào nối với hàm nào.

---

### 👤 Thành viên 1 — Nguyễn Đức Hiền (`2023605872`) — Nhóm trưởng, Điều hướng & Màn hình Hôm nay (Today)

#### 1. Thứ tự đọc file trong project
1. `app/src/main/AndroidManifest.xml` — Xem khai báo các Activity, Receiver và quyền của app.
2. `TodoApplication.java` — Điểm khởi chạy đầu tiên của app (nạp theme sáng/tối).
3. `res/layout/activity_main.xml` + `res/menu/bottom_nav_menu.xml` + `ui/MainActivity.java` — Cách chuyển qua lại 4 tab bằng `BottomNavigationView` và nút `+` (FAB).
4. `res/layout/fragment_today.xml` + `ui/TodayFragment.java` — Màn hình chính "Hôm nay".
5. `res/layout/item_task.xml` + `adapter/TaskAdapter.java` — Cách hiển thị từng thẻ công việc, thanh tiến độ subtask, checkbox.
6. `util/UiUtils.java` — Hàm tiện ích giao diện (đổi `dp`/`sp`, màu sắc, chip, định dạng hiển thị).

#### 2. Kiến thức Android cần học (tìm theo từ khóa trên Android Developers / Google)
- **Activity & Fragment Lifecycle:** `onCreate`, `onViewCreated`, `onResume`, `FragmentManager`, `FragmentTransaction` (tại sao dùng `show/hide` hoặc `replace` để giữ trạng thái tab).
- **RecyclerView & Adapter:** `ViewHolder`, `onCreateViewHolder`, `onBindViewHolder`, `notifyDataSetChanged` / cập nhật list.
- **ItemTouchHelper:** Cách bắt cử chỉ vuốt sang trái để xoá (`onSwiped`) và vẽ nền đỏ khi vuốt (`onChildDraw`), kết hợp `Snackbar.setAction("Undo", ...)` để hoàn tác.

#### 3. Câu hỏi vấn đáp hay gặp
- *Làm sao khi chuyển tab giữa Today và Calendar mà dữ liệu được đồng bộ?*
- *Khi vuốt xoá 1 task rồi bấm Undo thì app khôi phục lại dữ liệu (kể cả subtasks và lịch nhắc) bằng cách nào?*
- *Tại sao phải cập nhật lại ngày hiện tại trong `onResume()`?*

#### 4. Vấn đề đã gặp & cách khắc phục
- Dữ liệu chưa tự cập nhật khi chuyển giữa các tab → làm mới danh sách trong `onResume()`.
- Vuốt xoá task xong bấm Undo bị mất subtask/lịch nhắc → lưu bản sao task kèm subtasks trước khi xoá để khôi phục đầy đủ.
- Qua 0h ngày mới vẫn hiển thị danh sách ngày cũ → tính lại ngày hiện tại mỗi lần quay lại màn hình `Today`.

---

### 👤 Thành viên 2 — Trần Hoàng Nam (`2023605929`) — Lịch tuần, Timeline 24h, Sắp tới & Thêm nhanh

#### 1. Thứ tự đọc file trong project
1. `util/DateUtils.java` — Đọc trước để hiểu cách app lưu ngày dạng chuỗi (`yyyy-MM-dd`), parse ngày an toàn với `ThreadLocal<SimpleDateFormat>`.
2. `res/layout/item_week_day.xml` + `adapter/WeekDayAdapter.java` — Dải lịch ngang 14 ngày.
3. `res/layout/item_timeline_hour.xml` + `res/layout/item_timeline_event.xml` + `adapter/TimelineAdapter.java` — Dòng thời gian 24 giờ (`0:00 - 23:00`) và thẻ sự kiện co giãn theo thời lượng (`1h - 4h`).
4. `res/layout/fragment_calendar.xml` + `ui/CalendarFragment.java` — Nơi ghép dải lịch 14 ngày, `DatePickerDialog`, danh sách việc chưa hẹn giờ và Timeline 24h.
5. `res/layout/fragment_upcoming.xml` + `res/layout/item_section_header.xml` + `ui/UpcomingFragment.java` — Màn hình Sắp tới (7 ngày / tất cả / chưa hẹn giờ) và tìm kiếm toàn cục.
6. `res/layout/bottom_sheet_quick_add.xml` + `ui/QuickAddBottomSheet.java` — Cửa sổ trượt từ dưới lên để thêm nhanh task.

#### 2. Kiến thức Android cần học
- **RecyclerView ngang (`LinearLayoutManager.HORIZONTAL`):** Cách làm thanh chọn ngày 14 ngày cuộn ngang và highlight ngày đang chọn.
- **DatePickerDialog & Calendar API (Java):** `Calendar.getInstance()`, cộng/trừ ngày, lấy thứ trong tuần.
- **Custom LayoutParams động trong RecyclerView:** Cách thay đổi chiều cao (`layoutParams.height`) của 1 thẻ sự kiện dựa trên thời lượng (1h, 2h, 3h, 4h) và xử lý khi 2 sự kiện trùng khung giờ.
- **BottomSheetDialogFragment & Search/TextWatcher:** Tạo hộp thoại thêm nhanh trượt từ dưới màn hình (`QuickAddBottomSheet`) và lọc danh sách theo từ khoá ở `UpcomingFragment`.
- **Truyền dữ liệu qua Intent (`EXTRA_INITIAL_DATE`):** Khi đang chọn ngày X ở Calendar và bấm `+`, làm sao mở `TaskDetailActivity` với ngày mặc định là X.

#### 3. Câu hỏi vấn đáp hay gặp
- *Tại sao `DateUtils` lại dùng `ThreadLocal` cho `SimpleDateFormat`?* (Vì `SimpleDateFormat` không thread-safe khi chạy đa luồng với `AppExecutors`).
- *Nếu 2 công việc đặt trùng khung giờ trên Timeline 24h thì app hiển thị thế nào?*
- *Công việc chưa hẹn giờ (không có giờ bắt đầu) được hiển thị ở đâu trên màn hình Calendar?*

#### 4. Vấn đề đã gặp & cách khắc phục
- Lỗi sai/crash khi parse ngày do `SimpleDateFormat` chạy đa luồng → bọc trong `ThreadLocal` ở `DateUtils`.
- Thẻ sự kiện trên Timeline 24h bị đè khi 2 task trùng khung giờ → chia lại độ rộng theo cột và tính động `layoutParams.height` theo thời lượng.
- Task chưa hẹn giờ không hiện trên Timeline → tách khu vực hiển thị riêng phía trên dòng thời gian.

---

### 👤 Thành viên 3 — Đặng Hải Nam (`2023605947`) — Chi tiết công việc, Subtasks, Lặp lại & Lưu trữ

#### 1. Thứ tự đọc file trong project
1. `model/Task.java`, `model/Subtask.java`, `model/Priority.java`, `model/RepeatRule.java` — Đọc để nắm cấu trúc dữ liệu của 1 công việc.
2. `res/layout/activity_task_detail.xml` + `res/layout/item_subtask_row.xml` + `ui/TaskDetailActivity.java` — Màn hình thêm mới / chỉnh sửa chi tiết công việc (dùng `ViewBinding`).
3. `ui/TaskDetailDialogs.java` + `ui/TaskDetailFormHelper.java` — Các helper tách riêng cho hộp thoại (TimePicker, thêm/sửa subtask, xác nhận xoá/huỷ/trùng lịch) và bind form/chip/subtask.

#### 2. Kiến thức Android cần học
- **ViewBinding (`ActivityTaskDetailBinding`):** Thay thế `findViewById` bằng lớp binding tự sinh từ XML, an toàn kiểu dữ liệu và gọn code hơn.
- **Intent & Activity Result:** Cách mở `TaskDetailActivity` ở 2 chế độ: **Tạo mới** (không có `task_id`) và **Chỉnh sửa** (truyền `task_id` qua `Intent.putExtra`).
- **Material Chip & ChipGroup:** Cách chọn Danh mục, Ưu tiên, Lặp lại, gắn Nhãn (Tags).
- **AlertDialog & OnBackPressedDispatcher:** Cách tạo hộp thoại thêm/sửa Subtask, hộp thoại xác nhận xoá và chặn nút Back khi người dùng có thay đổi chưa lưu (*Unsaved changes guard*).

#### 3. Câu hỏi vấn đáp hay gặp
- *Làm sao app biết người dùng có thay đổi dữ liệu chưa lưu để hiện cảnh báo khi bấm Back?*
- *Cơ chế lặp lại (`RepeatRule`) hoạt động thế nào khi người dùng tích hoàn thành một công việc lặp lại?*
- *Khác biệt giữa Xoá (Delete) và Lưu trữ (Archive) trong app là gì?*

#### 4. Vấn đề đã gặp & cách khắc phục
- Bấm Back làm mất dữ liệu đang nhập dở → lưu trạng thái ban đầu để so sánh và bật hộp thoại cảnh báo khi có thay đổi chưa lưu.
- Hoàn thành task lặp lại làm mất lịch sử lần cũ → giữ bản ghi cũ đã hoàn thành và tự sinh bản ghi mới cho chu kỳ kế tiếp.
- Code Activity bị dài → tách dialog và binding form sang `TaskDetailDialogs` và `TaskDetailFormHelper`.

---

### 👤 Thành viên 4 — Lê Trung Kiên (`2023604735`) — Cơ sở dữ liệu SQLite, Danh mục/Nhãn & Sao lưu JSON

#### 1. Thứ tự đọc file trong project
1. `model/Category.java`, `model/CategoryItem.java`, `model/TagItem.java` — Model danh mục và nhãn.
2. `util/AppExecutors.java` — Cơ chế chạy tác vụ nặng (đọc/ghi DB) trên luồng nền (`SingleThreadExecutor`) và trả kết quả về giao diện (`MainThread Handler`).
3. `database/DatabaseHelper.java` — **Điểm vào chính của DB:** Tạo bảng, khoá ngoại, migration, quản lý transaction (`inTx`) và uỷ quyền truy vấn sang các lớp DAO.
4. Các lớp DAO trong `database/`:
   - `TaskDao.java` — CRUD task, lọc/tìm kiếm, kiểm tra trùng lịch, lặp lại, lưu trữ, import backup & seed dữ liệu mẫu.
   - `CategoryDao.java` — CRUD danh mục, seed danh mục mặc định, đếm task theo danh mục.
   - `TagDao.java` — CRUD nhãn, gộp nhãn khi đổi tên, đồng bộ bảng `task_tags`.
   - `SubtaskDao.java` — CRUD subtask và kiểm tra trạng thái hoàn thành.
5. `util/TaskBackupManager.java` — Đọc/ghi toàn bộ dữ liệu ra file `.json` (hỗ trợ chế độ gộp và ghi đè).
6. `app/src/androidTest/.../DatabaseHelperInstrumentedTest.java` — Xem cách viết test tự động kiểm tra DB.

#### 2. Kiến thức Android cần học
- **SQLiteOpenHelper & DAO Pattern:** `onCreate`, `onUpgrade`, `onConfigure` (bật `PRAGMA foreign_keys = ON` để `ON DELETE CASCADE` hoạt động), và lý do tách truy vấn thành các lớp DAO riêng (`TaskDao`, `CategoryDao`, `TagDao`, `SubtaskDao`, `StatsDao`) thay vì dồn hết vào `DatabaseHelper`.
- **SQLite CRUD & Transaction:** `ContentValues`, `Cursor` (nhớ `close()` hoặc `try-with-resources`), `beginTransaction()` / `setTransactionSuccessful()` / `endTransaction()`, tránh SQL Injection bằng tham số `?`.
- **Singleton Pattern:** Tại sao `DatabaseHelper` chỉ có 1 instance duy nhất trong toàn app.
- **Storage Access Framework (SAF) & JSON (`org.json`):** Cách dùng `JSONObject`, `JSONArray` và `Uri` (`ContentResolver.openOutputStream` / `openInputStream`) để xuất/nhập file JSON mà không cần xin quyền bộ nhớ cũ.

#### 3. Câu hỏi vấn đáp hay gặp
- *Tại sao phải dùng `AppExecutors` mà không gọi `DatabaseHelper` trực tiếp trên UI Thread?* (Tránh giật lag / lỗi ANR).
- *Khi xoá 1 Task thì các Subtask và liên kết Tag của nó xử lý ra sao?* (Nhờ `ON DELETE CASCADE`).
- *Nếu file JSON nhập vào bị lỗi định dạng hoặc trùng dữ liệu thì `TaskBackupManager` xử lý thế nào?*

#### 4. Vấn đề đã gặp & cách khắc phục
- Xoá task nhưng còn sót subtask/liên kết tag → bật `PRAGMA foreign_keys = ON` trong `onConfigure()` và dùng `ON DELETE CASCADE`.
- Truy vấn DB trực tiếp trên UI Thread gây khựng → chuyển toàn bộ sang `SingleThreadExecutor` trong `AppExecutors`.
- File JSON nhập vào bị lỗi định dạng hoặc trùng dữ liệu → kiểm tra cấu trúc trước khi ghi, bọc transaction và hỗ trợ chế độ gộp/thay thế.

---

### 👤 Thành viên 5 — Đinh Thế Long (`2023605549`) — Nhắc nhở, Cài đặt, Thống kê, Dark Mode & Unit Test

#### 1. Thứ tự đọc file trong project
1. `util/AppPreferences.java` — Lưu cấu hình người dùng bằng `SharedPreferences` (theme, thời gian nhắc trước, Quiet Hours).
2. `util/ReminderScheduler.java` — Lập lịch & huỷ báo thức bằng `AlarmManager`, tính toán dời lịch nếu rơi vào Giờ yên lặng (`Quiet Hours`).
3. `receiver/TaskReminderReceiver.java` — Nhận báo thức, tạo `NotificationChannel` và hiển thị thông báo kèm nút **Hoàn thành (Done)** & **Báo lại (Snooze)**.
4. `receiver/BootReceiver.java` — Lắng nghe sự kiện khởi động lại máy (`BOOT_COMPLETED`) để đặt lại toàn bộ lịch nhắc.
5. `res/layout/activity_settings.xml` + `ui/SettingsActivity.java` — Màn hình Cài đặt (Dark Mode, nhắc sớm, Quiet Hours, nút Export/Import JSON).
6. `res/layout/fragment_stats.xml` + `ui/StatsFragment.java` + `database/StatsDao.java` — Màn hình Thống kê tiến độ, biểu đồ 7 ngày và truy vấn thống kê/streak trong SQLite.
7. `res/values/colors.xml` + `res/values-night/colors.xml` + `res/values-night/themes.xml` — Cách Android tự đổi màu khi bật Dark Mode.
8. `app/src/test/.../*.java` — Unit test cho các tính năng offline.

#### 2. Kiến thức Android cần học
- **AlarmManager & PendingIntent:** `setExactAndAllowWhileIdle`, `FLAG_IMMUTABLE`, phân biệt `PendingIntent` của từng task bằng `requestCode` (`taskId`).
- **BroadcastReceiver:** Đăng ký trong `AndroidManifest.xml`, nhận action từ thông báo (Done/Snooze) và `BOOT_COMPLETED`.
- **Notification & Runtime Permission (Android 13+):** `NotificationChannel`, `NotificationCompat.Builder`, xin quyền `POST_NOTIFICATIONS`.
- **SharedPreferences & AppCompatDelegate:** Đổi Dark/Light Mode động bằng `AppCompatDelegate.setDefaultNightMode(...)`.

#### 3. Câu hỏi vấn đáp hay gặp
- *Nếu điện thoại tắt nguồn mở lại thì các báo thức đã hẹn có bị mất không? App xử lý thế nào?* (Mất trên hệ điều hành, nhưng `BootReceiver` bắt `BOOT_COMPLETED` để lập lịch lại từ SQLite).
- *Cơ chế Giờ yên lặng (Quiet Hours) hoạt động ra sao?*
- *Làm sao app đổi giao diện Sáng/Tối mà không phải viết `if/else` đổi màu từng View?* (Dùng thư mục resource `values-night/`).

#### 4. Vấn đề đã gặp & cách khắc phục
- Android 13+ không hiện thông báo nhắc việc → tạo `NotificationChannel` đúng chuẩn và xin quyền `POST_NOTIFICATIONS` lúc chạy.
- Khởi động lại máy bị mất lịch nhắc → thêm `BootReceiver` lắng nghe `BOOT_COMPLETED` để đặt lại báo thức từ SQLite.
- Tính sai giờ dời khi Quiet Hours qua đêm (vd: 22h–07h) → xử lý tách nhánh trường hợp giờ bắt đầu lớn hơn giờ kết thúc.

---

## 3. Lộ trình hoàn thiện & chuẩn bị bảo vệ

| Giai đoạn | Mục tiêu chính | Người thực hiện |
| :--- | :--- | :--- |
| **Giai đoạn 1 — Đọc hiểu & Kiểm thử** | Mỗi thành viên đọc đúng danh sách file của mình theo thứ tự trên. Cài APK lên máy thật, test toàn bộ luồng nghiệp vụ và sửa bug nếu có. | Cả nhóm (mỗi người phụ trách module của mình) |
| **Giai đoạn 2 — Tài liệu & Ảnh chụp** | Chụp đủ ảnh màn hình đưa vào `screenshots/`, cập nhật `README.md`, đối chiếu sơ đồ DB & xuất báo cáo Word (`generate_report.py`). | TV2, TV3 (chụp ảnh), TV4 (ERD), TV5 (tổng hợp báo cáo & README) |
| **Giai đoạn 3 — Slide & Vấn đáp chéo** | Làm slide thuyết trình, phân chia phần trình bày & tập hỏi đáp chéo dựa trên mục *"Câu hỏi vấn đáp hay gặp"* của từng thành viên. | Cả nhóm (TV1 điều phối) |
| **Giai đoạn 4 — Tổng duyệt & Nộp bài** | Chạy thử demo hoàn chỉnh từ đầu đến cuối, quay sẵn 1 video demo dự phòng, đóng gói source code + báo cáo + slide để nộp. | Cả nhóm |
