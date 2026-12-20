package org.example.backend.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.example.backend.config.AppProperties;
import org.example.backend.entity.MedicalRecord;
import org.example.backend.entity.PrescriptionItem;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class PrescriptionPdf extends PdfPageEventHelper {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter ISSUED = DateTimeFormatter
            .ofPattern("'Ngày' dd 'tháng' MM 'năm' yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final String BLANK = "........................";
    private final Font normal;
    private final Font bold;

    private PrescriptionPdf() throws IOException {
        // Liberation Sans ships with OpenPDF and supports Vietnamese on headless servers.
        BaseFont base = BaseFont.createFont("font-fallback/LiberationSans-Regular.ttf",
                BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
        normal = new Font(base, 10);
        bold = new Font(base, 10, Font.BOLD);
    }

    static byte[] render(MedicalRecord record, List<PrescriptionItem> items, AppProperties.Clinic clinic) {
        var output = new ByteArrayOutputStream();
        try (Document doc = new Document(PageSize.LETTER, 72, 72, 72, 72)) {
            var pdf = new PrescriptionPdf();
            PdfWriter.getInstance(doc, output).setPageEvent(pdf);
            doc.open();
            pdf.write(doc, record, items, clinic);
        } catch (IOException | DocumentException e) {
            throw new IllegalStateException("Không tạo được PDF đơn thuốc", e);
        }
        return output.toByteArray();
    }

    @Override
    public void onEndPage(PdfWriter writer, Document doc) {
        var canvas = writer.getDirectContent();
        canvas.rectangle(doc.left() - 12, doc.bottom() - 12,
                doc.right() - doc.left() + 24, doc.top() - doc.bottom() + 24);
        canvas.stroke();
    }

    private void write(Document doc, MedicalRecord record, List<PrescriptionItem> items, AppProperties.Clinic clinic) {
        var patient = record.getPatientProfile();
        doc.add(line("Mã đơn thuốc: " + value(record.getPrescriptionCode()), normal));
        doc.add(line(clinic.getName(), bold));
        doc.add(line("Địa chỉ: " + clinic.getAddress(), normal));
        doc.add(line("Điện thoại: " + clinic.getPhone(), normal));

        var title = line("ĐƠN THUỐC", new Font(normal.getBaseFont(), 14, Font.BOLD));
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingBefore(10);
        title.setSpacingAfter(8);
        doc.add(title);
        doc.add(line("Họ tên: " + patient.getFullName(), bold));
        doc.add(line("Số định danh cá nhân/số căn cước công dân/số căn cước/số hộ chiếu của người bệnh (nếu có): "
                + value(patient.getIdNumber()), normal));
        String gender = patient.getGender() == null ? BLANK : switch (patient.getGender()) {
            case MALE -> "Nam";
            case FEMALE -> "Nữ";
            case OTHER -> "Khác";
        };
        String dob = patient.getDob() == null ? "...../...../........" : DATE.format(patient.getDob());
        String weight = record.getWeightKg() == null ? "..............." :
                record.getWeightKg().stripTrailingZeros().toPlainString().replace('.', ',');
        doc.add(line("Ngày sinh: " + dob + "          Cân nặng: " + weight + " kg          Giới tính: " + gender, normal));
        doc.add(line("Mã số bảo hiểm y tế (nếu có): " + value(patient.getInsuranceNo()), normal));
        doc.add(line("Nơi thường trú/nơi tạm trú/nơi ở hiện tại: " + value(patient.getAddress()), normal));
        doc.add(line("Chẩn đoán: " + value(record.getDiagnosis()), normal));

        var drugs = new PdfPTable(new float[]{3, 1});
        drugs.setWidthPercentage(100);
        drugs.setSpacingBefore(6);
        drugs.setSplitLate(true);
        var heading = cell("Thuốc điều trị:", bold);
        heading.setColspan(2);
        drugs.addCell(heading);
        drugs.setHeaderRows(1);
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            var name = cell((i + 1) + ". " + item.getDrugName(), bold);
            if (item.getDosage() != null && !item.getDosage().isBlank()) {
                name.getPhrase().add(new Chunk("\n    " + item.getDosage(), normal));
            }
            drugs.addCell(name);
            String quantity = item.getQuantity() == null ? "........" : item.getQuantity().toString();
            var amount = cell(quantity + (item.getUnit() == null ? "" : " " + item.getUnit()), bold);
            amount.setHorizontalAlignment(Element.ALIGN_RIGHT);
            drugs.addCell(amount);
        }
        doc.add(drugs);
        doc.add(line("Lời dặn: " + value(record.getAdvice()), normal));
        if (record.getFollowUpDate() != null) {
            doc.add(line("Tái khám: " + DATE.format(record.getFollowUpDate()), normal));
        }

        var footer = new PdfPTable(1);
        footer.setKeepTogether(true);
        footer.setWidthPercentage(100);
        footer.setSpacingBefore(12);
        var signature = cell(ISSUED.format(record.getCreatedAt()), normal);
        signature.getPhrase().add(new Chunk("\nBác sỹ/Y sỹ khám bệnh", bold));
        signature.getPhrase().add(new Chunk("\n(Ký, ghi rõ họ tên)\n\n\n\n", normal));
        signature.getPhrase().add(new Chunk(record.getDoctor().getAccount().getFullName(), bold));
        signature.setHorizontalAlignment(Element.ALIGN_CENTER);
        signature.setPaddingLeft((doc.right() - doc.left()) / 2);
        signature.setPaddingBottom(12);
        footer.addCell(signature);
        footer.addCell(cell("- Khám bệnh lại xin mang theo đơn này.", normal));
        footer.addCell(cell("- Số điện thoại liên hệ: " + value(patient.getPhone()), normal));
        footer.addCell(cell("- Họ và tên người đưa trẻ đến khám bệnh, chữa bệnh: " + BLANK, normal));
        doc.add(footer);
    }

    private static String value(String text) {
        return text == null || text.isBlank() ? BLANK : text;
    }

    private static Paragraph line(String text, Font font) {
        return new Paragraph(17, text, font);
    }

    private static PdfPCell cell(String text, Font font) {
        var cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(2);
        cell.setLeading(14, 0);
        return cell;
    }
}
