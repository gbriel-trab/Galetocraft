"""Gera BALANCEAMENTO.md (raiz do repositório): cada golpe dos galetos do jogo, antes (banco) → depois (jogo), e o
motivo, a partir de ferramentas/balanceamento.py e dos dados exportados (o campo "banco" guarda o valor antigo).

Uso: python -I -X utf8 ferramentas/relatorio_balanceamento.py
"""
import json
import sys
from collections import defaultdict
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(RAIZ / "ferramentas"))
import balanceamento as bl  # noqa: E402

DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
NOMES = {1: "Pirococó", 2: "Cocórrego", 3: "Esporocó", 4: "Cocórak", 5: "Cocórion"}
ESTADO = {"Queimadura": "Chamusca", "Paralisia": "Choque", "Envenenamento": "Envenenamento", "Afogamento": "Afogamento",
          "Tontura": "Tontura"}
ORDEM = ["Neutro", "Fogo", "Água", "Planta", "Terra", "Ar", "Elétrico"]


def numeros(poder, energia, estado, chance):
    p = f"{poder}" if poder else "—"
    s = f"{p} / {energia}"
    if estado and chance:
        s += f" · {ESTADO.get(estado, estado)} {round(chance * 100)}%"
    return s


def main():
    apr = json.loads((DADOS / "aprendizado.json").read_text(encoding="utf-8"))["especies"]
    golpes, quem = {}, defaultdict(list)
    for esp in "12345":
        for g in apr[esp]:
            golpes.setdefault(g["id"], g)
            quem[g["id"]].append(NOMES[int(esp)] + (f" nv {g['nivel']}" if g["metodo"] == "nivel" else " (Mestre)"))

    grupos = defaultdict(list)
    for gid, g in golpes.items():
        el = g.get("elemento") or "Neutro"
        grupos[el if el in ORDEM else "Neutro"].append(gid)

    linhas = [
        "# Grande balanceamento dos golpes (29/11/2026)",
        "",
        "> **Histórico.** Em 22/12/2026 todos os golpes foram revistos de novo. Os valores em vigor estão no [COMBATE.md](COMBATE.md). Só as contas da XP do Bando e dos compadres, no fim deste arquivo, estão em vigor.",
        "",
        "Pedido do dono: rever todos os golpes para o meta do jogo, com total liberdade. Golpes repetidos ganham outra função; mecânicas sem nenhum golpe (Mira, Guarda, Choque, golpe em sequência, prioridade...) passam a ter golpes. Os golpes de assinatura mudam pouco e mantêm a ideia original.",
        "",
        "**Como ler:** poder / fôlego · estado. A coluna \"Antes\" é o banco vigente e a coluna \"Depois\" é o jogo. A regra completa de cada golpe aparece na descrição dele no jogo.",
        "",
        "**De onde vem:** `ferramentas/balanceamento.py`, aplicado por cima do banco pelos exportadores. O banco não foi alterado. Este arquivo é gerado por `ferramentas/relatorio_balanceamento.py`.",
        "",
        f"**Mantidos como estavam:** {', '.join(golpes[g]['nome'] for g in bl.MANTIDOS if g in golpes)}.",
        "",
    ]
    for el in ORDEM:
        ids = [g for g in grupos.get(el, []) if g in bl.GOLPES]
        if not ids:
            continue
        linhas += [f"## {el if el != 'Neutro' else 'Neutro e sem elemento'}", "",
                   "| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |", "|---|---|---|---|---|---|"]
        ids.sort(key=lambda i: (bl.GOLPES[i]["tipo"], golpes[i]["energia"] or 0))
        for gid in ids:
            g, b = golpes[gid], bl.GOLPES[gid]
            antes = dict(g)
            antes.update(g.get("banco") or {})
            linhas.append("| {} | {} | {} | {} | {} | {} |".format(
                g["nome"], ", ".join(quem[gid]),
                numeros(antes.get("poder"), antes.get("energia"), antes.get("estado"), antes.get("chance_estado")),
                numeros(g.get("poder"), g.get("energia"), g.get("estado"), g.get("chance_estado")),
                g["descricao"].replace("|", "/"), b["motivo"].replace("|", "/")))
        linhas.append("")
    destino = RAIZ / "BALANCEAMENTO.md"
    # as seções do fim (XP do Bando, do conta_xp.py, e compadres, escrita à mão) ficam como estão
    antigo = destino.read_text(encoding="utf-8") if destino.exists() else ""
    xp = antigo[antigo.index("<!-- xp-do-bando"):] if "<!-- xp-do-bando" in antigo else ""
    destino.write_text("\n".join(linhas) + ("\n" + xp if xp else ""), encoding="utf-8")
    print(f"BALANCEAMENTO.md: {sum(1 for g in golpes if g in bl.GOLPES)} golpes mudados, {len(bl.MANTIDOS)} mantidos")


if __name__ == "__main__":
    main()
