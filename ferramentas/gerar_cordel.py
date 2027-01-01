"""O livro da Noite dos Mestres (cartão 23): o cordel, um folheto de feira com a capa em xilogravura.

A capa é um galo cantando para a lua, talhado em preto com os riscos da goiva, entre duas barras vermelhas, e o barbante que
segura as folhas. O galo é um mapa de letras: cada letra é um pixel.

Saída: assets/galetocraft/{textures/item/cordel.png, models/item/cordel.json, items/cordel.json}
Uso: python3 ferramentas/gerar_cordel.py [--ver SAIDA.png]
"""
import sys

from itens import Item, prancha

TINTA, PAPEL = "#2A1A14", "#F4E2B4"
# p = tinta, c = risco da goiva (papel), r = a crista
GALO = [
    "...........r.r...",
    "...........rrrr..",
    "..........rrppp..",
    "..........ppcpppp",
    "..........pppp...",
    "p........ppppr...",
    "ppp......pppcr...",
    "pcpp....pppcp....",
    ".pppp..ppcppp....",
    "p.ppppppppcpp....",
    "pp.ppppcpcppp....",
    ".pppppcpcpcpp....",
    "..ppppppcppp.....",
    "....ppppppp......",
    "......pppp.......",
    ".......p.p.......",
    "......pp.pp......",
]


def cordel():
    i = Item("cordel")
    # as folhas de dentro, um pouco para fora da capa
    i.placa(((8, 4), (28, 4), (28, 30), (8, 30)), "#DCC48E", chanfro=0.8)
    for y in range(6, 29, 2):
        i.ponto(27, y, "#A88A54")
    i.placa(((4, 2.5), (25, 2.5), (25, 28.5), (4, 28.5)), PAPEL, "pano", chanfro=1.0)
    for y0, y1 in ((4, 7), (24, 27)):  # as barras da capa
        for y in range(y0, y1 + 1):
            for x in range(5, 25):
                meio = y in (y0 + 1, y0 + 2)
                dente = (x + (y - y0)) % 4 < 2
                i.ponto(x, y, ("#F6D27A" if dente else "#C23A28") if meio else "#A82C20" if y == y1 else "#D8482E")
    i.bola(13.5, 11.5, 2.5, 2.5, "#F2AE34", borda="#C8761E")
    i.desenho(7, 8, GALO, {"p": TINTA, "c": PAPEL, "r": "#C22E24"})
    # o barbante com o laço
    for y in range(2, 29):
        i.ponto(7, y, "#E8CE92" if y % 3 else "#A87C3E")
    i.cano(((7.5, 3.4), (3.4, 0.9), (2.6, 4.2), (7, 4)), 0.62, "#D8B468", borda="#6A4A1E"), i.cano(((7.5, 3.4), (11.6, 0.9), (12.4, 4.2), (8, 4)), 0.62, "#D8B468", borda="#6A4A1E")
    i.cano(((7.4, 4), (5.6, 9)), 0.6, "#D8B468", borda=False), i.cano(((7.8, 4), (9.6, 8.4)), 0.6, "#D8B468", borda=False)
    return i


if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        prancha([cordel()], sys.argv[2], 1, 12)
    else:
        cordel().salvar()
        print("cordel")
