package com.payflow.payroll;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/payslips")
public class PayslipController {
    private final PayslipPdfService payslipPdfService;

    public PayslipController(PayslipPdfService payslipPdfService) {
        this.payslipPdfService = payslipPdfService;
    }

    @GetMapping(value = "/{payrollId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download(@PathVariable @Positive Long payrollId, Authentication authentication) {
        PayslipPdfService.DownloadablePayslip payslip = payslipPdfService.create(payrollId, authentication);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(payslip.fileName()).build().toString())
                .body(payslip.content());
    }
}
