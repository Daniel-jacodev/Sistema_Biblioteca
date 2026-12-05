const PRAZO_PADRAO_DIAS = 14;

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
        ? linhaVazia(6, "Nenhum empréstimo registrado.")
        : emprestimos.map(e => `
            <tr>
                <td>${escapar(e.leitor)}</td>
                <td>${escapar(e.livro)}</td>
                <td>${e.exemplar}</td>
                <td>${formatarData(e.dataEmprestimo)}</td>
                <td>${formatarData(e.dataPrevista)}</td>
                <td>${situacoes[e.situacao]}</td>
            </tr>`).join("");
}

function trocarAba(nome) {
    document.querySelectorAll(".aba").forEach(aba => aba.classList.toggle("ativa", aba.dataset.aba === nome));
    document.querySelectorAll("main section").forEach(secao => secao.hidden = secao.id !== nome);
    (nome === "acervo" ? carregarLivros() : carregarEmprestimos()).catch(e => avisar(e.message, "erro"));
}

function prepararDatas() {
    const form = document.getElementById("form-emprestimo");
    form.dataEmprestimo.value = hojeMais(0);
    form.dataPrevista.value = hojeMais(PRAZO_PADRAO_DIAS);
}

document.querySelectorAll(".aba").forEach(aba => aba.addEventListener("click", () => trocarAba(aba.dataset.aba)));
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
    } catch (e) {
        avisar(e.message, "erro");
    }
});

document.getElementById("sair").addEventListener("click", async () => {
    await api("/api/logout", {});
    location.href = "/login.html";
});

api("/api/sessao").then(sessao => {
    if (!sessao.logado) {
        location.href = "/login.html";
        return;
    }
    document.getElementById("nome-usuario").textContent = sessao.nome;
    prepararDatas();
    trocarAba("acervo");
});
