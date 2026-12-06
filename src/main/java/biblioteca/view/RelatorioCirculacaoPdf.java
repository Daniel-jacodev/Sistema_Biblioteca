package biblioteca.view;

import biblioteca.model.RelatorioCirculacao;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

final class RelatorioCirculacaoPdf {
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MM/uuuu");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private RelatorioCirculacaoPdf() {}

    static byte[] gerar(RelatorioCirculacao.Mensal relatorio) {
        String pagina = """
                0.12 0.23 0.37 rg
                BT /F1 14 Tf 56 775 Td (Biblioteca Comunitária) Tj ET
                BT /F2 24 Tf 56 736 Td (Relatório mensal de circulação) Tj ET
                0.28 0.32 0.40 rg
                BT /F1 12 Tf 56 706 Td (Mês: %s) Tj ET
                BT /F1 12 Tf 56 686 Td (Data de referência: %s) Tj ET
                0.92 0.95 0.98 rg
                56 621 483 32 re f
                0.12 0.23 0.37 rg
                BT /F2 12 Tf 70 633 Td (Indicador) Tj ET
                BT /F2 12 Tf 438 633 Td (Quantidade) Tj ET
                BT /F1 12 Tf 70 599 Td (Empréstimos realizados no mês) Tj ET
                BT /F2 12 Tf 438 599 Td (%d) Tj ET
                BT /F1 12 Tf 70 565 Td (Empréstimos ativos) Tj ET
                BT /F2 12 Tf 438 565 Td (%d) Tj ET
                BT /F1 12 Tf 70 531 Td (Empréstimos atrasados) Tj ET
                BT /F2 12 Tf 438 531 Td (%d) Tj ET
                0.82 0.86 0.91 RG
                56 587 m 539 587 l 56 553 m 539 553 l 56 519 m 539 519 l S
                0.28 0.32 0.40 rg
                BT /F1 11 Tf 56 484 Td (Ativos e atrasados são apurados na data de referência.) Tj ET
                BT /F1 11 Tf 56 466 Td (Os empréstimos atrasados também são contados como ativos.) Tj ET
                """.formatted(MES.format(relatorio.mes()), DATA.format(relatorio.dataReferencia()),
                relatorio.realizados(), relatorio.ativos(), relatorio.atrasados());
        int tamanhoPagina = pagina.getBytes(WIN_ANSI).length;
        List<String> objetos = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                        + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>",
                "<< /Length " + tamanhoPagina + " >>\nstream\n" + pagina + "endstream");

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.writeBytes("%PDF-1.4\n%âãÏÓ\n".getBytes(WIN_ANSI));
        int[] offsets = new int[objetos.size()];
        for (int i = 0; i < objetos.size(); i++) {
            offsets[i] = pdf.size();
            pdf.writeBytes(((i + 1) + " 0 obj\n" + objetos.get(i) + "\nendobj\n").getBytes(WIN_ANSI));
        }

        // O PDF usa posições em bytes para localizar os objetos do documento.
        int inicioXref = pdf.size();
        int totalReferencias = offsets.length + 1;
        StringBuilder xref = new StringBuilder("xref\n0 ").append(totalReferencias).append("\n0000000000 65535 f \n");
        for (int offset : offsets) {
            xref.append(String.format(Locale.ROOT, "%010d 00000 n \n", offset));
        }
        xref.append("trailer\n<< /Size ").append(totalReferencias).append(" /Root 1 0 R >>\nstartxref\n")
                .append(inicioXref).append("\n%%EOF\n");
        pdf.writeBytes(xref.toString().getBytes(WIN_ANSI));
        return pdf.toByteArray();
    }
}
