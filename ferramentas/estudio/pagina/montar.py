"""Monta os dados da página do estudo de animação: um arquivo por galeto (modelo e clipes bem encolhidos), as texturas e a lista geral.

Uso: python3 ferramentas/estudio/pagina/montar.py PASTA_DE_SAIDA [PASTA_DOS_CLIPES_ANTIGOS…]
A página (index.html, pagina.js) e o desenho (../estudio.js) vão juntos para a saída. As fotos e os filmes entram à parte.

Um canal vai assim: [tempos em ms, x, y, z, curva]; cada lista guarda a diferença para o número anterior. Giro em décimos de grau,
lugar em centésimos, tamanho em milésimos.
"""
import json
import re
import shutil
import sys
from multiprocessing import Pool
from pathlib import Path

AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parents[2]
sys.path.insert(0, str(RAIZ / "ferramentas/animacao"))
import bedrock  # noqa: E402

bedrock.ESTRITO = False
RES = RAIZ / "galetocraft/src/main/resources"
GECKO, DADOS = RES / "assets/galetocraft/geckolib", RES / "galetocraft_dados"
ler = lambda p: json.loads(Path(p).read_text())
CURVAS = ["linear", "easeinsine", "easeoutsine", "easeinoutsine", "easeinquad", "easeoutquad", "easeinoutquad", "easeincubic", "easeoutcubic", "easeinoutcubic", "easeinquart", "easeoutquart", "easeinoutquart"]
FATOR = {"rotation": 10, "position": 100, "scale": 1000}
SOBRA = {"dancar_par", "deitado", "dor_somado", "ataque_somado", "nota", "desafina", "ataque", "ataque_investida", "piscar", "bocejar", "trabalho_lenha", "trabalho_carga", "trabalho_pesca", "trabalho_cuidado", "trabalho_energia"}

# o clipe só dele: de que golpe é (ou o nome, quando serve a vários)
SO_DELE = {
    "esporoco": {"protecao": "Vira botão"}, "renacoco": {"cura": "Luz nas asas"}, "frankoco": {"costura_tectonica": "gc020o003"}, "cabacoco": {"veredito_da_porta_fechada": "gc021o005"},
    "sirenoco": {"canto": "O canto dela"}, "quetzalcoco": {"tempestade": "gc023o003"}, "wukoco": {"bastao": "gc024o003"}, "cocorvolt": {"trovoada": "julgamento_dos_raios"}, "garnaparte": {"poleiro": "gc025o004"},
    "karakanto": {"ferrao": "gc026o003", "marionete": "gc026o004"}, "alvorante": {"esgrima": "gc027o003", "voo": "gc027o005"}, "esporacus": {"espora": "gc028o003", "espeto": "gc028o005"},
    "kintsugema": {"guarda": "gc029o004", "mare": "gc029o005"}, "cisnevao": {"voo": "gc030o003", "aurora": "gc030o005"}, "corveu": {"pressagio": "gc031o003", "voo": "gc031o004", "revoada": "gc031o005"},
    "alectarion": {"adaptacao": "gc032o004", "oitava_volta": "gc032o005"}, "vesperon": {"estocada": "gc041o003", "ceifa": "bote_no_breu", "uivo": "gc041o004", "salto": "gc041o005"}, "abissario": {"pinca": "gc052o003", "abordagem": "gc052o004", "mare_abissal": "gc052o005"},
    "pirococo": {"fenix": "ave_fenix", "fornalha": "G009", "magma": "G010", "meio_dia": "G011", "estalo": "cococombustao", "penas": "penas_de_brasa", "cinzas": "Cai em cinzas", "renascer": "Renasce"},
    "tartugalo": {"giro_do_casco": "gc042o003"}, "polvoco": {"camuflagem": "gc043o003"}, "baiaco": {"inflar": "gc044o003"}, "martelion": {"golpe_martelo": "gc045o003"}, "morsgard": {"impacto_glacial": "gc046o003"},
    "medusiria": {"danca_voltaica": "gc047o003"}, "abissolume": {"mordida_abissal": "gc048o003"}, "glacibala": {"mare_glacial": "gc049o005"}, "orcarrasco": {"execucao": "gc050o003", "erupcao_de_vapor": "gc050o005"},
    "nidharok": {"devorador_de_trevas": "gc051o003", "queda_do_abismo": "gc051o004", "ruina_abissal": "gc051o005", "guilhotina": "luz_apagada", "foice": "bote_no_breu"},
    "cinerim": {"primeira_chama": "Primeira chama"}, "marulino": {"onda": "Onda de barriga"}, "oleana": {"polen": "Espirro de pólen"},
    "dunico": {"espiral_de_areia": "Espiral de areia"}, "ventisco": {"corte_de_vento": "Corte de vento"}, "trovim": {"arco_eletrico": "Arco elétrico"}, "cisneve": {"cisne_de_gelo": "Cisne de gelo"}, "corvino": {"eclipse": "Eclipse"},
}


