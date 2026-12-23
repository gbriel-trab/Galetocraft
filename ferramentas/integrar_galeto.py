"""Leva um galeto oficial para o mod de uma vez (05/12/2026, linha de produção dos 100+ galetos).

No Cocórvolt isto foi feito à mão, arquivo por arquivo. Aqui são 7 passos num comando:
  1. copia saida/ (geo, animação, textura, glowmask) para os assets do mod;
  2. libera a espécie em ModEntidades: descomenta a linha dela ou cria uma linha nova;
  3. põe a escala do desenho e a folga da câmera em GaletocraftClient;
  4. põe o habitat em galetocraft_dados/habitats.json;
  5. põe a espécie em GaloEntity.ESPECIES_COM_ATAQUE, se tiver golpe (--ataque);
  6. avisa se falta o ovo e o nome em ferramentas/registrar_especies.py;
  7. compila, com --compilar.

Só depois do "aprovado" do dono (regra: nenhum galeto fora do commit no jogo). Sem --aplicar, só mostra o que faria.

  python -I -X utf8 ferramentas/integrar_galeto.py taturico --blocos 1.2 --biomas minecraft:badlands,minecraft:savanna \
      --descricao "..." [--raridade comum] [--ataque] [--folga 0.8] [--largura 0.75 --vida 50 --vel 0.23 --dano 5] \
      [--aplicar] [--compilar]
"""
import argparse, json, re, shutil, subprocess
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
MOD = RAIZ / "galetocraft"
ASSETS = MOD / "src/main/resources/assets/galetocraft"
JAVA = MOD / "src/main/java/br/galetocraft"
ENT = JAVA / "registro/ModEntidades.java"
GALO = JAVA / "entidade/GaloEntity.java"
CLI = MOD / "src/client/java/br/galetocraft/client/GaletocraftClient.java"
HAB = MOD / "src/main/resources/galetocraft_dados/habitats.json"
REG = RAIZ / "ferramentas/registrar_especies.py"
# raridade → (peso, chance) no habitat; os míticos atuais usam peso 1 e chance 0,35
RARIDADE = {"comum": (10, 1.0), "raro": (5, 0.8), "epico": (3, 0.6), "mitico": (1, 0.35), "lendario": (1, 0.15)}

ap = argparse.ArgumentParser()
ap.add_argument("id")
ap.add_argument("--saida", help="pasta com os arquivos (padrão: modelos/<id>/oficial/saida)")
ap.add_argument("--blocos", type=float, required=True, help="altura no jogo")
ap.add_argument("--altura-u", type=float, help="altura do modelo em unidades (padrão: medida no geo)")
ap.add_argument("--largura", type=float); ap.add_argument("--vida", type=float); ap.add_argument("--vel", type=float)
ap.add_argument("--dano", type=float); ap.add_argument("--fogo", action="store_true")
ap.add_argument("--folga", type=float, help="folga da câmera nas telas (padrão 0,7; asa ou cauda larga 1,0–1,4)")
ap.add_argument("--biomas", help="lista separada por vírgula"); ap.add_argument("--descricao", default="")
ap.add_argument("--raridade", default="comum", choices=list(RARIDADE)); ap.add_argument("--horario", default="qualquer")
ap.add_argument("--ceu-aberto", action="store_true")
ap.add_argument("--caverna", action="store_true", help="visita quem está no fundo da caverna")
ap.add_argument("--agua", action="store_true", help="pode chegar com os pés na água rasa")
ap.add_argument("--ataque", action="store_true")
ap.add_argument("--aplicar", action="store_true"); ap.add_argument("--compilar", action="store_true")
a = ap.parse_args()
gid = a.id
saida = Path(a.saida) if a.saida else RAIZ / "modelos" / gid / "oficial" / "saida"
feito, falta = [], []

def gravar(arq, novo, velho, msg):
    if novo == velho:
        feito.append(msg + ": já estava")
        return
    if a.aplicar:
        arq.write_text(novo, encoding="utf-8", newline="")
    feito.append(msg + (": FEITO" if a.aplicar else ": faria"))

# 1. assets
destinos = {f"{gid}.geo.json": ASSETS / "geckolib/models/entity", f"{gid}.animation.json": ASSETS / "geckolib/animations/entity",
            f"{gid}.png": ASSETS / "textures/entity", f"{gid}_glowmask.png": ASSETS / "textures/entity"}
for nome, pasta in destinos.items():
    src = saida / nome
    if not src.exists():
        (falta if not nome.endswith("_glowmask.png") else feito).append(f"{nome}: não há em {saida}")
        continue
    dst = pasta / nome
    if dst.exists() and dst.read_bytes() == src.read_bytes():
        feito.append(f"{nome}: já igual no mod")
    else:
        if a.aplicar:
            shutil.copyfile(src, dst)
        feito.append(f"{nome}: " + ("copiado" if a.aplicar else "copiaria"))

# altura do modelo em unidades NA POSE PARADA, para a escala do desenho: a do galeto.json (o FOTOS_AUTO do ciclo.js
# a mede no idle) ou --altura-u. Não se mede no geo: a geometria é a aberta (asas em T) e daria errado (Cocórvolt:
# 60,5 u no geo, 52,9 u parado).
alt = a.altura_u
gj = saida.parent / "galeto.json"
if alt is None and gj.exists():
    alt = json.loads(gj.read_text(encoding="utf-8")).get("altura_u")
if not alt:
    falta.append("altura do modelo parado: passe --altura-u (o FOTOS_AUTO devolve altura_u) ou grave em galeto.json")

