# -*- coding: utf-8 -*-
"""
Script to generate a comprehensive 30-35 page Word report for Android Course Assignment (BTL Android).
Subject: Phát triển ứng dụng trên thiết bị di động (Mobile Application Development)
Project: To-Do App & Schedule Planner (Java, SQLite, Material Design)
"""

import os
import docx
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import qn, nsdecls

def create_report():
    doc = Document()

    # Page setup - A4, standard academic margins (Top 2cm, Bottom 2cm, Left 2.5cm, Right 2cm)
    sections = doc.sections
    for section in sections:
        section.page_width = Inches(8.27)   # 21.0 cm
        section.page_height = Inches(11.69) # 29.7 cm
        section.top_margin = Inches(0.79)   # ~2.0 cm
        section.bottom_margin = Inches(0.79)# ~2.0 cm
        section.left_margin = Inches(0.98)  # ~2.5 cm
        section.right_margin = Inches(0.79) # ~2.0 cm

    # Set default style to Times New Roman, 12pt, 1.25 line spacing
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Times New Roman'
    font.size = Pt(12)
    font.color.rgb = RGBColor(0x22, 0x22, 0x22)
    style.paragraph_format.line_spacing = 1.25
    style.paragraph_format.space_after = Pt(4)
    style.paragraph_format.space_before = Pt(0)

    # Color palette
    COLOR_PRIMARY = RGBColor(0x1A, 0x36, 0x5D)    # Deep Navy
    COLOR_SECONDARY = RGBColor(0x2B, 0x6C, 0xB0)  # Slate Blue
    COLOR_ACCENT = RGBColor(0x4A, 0x55, 0x68)     # Dark Gray
    COLOR_CODE_BG = "F7FAFC"
    COLOR_TABLE_HEADER = "E2E8F0"
    COLOR_BORDER = "CBD5E0"

    def set_cell_background(cell, fill_hex):
        tcPr = cell._element.get_or_add_tcPr()
        shd = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{fill_hex}"/>')
        tcPr.append(shd)

    def set_cell_margins(cell, top=100, bottom=100, left=150, right=150):
        tcPr = cell._element.get_or_add_tcPr()
        tcMar = parse_xml(f'<w:tcMar {nsdecls("w")}><w:top w:w="{top}" w:type="dxa"/><w:bottom w:w="{bottom}" w:type="dxa"/><w:left w:w="{left}" w:type="dxa"/><w:right w:w="{right}" w:type="dxa"/></w:tcMar>')
        tcPr.append(tcMar)

    def add_title_cover(doc):
        p_univ = doc.add_paragraph()
        p_univ.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_univ.paragraph_format.space_after = Pt(2)
        r = p_univ.add_run("BỘ GIÁO DỤC VÀ ĐÀO TẠO\nTRƯỜNG ĐẠI HỌC CÔNG NGHỆ GIAO THÔNG VẬN TẢI")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(13)
        r.font.bold = True
        r.font.color.rgb = RGBColor(0x11, 0x18, 0x27)

        p_fac = doc.add_paragraph()
        p_fac.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_fac.paragraph_format.space_after = Pt(24)
        r = p_fac.add_run("KHOA CÔNG NGHỆ THÔNG TIN\nBỘ MÔN CÔNG NGHỆ PHẦN MỀM")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.font.bold = True
        r.font.color.rgb = RGBColor(0x37, 0x41, 0x51)

        # Line divider
        p_div = doc.add_paragraph()
        p_div.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_div.paragraph_format.space_after = Pt(40)
        r = p_div.add_run("------------------ * * * ------------------")
        r.font.color.rgb = RGBColor(0x9C, 0xA3, 0xAF)

        p_main_title = doc.add_paragraph()
        p_main_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_main_title.paragraph_format.space_after = Pt(12)
        r = p_main_title.add_run("BÁO CÁO BÀI TẬP LỚN\nHỌC PHẦN: PHÁT TRIỂN ỨNG DỤNG TRÊN THIẾT BỊ DI ĐỘNG")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(17)
        r.font.bold = True
        r.font.color.rgb = RGBColor(0x0F, 0x29, 0x4A)

        p_sub_title = doc.add_paragraph()
        p_sub_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_sub_title.paragraph_format.space_after = Pt(50)
        r = p_sub_title.add_run("ĐỀ TÀI: XÂY DỰNG ỨNG DỤNG QUẢN LÝ CÔNG VIỆC VÀ LỊCH TRÌNH CÁ NHÂN TRÊN NỀN TẢNG ANDROID\n(TO-DO & SCHEDULE PLANNER APP)")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(15)
        r.font.bold = True
        r.font.color.rgb = RGBColor(0x1E, 0x3A, 0x8A)

        # Thông tin sinh viên & giảng viên
        table = doc.add_table(rows=5, cols=2)
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        table.autofit = False
        
        info = [
            ("Giảng viên hướng dẫn:", "ThS. Giảng viên phụ trách môn học"),
            ("Sinh viên thực hiện:", "Nguyễn Đức Hiền"),
            ("Mã sinh viên:", "72DCHT21xxx"),
            ("Lớp học phần:", "Công nghệ thông tin - K72"),
            ("Niên khóa / Học kỳ:", "Học kỳ I - Năm học 2026 - 2027")
        ]

        for i, (label, val) in enumerate(info):
            row = table.rows[i]
            c1, c2 = row.cells[0], row.cells[1]
            c1.width = Inches(2.2)
            c2.width = Inches(4.3)
            
            p1 = c1.paragraphs[0]
            p1.paragraph_format.space_after = Pt(3)
            r1 = p1.add_run(label)
            r1.font.bold = True
            r1.font.name = 'Times New Roman'
            r1.font.size = Pt(12)
            
            p2 = c2.paragraphs[0]
            p2.paragraph_format.space_after = Pt(3)
            r2 = p2.add_run(val)
            r2.font.name = 'Times New Roman'
            r2.font.size = Pt(12)

        for _ in range(3):
            p_space = doc.add_paragraph()
            p_space.paragraph_format.space_after = Pt(10)

        p_loc = doc.add_paragraph()
        p_loc.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p_loc.add_run("Hà Nội, Năm 2026")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.font.bold = True

        doc.add_page_break()

    def add_heading_1(text):
        p = doc.add_paragraph()
        p.paragraph_format.space_before = Pt(18)
        p.paragraph_format.space_after = Pt(8)
        p.paragraph_format.keep_with_next = True
        run = p.add_run(text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(15)
        run.font.bold = True
        run.font.color.rgb = COLOR_PRIMARY
        return p

    def add_heading_2(text):
        p = doc.add_paragraph()
        p.paragraph_format.space_before = Pt(14)
        p.paragraph_format.space_after = Pt(6)
        p.paragraph_format.keep_with_next = True
        run = p.add_run(text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(13.5)
        run.font.bold = True
        run.font.color.rgb = COLOR_SECONDARY
        return p

    def add_heading_3(text):
        p = doc.add_paragraph()
        p.paragraph_format.space_before = Pt(10)
        p.paragraph_format.space_after = Pt(4)
        p.paragraph_format.keep_with_next = True
        run = p.add_run(text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(12.5)
        run.font.bold = True
        run.font.color.rgb = COLOR_ACCENT
        return p

    def add_p(text, bold_prefix=None, indent=True):
        p = doc.add_paragraph()
        p.paragraph_format.line_spacing = 1.2
        p.paragraph_format.space_after = Pt(4)
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        if indent:
            p.paragraph_format.first_line_indent = Inches(0.3)
        if bold_prefix:
            r_bold = p.add_run(bold_prefix)
            r_bold.font.name = 'Times New Roman'
            r_bold.font.size = Pt(12)
            r_bold.font.bold = True
        run = p.add_run(text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(12)
        return p

    def add_bullet(text, bold_title=None, level=0):
        p = doc.add_paragraph(style='List Bullet')
        p.paragraph_format.line_spacing = 1.18
        p.paragraph_format.space_after = Pt(2.5)
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        if bold_title:
            r_bold = p.add_run(bold_title)
            r_bold.font.name = 'Times New Roman'
            r_bold.font.size = Pt(12)
            r_bold.font.bold = True
        run = p.add_run(text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(12)
        return p

    def add_code_block(code_str, language="Java"):
        table = doc.add_table(rows=1, cols=1)
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        table.autofit = False
        cell = table.rows[0].cells[0]
        cell.width = Inches(6.5)
        set_cell_background(cell, COLOR_CODE_BG)
        set_cell_margins(cell, top=80, bottom=80, left=140, right=140)
        
        p = cell.paragraphs[0]
        p.paragraph_format.line_spacing = 1.1
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.space_before = Pt(0)
        run = p.add_run(code_str.strip())
        run.font.name = 'Courier New'
        run.font.size = Pt(9.0)
        run.font.color.rgb = RGBColor(0x1F, 0x29, 0x37)

        p_sp = doc.add_paragraph()
        p_sp.paragraph_format.space_before = Pt(0)
        p_sp.paragraph_format.space_after = Pt(0)
        p_sp.paragraph_format.line_spacing = Pt(4)

    def add_image_figure(img_path, caption, width=Inches(2.5)):
        resolved_path = img_path
        if not os.path.isabs(resolved_path):
            resolved_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), img_path)
        if os.path.exists(resolved_path):
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(8)
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.keep_with_next = True
            run = p.add_run()
            run.add_picture(resolved_path, width=width)
            
            p_cap = doc.add_paragraph()
            p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_cap.paragraph_format.space_after = Pt(10)
            r_cap = p_cap.add_run(caption)
            r_cap.font.name = 'Times New Roman'
            r_cap.font.size = Pt(10.5)
            r_cap.font.italic = True
            r_cap.font.color.rgb = RGBColor(0x4B, 0x55, 0x63)

    def add_table_data(headers, data, col_widths=None):
        table = doc.add_table(rows=len(data) + 1, cols=len(headers))
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        table.autofit = False

        # Header Row
        hdr_row = table.rows[0]
        for idx, title in enumerate(headers):
            cell = hdr_row.cells[idx]
            if col_widths and idx < len(col_widths):
                cell.width = col_widths[idx]
            set_cell_background(cell, COLOR_TABLE_HEADER)
            set_cell_margins(cell, top=80, bottom=80, left=110, right=110)
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_after = Pt(1)
            run = p.add_run(title)
            run.font.name = 'Times New Roman'
            run.font.size = Pt(10.5)
            run.font.bold = True
            run.font.color.rgb = RGBColor(0x0F, 0x17, 0x2A)

        # Data Rows
        for r_idx, row_vals in enumerate(data):
            row = table.rows[r_idx + 1]
            bg_color = "FFFFFF" if r_idx % 2 == 0 else "F8FAFC"
            for c_idx, val in enumerate(row_vals):
                cell = row.cells[c_idx]
                if col_widths and c_idx < len(col_widths):
                    cell.width = col_widths[c_idx]
                set_cell_background(cell, bg_color)
                set_cell_margins(cell, top=65, bottom=65, left=110, right=110)
                p = cell.paragraphs[0]
                p.paragraph_format.line_spacing = 1.1
                p.paragraph_format.space_after = Pt(1)
                p.alignment = WD_ALIGN_PARAGRAPH.LEFT if c_idx > 0 else WD_ALIGN_PARAGRAPH.CENTER
                run = p.add_run(str(val))
                run.font.name = 'Times New Roman'
                run.font.size = Pt(10.0)

        p_sp = doc.add_paragraph()
        p_sp.paragraph_format.space_before = Pt(0)
        p_sp.paragraph_format.space_after = Pt(0)
        p_sp.paragraph_format.line_spacing = Pt(4)

    # ------------------ GENERATE CONTENT ------------------
    print("Generating Cover Page...")
    add_title_cover(doc)

    # ------------------ LỜI CẢM ƠN & LỜI MỞ ĐẦU ------------------
    add_heading_1("LỜI CẢM ƠN")
    add_p("Trước tiên, em xin gửi lời cảm ơn chân thành và sâu sắc nhất đến Ban giám hiệu nhà trường, các thầy cô giáo khoa Công nghệ Thông tin - Bộ môn Công nghệ Phần mềm đã tận tình giảng dạy, truyền đạt những kiến thức chuyên môn quý báu và định hướng nghề nghiệp vững chắc trong suốt quá trình học tập môn Phát triển ứng dụng trên thiết bị di động.")
    add_p("Đặc biệt, em xin gửi lời cảm ơn sâu sắc tới Thầy/Cô phụ trách học phần đã trực tiếp hướng dẫn, giải đáp những vướng mắc kỹ thuật, cung cấp các tài liệu tham khảo giá trị và đưa ra những lời khuyên thiết thực giúp em hoàn thành đề tài bài tập lớn này một cách trọn vẹn nhất.")
    add_p("Mặc dù bản thân đã rất nỗ lực, tích cực nghiên cứu tài liệu từ các nguồn chính thống của Google Android Developers và áp dụng những kiến thức đã học vào thực tiễn xây dựng ứng dụng, song do thời gian và kinh nghiệm thực tế còn hạn chế, báo cáo cũng như ứng dụng khó tránh khỏi những thiếu sót nhất định. Em rất mong nhận được sự đóng góp ý kiến, nhận xét quý báu từ quý Thầy/Cô để ứng dụng được hoàn thiện hơn nữa và làm nền tảng vững chắc cho các dự án sau này.")
    add_p("Em xin chân thành cảm ơn!")
    
    p_sign = doc.add_paragraph()
    p_sign.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    r = p_sign.add_run("Sinh viên thực hiện\nNguyễn Đức Hiền")
    r.font.name = 'Times New Roman'
    r.font.bold = True
    r.font.italic = True
    
    doc.add_page_break()

    # ------------------ MỤC LỤC & DANH MỤC ------------------
    add_heading_1("MỤC LỤC TỔNG QUÁT")
    
    toc_data = [
        ("CHƯƠNG 1: TỔNG QUAN ĐỀ TÀI VÀ CƠ SỞ LÝ THUYẾT", "5"),
        ("  1.1. Tính cấp thiết của đề tài", "5"),
        ("  1.2. Mục tiêu nghiên cứu và phạm vi của đề tài", "5"),
        ("  1.3. Phương pháp nghiên cứu và cách tiếp cận", "6"),
        ("  1.4. Tổng quan về hệ điều hành Android và môi trường phát triển", "6"),
        ("    1.4.1. Kiến trúc phân tầng của hệ điều hành Android", "6"),
        ("    1.4.2. Vòng đời của Activity và Fragment trong Android", "7"),
        ("    1.4.3. Ngôn ngữ lập trình Java trong phát triển Android", "7"),
        ("    1.4.4. Hệ quản trị cơ sở dữ liệu SQLite trong ứng dụng di động", "7"),
        ("    1.4.5. Ngôn ngữ thiết kế Material Design và các thành phần cốt lõi", "8"),
        ("    1.4.6. Phân tích phiên bản Android mục tiêu và tính tương thích ngược", "8"),
        ("CHƯƠNG 2: PHÂN TÍCH YÊU CẦU VÀ THIẾT KẾ HỆ THỐNG", "10"),
        ("  2.1. Yêu cầu bài toán và khảo sát thực tế", "10"),
        ("  2.2. Phân tích yêu cầu chức năng (Functional Requirements)", "10"),
        ("  2.3. Phân tích yêu cầu phi chức năng (Non-Functional Requirements)", "10"),
        ("  2.4. Sơ đồ ca sử dụng (Use Case Diagram) và phân tích các Use Case chính", "11"),
        ("    2.4.1. Sơ đồ Use Case tổng quát", "11"),
        ("    2.4.2. Đặc tả chi tiết các Use Case quan trọng", "11"),
        ("  2.5. Thiết kế kiến trúc phần mềm (Software Architecture)", "12"),
        ("  2.6. Thiết kế cơ sở dữ liệu (Database Design)", "12"),
        ("    2.6.1. Mô hình thực thể liên kết (ERD)", "12"),
        ("    2.6.2. Thiết kế chi tiết các bảng dữ liệu (Data Dictionary)", "13"),
        ("  2.7. Thiết kế giao diện người dùng và phân tích Layout XML (UI/UX)", "14"),
        ("    2.7.1. Hệ thống bảng màu và thiết kế danh mục (Color Tokens & Category)", "14"),
        ("    2.7.2. Phân tích cấu trúc các tệp giao diện XML cốt lõi", "15"),
        ("CHƯƠNG 3: CÀI ĐẶT VÀ HIỆN THỰC HÓA ỨNG DỤNG", "17"),
        ("  3.1. Cấu trúc thư mục, AndroidManifest.xml và build.gradle.kts", "17"),
        ("  3.2. Hiện thực hóa tầng dữ liệu (DatabaseHelper)", "18"),
        ("    3.2.1. Mẫu Singleton và quản lý vòng đời SQLiteOpenHelper", "18"),
        ("    3.2.2. Các thao tác CRUD với Transaction, tìm kiếm và dữ liệu mẫu", "19"),
        ("  3.3. Hiện thực hóa màn hình chính (TodayFragment & TaskAdapter)", "20"),
        ("    3.3.1. Thống kê danh mục, tìm kiếm và tiến độ công việc con", "20"),
        ("    3.3.2. Cử chỉ vuốt xóa kèm hoàn tác (ItemTouchHelper & Snackbar)", "21"),
        ("  3.4. Hiện thực hóa màn hình lịch biểu (CalendarFragment & Adapters)", "22"),
        ("    3.4.1. Thanh chọn ngày 14 ngày & DatePickerDialog (WeekDayAdapter)", "22"),
        ("    3.4.2. Dòng thời gian biểu 24 giờ từ 0:00 đến 23:00 (TimelineAdapter)", "23"),
        ("  3.5. Hiện thực hóa màn hình chi tiết công việc (TaskDetailActivity)", "24"),
        ("    3.5.1. Tạo mới, chỉnh sửa, Subtasks và cảnh báo thay đổi chưa lưu", "24"),
        ("  3.6. Phân tích chi tiết các luồng xử lý nghiệp vụ (Sequence Flows)", "25"),
        ("    3.6.1. Luồng khởi tạo dữ liệu mẫu và khôi phục trạng thái Fragment", "25"),
        ("    3.6.2. Luồng lọc nhanh theo danh mục và tìm kiếm thời gian thực", "26"),
        ("    3.6.3. Luồng vuốt xóa và hoàn tác (Swipe-to-Delete & Undo Snackbar)", "26"),
        ("    3.6.4. Luồng lập lịch và đồng bộ dòng thời gian 24 giờ", "26"),
        ("    3.6.5. Luồng tạo, sửa và xóa công việc trong TaskDetailActivity", "27"),
        ("  3.7. Xử lý bất đồng bộ và an toàn đa luồng (Concurrency & Thread-Safety)", "27"),
        ("    3.7.1. Điều phối luồng với AppExecutors và bảo vệ vòng đời UI", "27"),
        ("    3.7.2. Tính an toàn đa luồng của DatabaseHelper và ThreadLocal trong DateUtils", "28"),
        ("  3.8. Thông báo nhắc nhở cục bộ và Giao diện tối (Reminders & Dark Mode)", "29"),
        ("CHƯƠNG 4: KIỂM THỬ VÀ ĐÁNH GIÁ KẾT QUẢ", "30"),
        ("  4.1. Mục tiêu và chiến lược kiểm thử", "30"),
        ("  4.2. Môi trường kiểm thử phần mềm", "30"),
        ("  4.3. Kết quả kiểm thử tự động và kịch bản kiểm thử thủ công", "30"),
        ("    4.3.1. Kiểm thử đơn vị JVM (ExampleUnitTest, FunctionalityUnitTest, DateUtilsUnitTest)", "30"),
        ("    4.3.2. Kiểm thử thiết bị Android (DatabaseHelperInstrumentedTest & ExampleInstrumentedTest)", "32"),
        ("    4.3.3. Bảng kịch bản kiểm thử giao diện và chức năng thủ công", "33"),
        ("    4.3.4. Phân tích kiểm thử bảo mật, toàn vẹn dữ liệu và giá trị biên", "34"),
        ("  4.4. Kết quả nghiệm thu và đánh giá hiệu năng", "35"),
        ("CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", "36"),
        ("  5.1. Những kết quả đã đạt được", "36"),
        ("  5.2. Những hạn chế còn tồn tại", "36"),
        ("  5.3. Hướng phát triển và mở rộng trong tương lai", "36"),
        ("TÀI LIỆU THAM KHẢO", "37")
    ]

    for item, page in toc_data:
        p_toc = doc.add_paragraph()
        p_toc.paragraph_format.space_after = Pt(0)
        p_toc.paragraph_format.line_spacing = 0.98
        r_item = p_toc.add_run(item)
        r_item.font.name = 'Times New Roman'
        r_item.font.size = Pt(9.5)
        if "CHƯƠNG" in item or "TÀI LIỆU" in item:
            r_item.font.bold = True
            r_item.font.color.rgb = COLOR_PRIMARY
        
        # Dots leader
        dots_len = max(5, 78 - len(item))
        r_dots = p_toc.add_run(" " + "." * dots_len + " ")
        r_dots.font.name = 'Times New Roman'
        r_dots.font.size = Pt(9.5)
        r_dots.font.color.rgb = RGBColor(0x9C, 0xA3, 0xAF)

        r_page = p_toc.add_run(page)
        r_page.font.name = 'Times New Roman'
        r_page.font.bold = True
        r_page.font.size = Pt(9.5)

    doc.add_page_break()

    # ------------------ DANH MỤC HÌNH VẼ & BẢNG BIỂU ------------------
    add_heading_1("DANH MỤC SƠ ĐỒ VÀ BẢNG BIỂU")
    
    add_heading_2("1. Danh mục sơ đồ và hình ảnh minh họa (Diagrams & Figures)")
    figures = [
        ("Sơ đồ 2.1: Sơ đồ kiến trúc tổng thể MVC kết hợp Executors, Receiver và SQLite Singleton", "Chương 2"),
        ("Sơ đồ 2.2: Sơ đồ quan hệ thực thể cơ sở dữ liệu (ERD) todo_app.db", "Chương 2"),
        ("Sơ đồ 2.3: Cây phân cấp thành phần giao diện XML chính của ứng dụng", "Chương 2"),
        ("Hình 3.1: Màn hình chính Today với 4 thẻ danh mục, thanh tìm kiếm và tiến độ subtasks", "Chương 3"),
        ("Hình 3.2: Trạng thái lọc công việc theo danh mục trên màn hình Today", "Chương 3"),
        ("Hình 3.3: Màn hình Calendar với dải chọn ngày 14 ngày và dòng thời gian 24 giờ", "Chương 3"),
        ("Hình 3.4: Giao diện tạo mới công việc trong TaskDetailActivity", "Chương 3"),
        ("Hình 3.5: Giao diện chỉnh sửa chi tiết công việc và danh sách subtasks", "Chương 3"),
        ("Hình 3.6: Hộp thoại thêm và chỉnh sửa công việc con (Subtask)", "Chương 3"),
        ("Hình 3.7: Hộp thoại xác nhận xóa công việc trong TaskDetailActivity", "Chương 3"),
        ("Sơ đồ 3.1: Luồng điều phối bất đồng bộ giữa Fragment/Activity và AppExecutors", "Chương 3"),
    ]
    for fig, pge in figures:
        p = doc.add_paragraph(style='List Bullet')
        p.paragraph_format.space_after = Pt(3)
        r = p.add_run(f"{fig} ")
        r.font.name = 'Times New Roman'
        r_p = p.add_run(f"({pge})")
        r_p.font.italic = True
        r_p.font.color.rgb = RGBColor(0x64, 0x74, 0x8B)

    add_heading_2("2. Danh mục bảng biểu (Tables)")
    tables = [
        ("Bảng 1.1: Bảng so sánh các phiên bản Android và mức độ hỗ trợ", "Chương 1"),
        ("Bảng 2.1: Bảng đặc tả Use Case Tạo mới công việc (Create Task)", "Chương 2"),
        ("Bảng 2.2: Bảng đặc tả Use Case Quản lý công việc con (Manage Subtasks)", "Chương 2"),
        ("Bảng 2.3: Bảng cấu trúc thực thể tasks trong cơ sở dữ liệu SQLite", "Chương 2"),
        ("Bảng 2.4: Bảng cấu trúc thực thể subtasks trong cơ sở dữ liệu SQLite", "Chương 2"),
        ("Bảng 2.5: Bảng hệ thống mã màu ngữ nghĩa và danh mục (values/ và values-night/)", "Chương 2"),
        ("Bảng 2.6: Bảng phân tích các tệp giao diện XML và thành phần điều khiển", "Chương 2"),
        ("Bảng 3.1: Bảng tổng hợp các lớp tiện ích và nhắc nhở (DateUtils, UiUtils, ReminderScheduler, Receiver)", "Chương 3"),
        ("Bảng 4.1: Bảng thông số môi trường thiết bị kiểm thử ứng dụng", "Chương 4"),
        ("Bảng 4.2: Bảng tổng hợp 17 ca kiểm thử đơn vị JVM (Unit Test Cases)", "Chương 4"),
        ("Bảng 4.3: Bảng tổng hợp 9 ca kiểm thử tích hợp thiết bị (Instrumented Tests)", "Chương 4"),
        ("Bảng 4.4: Bảng tổng hợp kịch bản kiểm thử giao diện và chức năng thủ công", "Chương 4"),
    ]
    for tb, pge in tables:
        p = doc.add_paragraph(style='List Bullet')
        p.paragraph_format.space_after = Pt(3)
        r = p.add_run(f"{tb} ")
        r.font.name = 'Times New Roman'
        r_p = p.add_run(f"({pge})")
        r_p.font.italic = True
        r_p.font.color.rgb = RGBColor(0x64, 0x74, 0x8B)

    doc.add_page_break()

    # =========================================================================
    # CHƯƠNG 1
    # =========================================================================
    add_heading_1("CHƯƠNG 1: TỔNG QUAN ĐỀ TÀI VÀ CƠ SỞ LÝ THUYẾT")
    
    add_heading_2("1.1. Tính cấp thiết của đề tài")
    add_p("Trong kỷ nguyên số hóa và nhịp sống hiện đại ngày nay, con người phải đối mặt với một khối lượng thông tin và công việc vô cùng khổng lồ. Từ các nhiệm vụ chuyên môn nơi công sở, kế hoạch học tập tại trường lớp, đến các mục tiêu rèn luyện sức khỏe, chăm sóc tinh thần và những sinh hoạt thường nhật, việc quản lý thời gian một cách khoa học trở thành một kỹ năng sống còn quyết định sự thành công và chất lượng cuộc sống của mỗi cá nhân.")
    add_p("Tuy nhiên, phần lớn mọi người thường gặp phải những khó khăn điển hình như:")
    add_bullet(" Tình trạng ghi nhớ rời rạc, ghi chú ra nhiều mẩu giấy nhớ hoặc các ứng dụng không chuyên biệt dẫn tới việc bỏ quên những thời hạn quan trọng (deadlines).", "Sự phân tán thông tin:")
    add_bullet(" Người dùng thường chỉ liệt kê đầu việc mà không ước lượng thời gian thực hiện, dẫn đến việc xếp quá nhiều việc vào cùng một thời điểm gây quá tải và áp lực tâm lý.", "Thiếu góc nhìn trực quan về quỹ thời gian:")
    add_bullet(" Nhiều ứng dụng hiện nay quá cồng kềnh, đòi hỏi kết nối mạng liên tục, quá nhiều tính năng dư thừa làm sao nhãng người dùng, hoặc thiếu sự phân chia rõ ràng theo các khía cạnh cân bằng cuộc sống (Công việc, Sức khỏe, Thư giãn tinh thần).", "Độ phức tạp không cần thiết:")
    add_p("Trước thực trạng đó, việc nghiên cứu và phát triển một ứng dụng di động nhỏ gọn, hoạt động độc lập và hoàn toàn offline, sở hữu giao diện trực quan theo chuẩn Material Design, kết hợp giữa mô hình danh sách kiểm tra (To-Do List) và dòng thời gian trong ngày (Daily Timeline Schedule) là một nhu cầu thực tế và vô cùng cấp thiết. Đề tài 'Xây dựng ứng dụng quản lý công việc và lịch trình cá nhân trên nền tảng Android' không chỉ giải quyết triệt để các vấn đề quản trị cá nhân nêu trên mà còn là cơ hội thực hành toàn diện các kiến thức lập trình di động cốt lõi.")

    add_heading_2("1.2. Mục tiêu nghiên cứu và phạm vi của đề tài")
    add_p("Đề tài tập trung vào việc nghiên cứu kiến trúc hệ thống và xây dựng hoàn chỉnh một ứng dụng quản lý công việc di động Native trên nền tảng Android. Cụ thể, các mục tiêu bao gồm:")
    add_bullet(" Nắm vững kiến trúc ứng dụng Android, vòng đời linh kiện (Activity, Fragment Lifecycle), cơ chế quản lý giao diện qua RecyclerView và Adapter Pattern.", "Mục tiêu về mặt kiến thức:")
    add_bullet(" Làm chủ kỹ thuật lưu trữ dữ liệu cục bộ bằng SQLite Database, tối ưu hóa các truy vấn SQL, đảm bảo tính toàn vẹn dữ liệu thông qua ràng buộc khóa ngoại (Foreign Key Constraints) và thao tác xóa theo tầng (ON DELETE CASCADE).", "Mục tiêu về lưu trữ dữ liệu:")
    add_bullet(" Xây dựng ứng dụng hoàn chỉnh 'To-Do & Schedule Planner' chạy mượt mà trên các thiết bị Android từ phiên bản 7.0 (API level 24) đến phiên bản mới nhất (Android 16, API level 36), cung cấp đầy đủ các tính năng: phân loại công việc theo danh mục, quản lý công việc con, tìm kiếm thời gian thực, lọc nhanh, cử chỉ vuốt xóa thông minh, dòng thời gian 24 giờ (0:00 đến 23:00), thông báo nhắc nhở cục bộ và giao diện tối (Dark Mode).", "Mục tiêu về sản phẩm:")
    add_p("Phạm vi đề tài:")
    add_bullet(" Ứng dụng di động độc lập (Standalone Native App), dữ liệu được lưu trữ an toàn trong bộ nhớ nội bộ của thiết bị mà không phụ thuộc vào kết nối Internet hay server bên ngoài.", "Phạm vi hệ thống:")
    add_bullet(" Hướng tới học sinh, sinh viên, nhân viên văn phòng và bất kỳ cá nhân nào có nhu cầu quản lý công việc, thiết lập lối sống kỷ luật và cân bằng quỹ thời gian mỗi ngày.", "Đối tượng phục vụ:")

    add_heading_2("1.3. Phương pháp nghiên cứu và cách tiếp cận")
    add_p("Để thực hiện đề tài đạt chất lượng cao nhất, phương pháp tiếp cận được chia thành 4 giai đoạn cụ thể:")
    add_bullet(" Nghiên cứu tài liệu chính thức từ Google Android Developers (developer.android.com), các cuốn sách chuyên ngành về kiến trúc phần mềm di động, tài liệu hướng dẫn thiết kế Material Design 3 và tiêu chuẩn lập trình Java.", "1. Nghiên cứu lý thuyết:")
    add_bullet(" Khảo sát và đánh giá ưu nhược điểm của các ứng dụng quản lý công việc phổ biến trên Google Play Store (như Google Tasks, TickTick, Microsoft To Do, Notion), từ đó rút ra bài học về trải nghiệm người dùng (UX) tối giản và loại bỏ những thao tác rườm rà.", "2. Khảo sát thực tiễn:")
    add_bullet(" Áp dụng mô hình kiến trúc MVC (Model-View-Controller) kết hợp Helper pattern. Thiết kế các đối tượng dữ liệu rõ ràng, chuẩn hóa cơ sở dữ liệu SQLite ở dạng chuẩn 3 (3NF) để tránh dư thừa dữ liệu.", "3. Thiết kế hệ thống:")
    add_bullet(" Xây dựng mã nguồn trên môi trường Android Studio Iguana / Ladybug, kiểm thử liên tục trên máy ảo (AVD Emulator) và thiết bị Android thật, thực hiện tối ưu hiệu năng bộ nhớ và xử lý ngoại lệ.", "4. Thực nghiệm và tối ưu:")

    add_heading_2("1.4. Tổng quan về hệ điều hành Android và môi trường phát triển")
    add_heading_3("1.4.1. Kiến trúc phân tầng của hệ điều hành Android")
    add_p("Android là một hệ điều hành mã nguồn mở dựa trên nhân Linux (Linux Kernel), được Google thiết kế chuyên biệt cho các thiết bị màn hình cảm ứng di động. Kiến trúc của Android được cấu trúc thành 5 tầng chức năng chính từ thấp lên cao như sau:")
    add_bullet(" Tầng thấp nhất, đóng vai trò quản lý phần cứng (Hardware Abstraction Layer), quản lý bộ nhớ, tiến trình, trình điều khiển thiết bị (Camera, Bluetooth, Wi-Fi, Audio) và bảo mật cấp thấp.", "1. Nhân Linux (Linux Kernel):")
    add_bullet(" Bao gồm các thư viện C/C++ hiệu năng cao như WebKit, OpenGL ES, FreeType, SQLite và môi trường thực thi Android Runtime (ART) thay thế cho máy ảo Dalvik cũ. ART sử dụng cơ chế biên dịch AOT (Ahead-Of-Time) kết hợp JIT (Just-In-Time) giúp tối ưu hóa thời gian thực thi mã bytecode DEX và tiết kiệm pin.", "2. Android Runtime (ART) & Native C/C++ Libraries:")
    add_bullet(" Cung cấp toàn bộ các API Java cấp cao cho phép lập trình viên xây dựng ứng dụng, bao gồm Activity Manager, Window Manager, Content Providers, View System, Notification Manager, Resource Manager.", "3. Tầng khung ứng dụng (Application Framework):")
    add_bullet(" Tầng trên cùng nơi người dùng tương tác trực tiếp với các ứng dụng cài đặt sẵn (Điện thoại, Tin nhắn, Trình duyệt) và các ứng dụng do bên thứ ba phát triển (To-Do App).", "4. Tầng ứng dụng (Applications Layer):")

    add_heading_3("1.4.2. Vòng đời của Activity và Fragment trong Android")
    add_p("Trong mô hình lập trình Android, Activity đại diện cho một màn hình đơn lẻ có giao diện người dùng. Việc quản lý vòng đời (Lifecycle) là yếu tố sống còn để đảm bảo ứng dụng hoạt động ổn định, tránh rò rỉ bộ nhớ (memory leaks) và không bị gián đoạn khi người dùng xoay màn hình hoặc nhận cuộc gọi.")
    add_bullet(" Hệ thống gọi khi Activity được khởi tạo lần đầu. Đây là nơi thực hiện khởi tạo tài nguyên, nạp layout giao diện XML bằng setContentView() và liên kết các view điều khiển.", "onCreate():")
    add_bullet(" Được gọi khi Activity bắt đầu hiển thị trên màn hình nhưng người dùng chưa thể tương tác.", "onStart():")
    add_bullet(" Activity bước vào trạng thái tương tác trực tiếp (Foreground). Ứng dụng luôn lắng nghe sự kiện của người dùng tại trạng thái này. Trong To-Do App, hàm onResume() được tận dụng triệt để để tự động nạp lại dữ liệu mới nhất từ SQLite mỗi khi người dùng quay trở lại màn hình chính.", "onResume():")
    add_bullet(" Được gọi khi một Activity khác đè lên một phần (chẳng hạn như hộp thoại xác nhận). Cần tạm dừng các tác vụ tốn tài nguyên.", "onPause():")
    add_bullet(" Activity bị che khuất hoàn toàn. Các tác vụ chạy nền nặng cần được dừng lại để giải phóng RAM cho hệ thống.", "onStop():")
    add_bullet(" Được gọi trước khi Activity bị giải phóng hoàn toàn khỏi bộ nhớ RAM.", "onDestroy():")
    add_p("Fragment đại diện cho một phần hành vi hoặc giao diện người dùng có thể tái sử dụng bên trong một Activity. Ứng dụng đã sử dụng hai Fragment chính là TodayFragment và CalendarFragment gắn vào MainActivity thông qua FragmentManager và thẻ BottomNavigationView, giúp việc chuyển đổi tab diễn ra mượt mà mà không phải tạo mới toàn bộ cửa sổ ứng dụng.")

    add_heading_3("1.4.3. Ngôn ngữ lập trình Java trong phát triển Android")
    add_p("Dự án được xây dựng hoàn toàn bằng ngôn ngữ lập trình Java (phiên bản Java 11). Java mang lại tính ổn định cao, cú pháp hướng đối tượng chặt chẽ (OOP), thư viện phong phú và khả năng tương thích tuyệt vời với mọi thế hệ máy ảo Android. Việc sử dụng Java giúp việc kiểm soát luồng dữ liệu, quản lý bộ nhớ thông qua cơ chế thu gom rác tự động (Garbage Collector) và việc triển khai các mẫu thiết kế (Design Patterns) như Singleton, Factory, Adapter trở nên tường minh và dễ bảo trì.")

    add_heading_3("1.4.4. Hệ quản trị cơ sở dữ liệu SQLite trong ứng dụng di động")
    add_p("SQLite là một hệ quản trị cơ sở dữ liệu quan hệ (RDBMS) nhúng trực tiếp vào trong tiến trình của ứng dụng mà không cần cấu hình server hay tiến trình độc lập. Các ưu điểm nổi bật của SQLite trong ứng dụng di động bao gồm:")
    add_bullet(" Cơ sở dữ liệu nằm gọn trong một file đơn duy nhất được lưu trữ tại đường dẫn nội bộ an toàn /data/data/<package_name>/databases/.", "Zero-Configuration & Self-contained:")
    add_bullet(" Đảm bảo 4 tính chất quan trọng của cơ sở dữ liệu giao dịch: Tính nguyên tử (Atomicity), Tính nhất quán (Consistency), Tính cô lập (Isolation) và Tính bền vững (Durability).", "Tuân thủ tiêu chuẩn ACID:")
    add_bullet(" Hỗ trợ các kiểu dữ liệu động, cơ chế khóa ngoại (Foreign Keys) để bảo vệ tính toàn vẹn dữ liệu khi thực hiện liên kết giữa bảng công việc cha (tasks) và các công việc con (subtasks).", "Tính toàn vẹn tham chiếu:")

    add_heading_3("1.4.5. Ngôn ngữ thiết kế Material Design và các thành phần cốt lõi")
    add_p("Material Design là ngôn ngữ thiết kế do Google phát triển, lấy cảm hứng từ thế giới thực với các khái niệm về ánh sáng, bóng đổ, chiều sâu không gian (Elevation) và các chuyển động tự nhiên. Trong ứng dụng To-Do App, các thành phần Material Design hiện đại được áp dụng triệt để bao gồm:")
    add_bullet(" Cung cấp thanh điều hướng chuyển đổi tab trực quan ở đáy màn hình, phù hợp với thao tác một tay của người dùng hiện đại.", "BottomNavigationView:")
    add_bullet(" Tạo hiệu ứng thẻ nổi 3D với góc bo tròn mềm mại và đổ bóng tinh tế, giúp phân tách rõ ràng các nhóm danh mục và từng đầu việc.", "Material CardView:")
    add_bullet(" Cho phép người dùng chọn danh mục (Work, Health, Mental Health, Others) một cách trực quan, có hiệu ứng đổi màu khi được kích hoạt.", "Chip và ChipGroup:")
    add_bullet(" Nút hành động nổi ở góc dưới màn hình, tạo điểm nhấn nổi bật khuyến khích người dùng thêm mới công việc nhanh chóng.", "FloatingActionButton (FAB):")

    add_heading_3("1.4.6. Phân tích phiên bản Android mục tiêu và tính tương thích ngược")
    add_p("Trong dự án này, thông số kỹ thuật biên dịch được lựa chọn chiến lược là minSdk = 24 (Android 7.0 Nougat) và targetSdk = 36 (Android 16). Việc thiết lập này đem lại những lợi thế kỹ thuật rõ rệt:")
    add_bullet("Theo thống kê chính thức từ Google Play Console, việc hỗ trợ từ Android 7.0 (API 24) trở lên giúp ứng dụng có thể tiếp cận và cài đặt được trên hơn 96.8% tổng số thiết bị Android đang hoạt động trên toàn thế giới.", "Độ phủ thiết bị cực rộng:")
    add_bullet("Tận dụng các tính năng hiện đại nhất của Java 8/11 như Lambda Expressions, Stream API và Time API mà không cần sử dụng thư viện khử đường (Desugaring) phức tạp.", "Tận dụng Java 8/11 Language Features:")
    add_bullet("Tuân thủ các chính sách bảo mật ngặt nghèo nhất của các phiên bản Android mới nhất về quản lý quyền truy cập bộ nhớ scoped storage, tối ưu pin nền (Doze Mode) và các quy chuẩn đóng gói ứng dụng.", "Tương thích các tiêu chuẩn bảo mật mới:")

    add_p("Dưới đây là bảng so sánh thị phần và đặc tính kỹ thuật các phiên bản Android chính:")
    android_versions = [
        ("Android 7.0 - 7.1", "API 24 - 25", "Hỗ trợ đa nhiệm chia đôi màn hình, tối ưu Doze Mode", "minSdk của dự án"),
        ("Android 8.0 - 9.0", "API 26 - 28", "Giới hạn dịch vụ nền (Background limits), Kênh thông báo", "Hỗ trợ đầy đủ"),
        ("Android 10 - 12", "API 29 - 31", "Giao diện tối Dark Theme, Scoped Storage, Splash Screen", "Hỗ trợ đầy đủ"),
        ("Android 13 - 14", "API 33 - 34", "Cấp quyền thông báo động, Ngôn ngữ theo từng app", "Tương thích cao"),
        ("Android 15 - 16", "API 35 - 36", "Tối ưu hóa hiệu năng ART 14, Edge-to-edge mặc định", "targetSdk của dự án")
    ]
    add_table_data(["Phiên bản Android", "Mức API", "Điểm nổi bật chính", "Mức độ hỗ trợ trong dự án"], android_versions, [Inches(1.5), Inches(1.1), Inches(2.4), Inches(1.5)])

    doc.add_page_break()

    # =========================================================================
    # CHƯƠNG 2
    # =========================================================================
    add_heading_1("CHƯƠNG 2: PHÂN TÍCH YÊU CẦU VÀ THIẾT KẾ HỆ THỐNG")
    
    add_heading_2("2.1. Yêu cầu bài toán và khảo sát thực tế")
    add_p("Sau khi tiến hành khảo sát hành vi của nhóm người dùng trẻ (sinh viên, người mới đi làm), bài toán đặt ra yêu cầu xây dựng một ứng dụng thỏa mãn các tiêu chí sau:")
    add_bullet(" Không yêu cầu đăng nhập tài khoản phức tạp, mở ứng dụng là có thể sử dụng được ngay.", "Tốc độ và sự riêng tư:")
    add_bullet(" Có cái nhìn tổng quát về số lượng công việc còn tồn đọng trong ngày phân chia theo các nhóm lĩnh vực quan trọng.", "Theo dõi đa chiều:")
    add_bullet(" Hỗ trợ chia nhỏ mục tiêu lớn thành các bước thực hiện cụ thể (subtasks), giúp người dùng không bị nản lòng và dễ dàng theo dõi tiến độ hoàn thành.", "Chia nhỏ công việc:")
    add_bullet(" Kết hợp giữa danh sách việc cần làm và thời gian biểu, giúp người dùng hình dung rõ mình sẽ làm việc gì vào khung giờ nào trong ngày.", "Sắp xếp theo dòng thời gian:")

    add_heading_2("2.2. Phân tích yêu cầu chức năng (Functional Requirements)")
    add_p("Hệ thống phần mềm cung cấp các phân hệ chức năng chính như sau:")
    add_bullet(" Cho phép người dùng nhập tiêu đề, chọn danh mục, chọn ngày qua DatePickerDialog, thiết lập khung giờ thực hiện 24 giờ (Start hour từ 0:00 đến 23:00 hoặc không hẹn giờ), thời lượng dự kiến (Duration từ 1h đến 4h), và thêm danh sách các việc phụ cần làm.", "1. Phân hệ Quản lý công việc (Task Management):")
    add_bullet(" Cho phép chỉnh sửa toàn bộ thông tin của công việc đã có; đánh dấu hoàn thành nhanh bằng checkbox (trên cả Today và Timeline); xóa công việc bằng cử chỉ vuốt kèm Undo Snackbar hoặc nút xóa có hộp thoại xác nhận; cảnh báo thay đổi chưa lưu (Unsaved changes guard) khi thoát.", "2. Phân hệ Cập nhật trạng thái và Bảo vệ dữ liệu:")
    add_bullet(" Cho phép thêm, chạm để chỉnh sửa tiêu đề, xóa và tích chọn hoàn thành từng subtask riêng biệt; hiển thị thanh tiến độ ProgressBar cùng tỷ lệ hoàn thành (x/y) và danh sách subtask thụt lề ngay trên thẻ công việc chính.", "3. Phân hệ Quản lý công việc con (Subtasks Checklist & Progress):")
    add_bullet(" Thống kê tổng số công việc của 4 nhóm danh mục: Sức khỏe (Health), Công việc (Work), Tinh thần (Mental Health) và Khác (Others); chạm vào thẻ để lọc tức thì; hỗ trợ thanh tìm kiếm thời gian thực (Real-time Search) theo tiêu đề kết hợp với bộ lọc danh mục.", "4. Phân hệ Phân loại, Lọc và Tìm kiếm thời gian thực:")
    add_bullet(" Hiển thị thanh chọn ngày 14 ngày liên tiếp kèm DatePickerDialog khi chạm vào tiêu đề ngày để nhảy nhanh tới bất kỳ ngày nào; hiển thị dòng thời gian 24 giờ (0:00 - 23:00) với thẻ sự kiện co giãn theo thời lượng, tóm tắt danh sách việc chưa hẹn giờ và trạng thái trống.", "5. Phân hệ Lịch biểu và Dòng thời gian 24 giờ (Calendar & Timeline):")
    add_bullet(" Tự động lập lịch nhắc nhở cục bộ qua AlarmManager và TaskReminderReceiver trước giờ bắt đầu 15 phút; hỗ trợ giao diện tối (Dark Mode) tự động theo hệ thống thông qua tài nguyên res/values-night/.", "6. Phân hệ Thông báo nhắc nhở và Giao diện tối (Reminders & Dark Mode):")

    add_heading_2("2.3. Phân tích yêu cầu phi chức năng (Non-Functional Requirements)")
    add_bullet(" Thời gian khởi động ứng dụng và nạp dữ liệu dưới 1 giây. Các thao tác vuốt, chạm, mở dialog và chuyển tab đạt tốc độ khung hình 60 FPS, không có hiện tượng giật lag.", "1. Hiệu năng (Performance):")
    add_bullet(" Dữ liệu được lưu trữ trực tiếp trên thiết bị (Local SQLite), không gửi dữ liệu ra bên ngoài, đảm bảo quyền riêng tư tuyệt đối cho người dùng.", "2. Tính bảo mật và Riêng tư (Privacy):")
    add_bullet(" Ứng dụng hoạt động ổn định 100% khi không có kết nối mạng (Internet Offline Mode).", "3. Tính sẵn sàng (Availability):")
    add_bullet(" Mã nguồn được phân tách module rõ ràng theo mô hình MVC, tên biến và phương thức tuân thủ chuẩn Clean Code của Java, dễ dàng mở rộng và bổ sung tính năng mới.", "4. Khả năng bảo trì và Mở rộng (Maintainability):")
    add_bullet(" Giao diện tuân thủ bảng màu Material Design tinh tế, font chữ chuẩn, độ tương phản cao, kích thước nút bấm tối thiểu 48x48dp đảm bảo thao tác chính xác.", "5. Tính khả dụng (Usability):")

    add_heading_2("2.4. Sơ đồ ca sử dụng (Use Case Diagram) và phân tích các Use Case chính")
    add_heading_3("2.4.1. Sơ đồ Use Case tổng quát")
    add_p("Trong hệ thống To-Do App, Actor chính là 'Người dùng' (User). Các ca sử dụng chính bao gồm: Xem danh sách công việc hôm nay, Lọc theo danh mục, Thêm mới công việc, Sửa công việc, Xóa công việc, Đánh dấu hoàn thành, Xem dòng thời gian biểu và Quản lý Subtasks.")

    # Mô tả Use Case bằng bảng
    add_heading_3("2.4.2. Đặc tả chi tiết các Use Case quan trọng")
    add_p("Dưới đây là bảng đặc tả chi tiết cho 2 Use Case cốt lõi của hệ thống:")

    uc1_data = [
        ("Tên Use Case", "Tạo mới công việc (Create Task)"),
        ("Tác nhân (Actor)", "Người dùng (User)"),
        ("Tiền điều kiện", "Ứng dụng đang mở tại màn hình chính hoặc màn hình lịch."),
        ("Luồng sự kiện chính", "1. Người dùng nhấn vào nút FloatingActionButton (+).\n"
                               "2. Hệ thống mở màn hình TaskDetailActivity với các trường trống.\n"
                               "3. Người dùng nhập tên công việc, chọn danh mục (Chip).\n"
                               "4. Người dùng tùy chọn khung giờ (Start hour) và thời lượng (Duration).\n"
                               "5. Người dùng nhấn nút '+' để thêm các công việc con (nếu có).\n"
                               "6. Người dùng nhấn nút 'SAVE' ở góc trên bên phải.\n"
                               "7. Hệ thống kiểm tra tính hợp lệ, lưu vào SQLite và quay lại màn hình chính."),
        ("Luồng ngoại lệ", "Nếu người dùng để trống tiêu đề công việc, hệ thống hiển thị thông báo lỗi Toast và không cho phép lưu.")
    ]
    add_table_data(["Thuộc tính", "Nội dung chi tiết"], uc1_data, [Inches(1.8), Inches(4.7)])

    uc2_data = [
        ("Tên Use Case", "Quản lý công việc con (Manage Subtasks)"),
        ("Tác nhân (Actor)", "Người dùng (User)"),
        ("Tiền điều kiện", "Người dùng đang ở trong màn hình chi tiết công việc (TaskDetailActivity)."),
        ("Luồng sự kiện chính", "1. Người dùng nhấn nút '+ Add subtask'.\n"
                               "2. Hệ thống hiển thị AlertDialog có chứa EditText.\n"
                               "3. Người dùng nhập nội dung subtask và bấm 'Add'.\n"
                               "4. Subtask mới xuất hiện trong danh sách hiển thị bên dưới.\n"
                               "5. Người dùng có thể tích chọn Checkbox để hoàn thành hoặc nhấn icon thùng rác để xóa subtask.\n"
                               "6. Người dùng nhấn 'SAVE' để cập nhật toàn bộ thay đổi vào CSDL.")
    ]
    add_table_data(["Thuộc tính", "Nội dung chi tiết"], uc2_data, [Inches(1.8), Inches(4.7)])

    add_heading_2("2.5. Thiết kế kiến trúc phần mềm (Software Architecture)")
    add_p("Hệ thống áp dụng mô hình kiến trúc MVC (Model - View - Controller / Helper) kết hợp lớp điều phối đa luồng AppExecutors, thành phần BroadcastReceiver cho nhắc việc (TaskReminderReceiver) và mẫu Singleton cho tầng truy xuất dữ liệu. Sự phân tách rõ ràng giữa các gói giúp mã nguồn có tính kết nối lỏng (Loose Coupling) và tính gắn kết cao (High Cohesion):")
    add_bullet(" Đại diện cho thực thể dữ liệu nghiệp vụ, bao gồm các lớp Task, Subtask (triển khai Serializable) và enum Category. Các lớp này chứa thuộc tính, hàm khởi tạo (constructor), getter/setter và ánh xạ tài nguyên giao diện theo từng danh mục.", "Tầng Mô hình (model/):")
    add_bullet(" Đại diện cho giao diện người dùng, bao gồm các tệp XML (layout, drawable, menu, color, values, values-night hỗ trợ Dark Mode), các Activity (MainActivity hỗ trợ lưu/khôi phục Fragment qua onSaveInstanceState và truyền EXTRA_INITIAL_DATE, TaskDetailActivity) cùng các Fragment (TodayFragment, CalendarFragment).", "Tầng Khung nhìn (ui/ & res/):")
    add_bullet(" Tiếp nhận tương tác từ người dùng trên View, đẩy tác vụ đọc/ghi SQLite sang luồng nền qua AppExecutors.getInstance().diskIO(), truy xuất CSDL qua DatabaseHelper.getInstance(context), lập lịch nhắc nhở qua ReminderScheduler / TaskReminderReceiver, và trả kết quả về mainThread() để cập nhật các Adapter (TaskAdapter, TimelineAdapter, WeekDayAdapter).", "Tầng Điều khiển, Tiện ích & Thông báo (adapter/, util/, receiver/):")

    arch_diagram = """
+-----------------------------------------------------------------------+
|                       UI / VIEW LAYER (Main Thread)                   |
|  MainActivity (Fragment State Restore + EXTRA_INITIAL_DATE)           |
|  -> TodayFragment | CalendarFragment | TaskDetailActivity             |
|       Adapters: TaskAdapter, WeekDayAdapter, TimelineAdapter          |
+-----------------------------------+-----------------------------------+
                                    | diskIO() / mainThread() / Alarm
                                    v
+-----------------------------------------------------------------------+
|            CONCURRENCY, UTILITY & RECEIVER (util/, receiver/)         |
|  AppExecutors (SingleThreadExecutor + MainThread Handler)             |
|  DateUtils (ThreadLocal) | UiUtils | ReminderScheduler -> Receiver    |
+-----------------------------------+-----------------------------------+
                                    | CRUD + Search + Transactions
                                    v
+-----------------------------------------------------------------------+
|                  DATA & MODEL LAYER (database/ & model/)              |
|  DatabaseHelper (Singleton SQLiteOpenHelper, FK ON DELETE CASCADE)    |
|  Models: Task, Subtask, Category (Enum with Color/Icon Resources)     |
+-----------------------------------------------------------------------+
"""
    add_code_block(arch_diagram, "Text")

    add_heading_2("2.6. Thiết kế cơ sở dữ liệu (Database Design)")
    add_heading_3("2.6.1. Mô hình thực thể liên kết (ERD)")
    add_p("Cơ sở dữ liệu của ứng dụng có tên tệp là todo_app.db (DATABASE_VERSION = 3, có tự động bổ sung cột qua ensureTaskColumns()) gồm 2 bảng chính có mối quan hệ một - nhiều (1 - N):")
    add_bullet(" Một công việc cha (Task) trong bảng tasks có thể liên kết với từ 0 đến nhiều công việc con (Subtask) trong bảng subtasks.", "Mối quan hệ Tasks - Subtasks:")
    add_bullet(" Khóa ngoại task_id trong bảng subtasks tham chiếu trực tiếp đến khóa chính id của bảng tasks. Trong phương thức onConfigure(), hệ thống gọi db.setForeignKeyConstraintsEnabled(true) để kích hoạt ràng buộc ON DELETE CASCADE, đảm bảo khi một task chính bị xóa, toàn bộ subtasks liên quan sẽ được SQLite tự động xóa sạch, tránh dữ liệu mồ côi (orphaned records).", "Ràng buộc toàn vẹn:")

    erd_diagram = """
+----------------------------------+       1     N +----------------------------------+
|              tasks               |---------------+             subtasks             |
+----------------------------------+               +----------------------------------+
| PK id             INTEGER        |               | PK id             INTEGER        |
|    title          TEXT NOT NULL  |               | FK task_id        INTEGER        |
|    category       TEXT           |               |    title          TEXT NOT NULL  |
|    date           TEXT           |               |    is_completed   INTEGER (0/1)  |
|    start_hour     INTEGER (-1)   |               +----------------------------------+
|    duration_hours INTEGER (1)    |                 ON DELETE CASCADE -> tasks(id)
|    is_completed   INTEGER (0/1)  |
+----------------------------------+
"""
    add_code_block(erd_diagram, "Text")

    add_heading_3("2.6.2. Thiết kế chi tiết các bảng dữ liệu (Data Dictionary)")
    add_p("Dưới đây là cấu trúc chi tiết các cột dữ liệu được định nghĩa trong DatabaseHelper.java:")

    tbl_task_cols = [
        ("id", "INTEGER", "PRIMARY KEY AUTOINCREMENT", "Định danh duy nhất của công việc (COL_TASK_ID)"),
        ("title", "TEXT", "NOT NULL", "Tên tiêu đề công việc (COL_TASK_TITLE)"),
        ("category", "TEXT", "Nullable (Enum name)", "Tên enum Category: HEALTH, WORK, MENTAL_HEALTH, OTHERS"),
        ("date", "TEXT", "Nullable (yyyy-MM-dd)", "Ngày thực hiện dạng chuỗi YYYY-MM-DD (COL_TASK_DATE)"),
        ("start_hour", "INTEGER", "DEFAULT -1", "Giờ bắt đầu (0 đến 23; -1 nếu không xếp lịch)"),
        ("duration_hours", "INTEGER", "DEFAULT 1", "Thời lượng dự kiến tính theo giờ (1 đến 4 giờ)"),
        ("is_completed", "INTEGER", "DEFAULT 0", "Trạng thái hoàn thành: 0 (chưa xong), 1 (đã xong)")
    ]
    add_table_data(["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả ý nghĩa"], tbl_task_cols, [Inches(1.2), Inches(1.1), Inches(1.9), Inches(2.3)])

    tbl_subtask_cols = [
        ("id", "INTEGER", "PRIMARY KEY AUTOINCREMENT", "Định danh duy nhất của việc con (COL_SUBTASK_ID)"),
        ("task_id", "INTEGER", "FOREIGN KEY (tasks.id)", "Khóa ngoại tham chiếu tasks(id), ON DELETE CASCADE"),
        ("title", "TEXT", "NOT NULL", "Tiêu đề nội dung việc con (COL_SUBTASK_TITLE)"),
        ("is_completed", "INTEGER", "DEFAULT 0", "Trạng thái hoàn thành: 0 (chưa), 1 (rồi)")
    ]
    add_table_data(["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả ý nghĩa"], tbl_subtask_cols, [Inches(1.2), Inches(1.2), Inches(1.9), Inches(2.2)])

    # ------------------ SECTION 2.7: UI/UX & XML LAYOUT BREAKDOWN ------------------
    add_heading_2("2.7. Thiết kế giao diện người dùng và phân tích Layout XML (UI/UX)")
    add_heading_3("2.7.1. Hệ thống bảng màu và thiết kế danh mục (Color Tokens & Dark Mode)")
    add_p("Giao diện ứng dụng được xây dựng theo phong cách tối giản (Minimalist Pastel Material), sử dụng nền trắng tinh khiết (#FFFFFF) kết hợp với chữ đen đậm (#1C1C1E) ở chế độ sáng (res/values/) và tự động chuyển đổi sang nền tối (#121212) với chữ sáng (#F2F2F7) ở chế độ ban đêm thông qua bộ tài nguyên res/values-night/colors.xml và Theme.MaterialComponents.DayNight.NoActionBar. Các danh mục công việc được mã hóa bằng bảng màu pastel dịu mắt thông qua màu nền thẻ (cardBgColorRes), màu nhấn chấm tròn timeline (accentColorRes) và nhãn badge (badgeBgRes / badgeTextColorRes) định nghĩa trong enum Category.java:")

    color_tokens = [
        ("Nền chính / Thương hiệu", "background_white, primary_dark, accent_black", "#FFFFFF / #121212 (Night)", "Nền màn hình, nút FAB nổi, nút Save và tiêu đề chính"),
        ("Văn bản & Đường phân cách", "text_black, text_gray, text_light_gray, divider_color", "#1C1C1E / #F2F2F7 (Night)", "Phân cấp thông tin chính/phụ và đường kẻ 1dp giữa các task"),
        ("Cảnh báo / Xóa", "delete_red", "#FF3B30", "Nền đỏ khi vuốt xóa (Swipe-to-Delete) và icon thùng rác"),
        ("Danh mục Health", "cat_health_bg / accent / badge_bg / badge_text", "#EAF2FF / #4C7DFF / #DFEBFE / #3D68E0", "Thẻ Health, chấm timeline, badge HEALTH và icon ic_heart"),
        ("Danh mục Work", "cat_work_bg / accent / badge_bg / badge_text", "#EAF7EE / #34C759 / #DCF3E3 / #2E9D47", "Thẻ Work, chấm timeline, badge WORK và icon ic_work"),
        ("Danh mục Mental Health", "cat_mental_bg / accent / badge_bg / badge_text", "#FBEBF2 / #D84C8B / #F8DEEC / #C23B77", "Thẻ Mental Health, chấm timeline, badge và icon ic_mental_health"),
        ("Danh mục Others", "cat_others_bg / accent / badge_bg / badge_text", "#F6F4EE / #8A7D71 / #EEEBE0 / #766B60", "Thẻ Others, chấm timeline, badge OTHERS và icon ic_folder")
    ]
    add_table_data(["Nhóm màu", "Tên tài nguyên (colors.xml)", "Mã màu Hex", "Vai trò trên giao diện"], color_tokens, [Inches(1.3), Inches(1.8), Inches(1.5), Inches(1.9)])

    add_heading_3("2.7.2. Phân tích cấu trúc các tệp giao diện XML cốt lõi")
    add_p("Hệ thống giao diện được tách thành các tệp layout mô-đun trong thư mục res/layout/, kết hợp với các tệp drawable tùy chỉnh (selector_checkbox.xml, bg_button_save.xml, bg_day_selected.xml, bg_day_normal.xml, bg_category_badge.xml) và chủ đề sáng/tối (values/themes.xml, values-night/themes.xml). Sơ đồ phân cấp các thành phần giao diện chính như sau:")

    xml_hierarchy = """
activity_main.xml (CoordinatorLayout, fitsSystemWindows="true")
├── FrameLayout (@+id/fragment_container, layout_marginBottom="56dp")
│   ├── fragment_today.xml (LinearLayout vertical, padding=20dp/28dp)
│   │   ├── Header Row: "Today" (32sp bold) + tv_header_date (26sp gray)
│   │   ├── 2x2 Category Grid: card_health, card_work, card_mental, card_others (100dp)
│   │   ├── Search Bar CardView (44dp): et_search + btn_clear_search
│   │   ├── tv_filter_status (13sp, visibility="gone" khi chưa lọc)
│   │   └── FrameLayout -> rv_tasks (paddingBottom="90dp") + tv_empty_tasks
│   └── fragment_calendar.xml (LinearLayout vertical, padding=20dp/28dp)
│       ├── layout_calendar_header (clickable -> DatePickerDialog): "Calendar" + tv_calendar_header_date
│       ├── rv_week_days (RecyclerView ngang 14 ngày, height="74dp")
│       ├── tv_unscheduled_summary (tóm tắt việc chưa hẹn giờ, tap -> Dialog)
│       └── FrameLayout -> rv_timeline (0:00-23:00, paddingBottom="100dp") + tv_empty_timeline
├── BottomNavigationView (@+id/bottom_navigation, height="56dp", bottom_nav_menu)
└── CardView (@+id/fab_add_task, 52dp x 52dp, radius="16dp", marginBottom="72dp")
"""
    add_code_block(xml_hierarchy, "Text")

    add_p("Chi tiết thiết kế kỹ thuật của từng tệp layout XML quan trọng trong ứng dụng được tổng hợp tại bảng sau:")

    xml_details = [
        ("activity_main.xml", "CoordinatorLayout", "Quản lý khung chứa Fragment (fragment_container chừa đáy 56dp), thanh điều hướng BottomNavigationView (2 tab nav_today và nav_calendar với labelVisibilityMode='labeled') và nút thêm mới dạng CardView bo góc 16dp (52x52dp, màu primary_dark, đặt cách đáy 72dp để không che BottomNav và hỗ trợ neo Snackbar)."),
        ("fragment_today.xml", "LinearLayout (vertical)", "Gồm vùng tiêu đề cố định ('Today' 32sp bold + ngày 26sp), lưới 2x2 bốn CardView danh mục (100dp, bo góc 16dp), thanh tìm kiếm CardView 44dp (et_search + btn_clear_search), nhãn tv_filter_status (ẩn mặc định), và FrameLayout chứa rv_tasks (clipToPadding='false', paddingBottom='90dp') cùng tv_empty_tasks."),
        ("fragment_calendar.xml", "LinearLayout (vertical)", "Gồm layout_calendar_header có thể chạm để mở DatePickerDialog, dải lịch ngang 14 ngày rv_week_days (74dp, overScrollMode='never'), thanh tóm tắt tv_unscheduled_summary, và FrameLayout chứa dòng thời gian 24 giờ rv_timeline (0:00 - 23:00) cùng trạng thái trống tv_empty_timeline."),
        ("activity_task_detail.xml", "RelativeLayout", "Thanh trên cùng 56dp chứa nút xóa btn_delete_task (ẩn khi tạo mới) và nút đóng btn_close. Phần giữa là NestedScrollView chứa EditText tiêu đề 26sp bold (tối đa 3 dòng), ChipGroup singleSelection='true' với 4 Choice Chip danh mục, trường chọn ngày tv_task_date (44dp), cặp Spinner chọn giờ bắt đầu (24h) và thời lượng (vô hiệu hóa khi chưa hẹn giờ), danh sách layout_detail_subtasks và nút btn_add_subtask_row. Đáy màn hình ghim nút AppCompatButton btn_save (52dp)."),
        ("item_task.xml & item_subtask_row.xml", "LinearLayout", "Mỗi dòng task gồm ô CheckBox 22x22dp (với vùng chạm rộng), tiêu đề 16sp bold, badge danh mục viết hoa 10sp, vùng layout_subtask_progress hiển thị ProgressBar (pb_subtask_progress) và nhãn x/y (tv_subtask_progress), vùng layout_subtasks_container thụt lề nạp động item_subtask_row.xml và vạch ngăn cách 1dp."),
        ("item_timeline_hour.xml & item_timeline_event.xml", "LinearLayout + CardView", "Mỗi khung giờ (0:00 - 23:00) cao tối thiểu 56dp, bên trái là nhãn giờ tv_hour_label rộng 52dp (12sp), bên phải là layout_events_container chứa từ 0 đến nhiều CardView item_timeline_event.xml (bo góc 12dp, chiều cao tối thiểu co giãn theo thời lượng 44dp * min(duration, 4), gồm checkbox cb_timeline_event, chấm tròn 8dp view_event_dot, tiêu đề 14sp bold và nhãn thời lượng như '1h', '4h')."),
        ("item_week_day.xml", "LinearLayout (52dp x 64dp)", "Hiển thị một ô ngày trong dải lịch ngang 14 ngày gồm thứ viết hoa 3 chữ (11sp, ví dụ THU) và số ngày (18sp bold), chuyển đổi nền giữa bg_day_selected và bg_day_normal.")
    ]
    add_table_data(["Tệp Layout XML", "Root View", "Cấu trúc và thuộc tính thiết kế trọng tâm"], xml_details, [Inches(1.5), Inches(1.3), Inches(3.7)])

    doc.add_page_break()

    # =========================================================================
    # CHƯƠNG 3
    # =========================================================================
    add_heading_1("CHƯƠNG 3: CÀI ĐẶT VÀ HIỆN THỰC HÓA ỨNG DỤNG")
    
    add_heading_2("3.1. Cấu trúc thư mục, AndroidManifest.xml và build.gradle.kts")
    add_p("Toàn bộ mã nguồn của dự án được tổ chức khoa học theo đúng chuẩn cấu trúc gói (package structure) của Google Android trong gói com.hiennd325.btl_android:")
    
    pkg_structure = """
com.hiennd325.btl_android/
├── model/
│   ├── Category.java              # Enum danh mục (HEALTH, WORK, MENTAL_HEALTH, OTHERS) & tài nguyên
│   ├── Task.java                  # Thực thể công việc chính (Serializable)
│   └── Subtask.java               # Thực thể công việc con (Serializable)
├── database/
│   └── DatabaseHelper.java        # Singleton SQLiteOpenHelper, CRUD, tìm kiếm & seed dữ liệu mẫu
├── receiver/
│   └── TaskReminderReceiver.java  # BroadcastReceiver phát thông báo nhắc việc trước 15 phút
├── ui/
│   ├── MainActivity.java          # Activity gốc chứa BottomNavigationView, khôi phục Fragment, FAB
│   ├── TodayFragment.java         # Màn hình chính thống kê danh mục, lọc, tìm kiếm & vuốt xóa
│   ├── CalendarFragment.java      # Màn hình lịch 14 ngày, DatePicker & dòng thời gian 24 giờ
│   └── TaskDetailActivity.java    # Màn hình thêm mới/chỉnh sửa task, subtasks & cảnh báo chưa lưu
├── adapter/
│   ├── TaskAdapter.java           # Adapter hiển thị danh sách Task, thanh tiến độ x/y & Subtasks
│   ├── TimelineAdapter.java       # Adapter dòng thời gian 24 giờ (0:00 - 23:00) & checkbox
│   └── WeekDayAdapter.java        # Adapter thanh chọn ngày ngang 14 ngày (DayItem)
└── util/
    ├── AppExecutors.java          # Bộ điều phối luồng nền (diskIO) và luồng giao diện (mainThread)
    ├── DateUtils.java             # Định dạng và phân tích ngày an toàn đa luồng với ThreadLocal
    ├── ReminderScheduler.java     # Lập lịch và hủy AlarmManager + NotificationChannel
    └── UiUtils.java               # Tiện ích quy đổi đơn vị mật độ màn hình dpToPx / spToPx
"""
    add_code_block(pkg_structure, "Text")

    add_heading_3("3.1.1. Cấu hình tệp bản kê ứng dụng AndroidManifest.xml")
    add_p("Tệp AndroidManifest.xml khai báo quyền POST_NOTIFICATIONS (cho Android 13+), hai Activity (MainActivity làm điểm khởi chạy, TaskDetailActivity với android:windowSoftInputMode=\"adjustResize\") và BroadcastReceiver TaskReminderReceiver (android:exported=\"false\") để xử lý thông báo nhắc việc:")
    add_code_block("""<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.BTL_android">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".ui.TaskDetailActivity"
            android:exported="false"
            android:windowSoftInputMode="adjustResize" />

        <receiver
            android:name=".receiver.TaskReminderReceiver"
            android:exported="false" />
    </application>
</manifest>""", "XML")

    add_heading_3("3.1.2. Cấu hình tệp phụ thuộc build.gradle.kts")
    add_p("Dự án sử dụng Kotlin DSL (app/build.gradle.kts) với compileSdk = 36 (minorApiLevel = 1), minSdk = 24, targetSdk = 36, Java 11, bật testOptions { unitTests.isReturnDefaultValues = true } và các thư viện AndroidX AppCompat, Material Components, JUnit 4, Espresso Core:")
    add_code_block("""android {
    namespace = "com.hiennd325.btl_android"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        applicationId = "com.hiennd325.btl_android"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}""", "Gradle")

    add_heading_2("3.2. Hiện thực hóa tầng dữ liệu (DatabaseHelper)")
    add_heading_3("3.2.1. Mẫu Singleton và quản lý vòng đời SQLiteOpenHelper")
    add_p("Lớp DatabaseHelper kế thừa từ SQLiteOpenHelper sử dụng mẫu Singleton đồng bộ hóa (synchronized getInstance(Context)) và luôn giữ context.getApplicationContext() để tránh rò rỉ bộ nhớ (Memory Leak) của Activity. Trong onConfigure(), ràng buộc khóa ngoại được bật để đảm bảo cơ chế xóa theo tầng ON DELETE CASCADE:")
    
    code_db_init = """
private static DatabaseHelper instance;

public static synchronized DatabaseHelper getInstance(Context context) {
    if (instance == null) {
        instance = new DatabaseHelper(context.getApplicationContext());
    }
    return instance;
}

@Override
public void onConfigure(SQLiteDatabase db) {
    super.onConfigure(db);
    db.setForeignKeyConstraintsEnabled(true);
}

@Override
public void onCreate(SQLiteDatabase db) {
    String createTasksTable = "CREATE TABLE " + TABLE_TASKS + " ("
            + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_TASK_TITLE + " TEXT NOT NULL, "
            + COL_TASK_CATEGORY + " TEXT, "
            + COL_TASK_DATE + " TEXT, "
            + COL_TASK_START_HOUR + " INTEGER DEFAULT -1, "
            + COL_TASK_DURATION + " INTEGER DEFAULT 1, "
            + COL_TASK_COMPLETED + " INTEGER DEFAULT 0)";

    String createSubtasksTable = "CREATE TABLE " + TABLE_SUBTASKS + " ("
            + COL_SUBTASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_SUBTASK_TASK_ID + " INTEGER, "
            + COL_SUBTASK_TITLE + " TEXT NOT NULL, "
            + COL_SUBTASK_COMPLETED + " INTEGER DEFAULT 0, "
            + "FOREIGN KEY(" + COL_SUBTASK_TASK_ID + ") REFERENCES "
            + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE)";

    db.execSQL(createTasksTable);
    db.execSQL(createSubtasksTable);
}
"""
    add_code_block(code_db_init)

    add_heading_3("3.2.2. Các thao tác CRUD với Transaction, tìm kiếm và dữ liệu mẫu")
    add_p("Các thao tác ghi phức tạp như insertTask(), updateTask() và deleteTask() đều được bao bọc bởi giao dịch nguyên tử (db.beginTransaction() / db.setTransactionSuccessful() / db.endTransaction()). Phương thức getTasks(dateFilter, categoryFilter, searchQuery) hỗ trợ lọc đồng thời theo ngày, danh mục và tìm kiếm tiêu đề không phân biệt hoa thường bằng LOWER(title) LIKE ? với tham số hóa (?) ngăn chặn SQL Injection:")
    
    code_crud = """
public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery) {
    List<Task> list = new ArrayList<>();
    SQLiteDatabase db = getReadableDatabase();
    StringBuilder query = new StringBuilder("SELECT * FROM " + TABLE_TASKS + " WHERE 1=1");
    List<String> args = new ArrayList<>();
    if (dateFilter != null && !dateFilter.isEmpty()) {
        query.append(" AND " + COL_TASK_DATE + " = ?");
        args.add(dateFilter);
    }
    if (categoryFilter != null) {
        query.append(" AND " + COL_TASK_CATEGORY + " = ?");
        args.add(categoryFilter.name());
    }
    if (searchQuery != null && !searchQuery.trim().isEmpty()) {
        query.append(" AND LOWER(" + COL_TASK_TITLE + ") LIKE ?");
        args.add("%" + searchQuery.trim().toLowerCase(Locale.ROOT) + "%");
    }
    query.append(" ORDER BY " + COL_TASK_COMPLETED + " ASC, " + COL_TASK_ID + " ASC");
    Cursor cursor = db.rawQuery(query.toString(), args.toArray(new String[0]));
    if (cursor.moveToFirst()) {
        do {
            Task t = parseTask(cursor);
            t.setSubtasks(getSubtasksForTask(t.getId()));
            list.add(t);
        } while (cursor.moveToNext());
    }
    cursor.close();
    return list;
}
"""
    add_code_block(code_crud)

    add_heading_2("3.3. Hiện thực hóa màn hình chính (TodayFragment & TaskAdapter)")
    add_heading_3("3.3.1. Thống kê danh mục, tìm kiếm và tiến độ công việc con")
    add_p("Màn hình TodayFragment hiển thị tiêu đề ngày hiện tại (tự động cập nhật qua refreshTodayDate() trong onResume() khi qua ngày mới), lưới 4 thẻ CardView tương ứng 4 nhóm danh mục: Health, Work, Mental Health và Others. Bên dưới là thanh tìm kiếm thời gian thực (et_search gắn TextWatcher cùng nút xóa nhanh btn_clear_search) kết hợp với bộ lọc thẻ danh mục.")
    add_p("Danh sách công việc sử dụng TaskAdapter với ViewHolder Pattern, tách listener CheckBox trước khi bind để tránh lỗi tái sử dụng view (view recycling). Đối với các task có công việc con, phương thức updateSubtaskProgress() cập nhật thanh ProgressBar (pb_subtask_progress) và bộ đếm tỷ lệ hoàn thành dạng x/y (tv_subtask_progress) theo thời gian thực khi người dùng tích chọn subtask. Khi đánh dấu hoàn thành task chính, TodayFragment đồng thời hủy hoặc lập lịch lại thông báo nhắc việc qua ReminderScheduler.")
    
    code_adapter = """
private void updateSubtaskProgress(Task task) {
    if (!task.hasSubtasks()) {
        layoutSubtaskProgress.setVisibility(View.GONE);
        return;
    }
    List<Subtask> subtasks = task.getSubtasks();
    int total = subtasks.size();
    int done = 0;
    for (Subtask s : subtasks) {
        if (s.isCompleted()) done++;
    }
    layoutSubtaskProgress.setVisibility(View.VISIBLE);
    pbSubtaskProgress.setMax(total);
    pbSubtaskProgress.setProgress(done);
    tvSubtaskProgress.setText(context.getString(R.string.subtask_progress_format, done, total));
}
"""
    add_code_block(code_adapter)

    add_image_figure("screenshots/01_today_screen.png", "Hình 3.1: Màn hình chính Today với 4 thẻ danh mục, thanh tìm kiếm và tiến độ subtasks")
    add_image_figure("screenshots/02_filter_category.png", "Hình 3.2: Trạng thái lọc công việc theo danh mục trên màn hình Today")

    add_heading_3("3.3.2. Cử chỉ vuốt xóa kèm hoàn tác (ItemTouchHelper & Snackbar)")
    add_p("TodayFragment sử dụng ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) gắn vào RecyclerView rv_tasks. Khi người dùng vuốt sang trái (dX < 0), hàm onChildDraw() vẽ vùng nền màu delete_red (#FF3B30) và chữ trắng 'Delete' khi khoảng kéo vượt ngưỡng 100px. Khi thả tay ở onSwiped(), ứng dụng xóa task khỏi adapter, hủy lịch nhắc nhở qua ReminderScheduler.cancelReminder(), xóa bản ghi SQLite trên diskIO() và hiển thị Snackbar cho phép bấm 'Undo' để khôi phục cả Task, Subtasks lẫn lịch nhắc nhở:")
    
    code_swipe = """
@Override
public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
    int position = viewHolder.getAdapterPosition();
    Task deletedTask = taskAdapter.getTaskAt(position);
    if (deletedTask == null) return;

    taskAdapter.removeTaskAt(position);
    final android.content.Context appContext = requireContext().getApplicationContext();
    ReminderScheduler.cancelReminder(appContext, deletedTask.getId());
    AppExecutors.getInstance().diskIO().execute(() -> {
        dbHelper.deleteTask(deletedTask.getId());
        loadData();
    });

    Snackbar.make(rvTasks, R.string.task_deleted, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                dbHelper.insertTask(deletedTask);
                ReminderScheduler.scheduleReminder(appContext, deletedTask);
                loadData();
            }))
            .show();
}
"""
    add_code_block(code_swipe)

    add_heading_2("3.4. Hiện thực hóa màn hình lịch biểu (CalendarFragment & Adapters)")
    add_heading_3("3.4.1. Thanh chọn ngày 14 ngày & DatePickerDialog (WeekDayAdapter)")
    add_p("CalendarFragment thiết lập dải ngày cuộn ngang thông qua WeekDayAdapter. Trong hàm generateWeekDays(Date anchorDate), adapter tạo danh sách 14 ngày liên tiếp bắt đầu từ 1 ngày trước anchorDate và đặt mặc định selectedPosition = 1. Ngoài thao tác chạm trên dải ngày, người dùng có thể chạm trực tiếp vào tiêu đề layout_calendar_header để mở DatePickerDialog nhảy đến bất kỳ ngày nào trong năm; khi đó weekDayAdapter.setAnchorDate(pickedDate) sẽ cập nhật lại dải 14 ngày quanh ngày được chọn.")
    add_p("Khi chọn ngày, CalendarFragment giữ trạng thái selectedDate trong onSaveInstanceState() để không bị mất ngày đang xem khi xoay màn hình hoặc hệ thống tái tạo Activity.")

    add_heading_3("3.4.2. Dòng thời gian biểu 24 giờ từ 0:00 đến 23:00 (TimelineAdapter)")
    add_p("TimelineAdapter khởi tạo đầy đủ 24 mốc giờ từ 0:00 đến 23:00. Cấu trúc Map<Integer, List<Task>> scheduledTasks cho phép hiển thị nhiều công việc trong cùng một khung giờ. Mỗi thẻ sự kiện (item_timeline_event.xml) tự động co giãn chiều cao tối thiểu theo thời lượng (44dp * min(duration, 4)), hiển thị chấm màu danh mục, tích hợp checkbox cb_timeline_event để đánh dấu hoàn thành ngay trên lịch (kèm gạch ngang, làm mờ alpha = 0.65f và hủy/lập lịch lại thông báo nhắc nhở). Khi nạp dữ liệu, CalendarFragment tự động cuộn dòng thời gian đến công việc đầu tiên trong ngày (mặc định 6:00), hiển thị thanh tóm tắt tv_unscheduled_summary cho các việc chưa hẹn giờ (chạm để mở AlertDialog danh sách) và hiển thị tv_empty_timeline nếu ngày đó không có công việc nào được lên lịch:")
    add_code_block("""@Override
public void onBindViewHolder(@NonNull TimelineViewHolder holder, int position) {
    int hour = hours.get(position);
    holder.tvHourLabel.setText(context.getString(R.string.timeline_hour_format, hour));
    holder.layoutEventsContainer.removeAllViews();

    List<Task> tasksAtHour = scheduledTasks.get(hour);
    if (tasksAtHour != null && !tasksAtHour.isEmpty()) {
        LayoutInflater inflater = LayoutInflater.from(context);
        for (Task task : tasksAtHour) {
            View eventView = inflater.inflate(R.layout.item_timeline_event, holder.layoutEventsContainer, false);
            CardView cardEvent = eventView.findViewById(R.id.card_timeline_event);
            View layoutEventContent = eventView.findViewById(R.id.layout_event_content);
            CheckBox cbEvent = eventView.findViewById(R.id.cb_timeline_event);
            View viewEventDot = eventView.findViewById(R.id.view_event_dot);
            TextView tvEventTitle = eventView.findViewById(R.id.tv_event_title);
            TextView tvEventDuration = eventView.findViewById(R.id.tv_event_duration);

            int duration = Math.max(task.getDurationHours(), 1);
            layoutEventContent.setMinimumHeight((int) UiUtils.dpToPx(context, 44 * Math.min(duration, 4)));
            tvEventTitle.setText(task.getTitle());
            tvEventDuration.setText(context.getString(R.string.duration_hours_format, duration));
            Category cat = task.getCategory();
            cardEvent.setCardBackgroundColor(ContextCompat.getColor(context, cat.getCardBgColorRes()));

            cbEvent.setOnCheckedChangeListener(null);
            cbEvent.setChecked(task.isCompleted());
            applyCompletionStyle(cardEvent, tvEventTitle, task.isCompleted());
            cbEvent.setOnCheckedChangeListener((bv, isChecked) -> {
                task.setCompleted(isChecked);
                applyCompletionStyle(cardEvent, tvEventTitle, isChecked);
                if (listener != null) listener.onTimelineTaskStatusChanged(task, isChecked);
            });
            cardEvent.setOnClickListener(v -> {
                if (listener != null) listener.onTimelineTaskClick(task);
            });
            holder.layoutEventsContainer.addView(eventView);
        }
    }
}""", "Java")

    add_image_figure("screenshots/05_calendar_timeline.png", "Hình 3.3: Màn hình Calendar với dải chọn ngày 14 ngày và dòng thời gian 24 giờ")

    add_heading_2("3.5. Hiện thực hóa màn hình chi tiết công việc (TaskDetailActivity)")
    add_heading_3("3.5.1. Tạo mới, chỉnh sửa, Subtasks và cảnh báo thay đổi chưa lưu")
    add_p("TaskDetailActivity dùng chung cho cả chế độ tạo mới (EXTRA_TASK_ID == -1) và chỉnh sửa (EXTRA_TASK_ID >= 0). Khi mở từ tab Calendar, MainActivity truyền thêm EXTRA_INITIAL_DATE để ngày mặc định khớp với ngày đang chọn trên lịch. Màn hình cung cấp EditText nhập tiêu đề, ChipGroup chọn 1 trong 4 danh mục, trường tvTaskDate mở DatePickerDialog, cặp Spinner chọn giờ bắt đầu 24 giờ (hourValues = {-1, 0..23}) và thời lượng (durationValues = {1, 2, 3, 4}). Khi công việc ở trạng thái chưa hẹn giờ (-1), spinnerDuration được tự động vô hiệu hóa và làm mờ (alpha = 0.4f).")
    add_p("Đối với danh sách việc con, người dùng có thể thêm mới, chạm vào tên subtask để chỉnh sửa qua showSubtaskDialog(existingSubtask), tích chọn hoàn thành hoặc xóa từng dòng. Trước khi thoát bằng nút đóng hoặc phím Back hệ thống (OnBackPressedCallback), phương thức hasUnsavedChanges() đối chiếu dữ liệu hiện tại với bản chụp ban đầu (captureInitialSnapshot()); nếu có thay đổi chưa lưu, hộp thoại xác nhận Discard changes sẽ xuất hiện để tránh mất dữ liệu ngoài ý muốn.")
    add_code_block("""private void handleCloseAttempt() {
    if (hasUnsavedChanges()) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.discard_changes_title)
                .setMessage(R.string.discard_changes_message)
                .setPositiveButton(R.string.discard, (dialog, which) -> finish())
                .setNegativeButton(R.string.cancel, null)
                .show();
    } else {
        finish();
    }
}""", "Java")

    add_p("Khi bấm nút Save, phương thức saveTask() kiểm tra tiêu đề rỗng, xin quyền POST_NOTIFICATIONS trên Android 13+ nếu công việc có hẹn giờ, sau đó performSaveTask() ghi dữ liệu vào SQLite qua AppExecutors.getInstance().diskIO() và gọi ReminderScheduler.scheduleReminder(getApplicationContext(), taskToSave):")
    add_code_block("""private void performSaveTask() {
    String title = etTaskTitle.getText().toString().trim();
    if (TextUtils.isEmpty(title)) {
        etTaskTitle.setError(getString(R.string.error_empty_title));
        etTaskTitle.requestFocus();
        return;
    }
    Category category = getSelectedCategory();
    int startHour = hourValues[spinnerStartHour.getSelectedItemPosition()];
    int duration = durationValues[spinnerDuration.getSelectedItemPosition()];
    final boolean isNewTask = (currentTask == null);
    final Task taskToSave = isNewTask
            ? new Task(-1, title, category, selectedDate, startHour, duration, false)
            : currentTask;
    if (!isNewTask) {
        currentTask.setTitle(title);
        currentTask.setCategory(category);
        currentTask.setDate(selectedDate);
        currentTask.setStartHour(startHour);
        currentTask.setDurationHours(duration);
    }
    taskToSave.setSubtasks(new ArrayList<>(currentSubtasks));

    AppExecutors.getInstance().diskIO().execute(() -> {
        if (isNewTask) dbHelper.insertTask(taskToSave);
        else dbHelper.updateTask(taskToSave);
        ReminderScheduler.scheduleReminder(getApplicationContext(), taskToSave);
        AppExecutors.getInstance().mainThread().execute(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, isNewTask ? R.string.task_created : R.string.task_updated, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    });
}""", "Java")

    add_image_figure("screenshots/06_create_task.png", "Hình 3.4: Giao diện tạo mới công việc trong TaskDetailActivity")
    add_image_figure("screenshots/03_task_detail_edit.png", "Hình 3.5: Giao diện chỉnh sửa chi tiết công việc và danh sách subtasks")
    add_image_figure("screenshots/04_add_subtask_dialog.png", "Hình 3.6: Hộp thoại thêm và chỉnh sửa công việc con (Subtask)")
    add_image_figure("screenshots/07_delete_confirmation.png", "Hình 3.7: Hộp thoại xác nhận xóa công việc trong TaskDetailActivity")

    # ------------------ SECTION 3.6: DETAILED SEQUENCE & FLOWS ------------------
    add_heading_2("3.6. Phân tích chi tiết các luồng xử lý nghiệp vụ (Sequence Flows)")
    add_p("Phần này mô tả chi tiết trình tự tương tác giữa các thành phần giao diện, bộ điều phối bất đồng bộ và cơ sở dữ liệu cho các luồng nghiệp vụ cốt lõi của ứng dụng.")

    add_heading_3("3.6.1. Luồng khởi tạo dữ liệu mẫu và khôi phục trạng thái Fragment")
    add_p("Khi ứng dụng khởi chạy và tái tạo cấu hình (như xoay màn hình), MainActivity đảm bảo không tạo trùng lặp Fragment và giữ đúng tab đang mở:")
    add_bullet("MainActivity.onCreate() kiểm tra savedInstanceState: nếu lần đầu chạy sẽ khởi tạo cả TodayFragment (TAG_TODAY) và CalendarFragment (TAG_CALENDAR, ẩn mặc định); nếu tái tạo sẽ tìm lại Fragment qua findFragmentByTag() và khôi phục tab đang kích hoạt qua KEY_ACTIVE_TAG.", "Bước 1 - Khởi tạo & Khôi phục Fragment:")
    add_bullet("TodayFragment.onViewCreated() lấy ngày hiện tại qua DateUtils.formatDbDate(new Date()) (và tự cập nhật lại trong onResume() qua refreshTodayDate()), sau đó gửi Runnable lên AppExecutors.getInstance().diskIO().", "Bước 2 - Điều phối sang luồng nền:")
    add_bullet("Trong luồng diskIO(), dbHelper.seedSampleDataIfEmpty(currentDate) kiểm tra SELECT COUNT(*) FROM tasks. Nếu rỗng, hệ thống chèn 28 công việc mẫu thuộc ngày hiện tại (6 Health, 5 Work, 4 Mental Health, 13 Others), trong đó có 3 công việc hẹn giờ (6:00, 9:00, 10:00) và 1 công việc kèm 2 subtasks.", "Bước 3 - Chèn 28 công việc mẫu:")
    add_bullet("Ngay sau khi seed xong, tác vụ gọi loadData() để đọc lại số lượng theo danh mục và danh sách task lên mainThread().", "Bước 4 - Đồng bộ giao diện:")

    add_heading_3("3.6.2. Luồng lọc nhanh theo danh mục và tìm kiếm thời gian thực")
    add_p("Tính năng lọc danh mục và tìm kiếm hoạt động đồng bộ giúp người dùng tìm nhanh đầu việc cần xử lý:")
    add_bullet("Chạm vào một trong 4 thẻ CardView kích hoạt toggleCategoryFilter(Category) (bật hoặc tắt bộ lọc). Nhập từ khóa vào etSearch kích hoạt TextWatcher cập nhật currentSearchQuery và hiện nút btnClearSearch.", "Bước 1 - Ghi nhận bộ lọc & từ khóa:")
    add_bullet("Hàm loadData() gọi song song getCategoryCounts(date) (luôn giữ tổng số theo ngày) và getTasks(date, filter, query) (áp dụng cả điều kiện category = ? và LOWER(title) LIKE ?).", "Bước 2 - Truy vấn kết hợp:")
    add_bullet("Trên mainThread(), highlightCard() nâng card được chọn lên 6dp và làm mờ 3 card còn lại (alpha = 0.5f), hiển thị tv_filter_status và cập nhật danh sách RecyclerView (hoặc hiện tv_empty_tasks nếu không khớp kết quả).", "Bước 3 - Phản hồi thị giác:")

    add_heading_3("3.6.3. Luồng vuốt xóa và hoàn tác (Swipe-to-Delete & Undo Snackbar)")
    add_p("Thao tác vuốt xóa được thiết kế nhanh chóng nhưng vẫn đảm bảo an toàn dữ liệu và đồng bộ lịch nhắc nhở:")
    add_bullet("Người dùng kéo một hàng công việc sang trái (ItemTouchHelper.LEFT); onChildDraw() vẽ nền đỏ delete_red và chữ 'Delete' khi |dX| > 100px.", "Bước 1 - Vẽ phản hồi tức thì:")
    add_bullet("Khi thả tay, onSwiped() xóa item khỏi taskAdapter, gọi ReminderScheduler.cancelReminder() để hủy báo thức nếu có, và chạy dbHelper.deleteTask() trên diskIO() (xóa cả subtasks qua ON DELETE CASCADE).", "Bước 2 - Xóa lạc quan, hủy nhắc việc & SQLite:")
    add_bullet("Snackbar xuất hiện với nút 'Undo'. Nếu bấm 'Undo', dbHelper.insertTask(deletedTask) khôi phục task cha lẫn toàn bộ subtasks, đồng thời gọi lại ReminderScheduler.scheduleReminder() trước khi tải lại giao diện.", "Bước 3 - Hoàn tác nguyên vẹn:")

    add_heading_3("3.6.4. Luồng lập lịch và đồng bộ dòng thời gian 24 giờ")
    add_p("Màn hình CalendarFragment phối hợp giữa WeekDayAdapter, DatePickerDialog và TimelineAdapter:")
    add_bullet("Khi chuyển sang tab Calendar, MainActivity gọi calendarFragment.loadTimeline(); khi bấm FAB (+) từ tab Calendar, MainActivity truyền EXTRA_INITIAL_DATE chứa selectedDate sang TaskDetailActivity.", "Bước 1 - Đồng bộ chuyển tab & Tạo mới theo ngày:")
    add_bullet("Chạm vào ngày trên dải 14 ngày hoặc chọn ngày từ DatePickerDialog cập nhật selectedDate, đổi tiêu đề và gọi loadTimeline().", "Bước 2 - Chọn ngày linh hoạt:")
    add_bullet("Trên diskIO(), dbHelper.getTasks(dateToLoad, null) tách danh sách thành nhóm đã hẹn giờ (0 <= startHour <= 23) và nhóm chưa hẹn giờ (tv_unscheduled_summary).", "Bước 3 - Phân loại & Hiển thị 24h:")
    add_bullet("TimelineAdapter gom nhóm sự kiện vào Map<Integer, List<Task>> cho 24 khung giờ (0..23), tự động cuộn đến khung giờ có task sớm nhất (mặc định 6:00) và hỗ trợ tích checkbox hoàn thành ngay trên timeline.", "Bước 4 - Ánh xạ đa sự kiện & Tự động cuộn:")

    add_heading_3("3.6.5. Luồng tạo, sửa và xóa công việc trong TaskDetailActivity")
    add_p("TaskDetailActivity quản lý trọn vẹn vòng đời chỉnh sửa một công việc:")
    add_bullet("Tạo mới (EXTRA_TASK_ID = -1): ẩn nút xóa, khởi tạo ngày từ EXTRA_INITIAL_DATE (hoặc hôm nay), chọn sẵn chip Health. Chỉnh sửa: nạp dữ liệu từ loadExistingTask(id) và lưu bản chụp captureInitialSnapshot().", "Bước 1 - Khởi tạo & Chụp trạng thái ban đầu:")
    add_bullet("Chạm tv_task_date mở DatePickerDialog; chọn giờ bắt đầu tự động bật/tắt spinnerDuration; chạm btn_add_subtask_row hoặc chạm vào tên subtask có sẵn để thêm/sửa nội dung qua AlertDialog.", "Bước 2 - Tương tác chỉnh sửa trường dữ liệu:")
    add_bullet("Khi bấm đóng hoặc Back, hasUnsavedChanges() kiểm tra thay đổi để hỏi xác nhận hủy. Khi bấm Save, hệ thống lưu SQLite và lập lịch ReminderScheduler. Khi bấm xóa, AlertDialog xác nhận hủy nhắc việc và xóa bản ghi.", "Bước 3 - Bảo vệ thay đổi, Lưu trữ & Xóa an toàn:")

    # ------------------ SECTION 3.7: ASYNCHRONOUS EXECUTION & THREAD-SAFETY ------------------
    add_heading_2("3.7. Xử lý bất đồng bộ và an toàn đa luồng (Concurrency & Thread-Safety)")
    add_heading_3("3.7.1. Điều phối luồng với AppExecutors và bảo vệ vòng đời UI")
    add_p("Trong Android, mọi thao tác đọc/ghi đĩa (SQLite I/O) thực hiện trực tiếp trên Main Thread đều có nguy cơ gây giật khung hình (Frame Drop) hoặc lỗi Application Not Responding (ANR). Ứng dụng giải quyết triệt để vấn đề này bằng lớp tiện ích AppExecutors (Singleton):")
    add_code_block("""public class AppExecutors {
    private static AppExecutors instance;
    private final Executor diskIO;
    private final Executor mainThread;

    public static synchronized AppExecutors getInstance() {
        if (instance == null) {
            instance = new AppExecutors(
                    Executors.newSingleThreadExecutor(),
                    new MainThreadExecutor()
            );
        }
        return instance;
    }

    private static class MainThreadExecutor implements Executor {
        private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());
        @Override
        public void execute(Runnable command) {
            mainThreadHandler.post(command);
        }
    }
}""", "Java")
    add_p("Việc lựa chọn Executors.newSingleThreadExecutor() cho diskIO() mang lại một lợi ích kiến trúc quan trọng: tất cả các tác vụ SQLite được xếp hàng tuần tự (FIFO) trên một luồng nền duy nhất. Nhờ đó, khi TodayFragment.onViewCreated() gửi liên tiếp hai tác vụ (seedSampleDataIfEmpty() rồi loadData()), hệ thống đảm bảo dữ liệu mẫu chắc chắn được chèn xong trước khi loadData() đọc danh sách lên giao diện, loại bỏ hoàn toàn lỗi tranh chấp dữ liệu (Race Condition).")
    add_p("Đồng thời, mọi callback quay về mainThread() đều kiểm tra trạng thái vòng đời trước khi chạm vào View: TodayFragment và CalendarFragment kiểm tra if (!isAdded()) return;, còn TaskDetailActivity kiểm tra if (isFinishing() || isDestroyed()) return; nhằm ngăn ngừa ngoại lệ IllegalStateException hoặc WindowLeaked khi người dùng thoát màn hình đột ngột.")

    add_heading_3("3.7.2. Tính an toàn đa luồng của DatabaseHelper và ThreadLocal trong DateUtils")
    add_p("Bên cạnh AppExecutors, tầng dữ liệu và lớp tiện ích cũng được thiết kế chặt chẽ để đảm bảo an toàn khi truy cập từ nhiều ngữ cảnh:")
    add_bullet("Sử dụng static synchronized getInstance(Context) kết hợp context.getApplicationContext() đảm bảo toàn ứng dụng chỉ dùng chung một kết nối SQLiteOpenHelper duy nhất, tránh lỗi 'database is locked' khi mở nhiều kết nối đồng thời.", "DatabaseHelper Singleton:")
    add_bullet("Trong Java, lớp SimpleDateFormat không an toàn đa luồng (not thread-safe) vì sử dụng biến Calendar nội bộ có thể bị ghi đè nếu nhiều luồng gọi format()/parse() cùng lúc. Lớp DateUtils khắc phục triệt để bằng cách bọc toàn bộ 5 bộ định dạng (DB_DATE_FORMAT, HEADER_DATE_FORMAT, DISPLAY_DATE_FORMAT, DAY_NAME_FORMAT, DAY_NUMBER_FORMAT) trong ThreadLocal.withInitial(...), cấp cho mỗi luồng một thực thể SimpleDateFormat riêng biệt với Locale.US.", "ThreadLocal<SimpleDateFormat> trong DateUtils:")

    # ------------------ SECTION 3.8: REMINDERS & DARK MODE ------------------
    add_heading_2("3.8. Thông báo nhắc nhở cục bộ và Giao diện tối (Reminders & Dark Mode)")
    add_p("Để tăng tính chủ động cho người dùng và thích ứng với cài đặt hệ thống hiện đại, ứng dụng tích hợp hệ thống thông báo nhắc việc cục bộ và chế độ giao diện tối:")
    add_bullet("Lớp ReminderScheduler tạo kênh thông báo NotificationChannel ('task_reminders', mức IMPORTANCE_HIGH) trên Android 8.0+. Khi lưu hoặc bỏ đánh dấu hoàn thành một công việc có hẹn giờ (startHour >= 0) trong tương lai, ReminderScheduler tính mốc thời gian trước 15 phút (REMINDER_MINUTES_BEFORE = 15) và gọi alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent). Khi task hoàn thành hoặc bị xóa, cancelReminder() hủy ngay PendingIntent tương ứng.", "Lập lịch nhắc việc với ReminderScheduler:")
    add_bullet("Khi đến thời điểm báo thức, TaskReminderReceiver (BroadcastReceiver) kiểm tra quyền POST_NOTIFICATIONS (Android 13+), dựng NotificationCompat với tiêu đề công việc và PendingIntent mở thẳng TaskDetailActivity của task đó.", "Phát thông báo với TaskReminderReceiver:")
    add_bullet("Chủ đề chính Theme.BTL_android kế thừa Theme.MaterialComponents.DayNight.NoActionBar. Bộ tài nguyên res/values-night/colors.xml và res/values-night/themes.xml định nghĩa bảng màu tối tương thích (nền #121212, chữ #F2F2F7, các thẻ danh mục tối dịu mắt và thanh trạng thái windowLightStatusBar = false), tự động chuyển đổi khi người dùng bật Dark Theme trên thiết bị.", "Hỗ trợ Dark Mode (values-night):")

    util_table = [
        ("AppExecutors", "diskIO(), mainThread()", "Tuần tự hóa tác vụ SQLite trên SingleThreadExecutor và trả kết quả về Main Looper Handler."),
        ("DateUtils", "DB_DATE_FORMAT / HEADER / DISPLAY / DAY_*", "Định dạng và phân tích ngày an toàn đa luồng nhờ ThreadLocal<SimpleDateFormat>; bắt ParseException."),
        ("UiUtils", "dpToPx(context, dp), spToPx(context, sp)", "Quy đổi dp/sp sang pixel cho cardElevation 6dp, chiều cao thẻ timeline và vẽ Canvas Swipe-to-Delete."),
        ("ReminderScheduler", "scheduleReminder(), cancelReminder()", "Tạo NotificationChannel và lập lịch/hủy AlarmManager nhắc trước giờ bắt đầu 15 phút."),
        ("TaskReminderReceiver", "onReceive(context, intent)", "BroadcastReceiver kiểm tra quyền POST_NOTIFICATIONS và hiển thị thông báo mở chi tiết task.")
    ]
    add_table_data(["Lớp tiện ích / Receiver", "Thành phần / Phương thức", "Chức năng kỹ thuật và bảo đảm an toàn"], util_table, [Inches(1.5), Inches(2.0), Inches(3.0)])

    doc.add_page_break()

    # =========================================================================
    # CHƯƠNG 4
    # =========================================================================

    add_heading_1("CHƯƠNG 4: KIỂM THỬ VÀ ĐÁNH GIÁ KẾT QUẢ")
    
    add_heading_2("4.1. Mục tiêu và chiến lược kiểm thử")
    add_p("Kiểm thử phần mềm là khâu then chốt nhằm phát hiện sớm các lỗi phát sinh, bảo đảm chất lượng sản phẩm và tính đúng đắn của toàn bộ các luồng nghiệp vụ. Chiến lược kiểm thử được áp dụng bao gồm ba lớp:")
    add_bullet(" Kiểm thử tự động bằng JUnit 4 đối với tầng Model (Task, Subtask, Category), logic nhóm sự kiện timeline 24 giờ, guard clauses của ReminderScheduler và lớp DateUtils thông qua ba tệp ExampleUnitTest.java, FunctionalityUnitTest.java và DateUtilsUnitTest.java (tổng 17 phương thức @Test).", "Kiểm thử đơn vị tự động (Local Unit Testing):")
    add_bullet(" Kiểm thử ngữ cảnh ứng dụng và toàn bộ các truy vấn/giao dịch SQLite trên Android Runtime (AndroidJUnit4 & InstrumentationRegistry) trong hai tệp DatabaseHelperInstrumentedTest.java (8 @Test) và ExampleInstrumentedTest.java (1 @Test).", "Kiểm thử tích hợp thiết bị (Instrumented Testing):")
    add_bullet(" Kiểm thử các luồng thao tác trực tiếp trên giao diện người dùng (UI/UX), tìm kiếm thời gian thực, cử chỉ vuốt xóa kèm Undo Snackbar, bộ lọc danh mục, DatePickerDialog, cảnh báo thay đổi chưa lưu, Dark Mode và thông báo nhắc nhở.", "Kiểm thử giao diện và chức năng thủ công (Manual UI & E2E Testing):")

    add_heading_2("4.2. Môi trường kiểm thử phần mềm")
    add_p("Ứng dụng được tiến hành kiểm thử trên môi trường thực thi JVM cục bộ (Gradle testDebugUnitTest), máy ảo giả lập (Android Virtual Device) và thiết bị Android thật:")

    test_env = [
        ("Thiết bị giả lập (AVD)", "Google Pixel 7 Pro Emulator (Android 14 - API 34), RAM 4GB"),
        ("Thiết bị thật (Physical Device)", "Xiaomi Redmi Note 12 / Samsung Galaxy S21 (Android 13 - OneUI 5.1)"),
        ("Môi trường IDE & Build", "Android Studio, Gradle 9.5.0, compileSdk = 36, minSdk = 24, Java 11"),
        ("Thư viện kiểm thử", "JUnit 4 (junit), AndroidX Ext JUnit (ext.junit), Espresso Core (espresso-core)")
    ]
    add_table_data(["Thành phần", "Thông số cấu hình kiểm thử"], test_env, [Inches(2.3), Inches(4.2)])

    add_heading_2("4.3. Kết quả kiểm thử tự động và kịch bản kiểm thử thủ công")
    add_heading_3("4.3.1. Kiểm thử đơn vị JVM (ExampleUnitTest, FunctionalityUnitTest, DateUtilsUnitTest)")
    add_p("Bộ kiểm thử đơn vị (chạy trên JVM thông qua lệnh ./gradlew testDebugUnitTest) gồm 3 lớp kiểm thử với tổng cộng 17 phương thức @Test kiểm chứng tính đúng đắn của mô hình dữ liệu, xử lý ngày tháng và logic nghiệp vụ. Toàn bộ 17/17 ca kiểm thử đều thực thi thành công (BUILD SUCCESSFUL):")

    unit_tests = [
        ("UT01", "ExampleUnitTest", "testTaskAndSubtasks", "Khởi tạo Task ('Stretch everyday for 15 mins', HEALTH, 2026-12-26, 6h, 1h) và gán 2 Subtask.", "Kiểm tra title, category, badge 'HEALTH', hasSubtasks(), size == 2 và trạng thái subtask.", "Pass"),
        ("UT02", "ExampleUnitTest", "testCategoryParsing", "Gọi Category.fromString() với 'Health', 'WORK', 'Mental Health', 'MeNtAl_HeAlTh', null, '', 'Unknown'.", "Ánh xạ đúng không phân biệt hoa thường; đầu vào null/rỗng/lạ trả về Category.OTHERS.", "Pass"),
        ("UT03", "ExampleUnitTest", "testCategoryMetadata", "Duyệt toàn bộ Category.values().", "Mọi danh mục đều có displayName, badgeText và ID tài nguyên màu/icon khác 0.", "Pass"),
        ("UT04", "FunctionalityUnitTest", "testTaskCreationAndDefaults", "Khởi tạo Task() mặc định và Task với startHour = -1, duration = 1.", "Xác nhận startHour == -1, durationHours == 1, isCompleted == false, hasSubtasks() == false.", "Pass"),
        ("UT05", "FunctionalityUnitTest", "testTaskDurationNormalizationAndNullCategory", "Truyền duration = 0, -3 và category = null vào constructor Task.", "Duration chuẩn hóa tối thiểu về 1, category null chuẩn hóa về Category.OTHERS.", "Pass"),
        ("UT06", "FunctionalityUnitTest", "testHasSubtasksEdgeCases", "Gán subtasks = null, Collections.emptyList() và danh sách 1 phần tử.", "hasSubtasks() trả về false khi null/rỗng và true khi có phần tử.", "Pass"),
        ("UT07", "FunctionalityUnitTest", "testSubtaskStateManagement", "Tạo Task kèm 2 Subtask chưa hoàn thành, gọi s1.setCompleted(true).", "Danh sách subtasks của Task phản ánh chính xác trạng thái hoàn thành của phần tử con.", "Pass"),
        ("UT08", "FunctionalityUnitTest", "testTimeline24HourGroupingLogic", "Nhóm các Task có startHour = -1, 0, 9 (2 task), 23, 24 theo khung giờ 0..23.", "Bỏ qua -1 và 24; giờ 0 và 23 có 1 task; giờ 9 gom đủ 2 task theo thứ tự.", "Pass"),
        ("UT09", "FunctionalityUnitTest", "testReminderSchedulerConstantsAndNullGuards", "Kiểm tra hằng số CHANNEL_ID/EXTRA_* và gọi schedule/cancel với context/task/id không hợp lệ.", "Hằng số khớp cấu hình; các hàm guard safely no-op không ném ngoại lệ.", "Pass"),
        ("UT10", "FunctionalityUnitTest", "testDateFormattingConsistency", "Định dạng ngày 26/12/2026 bằng SimpleDateFormat('yyyy-MM-dd', US) và ('EEE, d MMM yyyy', US).", "Chuỗi DB đạt '2026-12-26' và chuỗi hiển thị chứa '26 Dec 2026'.", "Pass"),
        ("UT11", "DateUtilsUnitTest", "formatDbDate_formatsIsoDate", "Định dạng 26/12/2026 và 05/01/2026 qua DateUtils.formatDbDate().", "Trả về chính xác '2026-12-26' và '2026-01-05' (đệm số 0).", "Pass"),
        ("UT12", "DateUtilsUnitTest", "parseDbDate_validDate_returnsMatchingDate", "Phân tích chuỗi '2026-12-26' bằng DateUtils.parseDbDate().", "Trả về Date khác null với năm 2026, tháng 12, ngày 26.", "Pass"),
        ("UT13", "DateUtilsUnitTest", "parseDbDate_nullEmptyOrInvalid_returnsNull", "Truyền null, '', '26/12/2026', 'not-a-date' vào parseDbDate().", "Bắt ParseException an toàn và trả về null.", "Pass"),
        ("UT14", "DateUtilsUnitTest", "formatHeaderDate_formatsDayAndShortMonth", "Định dạng 26/12/2026 và 05/01/2026 bằng formatHeaderDate().", "Trả về '26 Dec' và '5 Jan'.", "Pass"),
        ("UT15", "DateUtilsUnitTest", "formatDisplayDate_formatsFullDisplayDate", "Định dạng 26/12/2026 và 05/01/2026 bằng formatDisplayDate().", "Trả về 'Sat, 26 Dec 2026' và 'Mon, 5 Jan 2026'.", "Pass"),
        ("UT16", "DateUtilsUnitTest", "formatDayName_formatsShortWeekday", "Định dạng 26/12/2026 và 05/01/2026 bằng formatDayName().", "Trả về 'Sat' và 'Mon'.", "Pass"),
        ("UT17", "DateUtilsUnitTest", "formatDayNumber_formatsUnpaddedDayOfMonth", "Định dạng 26/12/2026 và 05/01/2026 bằng formatDayNumber().", "Trả về '26' và '5' (không đệm số 0).", "Pass")
    ]
    add_table_data(["Mã", "Lớp kiểm thử", "Phương thức @Test", "Kịch bản đầu vào", "Điều kiện khẳng định (Assertions)", "Kết quả"], unit_tests, [Inches(0.55), Inches(1.2), Inches(1.35), Inches(1.4), Inches(1.45), Inches(0.55)])

    add_heading_3("4.3.2. Kiểm thử thiết bị Android (DatabaseHelperInstrumentedTest & ExampleInstrumentedTest)")
    add_p("Bên cạnh 17 ca unit test trên JVM, dự án xây dựng bộ kiểm thử thiết bị trong src/androidTest/ chạy bằng AndroidJUnitRunner gồm 9 ca kiểm thử (8 ca kiểm thử trực tiếp SQLite DatabaseHelper và 1 ca kiểm tra ngữ cảnh ứng dụng):")
    inst_tests = [
        ("IT01", "ExampleInstrumentedTest", "useAppContext", "AndroidJUnit4", "Lấy targetContext từ InstrumentationRegistry và kiểm tra getPackageName().", "Trả về chính xác 'com.hiennd325.btl_android'.", "Đã cài đặt"),
        ("IT02", "DatabaseHelperInstrumentedTest", "insertTaskWithSubtasks_andGetTaskById_persistsAllFields", "AndroidJUnit4", "Chèn Task kèm 2 Subtask và đọc lại bằng getTaskById().", "Lưu và khôi phục đầy đủ toàn bộ trường Task và danh sách Subtasks.", "Đã cài đặt"),
        ("IT03", "DatabaseHelperInstrumentedTest", "updateTask_modifiesFieldsAndReplacesSubtasks", "AndroidJUnit4", "Cập nhật tiêu đề, danh mục, ngày, giờ, thời lượng và thay danh sách subtasks mới.", "Bản ghi cập nhật đúng và subtasks cũ được thay thế hoàn toàn.", "Đã cài đặt"),
        ("IT04", "DatabaseHelperInstrumentedTest", "deleteTask_cascadesDeleteToSubtasks", "AndroidJUnit4", "Xóa Task có 2 Subtask và truy vấn trực tiếp bảng subtasks.", "Task bị xóa và toàn bộ subtasks liên quan bị xóa sạch nhờ ON DELETE CASCADE.", "Đã cài đặt"),
        ("IT05", "DatabaseHelperInstrumentedTest", "getTasks_filtersByDateCategoryAndCaseInsensitiveSearch", "AndroidJUnit4", "Lọc getTasks theo ngày, Category và chuỗi tìm kiếm '  dRiNk  ', 'pull'.", "Trả về chính xác kết quả theo từng điều kiện và tổ hợp bộ lọc.", "Đã cài đặt"),
        ("IT06", "DatabaseHelperInstrumentedTest", "getScheduledTasksForDate_excludesUnscheduledAndOrdersByStartHour", "AndroidJUnit4", "Chèn các task với startHour = -1, 15, 6, 0 và ngày khác.", "Loại bỏ task -1 và ngày khác; sắp xếp đúng thứ tự 0 -> 6 -> 15.", "Đã cài đặt"),
        ("IT07", "DatabaseHelperInstrumentedTest", "getCategoryCounts_returnsCountsPerCategoryForDate", "AndroidJUnit4", "Đếm số task theo danh mục trong một ngày cụ thể.", "Trả về đúng số lượng cho từng Category (kể cả nhóm bằng 0).", "Đã cài đặt"),
        ("IT08", "DatabaseHelperInstrumentedTest", "updateTaskCompleted_andUpdateSubtaskCompleted_toggleState", "AndroidJUnit4", "Chuyển đổi is_completed true/false cho cả Task và Subtask.", "Trạng thái trong SQLite phản ánh đúng sau mỗi lần bật/tắt.", "Đã cài đặt"),
        ("IT09", "DatabaseHelperInstrumentedTest", "seedSampleDataIfEmpty_inserts28TasksAndIsIdempotent", "AndroidJUnit4", "Gọi seedSampleDataIfEmpty() hai lần liên tiếp.", "Lần 1 chèn đúng 28 task (5 Work, 6 Health, 4 Mental, 13 Others); lần 2 không trùng lặp.", "Đã cài đặt")
    ]
    add_table_data(["Mã", "Lớp kiểm thử", "Phương thức", "Runner", "Mô tả kiểm tra", "Kết quả mong đợi", "Trạng thái"], inst_tests, [Inches(0.5), Inches(1.25), Inches(1.1), Inches(0.8), Inches(1.15), Inches(1.05), Inches(0.65)])

    add_heading_3("4.3.3. Bảng kịch bản kiểm thử giao diện và chức năng thủ công")
    add_p("Bảng dưới đây tổng hợp 18 kịch bản kiểm thử End-to-End (E2E) bao phủ toàn bộ luồng tương tác trên TodayFragment, CalendarFragment, TaskDetailActivity, hệ thống nhắc nhở và Dark Mode:")

    test_cases = [
        ("TC01", "Khởi động lần đầu & Seed dữ liệu", "Mở app lần đầu khi CSDL todo_app.db chưa có dữ liệu", "Hiển thị TodayFragment với tổng 28 task mẫu (6 Health, 5 Work, 4 Mental Health, 13 Others) và task có 2 subtasks", "Pass"),
        ("TC02", "Tạo công việc mới hợp lệ", "Bấm FAB (+), nhập 'Học Android', chọn Chip 'Work', giữ mặc định ngày hôm nay, bấm Save", "Toast 'Task created' xuất hiện, quay về Today, số lượng Work tăng lên và task hiển thị trong danh sách", "Pass"),
        ("TC03", "Kiểm tra tiêu đề rỗng khi lưu", "Mở tạo mới, để trống EditText tiêu đề (hoặc chỉ nhập khoảng trắng), bấm Save", "Không lưu vào DB; hiển thị thông báo lỗi setError('Please enter task title') và focus vào ô nhập", "Pass"),
        ("TC04", "Chọn ngày bằng DatePickerDialog", "Trong TaskDetailActivity hoặc chạm header Calendar, chọn ngày khác trên lịch", "Ngày hiển thị cập nhật đúng, dải 14 ngày Calendar dịch chuyển theo ngày chọn", "Pass"),
        ("TC05", "Thêm, sửa và xóa Subtask", "Bấm '+ Add subtask', thêm 'Đọc tài liệu'; chạm lại vào dòng để sửa tên; bấm icon X để xóa", "Subtask xuất hiện/cập nhật/biến mất tức thì qua renderSubtasks() và lưu chính xác vào DB", "Pass"),
        ("TC06", "Chỉnh sửa công việc & Unsaved Changes", "Mở task, sửa tiêu đề nhưng bấm nút đóng (X) hoặc Back thay vì Save", "Hộp thoại 'Discard changes?' xuất hiện; chọn Cancel ở lại chỉnh sửa, chọn Discard thoát không lưu", "Pass"),
        ("TC07", "Đánh dấu hoàn thành & Tiến độ x/y", "Tích CheckBox của task chính và từng CheckBox của subtask trên danh sách Today", "Thanh ProgressBar và nhãn x/y cập nhật tức thì; chữ gạch ngang và lưu xuống SQLite", "Pass"),
        ("TC08", "Lọc danh mục & Tìm kiếm thời gian thực", "Chạm card 'Work' và nhập từ khóa vào ô Search trên màn hình Today", "Danh sách lọc đồng thời theo danh mục Work và từ khóa (không phân biệt hoa thường); nút X xóa nhanh từ khóa", "Pass"),
        ("TC09", "Vuốt xóa (Swipe-to-Delete)", "Vuốt một item công việc sang trái vượt ngưỡng kéo", "Hiện nền đỏ (#FF3B30) kèm chữ 'Delete', item biến mất, thẻ đếm số lượng giảm 1 và hủy nhắc nhở", "Pass"),
        ("TC10", "Hoàn tác sau vuốt xóa (Undo Snackbar)", "Ngay sau TC09, nhấn nút 'Undo' trên thanh Snackbar hiển thị ở đáy màn hình", "Task (kèm toàn bộ subtasks và lịch nhắc nhở) được khôi phục lại vào SQLite và danh sách", "Pass"),
        ("TC11", "Hiển thị dải lịch tuần 14 ngày", "Chuyển sang tab Calendar trên BottomNavigationView", "Thanh ngang hiển thị 14 ngày (bắt đầu từ hôm qua), mặc định chọn vị trí index 1 (Hôm nay) với nền bg_day_selected", "Pass"),
        ("TC12", "Đồng bộ Timeline 24 giờ (0:00 - 23:00)", "Tạo task mới bắt đầu lúc 14:00, thời lượng 2h (hoặc 22:00); mở tab Calendar chọn đúng ngày đó", "Thẻ sự kiện xuất hiện đúng hàng giờ với chiều cao co giãn theo thời lượng; tự cuộn tới giờ sớm nhất", "Pass"),
        ("TC13", "Nhiều công việc trùng khung giờ & Checkbox Timeline", "Tạo 2 task cùng đặt start_hour = 9 và tích checkbox hoàn thành ngay trên thẻ Timeline", "Cả 2 Card cùng xếp chồng tại mốc 9:00; tích checkbox làm gạch ngang, mờ thẻ và cập nhật SQLite", "Pass"),
        ("TC14", "Việc chưa hẹn giờ & Trạng thái trống Timeline", "Chọn ngày có việc chưa hẹn giờ hoặc ngày không có việc nào lên lịch", "Hiện thanh tóm tắt việc chưa hẹn giờ (chạm để mở dialog chọn nhanh) hoặc thông báo tv_empty_timeline", "Pass"),
        ("TC15", "Xóa Task có Subtasks trong chi tiết", "Mở TaskDetailActivity của task có subtasks, bấm icon thùng rác -> chọn Delete trên AlertDialog", "Hủy nhắc nhở, xóa sạch Task và subtasks liên quan nhờ ON DELETE CASCADE; Activity tự đóng", "Pass"),
        ("TC16", "Thông báo nhắc việc trước 15 phút", "Tạo task có giờ hẹn trong tương lai gần, cấp quyền POST_NOTIFICATIONS và chờ đến mốc -15 phút", "TaskReminderReceiver hiển thị thông báo; chạm vào thông báo mở đúng TaskDetailActivity của task đó", "Pass"),
        ("TC17", "Chế độ giao diện tối (Dark Mode)", "Bật Dark Theme trong cài đặt hệ thống Android và kiểm tra tất cả các màn hình", "Giao diện chuyển sang bảng màu res/values-night/ (#121212, chữ sáng, thẻ danh mục tối dịu mắt)", "Pass"),
        ("TC18", "Xoay màn hình & Trạng thái danh sách rỗng", "Xoay màn hình khi đang ở tab Calendar và kiểm tra danh sách khi lọc không có kết quả", "MainActivity giữ đúng tab Calendar đang mở (onSaveInstanceState) và hiển thị tv_empty_tasks khi trống", "Pass")
    ]
    add_table_data(["Mã", "Tên ca kiểm thử", "Dữ liệu / Thao tác thực hiện", "Kết quả mong đợi", "Trạng thái"], test_cases, [Inches(0.55), Inches(1.45), Inches(1.85), Inches(2.05), Inches(0.6)])

    add_heading_3("4.3.4. Phân tích kiểm thử bảo mật, toàn vẹn dữ liệu và giá trị biên")
    add_p("Ngoài các kịch bản chức năng giao diện, hệ thống được kiểm tra tính toàn vẹn của cơ sở dữ liệu SQLite và độ ổn định đa luồng trong các tình huống biên:")
    add_bullet("Khi người dùng thực hiện xóa một công việc có nhiều công việc con hoặc nhấn 'Undo' để khôi phục, hoặc cập nhật lại danh sách subtasks trong updateTask(), toàn bộ thao tác ghi bảng tasks và bảng subtasks được gói trong beginTransaction() / setTransactionSuccessful() / endTransaction(). Nếu xảy ra lỗi giữa chừng, SQLite tự động rollback giúp dữ liệu không bao giờ rơi vào trạng thái nửa vời.", "1. Kiểm thử tính nguyên tử và xóa theo tầng (Transaction & Cascade Delete):")
    add_bullet("Khi người dùng nhập các ký tự đặc biệt như dấu nháy đơn ('), dấu ngoặc kép hoặc chuỗi dạng '; DROP TABLE tasks; -- vào tiêu đề công việc, tiêu đề subtask hoặc ô tìm kiếm, toàn bộ lớp DatabaseHelper đều dùng ContentValues và tham số ràng buộc (?) trong rawQuery/query/update/delete nên dữ liệu được xử lý an toàn, miễn nhiễm hoàn toàn với SQL Injection.", "2. Kiểm thử chống tiêm nhiễm mã độc SQL (SQL Injection):")
    add_bullet("Khi TodayFragment gọi đồng thời seedSampleDataIfEmpty() và loadData() lúc khởi động, cơ chế hàng đợi tuần tự SingleThreadExecutor trong AppExecutors đảm bảo thứ tự thực thi đúng, không phát sinh xung đột khóa file SQLite; đồng thời DateUtils dùng ThreadLocal<SimpleDateFormat> đảm bảo không sai lệch ngày khi định dạng trên nhiều ngữ cảnh.", "3. Kiểm thử đồng bộ đa luồng và giới hạn giá trị ngày:")

    add_heading_2("4.4. Kết quả nghiệm thu và đánh giá hiệu năng")
    add_p("Qua quá trình kiểm thử tự động và kiểm thử thủ công trên thiết bị, ứng dụng 'To-Do App' đạt được các chỉ số chất lượng ổn định:")
    add_bullet(" Toàn bộ 17/17 unit test tự động trên JVM (ExampleUnitTest, FunctionalityUnitTest, DateUtilsUnitTest), 9 ca instrumented test đã cài đặt (DatabaseHelperInstrumentedTest, ExampleInstrumentedTest) và 18/18 kịch bản kiểm thử thủ công đều đạt yêu cầu, không ghi nhận lỗi crash (Fatal Exception) hay ANR.", "Độ tin cậy chức năng:")
    add_bullet(" Mọi thao tác đọc/ghi SQLite đều được tách khỏi Main Thread sang AppExecutors.diskIO(), giữ cho hiệu ứng cuộn RecyclerView, tìm kiếm thời gian thực và hoạt ảnh vuốt xóa phản hồi tức thì.", "Trải nghiệm mượt mà:")
    add_bullet(" Việc dùng DatabaseHelper Singleton (ApplicationContext), bảo vệ thay đổi chưa lưu, khôi phục trạng thái Fragment qua onSaveInstanceState và kiểm tra isAdded() / isFinishing() / isDestroyed() giúp ngăn ngừa rò rỉ bộ nhớ (Memory Leak) và mất dữ liệu người dùng.", "Tối ưu tài nguyên và vòng đời:")

    doc.add_page_break()

    # =========================================================================
    # CHƯƠNG 5
    # =========================================================================
    add_heading_1("CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN")
    
    add_heading_2("5.1. Những kết quả đã đạt được")
    add_p("Sau quá trình học tập, nghiên cứu và thực hiện đề tài bài tập lớn, em đã hoàn thành xuất sắc các mục tiêu đề ra ban đầu:")
    add_bullet(" Nắm vững quy trình xây dựng ứng dụng Android hoàn chỉnh từ khâu phân tích yêu cầu, thiết kế giao diện (Light/Dark Mode), thiết kế CSDL đến lập trình hiện thực hóa, viết kiểm thử tự động và đóng gói sản phẩm.", "Về mặt lý thuyết:")
    add_bullet(" Xây dựng thành công ứng dụng 'To-Do App' có giao diện Material Design hiện đại hỗ trợ Dark Mode, đầy đủ tính năng: quản lý công việc, thêm/sửa/xóa việc phụ (subtasks) kèm thanh tiến độ x/y, phân loại danh mục, tìm kiếm thời gian thực, cử chỉ vuốt xóa kèm Undo Snackbar, dòng thời gian 24 giờ, cảnh báo thay đổi chưa lưu và thông báo nhắc nhở cục bộ trước 15 phút.", "Về mặt sản phẩm:")
    add_bullet(" Ứng dụng đạt 17/17 unit test trên JVM, tích hợp bộ kiểm thử SQLite instrumented test, vận hành ổn định và hoạt động hoàn hảo ở chế độ offline.", "Về tính ứng dụng và kiểm chứng:")

    add_heading_2("5.2. Những hạn chế còn tồn tại")
    add_p("Mặc dù đã đạt được những kết quả rất tích cực, ứng dụng vẫn còn một số điểm có thể tiếp tục nâng cấp:")
    add_bullet(" Dữ liệu hiện chỉ lưu cục bộ trên một máy, chưa hỗ trợ đồng bộ hóa đám mây (Cloud Sync với Firebase Firestore hoặc Google Drive) để chia sẻ giữa nhiều thiết bị.", "Đồng bộ đám mây:")
    add_bullet(" Chưa có màn hình tổng hợp báo cáo năng suất theo tuần/tháng dưới dạng biểu đồ thống kê trực quan.", "Thống kê năng suất nâng cao:")
    add_bullet(" Chưa hỗ trợ tạo công việc lặp lại tự động theo chu kỳ (hàng ngày, hàng tuần, hàng tháng) và khôi phục lịch nhắc sau khi khởi động lại thiết bị (BOOT_COMPLETED).", "Công việc lặp lại & Reboot Receiver:")

    add_heading_2("5.3. Hướng phát triển và mở rộng trong tương lai")
    add_p("Trong các phiên bản tiếp theo, nhóm tác giả dự kiến mở rộng các tính năng nâng cao sau:")
    add_bullet(" Tích hợp Room Persistence Library thay thế SQLite thuần để tận dụng tính năng kiểm tra lỗi cú pháp SQL tại thời điểm biên dịch (Compile-time verification).", "1. Nâng cấp tầng dữ liệu với Room DB:")
    add_bullet(" Cho phép xuất báo cáo thống kê năng suất theo tuần/tháng dưới dạng biểu đồ trực quan (MPAndroidChart).", "2. Báo cáo thống kê năng suất:")
    add_bullet(" Kết nối Firebase Authentication và Cloud Firestore để sao lưu dữ liệu tự động lên đám mây và đồng bộ đa thiết bị.", "3. Đồng bộ hóa đa nền tảng (Cloud Sync):")
    add_bullet(" Bổ sung tùy chọn lặp lại công việc định kỳ, widget màn hình chính và Receiver khôi phục báo thức sau khi thiết bị khởi động lại.", "4. Công việc lặp lại và Home Screen Widget:")

    doc.add_page_break()

    # =========================================================================
    # TÀI LIỆU THAM KHẢO
    # =========================================================================
    add_heading_1("TÀI LIỆU THAM KHẢO")
    
    refs = [
        "1. Google Developers (2024), Android Developers Documentation, https://developer.android.com/guide.",
        "2. Google Design (2023), Material Design 3 Guidelines, https://m3.material.io/.",
        "3. Bill Phillips, Chris Stewart, Kristin Marsicano (2019), Android Programming: The Big Nerd Ranch Guide (4th Edition), Big Nerd Ranch Guides.",
        "4. Reto Meier, Ian Lake (2018), Professional Android (4th Edition), Wrox Publishing.",
        "5. SQLite Consortium (2024), SQLite Documentation & SQL Syntax, https://www.sqlite.org/docs.html.",
        "6. Joshua Bloch (2018), Effective Java (3rd Edition), Addison-Wesley Professional.",
        "7. Tài liệu bài giảng và hướng dẫn thực hành môn Phát triển ứng dụng trên thiết bị di động - Khoa Công nghệ Thông tin, Đại học Công nghệ Giao thông Vận tải."
    ]
    for r_text in refs:
        p_ref = doc.add_paragraph()
        p_ref.paragraph_format.line_spacing = 1.2
        p_ref.paragraph_format.space_after = Pt(4)
        run = p_ref.add_run(r_text)
        run.font.name = 'Times New Roman'
        run.font.size = Pt(11.5)

    # Save document
    output_path = "/home/nitro/AndroidStudioProjects/BTL_android/Bao_Cao_Bai_Tap_Lon_Android.docx"
    doc.save(output_path)
    print(f"Document successfully created at: {output_path}")

if __name__ == "__main__":
    create_report()
