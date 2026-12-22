"""Confere a régua da skill galeto-3d (.claude/skills/galeto-3d/scripts/medir_estilo.py) no PRÓPRIO Cobblemon.

Uma régua de estilo só vale se os modelos do estilo passam nela. Este script roda a régua nos 24 modelos da amostra do
Estudo 14 e nos nossos 5 oficiais, mostra o placar (PASSA / ATENÇÃO / REPROVA) e grava só números em
estudos/cobblemon/estudo_14_divergencia/dados/regua.json.

Rodar de novo sempre que um portão da régua mudar: se um modelo do Cobblemon reprovar, o portão está errado (ou tem
de estar explicado no estudo).

Uso (de dentro desta pasta, com COBBLEMON_EXTRAIDO apontado; ver comum.py):
  python validar_regua.py [saida.json]
"""
import glob
import importlib.util
import json
import os
import sys

from comum import COB, NOSSOS, REPO, carregar, cob, nosso

DADOS = os.path.join(REPO, "estudos", "cobblemon", "estudo_14_divergencia", "dados")
spec = importlib.util.spec_from_file_location(
    "medir_estilo", os.path.join(REPO, ".claude", "skills", "galeto-3d", "scripts", "medir_estilo.py"))
ME = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ME)

CABECA, TRONCO = r"^(cabeca|head)$", r"^(corpo|body|tronco|torso)$"
amostra = [x["id"] for x in json.load(open(os.path.join(DADOS, "pintura_uv.json"), encoding="utf-8"))]
nomes = [n for n in amostra if n not in NOSSOS] + NOSSOS

res, placar, rep, ate = {}, [], {}, {}
for n in nomes:
    try:
        m = nosso(n) if n in NOSSOS else cob(n)
    except SystemExit:
        print("sem modelo:", n)
        continue
    geo, tex, an = carregar(m, pose=True)
    r = ME.medir(geo, tex, an, CABECA, TRONCO, ME.FORA_PADRAO)
    if m["nosso"]:
        esc = ME.ESCALA_OFICIAL[n]
    else:
        sp = glob.glob(os.path.join(COB, "S", "**", n + ".json"), recursive=True)
        esc = json.load(open(sp[0], encoding="utf-8")).get("baseScale", 1.0) if sp else 1.0
    r.update(escala=round(esc, 4), blocos=round(r["altura_u"] * esc / 16, 2), texel_por_pixel=round(1 / esc, 2))
    T = ME.tabela(r, False, False)
    cont = {v: sum(1 for x in T if x[4] == v) for v in ("PASSA", "ATENÇÃO", "REPROVA")}
    placar.append((n, m["nosso"], cont))
    if not m["nosso"]:
        for x in T:
            if x[4] == "REPROVA":
                rep.setdefault(x[0], []).append(n)
            elif x[4] == "ATENÇÃO":
                ate.setdefault(x[0], []).append(n)
    res[n] = dict(nosso=m["nosso"], medidas={k: v for k, v in r.items() if isinstance(v, (int, float))},
                  portoes={x[0]: x[4] for x in T}, placar=cont)

for n, nos, c in sorted(placar, key=lambda x: (x[1], x[2]["REPROVA"], x[2]["ATENÇÃO"])):
    print("%-12s %s PASSA %2d · ATENÇÃO %2d · REPROVA %2d" % (n, "NOSSO" if nos else "     ", c["PASSA"], c["ATENÇÃO"], c["REPROVA"]))
print("\nCobblemon REPROVADOS por medida (tem de ser quase nada):")
for k, v in rep.items():
    print("  %-48s %s" % (k, ", ".join(v)))
print("Cobblemon em ATENÇÃO por medida:")
for k, v in sorted(ate.items(), key=lambda x: -len(x[1])):
    print("  %-48s %2d: %s" % (k, len(v), ", ".join(v)))

saida = sys.argv[1] if len(sys.argv) > 1 else os.path.join(DADOS, "regua.json")
json.dump(res, open(saida, "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=1)
print("\ngravado:", saida)
