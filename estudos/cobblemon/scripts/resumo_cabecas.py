# Estudo 9: resumo das medidas de cabeça, olho e bico (saída de medir_cabecas.py).
# Uso: python -I resumo_cabecas.py <cabecas.json>
import json, re, sys
from collections import Counter
import numpy as np

R = json.load(open(sys.argv[1], encoding="utf-8"))
AVES = {"0016_pidgey", "0017_pidgeotto", "0018_pidgeot", "0021_spearow", "0022_fearow", "0083_farfetchd", "0084_doduo", "0085_dodrio",
        "0163_hoothoot", "0164_noctowl", "0176_togetic", "0177_natu", "0178_xatu", "0198_murkrow", "0225_delibird", "0227_skarmory",
        "0255_torchic", "0256_combusken", "0257_blaziken", "0276_taillow", "0277_swellow", "0278_wingull", "0279_pelipper", "0333_swablu",
        "0334_altaria", "0396_starly", "0397_staravia", "0398_staraptor", "0430_honchkrow", "0441_chatot", "0519_pidove", "0520_tranquill",
        "0521_unfezant", "0527_woobat", "0561_sigilyph", "0580_ducklett", "0581_swanna", "0627_rufflet", "0628_braviary", "0629_vullaby",
        "0630_mandibuzz", "0661_fletchling", "0662_fletchinder", "0663_talonflame", "0701_hawlucha", "0722_rowlet", "0723_dartrix",
        "0724_decidueye", "0731_pikipek", "0732_trumbeak", "0733_toucannon", "0741_oricorio", "0821_rookidee", "0822_corvisquire",
        "0823_corviknight", "0845_cramorant", "0865_sirfetchd", "0144_articuno", "0145_zapdos", "0146_moltres", "0249_lugia", "0250_hooh",
        "0393_piplup", "0394_prinplup", "0395_empoleon", "0912_quaxly", "0913_quaxwell", "0914_quaquaval", "0931_squawkabilly",
        "0940_wattrel", "0941_kilowattrel", "0973_flamigo", "0962_bombirdier"}


def q(v, ps=(25, 50, 75)):
    v = [x for x in v if x is not None and x == x]
    return "n/a" if not v else " / ".join(f"{np.percentile(v, p):.2f}" for p in ps) + f"  (n={len(v)})"


