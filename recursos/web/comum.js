async function api(caminho, metodo = "GET", corpo) {
  const opcoes = { method: metodo, headers: {} };
  if (corpo !== undefined) {
    opcoes.headers["Content-Type"] = "application/json";
    opcoes.body = JSON.stringify(corpo);
  }
  const resposta = await fetch(caminho, opcoes);
  if (resposta.status === 401 && caminho !== "/api/login") {
    location.href = "/";
    throw new Error("Sessão expirada.");
  }
  const dados = await resposta.json().catch(() => ({}));
  if (!resposta.ok) {
    throw new Error(dados.erro || "Erro " + resposta.status);
  }
  return dados;
}

function elemento(tag, atributos = {}, ...filhos) {
  const el = document.createElement(tag);
  for (const [nome, valor] of Object.entries(atributos)) {
    if (nome === "texto") el.textContent = valor;
    else if (nome === "classe") el.className = valor;
    else if (nome.startsWith("ao")) el.addEventListener(nome.slice(2).toLowerCase(), valor);
    else el.setAttribute(nome, valor);
  }
  for (const filho of filhos) {
    if (filho !== null && filho !== undefined) el.append(filho);
  }
  return el;
}

function escapar(texto) {
  return String(texto ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

function formatarResposta(texto) {
  const partes = escapar(texto).split("```");
  return partes.map((parte, i) => {
    if (i % 2 === 1) return "<pre>" + parte.replace(/^[a-z]*\n/, "").trimEnd() + "</pre>";
    if (i > 0) parte = parte.replace(/^\s*\n/, "");
    if (i < partes.length - 1) parte = parte.trimEnd();
    return parte
      .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>")
      .replace(/`([^`\n]+)`/g, "<code>$1</code>");
  }).join("");
}

async function sair() {
  await api("/api/logout", "POST").catch(() => null);
  location.href = "/";
}

function textoLimite(usuario) {
  if (usuario.limiteDiario === undefined || usuario.limiteDiario === null) {
    return usuario.perguntasHoje + " perguntas hoje";
  }
  return usuario.perguntasHoje + " de " + usuario.limiteDiario + " perguntas hoje";
}
