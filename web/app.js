const PRAZO_PADRAO_DIAS = 14;
const INTERVALO_AVISOS_MS = 60_000;
let ultimaConsultaAvisos = 0;
let ultimoConteudoAvisos = "";

async function api(url, dados) {
    const opcoes = dados ? { method: "POST", body: new URLSearchParams(dados) } : {};
    const resposta = await fetch(url, opcoes);
    if (resposta.status === 401) {
        location.href = "/login.html";
        throw new Error("Sessão expirada.");
    }
    const corpo = await resposta.json();
    if (!resposta.ok) {
        throw new Error(corpo.erro);
    }
    return corpo;
}

function avisar(mensagem, tipo) {
    const aviso = document.getElementById("aviso");
    aviso.textContent = mensagem;
    aviso.className = tipo;
    aviso.hidden = false;
    clearTimeout(avisar.timer);
    avisar.timer = setTimeout(() => aviso.hidden = true, 4000);
}

function escapar(texto) {
    const div = document.createElement("div");
    div.textContent = texto;
    return div.innerHTML;
}

function formatarData(iso) {
    const [ano, mes, dia] = iso.split("-");
    return `${dia}/${mes}/${ano}`;
}

function hojeMais(dias) {
    const data = new Date();
    data.setDate(data.getDate() + dias);
    return data.toLocaleDateString("sv-SE");
}

function linhaVazia(colunas, texto) {
    return `<tr><td colspan="${colunas}" class="vazio">${texto}</td></tr>`;
}

async function atualizarAvisosVencimento() {
    const consulta = ++ultimaConsultaAvisos;
    try {
        const avisos = await api("/api/emprestimos/avisos");
        if (consulta !== ultimaConsultaAvisos) {
            return;
        }

        const painel = document.getElementById("avisos-vencimento");
        const resumo = document.getElementById("resumo-vencimento");
        const lista = document.getElementById("lista-vencimento");
        const titulo = avisos.length === 1 ? "1 empréstimo perto do vencimento"
            : `${avisos.length} empréstimos perto do vencimento`;
        painel.hidden = avisos.length === 0;
        if (resumo.textContent !== titulo) {
            resumo.textContent = titulo;
        }
        const conteudo = avisos.map(aviso => {
            const prazo = aviso.diasRestantes === 0 ? "Vence hoje"
                : aviso.diasRestantes === 1 ? "Vence amanhã" : `Vence em ${aviso.diasRestantes} dias`;
            return `<li><span id="aviso-emprestimo-${aviso.emprestimoId}">
                    <strong>${escapar(aviso.livro)}</strong> · ${escapar(aviso.leitor)}
                    · ${prazo} (${formatarData(aviso.prazo)})</span>
                <button type="button" class="link" data-ver-emprestimo="${aviso.emprestimoId}"
                    aria-describedby="aviso-emprestimo-${aviso.emprestimoId}">Ver empréstimo</button></li>`;
        }).join("");
        if (conteudo !== ultimoConteudoAvisos) {
            lista.innerHTML = conteudo;
            ultimoConteudoAvisos = conteudo;
        }
    } catch (e) {
        if (consulta === ultimaConsultaAvisos) {
            avisar(e.message, "erro");
        }
    }
}

async function carregarLivros() {
    const filtro = document.getElementById("filtro").value;
    const ordem = document.getElementById("ordem").value;
    const livros = await api(`/api/livros?filtro=${filtro}&ordem=${ordem}`);
    document.getElementById("tabela-livros").innerHTML = livros.length === 0
        ? linhaVazia(7, "Nenhum livro encontrado.")
        : livros.map(l => `
            <tr>
                <td>${escapar(l.titulo)}</td>
                <td>${escapar(l.autor)}</td>
                <td>${escapar(l.genero)}</td>
                <td class="num">${l.exemplares}</td>
                <td class="num">${l.disponiveis}</td>
                <td class="num">${l.emprestados}</td>
                <td>${l.disponiveis > 0
                    ? '<span class="selo ok">Disponível</span>'
                    : '<span class="selo atrasado">Indisponível</span>'}</td>
            </tr>`).join("");
}

async function carregarEmprestimos() {
    const [leitores, livros, emprestimos] = await Promise.all([
        api("/api/leitores"),
        api("/api/livros?filtro=DISPONIVEIS&ordem=TITULO"),
        api("/api/emprestimos")
    ]);

    document.getElementById("leitores").innerHTML = leitores
        .map(l => `<option value="${l.id}">${escapar(l.nome)} (${l.cpf})</option>`).join("");
    document.getElementById("livros-disponiveis").innerHTML = livros
        .map(l => `<option value="${l.id}">${escapar(l.titulo)} (${l.disponiveis} disp.)</option>`).join("");

    const situacoes = {
        ABERTO: '<span class="selo aberto">Em aberto</span>',
        ATRASADO: '<span class="selo atrasado">Atrasado</span>',
        DEVOLVIDO: '<span class="selo ok">Devolvido</span>'
    };
    document.getElementById("tabela-emprestimos").innerHTML = emprestimos.length === 0
        ? linhaVazia(7, "Nenhum empréstimo registrado.")
        : emprestimos.map(e => `
            <tr id="emprestimo-${e.id}" tabindex="-1">
                <td>${escapar(e.leitor)}</td>
                <td>${escapar(e.livro)}</td>
                <td>${e.exemplar}</td>
                <td>${formatarData(e.dataEmprestimo)}</td>
                <td>${formatarData(e.dataPrevista)}</td>
                <td>${situacoes[e.situacao]}</td>
                <td>${e.dataDevolucao ? formatarData(e.dataDevolucao) : `
                    <button type="button" data-emprestimo-id="${e.id}"
                        data-leitor-id="${e.leitorId}" data-exemplar-id="${e.exemplarId}">Devolver</button>`}</td>
            </tr>`).join("");
}