# 2. ModEntidades
t = ENT.read_text(encoding="utf-8")
CONST = gid.upper()
m_on = re.search(rf'^\s*public static final EntityType<GaloEntity> {CONST} = galo\("{gid}"', t, re.M)
m_off = re.search(rf'^(\s*)// (public static final EntityType<GaloEntity> {CONST} = galo\("{gid}",\s*)([\d.]+)f,\s*([\d.]+)f(.*)$', t, re.M)
if m_on:
    feito.append("ModEntidades: já liberado")
elif m_off:
    larg = a.largura if a.largura else float(m_off.group(3))
    linha = f"{m_off.group(1)}{m_off.group(2)}{larg:g}f, {a.blocos:g}f{m_off.group(5)}"
    gravar(ENT, t[:m_off.start()] + linha + t[m_off.end():], t, f"ModEntidades: descomentada ({larg:g} × {a.blocos:g})")
else:
    if None in (a.largura, a.vida, a.vel, a.dano):
        falta.append("ModEntidades: espécie sem linha; passe --largura --vida --vel --dano")
    else:
        ult = list(re.finditer(r'^\s*public static final EntityType<GaloEntity> \w+ = galo\(.*$', t, re.M))[-1]
        linha = (f'\n\tpublic static final EntityType<GaloEntity> {CONST} = galo("{gid}", {a.largura:g}f, {a.blocos:g}f, '
                 f'{str(a.fogo).lower()}, {a.vida:g}, {a.vel:g}, {a.dano:g});')
        gravar(ENT, t[:ult.end()] + linha + t[ult.end():], t, "ModEntidades: linha nova")

# 3. GaletocraftClient: folga e escala
t = CLI.read_text(encoding="utf-8")
n = t
if f'case "{gid}" -> ' not in n.split("final float escala")[0]:
    folga = a.folga if a.folga else 0.7
    n = n.replace("\t\t\t\tdefault -> 0.7;", f'\t\t\t\tcase "{gid}" -> {folga:g};\n\t\t\t\tdefault -> 0.7;', 1)
if alt and f'case "{gid}" -> ' not in n.split("final float escala")[1]:
    px = round(a.blocos * 16, 1)
    n = n.replace("\t\t\t\tdefault -> 1f;", f"\t\t\t\t// {gid}: {alt:g} u no modelo = {a.blocos:g} blocos ({px:g} px)\n"
                  f'\t\t\t\tcase "{gid}" -> {px:g}f / {alt:g}f;\n\t\t\t\tdefault -> 1f;', 1)
gravar(CLI, n, t, "GaletocraftClient: folga e escala")

# 4. habitat (o arquivo é gravado com indent 1, como está)
txt = HAB.read_text(encoding="utf-8")
d = json.loads(txt)
if gid in d["especies"]:
    feito.append("habitat: já tem")
elif not a.biomas:
    falta.append("habitat: passe --biomas (1 ou 2 biomas, pedido do dono)")
else:
    peso, chance = RARIDADE[a.raridade]
    d["especies"][gid] = {"descricao": a.descricao, "biomas": a.biomas.split(","), "peso": peso,
                          "chance": chance, "horario": a.horario, "ceu_aberto": a.ceu_aberto, "perto_de_agua": 0,
                          "distancia_minima_mesma_especie": 128 if a.raridade in ("mitico", "lendario") else 48,
                          **({"caverna": True} if a.caverna else {}), **({"agua": True} if a.agua else {})}
    novo = json.dumps(d, ensure_ascii=False, indent=1) + ("\n" if txt.endswith("\n") else "")
    gravar(HAB, novo, txt, f"habitat: {a.biomas} ({a.raridade}: peso {peso}, chance {chance})")

# 5. golpe
if a.ataque:
    t = GALO.read_text(encoding="utf-8")
    m = re.search(r"ESPECIES_COM_ATAQUE = java\.util\.Set\.of\(([^)]*)\)", t)
    if f'"{gid}"' in m.group(1):
        feito.append("ESPECIES_COM_ATAQUE: já tem")
    else:
        gravar(GALO, t[:m.end(1)] + f', "{gid}"' + t[m.end(1):], t, "ESPECIES_COM_ATAQUE")

# 6. ovo e nome
if f'("{gid}",' not in REG.read_text(encoding="utf-8"):
    falta.append(f"ovo e nome: pôr ('{gid}', 'Nome', cor do fundo, cor das pintas) no FIM da lista de registrar_especies.py e rodá-lo")

print(("APLICADO" if a.aplicar else "SÓ MOSTRANDO (use --aplicar)") + f" — {gid}, {a.blocos:g} blocos, modelo {alt} u")
for x in feito:
    print("  ok   " + x)
for x in falta:
    print("  FALTA " + x)

# 7. compilar
if a.compilar and a.aplicar and not falta:
    # 05/12: caminho inteiro do gradlew.bat (o cmd não o achava só pelo nome) e a saída do console em cp850 (em utf-8
    # o Python quebrava ao ler e dava "FALHOU" com a compilação ok)
    r = subprocess.run(["cmd", "/c", str(MOD / "gradlew.bat"), "compileJava", "compileClientJava", "compileGametestJava", "-q"],
                       cwd=MOD, capture_output=True, text=True, encoding="cp850", errors="replace")
    print("compilação:", "ok" if r.returncode == 0 else "FALHOU\n" + (r.stderr or r.stdout)[-1500:])
