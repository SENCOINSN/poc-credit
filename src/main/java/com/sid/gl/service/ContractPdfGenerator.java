package com.sid.gl.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sid.gl.entities.Client;
import com.sid.gl.entities.Contract;
import com.sid.gl.entities.CreditApplication;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/**
 * Génère un PDF de contrat de prêt à partir de la demande + contrat.
 */
@Component
public class ContractPdfGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generate(CreditApplication application, Contract contract) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

            Paragraph title = new Paragraph("CONTRAT DE PRÊT BANCAIRE", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Référence contrat : " + nullSafe(contract.getReference())
                            + "  |  Dossier : " + nullSafe(application.getReference()),
                    smallFont
            );
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(16);
            document.add(subtitle);

            document.add(section("1. Parties", sectionFont));
            Client client = application.getClient();
            String clientName = client != null
                    ? ((client.getFirstName() != null ? client.getFirstName() : "")
                    + " " + (client.getLastName() != null ? client.getLastName() : "")).trim()
                    : "—";
            document.add(paragraph(
                    "Prêteur : BankManager (établissement bancaire).\n"
                            + "Emprunteur : " + clientName
                            + (client != null && client.getEmail() != null ? " (" + client.getEmail() + ")" : "")
                            + (client != null && client.getCin() != null ? " — CIN : " + client.getCin() : "")
                            + ".",
                    bodyFont
            ));

            document.add(section("2. Caractéristiques du prêt", sectionFont));
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setSpacingBefore(6);
            table.setSpacingAfter(12);
            addRow(table, "Type de crédit", String.valueOf(application.getCreditType()), bodyFont);
            addRow(table, "Montant", formatMoney(contract.getAmount()) + " DH", bodyFont);
            addRow(table, "Durée", contract.getDurationMonths() + " mois", bodyFont);
            addRow(table, "Taux d'intérêt annuel", formatRate(contract.getInterestRate()), bodyFont);
            addRow(table, "Mensualité estimée", formatMoney(estimateMonthlyPayment(contract)) + " DH", bodyFont);
            addRow(table, "Objet", nullSafe(application.getPurpose()), bodyFont);
            addRow(table, "Date d'émission", LocalDate.now().format(DATE_FMT), bodyFont);
            document.add(table);

            document.add(section("3. Engagements", sectionFont));
            document.add(paragraph(
                    "L'emprunteur s'engage à rembourser le capital et les intérêts selon l'échéancier "
                            + "convenu. Le non-respect des échéances peut entraîner des pénalités et la "
                            + "résiliation du contrat conformément aux conditions générales de BankManager.\n\n"
                            + "Le prêteur s'engage à mettre les fonds à disposition après signature "
                            + "électronique du présent contrat.",
                    bodyFont
            ));

            document.add(section("4. Signature électronique", sectionFont));
            document.add(paragraph(
                    "La validation du bouton « Signer le document » sur la plateforme vaut acceptation "
                            + "pleine et entière des présentes conditions. La signature électronique "
                            + "déclenche le déblocage des fonds.",
                    bodyFont
            ));

            Paragraph footer = new Paragraph(
                    "Document généré automatiquement — BankManager POC — " + LocalDate.now().format(DATE_FMT),
                    smallFont
            );
            footer.setSpacingBefore(24);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Échec génération PDF contrat", e);
        }
    }

    private static void addRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        PdfPCell c2 = new PdfPCell(new Phrase(value != null ? value : "—", font));
        c1.setPadding(6);
        c2.setPadding(6);
        c1.setBackgroundColor(new Color(243, 245, 249));
        table.addCell(c1);
        table.addCell(c2);
    }

    private static Paragraph section(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(10);
        p.setSpacingAfter(4);
        return p;
    }

    private static Paragraph paragraph(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingAfter(8);
        p.setLeading(14f);
        return p;
    }

    private static String nullSafe(String value) {
        return value != null && !value.isBlank() ? value : "—";
    }

    private static String formatMoney(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String formatRate(BigDecimal rate) {
        if (rate == null) {
            return "—";
        }
        return rate.setScale(2, RoundingMode.HALF_UP).toPlainString() + " %";
    }

    /** Mensualité approximative (amortissement classique). */
    private static BigDecimal estimateMonthlyPayment(Contract contract) {
        if (contract.getAmount() == null || contract.getDurationMonths() == null
                || contract.getDurationMonths() <= 0) {
            return null;
        }
        BigDecimal capital = contract.getAmount();
        int n = contract.getDurationMonths();
        BigDecimal annual = contract.getInterestRate() != null
                ? contract.getInterestRate()
                : BigDecimal.ZERO;
        if (annual.signum() == 0) {
            return capital.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        }
        BigDecimal monthlyRate = annual
                .divide(BigDecimal.valueOf(100), MathContext.DECIMAL64)
                .divide(BigDecimal.valueOf(12), MathContext.DECIMAL64);
        // M = C * r * (1+r)^n / ((1+r)^n - 1)
        BigDecimal onePlus = BigDecimal.ONE.add(monthlyRate);
        BigDecimal pow = onePlus.pow(n, MathContext.DECIMAL64);
        BigDecimal numerator = capital.multiply(monthlyRate).multiply(pow);
        BigDecimal denominator = pow.subtract(BigDecimal.ONE);
        if (denominator.signum() == 0) {
            return capital.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        }
        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }
}
