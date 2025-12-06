package com.university.utils;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * مُولِّد ملفات PDF - يدعم العربية وينشئ كشوف النقاط
 */
public class PDFGenerator {

    /**
     * توليد كشف النقاط للطالب
     */
    public boolean generateTranscript(StudentTranscriptData data, String outputPath) {
        Document document = new Document(PageSize.A4);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, new FileOutputStream(outputPath));
            document.open();

            // إنشاء صفحة مخصصة للرأس والترويسة
            HeaderFooter event = new HeaderFooter();
            writer.setPageEvent(event);

            // استخدام الخط الافتراضي (سيعمل بدون ملفات خطوط إضافية)
            Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.BLACK);
            Font headerFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);
            Font textFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.BLACK);
            Font boldFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.BLACK);

            // العنوان الرئيسي
            Paragraph title = new Paragraph("كشف النقاط الجامعي", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // معلومات الجامعة
            Paragraph university = new Paragraph("جامعة الجزائر - كلية علوم الحاسوب", boldFont);
            university.setAlignment(Element.ALIGN_CENTER);
            university.setSpacingAfter(10);
            document.add(university);

            // معلومات الطالب
            document.add(createInfoTable(data, textFont, boldFont));
            document.add(Chunk.NEWLINE);

            // جدول الدرجات
            document.add(createGradesTable(data, headerFont, textFont));
            document.add(Chunk.NEWLINE);

            // الملخص
            document.add(createSummaryTable(data, textFont, boldFont));
            document.add(Chunk.NEWLINE);

            // التوقيع
            Paragraph signature = new Paragraph("مدير الشؤون التعليمية\n\n", textFont);
            signature.setAlignment(Element.ALIGN_LEFT);
            signature.setSpacingBefore(20);
            document.add(signature);

            document.close();
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            if (document.isOpen()) {
                document.close();
            }
            return false;
        }
    }

    private PdfPTable createInfoTable(StudentTranscriptData data, Font textFont, Font boldFont) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);
        table.setWidths(new float[]{1, 2});

        addInfoRow(table, "اسم الطالب:", data.studentName, textFont, boldFont);
        addInfoRow(table, "رقم التسجيل:", data.registrationNumber, textFont, boldFont);
        addInfoRow(table, "القسم:", data.department, textFont, boldFont);
        addInfoRow(table, "المستوى:", "السنة " + data.level, textFont, boldFont);
        addInfoRow(table, "السنة الجامعية:", data.academicYear, textFont, boldFont);
        addInfoRow(table, "الفصل الدراسي:", data.semester, textFont, boldFont);

        return table;
    }

    private void addInfoRow(PdfPTable table, String label, String value, Font textFont, Font boldFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, boldFont));
        labelCell.setBackgroundColor(new BaseColor(240, 240, 240));
        labelCell.setBorderWidth(1);
        labelCell.setPadding(5);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, textFont));
        valueCell.setBorderWidth(1);
        valueCell.setPadding(5);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private PdfPTable createGradesTable(StudentTranscriptData data, Font headerFont, Font textFont) throws DocumentException {
        PdfPTable table = new PdfPTable(6);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.5f, 3f, 1f, 1.5f, 1.5f, 1.5f});

        // رأس الجدول
        String[] headers = {"رمز المادة", "اسم المادة", "الوحدات", "الاختبار الفصلي", "الاختبار النهائي", "المجموع"};
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(BaseColor.GRAY);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(8);
            table.addCell(cell);
        }

        // بيانات الدرجات
        double totalCredits = 0;
        double totalPoints = 0;

        for (CourseGrade grade : data.grades) {
            table.addCell(createCell(grade.courseCode, textFont, Element.ALIGN_CENTER));
            table.addCell(createCell(grade.courseName, textFont, Element.ALIGN_RIGHT));
            table.addCell(createCell(String.valueOf(grade.credits), textFont, Element.ALIGN_CENTER));
            table.addCell(createCell(formatGrade(grade.midterm), textFont, Element.ALIGN_CENTER));
            table.addCell(createCell(formatGrade(grade.finalExam), textFont, Element.ALIGN_CENTER));
            table.addCell(createCell(formatGrade(grade.total), textFont, Element.ALIGN_CENTER));

            totalCredits += grade.credits;
            totalPoints += grade.total * grade.credits;
        }

        // صف المجموع
        table.addCell(createCell("", textFont, Element.ALIGN_CENTER));
        table.addCell(createCell("المجموع", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD), Element.ALIGN_RIGHT));
        table.addCell(createCell(String.valueOf(totalCredits), textFont, Element.ALIGN_CENTER));
        table.addCell(createCell("", textFont, Element.ALIGN_CENTER));
        table.addCell(createCell("", textFont, Element.ALIGN_CENTER));
        
        double gpa = totalCredits > 0 ? totalPoints / totalCredits : 0;
        table.addCell(createCell(String.format("%.2f", gpa), new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD), Element.ALIGN_CENTER));

        return table;
    }

    private PdfPTable createSummaryTable(StudentTranscriptData data, Font textFont, Font boldFont) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(60);
        table.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.setWidths(new float[]{1, 1});

        // حساب المعدل
        double totalCredits = 0;
        double totalPoints = 0;
        for (CourseGrade grade : data.grades) {
            totalCredits += grade.credits;
            totalPoints += grade.total * grade.credits;
        }
        double gpa = totalCredits > 0 ? totalPoints / totalCredits : 0;

        addSummaryRow(table, "مجموع الساعات المعتمدة:", String.valueOf(totalCredits), textFont, boldFont);
        addSummaryRow(table, "المعدل الفصلي:", String.format("%.2f", gpa), textFont, boldFont);
        
        String status = gpa >= 10 ? "ناجح" : "راسب";
        addSummaryRow(table, "الحالة:", status, textFont, boldFont);

        return table;
    }

    private void addSummaryRow(PdfPTable table, String label, String value, Font textFont, Font boldFont) {
        table.addCell(createCell(label, boldFont, Element.ALIGN_RIGHT));
        table.addCell(createCell(value, textFont, Element.ALIGN_CENTER));
    }

    private PdfPCell createCell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(5);
        cell.setBorderWidth(1);
        return cell;
    }

    private String formatGrade(double grade) {
        return grade > 0 ? String.format("%.2f", grade) : "--";
    }

    // صنف للرأس والذيل
    class HeaderFooter extends PdfPageEventHelper {
        public void onEndPage(PdfWriter writer, Document document) {
            try {
                PdfPTable footer = new PdfPTable(1);
                footer.setTotalWidth(300);
                footer.getDefaultCell().setHorizontalAlignment(Element.ALIGN_CENTER);
                footer.getDefaultCell().setBorder(Rectangle.NO_BORDER);
                
                Font footerFont = new Font(Font.FontFamily.HELVETICA, 8, Font.ITALIC);
                footer.addCell(new Phrase("تم الإنشاء بتاريخ: " + new java.util.Date(), footerFont));
                footer.addCell(new Phrase("نظام إدارة الجامعة - الإصدار 1.0", footerFont));
                
                footer.writeSelectedRows(0, -1, 
                    (document.right() - document.left() - 300) / 2 + document.leftMargin(),
                    document.bottom() - 20, writer.getDirectContent());
                    
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // الأصناف الداخلية للبيانات
    public static class StudentTranscriptData {
        public String studentName;
        public String registrationNumber;
        public String department;
        public int level;
        public String academicYear;
        public String semester;
        public List<CourseGrade> grades = new ArrayList<>();
    }

    public static class CourseGrade {
        public String courseCode;
        public String courseName;
        public int credits;
        public double midterm;
        public double finalExam;
        public double total;
    }
}