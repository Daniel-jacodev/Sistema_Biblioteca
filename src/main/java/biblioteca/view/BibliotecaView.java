package biblioteca.view;

import biblioteca.controller.BibliotecaController;
import biblioteca.model.AvisoVencimento;
import biblioteca.model.Emprestimo;
import biblioteca.model.FiltroAcervo;
import biblioteca.model.Leitor;
import biblioteca.model.Livro;
import biblioteca.model.OrdenacaoLivro;
import biblioteca.model.RelatorioCirculacao;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class BibliotecaView {
    private static final Path PASTA_WEB = Path.of("web");
    private static final Map<String, String> TIPOS = Map.of(
            "html", "text/html; charset=UTF-8",
            "css", "text/css; charset=UTF-8",
            "js", "text/javascript; charset=UTF-8");

    private final BibliotecaController controller;
    private final int porta;

    public BibliotecaView(BibliotecaController controller, int porta) {
        if (controller == null) {
            throw new IllegalArgumentException("Controller não pode ser nulo.");
        }
        this.controller = controller;
        this.porta = porta;
    }

    public void iniciar() throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.createContext("/api/", this::tratarApi);
        servidor.createContext("/", this::servirArquivo);
        servidor.start();
        System.out.println("Biblioteca rodando em http://localhost:" + porta);
    }

    private void tratarApi(HttpExchange troca) throws IOException {
        try {
            String rota = troca.getRequestMethod() + " " + troca.getRequestURI().getPath();
            Map<String, String> dados = "POST".equals(troca.getRequestMethod()) ? lerFormulario(troca) : lerQuery(troca);

            switch (rota) {
                case "GET /api/sessao" -> responder(troca, 200, "{\"logado\":" + controller.estaAutenticado()
                        + (controller.estaAutenticado()
                        ? ",\"nome\":" + texto(controller.getUsuarioLogado().getNome()) : "") + "}");
                case "POST /api/login" -> {
                    if (controller.autenticar(dados.get("login"), dados.get("senha"))) {
                        responder(troca, 200, "{}");
                    } else {
                        erro(troca, 400, "Login ou senha inválidos.");
                    }
                }
                case "POST /api/cadastro" -> {
                    controller.cadastrarUsuario(dados.get("nome"), dados.get("login"), dados.get("senha"));
                    controller.autenticar(dados.get("login"), dados.get("senha"));
                    responder(troca, 200, "{}");
                }
                case "POST /api/logout" -> {
                    controller.logout();
                    responder(troca, 200, "{}");
                }
                default -> tratarApiAutenticada(troca, rota, dados);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            erro(troca, controller.estaAutenticado() ? 400 : 401, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            erro(troca, 500, "Erro interno no servidor.");
        } finally {
            troca.close();
        }
    }

    private void tratarApiAutenticada(HttpExchange troca, String rota, Map<String, String> dados) throws IOException {
        switch (rota) {
            case "GET /api/livros" -> responder(troca, 200, lista(controller.consultarAcervo(
                    FiltroAcervo.deTexto(dados.get("filtro")),
                    OrdenacaoLivro.deTexto(dados.get("ordem"))), this::livroJson));
            case "POST /api/livros" -> responder(troca, 201, livroJson(controller.cadastrarLivro(
                    dados.get("titulo"), dados.get("autor"), dados.get("genero"),
                    inteiro(dados.get("quantidade"), "Quantidade de exemplares inválida."))));
            case "GET /api/leitores" -> responder(troca, 200, lista(
                    controller.listarLeitores().stream().filter(Leitor::isAtivo).toList(), this::leitorJson));
            case "GET /api/emprestimos" -> responder(troca, 200,
                    lista(controller.listarEmprestimos(), this::emprestimoJson));
            case "GET /api/emprestimos/avisos" -> {
                troca.getResponseHeaders().set("Cache-Control", "no-store");
                responder(troca, 200, lista(controller.listarAvisosVencimento(), this::avisoVencimentoJson));
            }
            case "GET /api/relatorios/circulacao" -> responder(troca, 200,
                    relatorioJson(controller.gerarRelatorioCirculacao()));
            case "GET /api/relatorios/circulacao/pdf" -> {
                RelatorioCirculacao.Mensal relatorio = controller.gerarRelatorioMensal(mes(dados.get("mes")));
                troca.getResponseHeaders().set("Content-Disposition",
                        "attachment; filename=\"relatorio-circulacao-" + relatorio.mes() + ".pdf\"");
                enviar(troca, 200, "application/pdf", RelatorioCirculacaoPdf.gerar(relatorio));
            }
            case "POST /api/emprestimos" -> responder(troca, 201, emprestimoJson(controller.registrarEmprestimo(
                    inteiro(dados.get("leitorId"), "Selecione um leitor."),
                    inteiro(dados.get("livroId"), "Selecione um livro."),
                    data(dados.get("dataEmprestimo")),
                    data(dados.get("dataPrevista")))));
            case "POST /api/devolucoes" -> {
                boolean registrado = controller.registrarDevolucao(
                        inteiro(dados.get("emprestimoId"), "Empréstimo inválido."),
                        inteiro(dados.get("leitorId"), "Leitor inválido."),
                        inteiro(dados.get("exemplarId"), "Exemplar inválido."));
                if (registrado) {
                    responder(troca, 200, "{}");
                } else {
                    erro(troca, 404, "Nenhum empréstimo ativo corresponde ao leitor e ao exemplar informados.");
                }
            }
            default -> erro(troca, 404, "Rota não encontrada.");
        }
    }

    private void servirArquivo(HttpExchange troca) throws IOException {
        try {
            String caminho = troca.getRequestURI().getPath();
            if (caminho.equals("/")) {
                caminho = "/index.html";
            }
            Path arquivo = PASTA_WEB.resolve(caminho.substring(1)).normalize();
            if (!arquivo.startsWith(PASTA_WEB) || !Files.isRegularFile(arquivo)) {
                enviar(troca, 404, "text/plain; charset=UTF-8", "Não encontrado".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String nome = arquivo.getFileName().toString();
            String extensao = nome.substring(nome.lastIndexOf('.') + 1);
            enviar(troca, 200, TIPOS.getOrDefault(extensao, "application/octet-stream"), Files.readAllBytes(arquivo));
        } finally {
            troca.close();
        }
    }

    private String livroJson(Livro l) {
        return "{\"id\":" + l.getId()
                + ",\"titulo\":" + texto(l.getTitulo())
                + ",\"autor\":" + texto(l.getAutor())
                + ",\"genero\":" + texto(l.getGenero())
                + ",\"exemplares\":" + l.getQuantidadeExemplares()
                + ",\"disponiveis\":" + l.getQuantidadeDisponivel()
                + ",\"emprestados\":" + l.getQuantidadeEmprestada() + "}";
    }

    private String leitorJson(Leitor l) {
        return "{\"id\":" + l.getId()
                + ",\"nome\":" + texto(l.getNome())
                + ",\"cpf\":" + texto(l.getCpfFormatado()) + "}";
    }

    private String emprestimoJson(Emprestimo e) {
        String situacao = !e.isAtivo() ? "DEVOLVIDO" : e.isAtrasado(LocalDate.now()) ? "ATRASADO" : "ABERTO";
        return "{\"id\":" + e.getId()
                + ",\"leitorId\":" + e.getLeitor().getId()
                + ",\"leitor\":" + texto(e.getLeitor().getNome())
                + ",\"livro\":" + texto(e.getLivro().getTitulo())
                + ",\"exemplarId\":" + e.getExemplar().getId()
                + ",\"exemplar\":" + texto(e.getExemplar().getCodigo())
                + ",\"dataEmprestimo\":" + texto(e.getDataEmprestimo().toString())
                + ",\"dataPrevista\":" + texto(e.getDataPrevistaDevolucao().toString())
                + ",\"dataDevolucao\":" + (e.getDataDevolucao() == null ? "null" : texto(e.getDataDevolucao().toString()))
                + ",\"situacao\":" + texto(situacao) + "}";
    }

    private String avisoVencimentoJson(AvisoVencimento aviso) {
        return "{\"emprestimoId\":" + aviso.emprestimoId()
                + ",\"livro\":" + texto(aviso.livro())
                + ",\"leitor\":" + texto(aviso.leitor())
                + ",\"prazo\":" + texto(aviso.prazo().toString())
                + ",\"diasRestantes\":" + aviso.diasRestantes() + "}";
    }

    private String relatorioJson(RelatorioCirculacao relatorio) {
        return "{\"ativos\":" + relatorio.ativos()
                + ",\"atrasados\":" + relatorio.atrasados()
                + ",\"porMes\":" + lista(relatorio.porMes(), mes ->
                    "{\"mes\":" + texto(mes.mes().toString()) + ",\"quantidade\":" + mes.quantidade() + "}") + "}";
    }

    private static <T> String lista(List<T> itens, Function<T, String> conversor) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < itens.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(conversor.apply(itens.get(i)));
        }
        return json.append(']').toString();
    }

    private static String texto(String valor) {
        StringBuilder json = new StringBuilder("\"");
        for (char c : valor.toCharArray()) {
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (c < 0x20) {
                        json.append(String.format("\\u%04x", (int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        return json.append('"').toString();
    }

    private static int inteiro(String valor, String mensagemErro) {
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(mensagemErro);
        }
    }

    private static YearMonth mes(String valor) {
        try {
            return YearMonth.parse(valor == null ? "" : valor);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Informe um mês válido no formato AAAA-MM.");
        }
    }

    private static LocalDate data(String valor) {
        try {
            return LocalDate.parse(valor);
        } catch (Exception e) {
            throw new IllegalArgumentException("Data inválida.");
        }
    }

    private static Map<String, String> lerQuery(HttpExchange troca) {
        return decodificar(troca.getRequestURI().getRawQuery());
    }

    private static Map<String, String> lerFormulario(HttpExchange troca) throws IOException {
        return decodificar(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    }

    private static Map<String, String> decodificar(String texto) {
        Map<String, String> valores = new HashMap<>();
        if (texto == null || texto.isEmpty()) {
            return valores;
        }
        for (String par : texto.split("&")) {
            String[] partes = par.split("=", 2);
            valores.put(URLDecoder.decode(partes[0], StandardCharsets.UTF_8),
                    partes.length > 1 ? URLDecoder.decode(partes[1], StandardCharsets.UTF_8) : "");
        }
        return valores;
    }

    private static void erro(HttpExchange troca, int status, String mensagem) throws IOException {
        responder(troca, status, "{\"erro\":" + texto(mensagem == null ? "Erro." : mensagem) + "}");
    }

    private static void responder(HttpExchange troca, int status, String json) throws IOException {
        enviar(troca, status, "application/json; charset=UTF-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void enviar(HttpExchange troca, int status, String tipo, byte[] corpo) throws IOException {
        troca.getResponseHeaders().set("Content-Type", tipo);
        troca.sendResponseHeaders(status, corpo.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(corpo);
        }
    }
}
