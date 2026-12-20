package org.example.backend.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.example.backend.config.AppProperties;
import org.example.backend.entity.*;
import org.example.backend.enums.Gender;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class PrescriptionPdfTest {
    @Test
    void rendersVietnameseAndKeepsSignatureOnLastPage() throws Exception {
        var clinic = new AppProperties.Clinic();
        clinic.setName("BỆNH VIỆN ĐHCN");
        clinic.setAddress("144 Xuân Thủy, Cầu Giấy, Hà Nội");
        clinic.setPhone("19001234");
        var patient = PatientProfile.builder().fullName("Nguyễn Thị Ánh").gender(Gender.FEMALE)
                .dob(LocalDate.of(2000, 3, 12)).address("Cầu Giấy, Hà Nội").build();
        var doctor = Doctor.builder().account(Account.builder().fullName("Trần Văn Minh").build()).build();
        var record = MedicalRecord.builder().patientProfile(patient).doctor(doctor)
                .weightKg(new java.math.BigDecimal("52.500")).prescriptionCode("DEMO1abc1234-C")
                .createdAt(Instant.parse("2026-12-19T19:00:00Z")).diagnosis("Chẩn đoán mẫu")
                .advice("Lời dặn mẫu").followUpDate(LocalDate.of(2027, 2, 20)).build();
        var drug = PrescriptionItem.builder().drugName("Thuốc minh họa").dosage("Cách dùng mẫu")
                .quantity(2).unit("tuýp").build();
        for (int count : new int[]{2, 50}) {
            byte[] bytes = PrescriptionPdf.render(record, Collections.nCopies(count, drug), clinic);
            try (var reader = new PdfReader(bytes)) {
                var extractor = new PdfTextExtractor(reader);
                int pages = reader.getNumberOfPages();
                assertEquals(count == 2, pages == 1);
                String first = extractor.getTextFromPage(1);
                assertTrue(first.contains("Nguyễn Thị Ánh"));
                assertTrue(first.contains("52,5 kg"));
                assertTrue(first.contains("DEMO1abc1234-C"));
                assertTrue(first.contains("2 tuýp"));
                assertTrue(first.contains("Cách dùng mẫu"));
                String last = extractor.getTextFromPage(pages);
                assertTrue(last.contains("Ngày 20 tháng 12 năm 2026"));
                assertTrue(last.contains("Trần Văn Minh"));
                assertTrue(last.contains("Khám bệnh lại"));
            }
        }
    }
}