def dif(v):
    r, a = [], 0
    for x in v: r.append(x - a); a = x
    return r


def canal(tipo, d, segura):
    """Um canal do clipe encolhido. O que é conta (math.*) ou curva solta vira quadros, 30 por segundo."""
    k = FATOR[tipo]
    if isinstance(d, (int, float, str)): d = [d, d, d]
    if isinstance(d, list): t, v, c = [0], [d], [0]
    else:
        t, v, c = [], [], []
        for q in sorted(d, key=float):
            x = d[q]; e = 0
            if isinstance(x, dict):
                e = CURVAS.index(x["easing"]) if "easing" in x else 0
                if "vector" in x: x = x["vector"]
                elif "pre" in x: t.append(float(q)); v.append(x["pre"]); c.append(0); x = x["post"]
                else: x = x["post"]
            t.append(float(q)); v.append(x if isinstance(x, list) else [x, x, x]); c.append(e)
    n = [[round(float(y) * k) for y in x] for x in v]
    if len(n) > 1 and all(x == n[0] for x in n): t, n, c = t[:1], n[:1], [0]
    r = [dif([round(x * 1000) for x in t])] + [dif([x[i] for x in n]) for i in range(3)]
    return r + [c] if any(c) else r


def solto(d): return "math" in json.dumps(d) or "q." in json.dumps(d) or "catmullrom" in json.dumps(d)


def clipe(c, indice):
    d = float(c.get("animation_length") or 0); L = c.get("loop"); o = {}; am = None
    for n, ch in c["bones"].items():
        if n not in indice: continue
        q = {}
        for i, tipo in enumerate(("rotation", "position", "scale")):
            if tipo not in ch: continue
            x = ch[tipo]
            if solto(x):
                am = am or bedrock.Animacao("", c); N = max(2, round(d * 30)); x = {str(k * d / N): [round(float(v), 4) for v in am.amostrar(k * d / N)[n][i]] for k in range(N + 1)}
            y = canal(tipo, x, L)
            if all(len(z) == 1 and z[0] == (1000 if tipo == "scale" and j else 0) for j, z in enumerate(y[:4])): continue        # parado no repouso: não precisa ir
            q["rps"[i]] = y
        if q: o[indice[n]] = q
    return {"d": d, "l": 1 if L is True else 2 if L == "hold_on_last_frame" else 0, "o": o}


