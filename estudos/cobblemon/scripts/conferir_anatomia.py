"""Confere UM galeto contra a régua de anatomia do Estudo 10 (medianas das aves adultas do Cobblemon).

Mede cada parte do corpo com o medir_anatomia.py e compara com a faixa p25–p75 do grupo certo:
  --tipo asa    → aves adultas (30: Pidgeot, Braviary, Talonflame, Staraptor, Corviknight…)
  --tipo braco  → aves com braço (10: Blaziken, Decidueye, Quaquaval, Empoleon, Delibird…)

Uso: python -I conferir_anatomia.py <geo.json> <textura.png> <animation.json> --tipo asa|braco [--json saida.json]
     (o idle é a animação cujo nome termina em ".idle"; nomes de osso em português ou inglês)

Saída: uma linha por medida: parte · medida · galeto · Cobblemon mediana (p25–p75) · DENTRO / ACIMA / ABAIXO.
"Fora" não é erro por si: a ficha manda. Cada medida fora precisa de motivo escrito (ficha ou decisão do dono).
"""
import json
import os
import sys

import numpy as np

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
import medir_anatomia as MA  # noqa: E402
from molang_amostra import amostrar  # noqa: E402
from resumo_anatomia import achatar  # noqa: E402

MEDIDAS = [
    ("cabeça", "cabeca.alt", "altura ÷ altura do bicho"),
    ("cabeça", "cabeca.larg", "largura ÷ altura"),
    ("cabeça", "cabeca.larg_tronco", "largura ÷ largura do tronco"),
    ("cabeça", "cabeca.formas.solidos", "cubos de massa"),
    ("pescoço", "pescoco.a_mostra", "parte à mostra ÷ altura"),
    ("pescoço", "pescoco.larg_cabeca", "largura ÷ largura da cabeça"),
    ("tronco", "tronco.n_solidos", "caixas"),
    ("tronco", "tronco.larg", "largura ÷ altura"),
    ("tronco", "tronco.alt", "altura ÷ altura"),
    ("tronco", "tronco.fundo_larg", "fundo ÷ largura"),
    ("tronco", "tronco.base_jogo", "começa a (÷ altura)"),
    ("barriga", "barriga.luz_frente_lado", "luz da frente ÷ luz do lado"),
    ("barriga", "barriga.mancha_larg", "largura da mancha clara"),
    ("ombro", "braco.ombro_x", "pivô ÷ meia largura do tronco"),
    ("ombro", "braco.ombro_y", "pivô ÷ altura do tronco"),
    ("ombro", "braco.entra_tronco", "1º segmento entra no tronco (u)"),
    ("braço", "braco.braco.comp", "braço: comprimento"),
    ("braço", "braco.antebraco.comp", "antebraço: comprimento"),
    ("braço", "braco.braco.fina", "braço: grossura fina"),
    ("braço", "braco.abertura_r", "abertura na geometria (90 = T)"),
    ("braço", "braco.abertura_j", "abertura no idle"),
    ("asa", "asa.solidos", "sólidos (asa fechada)"),
    ("asa", "asa.planos", "planos"),
    ("asa", "asa.comp_j", "comprimento ÷ altura"),
    ("asa", "asa.raiz_y", "nasce a (÷ altura do tronco)"),
    ("asa", "asa.raiz_z", "nasce a (÷ fundo, 0 = frente)"),
    ("asa", "asa.ponta_baixo_j", "ponta a (÷ altura, do chão)"),
    ("asa", "asa.abertura_r", "abertura na geometria"),
    ("coxa", "perna.coxa.alt", "altura ÷ altura"),
    ("coxa", "perna.coxa.larg", "largura ÷ altura"),
    ("coxa", "perna.coxa.fora_tronco", "parte fora do tronco"),
    ("coxa", "perna.coxa.sobe_no_tronco", "entra no tronco (÷ altura)"),
    ("coxa", "perna.coxa.n_solidos", "cubos por coxa"),
    ("canela", "perna.canela.comp", "comprimento ÷ altura"),
    ("canela", "perna.canela.fina", "grossura fina ÷ altura"),
    ("pé", "perna.pe.comp", "comprimento com dedos"),
    ("pé", "perna.pe.alt", "altura"),
    ("pé", "perna.pe.n_solidos", "cubos do pé"),
    ("pé", "perna.pe.abertura_dedos", "abertura dos dedos (°)"),
    ("cauda", "cauda.comp", "comprimento ÷ altura"),
    ("cauda", "cauda.planos", "planos"),
    ("cauda", "cauda.elevacao", "elevação da ponta (°)"),
]


def idle_de(caminho):
    if not caminho or not os.path.exists(caminho):
        return {}
    an = json.load(open(caminho, encoding="utf-8-sig"))["animations"]
    for nome, a in an.items():
        if nome.endswith(".idle") or nome.endswith(".ground_idle"):
            out = {}
            for b, d in a.get("bones", {}).items():
                out[b] = {}
                for k in ("rotation", "position"):
                    if k in d:
                        s = amostrar(d[k], None, np.array([0.0]))
                        if s:
                            out[b][k] = [float(v[0]) for v in s[0]]
            return out
    return {}


if __name__ == "__main__":
    a = sys.argv[1:]
    if len(a) < 3 or "--tipo" not in a:
        sys.exit(__doc__)
    geo, png, anim = a[0], a[1], a[2]
    tipo = a[a.index("--tipo") + 1]
    grupo = {"asa": "aves_adultas", "braco": "aves_braco"}[tipo]
    res = MA.medir(geo, png, idle_de(anim))
    plano = achatar(res)
    stats = json.load(open(os.path.join(AQUI, "..", "dados_estudo10", "resumo.json"), encoding="utf-8"))["stats"]
    linhas, fora = [], 0
    for parte, chave, nome in MEDIDAS:
        st = stats.get(chave, {}).get(grupo)
        v = plano.get(chave)
        if st is None or v is None:
            continue
        sit = "DENTRO" if st["p25"] - 1e-9 <= v <= st["p75"] + 1e-9 else ("ACIMA" if v > st["p75"] else "ABAIXO")
        fora += sit != "DENTRO"
        linhas.append((parte, nome, v, st, sit))
    print(f"Régua: {grupo} do Cobblemon (Estudo 10). Altura do galeto no jogo: {res['H']} u.")
    print("parte".ljust(9) + "medida".ljust(36) + "galeto".rjust(9) + "   Cobblemon mediana (p25–p75)   situação")
    for parte, nome, v, st, sit in linhas:
        print(parte.ljust(9) + nome.ljust(36) + f"{v:9.2f}" + f"   {st['p50']:.2f} ({st['p25']:.2f}–{st['p75']:.2f})".ljust(30) + sit)
    print(f"\n{fora} de {len(linhas)} medidas fora da faixa. Fora não é erro por si: cada uma precisa de motivo (ficha ou dono).")
    if "--json" in a:
        json.dump({"grupo": grupo, "medidas": res, "linhas": [[p, n, v, s, x] for p, n, v, s, x in linhas]},
                  open(a[a.index("--json") + 1], "w", encoding="utf-8"), ensure_ascii=False, indent=1, default=float)
