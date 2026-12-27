"""As orelhas do Galetário: os desenhos das páginas que ficam na beira do livro (caderneta, recados, cartela, alas,
estandarte, mapa e, do outro lado, o livro de plantas e o álbum).

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario/orelha_<nome>.png (16×16).
Uso: python -I -X utf8 ferramentas/gerar_orelhas.py
"""
from pathlib import Path
from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario"

CORES = {"b": "4F8FD6", "k": "3A2410", "m": "7A4A22", "n": "A86C34", "c": "F6E8C4", "s": "D9BE8A", "v": "C8372D", "V": "8E2018",
         "o": "FFC23D", "O": "C98A1E", "g": "4F8F3A", "G": "34662A", "l": "7BCB45", "p": "8A5A2C"}

ORELHAS = {
    # a caderneta: a lista de metas, duas com o certo, e o lápis
    "caderneta": ["kkkkkkkkkkkkk...",
                  "kmcccccccccsk...",
                  "kmcccGcccccsk...",
                  "kmGcGccpppcsk...",
                  "kmcGcccccccsk...",
                  "kmcccccccccskkvV",
                  "kmcccGcccccskssk",
                  "kmGcGccpppckoOk.",
                  "kmcGcccccckoOk..",
                  "kmccccccckoOk...",
                  "kmcccccckoOkk...",
                  "kmcppcckcsksk...",
                  "kmccccckcccsk...",
                  "kmcccccccccsk...",
                  "kmcccccccccsk...",
                  "kkkkkkkkkkkkk..."],
    # os recados: uma carta fechada com lacre
    "recados": ["................",
                "................",
                "kkkkkkkkkkkkkkkk",
                "kpccccccccccccpk",
                "kcpccccccccccpck",
                "kccpccccccccpcck",
                "kcccpccvvccpccck",
                "kccccpvvvvpcccck",
                "kcccccvoovccccck",
                "kcccccvvvVccccck",
                "kcccpccVVccpccck",
                "ksspsssssssspssk",
                "kspsssssssssspsk",
                "kpsssssssssssspk",
                "kkkkkkkkkkkkkkkk",
                "................"],
    # a cartela: três por três, com uma linha cheia
    "cartela": ["kkkkkkkkkkkkkkkk",
                "kcllckcccskcccsk",
                "klgggkcccskcccsk",
                "klggGkcccskcccsk",
                "kcGGcksssskssssk",
                "kkkkkkkkkkkkkkkk",
                "kcvvckcvvckcvvck",
                "kvvvvkvvvvkvvvvk",
                "kvvvVkvvvVkvvvVk",
                "kcVVckcVVckcVVck",
                "kkkkkkkkkkkkkkkk",
                "kcccskcoockcccsk",
                "kcccskooookcccsk",
                "kcccskoooOkcccsk",
                "ksssskcOOckssssk",
                "kkkkkkkkkkkkkkkk"],
    # o álbum: duas fotos, a da frente com alguém dentro
    "album": ["...kkkkkkkkkkkkk",
              "...kccccccccccck",
              "...kcnnnnnnnnnck",
              "kkkkkkkkkkkkknck",
              "kcccccccccccknck",
              "kcbbbbbbbbbcknck",
              "kcbbbbvvbbbcknck",
              "kcbbbvvvvbbcknck",
              "kcbbbnnkoobcknck",
              "kcbbnnnnvbbcknck",
              "kcggnnnnggGckcck",
              "kcgggnnggGGckkkk",
              "kccccccccccck...",
              "kccccccccccsk...",
              "kkkkkkkkkkkkk...",
              "................"],
    # as alas: um quadro na parede com um galo dentro
    "alas": [".......kk.......",
             "......k..k......",
             ".kkkkkkkkkkkkkk.",
             ".knnnnnnnnnnnnk.",
             ".knkkkkkkkkkknk.",
             ".knkssssssssknk.",
             ".knksssvvssskmk.",
             ".knkssvvvossknk.",
             ".knkgsskkoosknk.",
             ".knkggskkkssknk.",
             ".knkgkkkkksskmk.",
             ".knkskkkkkssknk.",
             ".knkllkoklllknk.",
             ".knkkkkkkkkkknk.",
             ".kmmnmmmmmnmmmk.",
             ".kkkkkkkkkkkkkk."],
    # o estandarte: pano verde na travessa, com o sol
    "estandarte": ["................",
                   ".kkkkkkkkkkkkkk.",
                   "knnnnnnnnnnnnnnk",
                   ".kkkkkkkkkkkkkk.",
                   "..kgggggggggGk..",
                   "..kggggoggggGk..",
                   "..kggoggogggGk..",
                   "..kgggoooggGGk..",
                   "..kgoooooooGGk..",
                   "..kgggoooggGGk..",
                   "..kggoggoggGGk..",
                   "..kggggogggGGk..",
                   "..kggggggGGGGk..",
                   "...kgggggGGGk...",
                   "....kkgGGkkk....",
                   "......kkk......."],
    # o mapa: papel dobrado em três, com o rio, o mato e o caminho até o X
    "mapa": ["................",
             ".kkkk......kkkk.",
             "kcccckkkkkkcccck",
             "kcllccssssccvcvk",
             "klllgcsssscccvck",
             "kclgccsssOccvcvk",
             "kcgccbbssscOccck",
             "kccccsbbssccccck",
             "kccOcssbsscOccck",
             "kcccOssbbssccgck",
             "kccccOssbbccllgk",
             "kccccsOsObcclllk",
             "kccckkkkkkbccgck",
             "kkkk......kkkkkk",
             "................",
             "................"],
    # o livro de plantas: um papel de obra desenrolado, com uma casa a lápis azul
    "plantas": ["................",
                ".kkkkkkkkkkkkkk.",
                "kskccccccccccksk",
                "kskcccccbccccksk",
                "kskccccbbbcccksk",
                "kskcccbbcbbccksk",
                "kskccbbcccbbcksk",
                "kskcbbcccccbbksk",
                "kskccbcccccbcksk",
                "kskccbcbbbcbcksk",
                "kskccbcbcbcbcksk",
                "kskccbcbcbcbcksk",
                "kskccbbbbbbbcksk",
                "kskccccccccccksk",
                ".kkkkkkkkkkkkkk.",
                "................"],
}

for nome, linhas in ORELHAS.items():
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), (nome, [len(l) for l in linhas])
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, linha in enumerate(linhas):
        for x, ch in enumerate(linha):
            if ch != ".":
                im.putpixel((x, y), tuple(bytes.fromhex(CORES[ch])) + (255,))
    im.save(SAIDA / f"orelha_{nome}.png")
print("orelhas:", ", ".join(ORELHAS))