def galeto(args):
    e, saida, antigas = args; id_ = e["id"]; geo = ler(GECKO / f"models/entity/{id_}.geo.json"); g = geo["minecraft:geometry"][0]
    ossos = [b["name"] for b in g["bones"]]; indice = {n: i for i, n in enumerate(ossos)}
    novos = {k.split(".")[-1]: v for k, v in ler(GECKO / f"animations/entity/{id_}.animation.json")["animations"].items()}
    velhos = {}
    for p in antigas:
        for f in (Path(p) / f"{id_}.animation.json", Path(p) / f"{id_}_vida.animation.json"):
            if f.exists(): velhos.update({k.split(".")[-1]: v for k, v in ler(f)["animations"].items()})
    def era(n):                                                                     # o que tocava na 0.16.0 no lugar deste
        if n in velhos: return n
        if n.startswith("golpe_"): return "ataque_investida" if n in PERTO and "ataque_investida" in velhos else "ataque"
        if n.startswith("apoio_"): return "ataque"
        return {"trote": "walk", "virar": None, "dor_forte": "dor", "esquiva": None}.get(n)
    fica = [n for n in novos if n not in SOBRA]; quem = {n: era(n) for n in fica}
    (saida / "galetos" / f"{id_}.json").write_text(json.dumps({"geo": geo, "clipes": {n: clipe(novos[n], indice) for n in fica}}, separators=(",", ":")))
    pede = sorted({v for v in quem.values() if v in velhos})
    (saida / "antes" / f"{id_}.json").write_text(json.dumps({"era": {k: v for k, v in quem.items() if v in velhos}, "clipes": {n: clipe(velhos[n], indice) for n in pede}}, separators=(",", ":")))
    for x in ("", "_glowmask"):
        f = RES / f"assets/galetocraft/textures/entity/{id_}{x}.png"
        if f.exists(): shutil.copy(f, saida / "galetos" / f.name)
    v = ler(DADOS / "animacoes.json")["especies"][id_]
    jeito, mania = QUEM[id_]; nome = lambda x: GOLPES[x]["nome"] if x in GOLPES else x
    return {"id": id_, "nome": e["nome"], "raro": e["raridade"], "el": e["elementos"][0], "jeito": jeito, "mania": mania, "manha": HORA[id_], "brilho": (saida / "galetos" / f"{id_}_glowmask.png").exists(),
            "anda": [v.get(x) for x in ("andar", "trotar", "correr")], "clipes": fica, "dele": {k: nome(x) for k, x in SO_DELE.get(id_, {}).items() if k in fica}}


def quem_e_quem():
    """O jeito e a mania de cada um saem da tabela do próprio estudo, para a página nunca dizer outra coisa."""
    t = (RAIZ / "estudos/animacao_voxel/ESTUDO.md").read_text(); t = t[t.index("## 5."):t.index("## 6.")]; limpa = lambda s: re.sub(r"[^a-z]", "", s.lower().translate(str.maketrans("áàâãéêíóôõúç", "aaaaeeiooouc")))
    return {limpa(a): (b, c) for a, b, c in re.findall(r"^\| (?!Galeto|---)(.+?) \| (.+?) \| (.+?) \|$", t, re.M)}


# a mania mora no clipe parado: começa numa fração dele e dura tantos segundos
HORA = {a: [float(c or .14), float(b)] for a, b, c in re.findall(r'^@mania\("(\w+)", ([\d.]+)(?:, ([\d.]+))?\)', (RAIZ / "ferramentas/animacao/mestre/manias.py").read_text(), re.M)}
_g = ler(DADOS / "golpes.json")["golpes"]; GOLPES = _g if isinstance(_g, dict) else {x["id"]: x for x in _g}
PERTO = set(ler(DADOS / "gestos.json")["perto"]); QUEM = quem_e_quem()

if __name__ == "__main__":
    saida = Path(sys.argv[1]); [(saida / x).mkdir(parents=True, exist_ok=True) for x in ("galetos", "antes")]
    esp = sorted(ler(DADOS / "especies.json")["especies"], key=lambda e: e["numero"])
    falta = [e["id"] for e in esp if e["id"] not in QUEM]
    if falta: sys.exit(f"sem linha no estudo: {falta} {sorted(QUEM)}")
    with Pool(4) as p: lista = p.map(galeto, [(e, saida, sys.argv[2:]) for e in esp], chunksize=1)
    (saida / "galetos.json").write_text(json.dumps(lista, ensure_ascii=False, separators=(",", ":")))
    for f in ("index.html", "pagina.js"):
        if (AQUI / f).exists(): shutil.copy(AQUI / f, saida / f)
    shutil.copy(AQUI.parent / "estudio.js", saida / "estudio.js")
    tam = lambda d: sum(f.stat().st_size for f in (saida / d).iterdir()) / 1e6
    print(f"{len(lista)} galetos; agora {tam('galetos'):.1f} MB, antes {tam('antes'):.1f} MB")