async function carregarRelatorioCirculacao() {
    const mesRelatorio = document.getElementById("mes-relatorio");
    mesRelatorio.max = hojeMais(0).slice(0, 7);
    if (!mesRelatorio.value) {
        mesRelatorio.value = mesRelatorio.max;
    }

    const relatorio = await api("/api/relatorios/circulacao");
    document.getElementById("total-ativos").textContent = relatorio.ativos;
    document.getElementById("total-atrasados").textContent = relatorio.atrasados;
    document.getElementById("tabela-circulacao").innerHTML = relatorio.porMes.length === 0
        ? linhaVazia(2, "Nenhum empréstimo registrado.")
        : relatorio.porMes.map(({ mes, quantidade }) => `
            <tr>
                <td>${mes.slice(-2)}/${mes.slice(0, -3)}</td>
                <td class="num">${quantidade}</td>
            </tr>`).join("");
}

function trocarAba(nome) {
    const carregar = { acervo: carregarLivros, emprestimos: carregarEmprestimos, relatorios: carregarRelatorioCirculacao };
    document.querySelectorAll(".aba").forEach(aba => aba.classList.toggle("ativa", aba.dataset.aba === nome));
    document.querySelectorAll("main section").forEach(secao => secao.hidden = secao.id !== nome);
    return carregar[nome]().catch(e => avisar(e.message, "erro"));
}

function prepararDatas() {
    const form = document.getElementById("form-emprestimo");
    form.dataEmprestimo.value = hojeMais(0);
    form.dataPrevista.value = hojeMais(PRAZO_PADRAO_DIAS);
}

document.querySelectorAll(".aba").forEach(aba => aba.addEventListener("click", () => trocarAba(aba.dataset.aba)));
document.getElementById("lista-vencimento").addEventListener("click", async evento => {
    const botao = evento.target.closest("button[data-ver-emprestimo]");
    if (botao) {
        await trocarAba("emprestimos");
        document.getElementById(`emprestimo-${botao.dataset.verEmprestimo}`)?.focus();
    }
});
document.getElementById("filtro").addEventListener("change", carregarLivros);
document.getElementById("ordem").addEventListener("change", carregarLivros);

document.getElementById("form-livro").addEventListener("submit", async evento => {
    evento.preventDefault();
    const form = evento.target;
    try {
        const livro = await api("/api/livros", new FormData(form));
        form.reset();
        avisar(`"${livro.titulo}" cadastrado.`, "sucesso");
        carregarLivros();
    } catch (e) {
        avisar(e.message, "erro");
    }
});

document.getElementById("form-emprestimo").addEventListener("submit", async evento => {
    evento.preventDefault();
    try {
        const emprestimo = await api("/api/emprestimos", new FormData(evento.target));
        avisar(`Exemplar ${emprestimo.exemplar} emprestado para ${emprestimo.leitor}.`, "sucesso");
        prepararDatas();
        carregarEmprestimos();
        atualizarAvisosVencimento();
    } catch (e) {
        avisar(e.message, "erro");
    }
});

document.getElementById("sair").addEventListener("click", async () => {
    await api("/api/logout", {});
    location.href = "/login.html";
});

document.getElementById("tabela-emprestimos").addEventListener("click", async evento => {
    const botao = evento.target.closest("button[data-emprestimo-id]");
    if (!botao) {
        return;
    }

    const { emprestimoId, leitorId, exemplarId } = botao.dataset;
    botao.disabled = true;
    try {
        await api("/api/devolucoes", { emprestimoId, leitorId, exemplarId });
    } catch (e) {
        botao.disabled = false;
        avisar(e.message, "erro");
        return;
    }

    avisar("Devolução registrada.", "sucesso");
    atualizarAvisosVencimento();
    Promise.all([carregarEmprestimos(), carregarLivros()]).catch(() =>
        avisar("Devolução registrada. Atualize a página para ver os dados.", "sucesso"));
});

api("/api/sessao").then(sessao => {
    if (!sessao.logado) {
        location.href = "/login.html";
        return;
    }
    document.getElementById("nome-usuario").textContent = sessao.nome;
    prepararDatas();
    trocarAba("acervo");
    atualizarAvisosVencimento();
    const consultarSeVisivel = () => {
        if (!document.hidden) {
            atualizarAvisosVencimento();
        }
    };
    setInterval(consultarSeVisivel, INTERVALO_AVISOS_MS);
    document.addEventListener("visibilitychange", consultarSeVisivel);
});
