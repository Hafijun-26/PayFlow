package com.payflow.payroll;

import com.payflow.common.exception.ResourceNotFoundException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Month;

@Service
public class PayslipPdfService {
    private static final PDColor NAVY = new PDColor(new float[]{0.08f, 0.16f, 0.25f}, PDDeviceRGB.INSTANCE);
    private static final PDColor TEAL = new PDColor(new float[]{0.04f, 0.47f, 0.43f}, PDDeviceRGB.INSTANCE);
    private static final PDColor MUTED = new PDColor(new float[]{0.35f, 0.40f, 0.45f}, PDDeviceRGB.INSTANCE);
    private static final PDColor LIGHT = new PDColor(new float[]{0.92f, 0.96f, 0.96f}, PDDeviceRGB.INSTANCE);
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private final PayrollService payrollService;

    public PayslipPdfService(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @Transactional(readOnly = true)
    public DownloadablePayslip create(Long payrollId, Authentication authentication) {
        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_HR"));
        Payroll payroll = payrollService.getPayrollForPayslip(payrollId, authentication.getName(), manager);
        return new DownloadablePayslip(fileName(payroll), render(payroll));
    }

    private byte[] render(Payroll payroll) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.getDocumentInformation().setTitle("PayFlow Payslip - " + payroll.getEmployeeCode());
            document.getDocumentInformation().setSubject("Payroll payslip");
            PageCanvas canvas = newPage(document, payroll, false);
            writeLine(canvas, "Employee: " + payroll.getEmployeeName(), null, true);
            writeLine(canvas, "Employee code: " + payroll.getEmployeeCode(), null, false);
            writeLine(canvas, "Email: " + payroll.getEmployeeEmail(), null, false);
            writeLine(canvas, "Department: " + payroll.getDepartmentName(), null, false);
            canvas.y -= 16;
            section(canvas, "SALARY BREAKDOWN");
            row(canvas, "Basic salary", payroll.getBasicSalary(), false);
            for (PayrollComponent component : payroll.getComponents()) {
                if (component.getType() == PayrollComponentType.ALLOWANCE) {
                    canvas = ensureRoom(document, canvas, payroll);
                    row(canvas, "Allowance - " + component.getName(), component.getAmount(), false);
                }
            }
            row(canvas, "Gross salary", payroll.getGrossSalary(), true);
            for (PayrollComponent component : payroll.getComponents()) {
                if (component.getType() == PayrollComponentType.DEDUCTION) {
                    canvas = ensureRoom(document, canvas, payroll);
                    row(canvas, "Deduction - " + component.getName(), component.getAmount(), false);
                }
            }
            canvas = ensureRoom(document, canvas, payroll);
            drawNetTotal(canvas, payroll.getNetSalary());
            canvas = ensureRoom(document, canvas, payroll);
            canvas.y -= 24;
            text(canvas.stream, "Payroll status: " + payroll.getStatus(), 48, canvas.y, 9, BOLD, TEAL);
            canvas.y -= 16;
            text(canvas.stream, "Generated: " + payroll.getGeneratedAt(), 48, canvas.y, 8, REGULAR, MUTED);
            canvas.stream.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not generate payslip PDF", exception);
        }
    }

    private PageCanvas newPage(PDDocument document, Payroll payroll, boolean continued) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        PDPageContentStream stream = new PDPageContentStream(document, page);
        stream.setNonStrokingColor(NAVY);
        stream.addRect(0, 735, page.getMediaBox().getWidth(), 107);
        stream.fill();
        text(stream, "PAYFLOW", 48, 802, 20, BOLD, new PDColor(new float[]{1, 1, 1}, PDDeviceRGB.INSTANCE));
        text(stream, continued ? "PAYSLIP - CONTINUED" : "EMPLOYEE PAYSLIP", 48, 778, 11, BOLD,
                new PDColor(new float[]{0.67f, 0.91f, 0.87f}, PDDeviceRGB.INSTANCE));
        if (!continued) {
            text(stream, Month.of(payroll.getMonth()).name() + " " + payroll.getYear(), 395, 782, 10, BOLD,
                    new PDColor(new float[]{1, 1, 1}, PDDeviceRGB.INSTANCE));
        }
        return new PageCanvas(stream, 711);
    }

    private PageCanvas ensureRoom(PDDocument document, PageCanvas canvas, Payroll payroll) throws IOException {
        if (canvas.y < 92) {
            canvas.stream.close();
            return newPage(document, payroll, true);
        }
        return canvas;
    }

    private void section(PageCanvas canvas, String value) throws IOException {
        canvas.stream.setNonStrokingColor(TEAL);
        canvas.stream.addRect(48, canvas.y - 6, 499, 21);
        canvas.stream.fill();
        text(canvas.stream, value, 58, canvas.y, 9, BOLD, new PDColor(new float[]{1, 1, 1}, PDDeviceRGB.INSTANCE));
        canvas.y -= 32;
    }

    private void writeLine(PageCanvas canvas, String value, BigDecimal amount, boolean bold) throws IOException {
        text(canvas.stream, value, 48, canvas.y, 9, bold ? BOLD : REGULAR, NAVY);
        if (amount != null) text(canvas.stream, amount.toPlainString(), 465, canvas.y, 9, bold ? BOLD : REGULAR, NAVY);
        canvas.y -= 17;
    }

    private void row(PageCanvas canvas, String label, BigDecimal amount, boolean bold) throws IOException {
        writeLine(canvas, label, amount, bold);
        if (bold) canvas.y -= 5;
    }

    private void drawNetTotal(PageCanvas canvas, BigDecimal net) throws IOException {
        canvas.stream.setNonStrokingColor(LIGHT);
        canvas.stream.addRect(48, canvas.y - 12, 499, 38);
        canvas.stream.fill();
        text(canvas.stream, "NET SALARY", 60, canvas.y, 11, BOLD, NAVY);
        text(canvas.stream, net.toPlainString(), 438, canvas.y, 12, BOLD, TEAL);
        canvas.y -= 34;
    }

    private void text(PDPageContentStream stream, String value, float x, float y, float size,
                      PDType1Font font, PDColor color) throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.setNonStrokingColor(color);
        stream.newLineAtOffset(x, y);
        stream.showText(safeText(value));
        stream.endText();
    }

    private String safeText(String value) {
        return value == null ? "" : value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private String fileName(Payroll payroll) {
        return "payslip-" + payroll.getEmployeeCode().replaceAll("[^A-Za-z0-9_-]", "_") + "-"
                + payroll.getYear() + "-" + String.format("%02d", payroll.getMonth()) + ".pdf";
    }

    private static final class PageCanvas {
        private final PDPageContentStream stream;
        private float y;

        private PageCanvas(PDPageContentStream stream, float y) {
            this.stream = stream;
            this.y = y;
        }
    }

    public record DownloadablePayslip(String fileName, byte[] content) {
    }
}
