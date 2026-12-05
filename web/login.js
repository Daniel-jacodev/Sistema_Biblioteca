document.querySelectorAll("[data-mostrar]").forEach(link => {
    link.addEventListener("click", evento => {
        evento.preventDefault();
        document.querySelectorAll("form").forEach(form => form.hidden = form.id !== link.dataset.mostrar);
    });
});

function enviar(form, url) {
    form.addEventListener("submit", async evento => {
        evento.preventDefault();
        const erro = form.querySelector(".erro");
        const resposta = await fetch(url, { method: "POST", body: new URLSearchParams(new FormData(form)) });
        if (resposta.ok) {
            location.href = "/";
        } else {
            erro.textContent = (await resposta.json()).erro;
            erro.hidden = false;
        }
    });
}

enviar(document.getElementById("form-login"), "/api/login");
enviar(document.getElementById("form-cadastro"), "/api/cadastro");