def bloco(nome, G):
    print(f"\n================ {nome}: {len(G)} modelos ================")
    print("CABEÇA")
    print("  altura da cabeça ÷ altura do bicho (p25/med/p75):", q([r["cab_alt_rel"] for r in G]))
    print("  largura ÷ altura da cabeça:", q([r["cabeca"][0] / r["cabeca"][1] for r in G if r["cabeca"][1]]))
    print("  fundo ÷ largura da cabeça:", q([r["cabeca"][2] / r["cabeca"][0] for r in G if r["cabeca"][0]]))
    print("  tamanho da massa (u) larg/alt/fundo med:", [round(float(np.median([r["cabeca"][i] for r in G])), 1) for i in range(3)])
    mc = Counter(min(r["massa_cubos"], 6) for r in G)
    print("  cubos da MASSA (1..6+):", {k: f"{100*v/len(G):.0f}%" for k, v in sorted(mc.items())}, "| med", np.median([r["massa_cubos"] for r in G]))
    print("  massa com cubo girado: %.0f%% · com inflate: %.0f%%" % (100 * np.mean([r["massa_girados"] > 0 for r in G]), 100 * np.mean([r["massa_inflate"] > 0 for r in G])))
    print("  peças na cabeça inteira (med):", np.median([r["cab_pecas"] for r in G]), "| planos (med):", np.median([r["cab_planos"] for r in G]))
    for c in ("olho", "palpebra", "sobrancelha", "boca", "bico", "orelha", "topo"):
        print(f"  tem {c:11s}: {100*np.mean([r['cats'].get(c, 0) > 0 for r in G]):5.1f}%  | peças med (quando tem): {np.median([r['cats'][c] for r in G if r['cats'].get(c)]) if any(r['cats'].get(c) for r in G) else 0}")
    pv = Counter()
    for r in G:
        for p in r["palpebras"]:
            pv[re.sub(r"_(left|right|l|r)$|(left|right)", "", p.lower()).strip("_")] += 1
    print("  pálpebras/expressões mais comuns:", pv.most_common(10))
    print("  nº de ossos de pálpebra por modelo (med):", np.median([len(r["palpebras"]) for r in G]))
    O = [r["olho"] for r in G if "olho" in r]
    print("OLHOS (%d com olho em peça)" % len(O))
    print("  direção:", Counter(o["direcao"] for o in O))
    tams = Counter(tuple(int(round(x)) for x in o["tam"]) for o in O)
    print("  tamanhos mais comuns (larg, alt, fundo):", tams.most_common(8))
    print("  altura do olho ÷ altura da cabeça:", q([o["alt_rel"] for o in O]))
    print("  largura do olho ÷ largura da cabeça (de frente):", q([o["larg_rel"] for o in O]))
    print("  altura do centro do olho na cabeça (0 = base, 1 = topo):", q([o["y_rel"] for o in O]))
    print("  distância entre os olhos ÷ largura da cabeça:", q([o["separacao"] for o in O]))
    print("  quanto o olho salta da face (u):", q([o["salta"] for o in O]))
    P = [o["pint"] for o in O if "pint" in o]
    print("  PINTURA do olho: px", Counter(tuple(p["px"]) for p in P).most_common(6))
    print("    cores:", q([p["cores"] for p in P]), "| branco:", q([p["branco"] for p in P]), "| escuro:", q([p["escuro"] for p in P]))
    print("    com pixel de brilho (claro cercado de escuro): %.0f%%" % (100 * np.mean([p["brilho_px"] > 0 for p in P])))
    B = [r["bico"] for r in G if "bico" in r]
    print("BICO (%d com bico em peça)" % len(B))
    if B:
        print("  peças:", q([b["pecas"] for b in B]), "| cubos:", Counter(min(b["cubos"], 6) for b in B))
        print("  com cubo girado (gancho/ângulo): %.0f%% · com plano: %.0f%% · com mandíbula à parte: %.0f%%" % (
            100 * np.mean([b["girados"] > 0 for b in B]), 100 * np.mean([b["planos"] > 0 for b in B]), 100 * np.mean([b["mandibula"] for b in B])))
        print("  comprimento ÷ fundo da cabeça:", q([b["comp_rel"] for b in B]))
        print("  largura ÷ largura da cabeça:", q([b["larg_rel"] for b in B]))
        print("  altura ÷ altura da cabeça:", q([b["alt_rel"] for b in B]))
        print("  altura do centro do bico na cabeça (0 = base):", q([b["y_rel"] for b in B]))
        print("  largura na base / na ponta (u):", q([b["larg_base"] for b in B]), "|", q([b["larg_ponta"] for b in B]))
        L = [b["luz"] for b in B if "luz" in b]
        for f in ("up", "north", "east", "west", "south", "down"):
            v = [l[f] / np.mean(list(l.values())) for l in L if f in l]
            if v: print(f"  luz da face {f:5s} ÷ média do bico: {np.median(v):.2f}")
        print("  cores no bico (maior cubo):", q([b.get("cores") for b in B]))
        # linha da boca: a linha mais escura da face de lado está embaixo?
        lin = [b["linhas_lado"] for b in B if b.get("linhas_lado") and len(b["linhas_lado"]) >= 2]
        pos = [int(np.nanargmin(l)) / (len(l) - 1) for l in lin if not all(np.isnan(l))]
        print("  linha mais escura da face de lado do bico (0 = topo, 1 = base):", q(pos))


bloco("TODOS", R)
bloco("AVES", [r for r in R if r["id"] in AVES])
