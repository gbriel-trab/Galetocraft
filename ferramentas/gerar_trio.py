"""O Trio do Papo Furado: três trapalhões que fogem com o saco de grão do celeiro (evento 'milho').

    python3 gerar_trio.py                   grava os três corpos, os rostos e o saco (os planos são de gerar_planos.py)
    python3 gerar_trio.py --ver PASTA       só desenha a folha dos três

Cada um é de um canto do mundo, e a graça está no plano, não na pessoa. Shirin, a alta, vive de cara amarrada, e o nome dela quer dizer
"doce"; Otto, o redondo, não tem um dia de sorte, e o dele quer dizer "fortuna"; Ndidi, a pequenina, manda nos outros dois e não para
quieta, e o dela quer dizer "paciência". Os três usam o mesmo cachecol listrado e um raminho na cabeça, que é o disfarce de moita.
"""
import sys
from pathlib import Path

import gente_roupas as R
import roupeiro
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import botas, brincos, calca, camisa, cortar, na_mao, nas_costas, saiote, sapatos, vestir

AMARELO, ROXO = "#F0C23C", "#6B3F92"
FOLHA, GALHO = "#4E8A3C", "#6E4B2C"
RECURSOS = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft"


# ---------------------------------------------------------------- o uniforme

def _riscas(q, passo=2):
    """Uma lista de cada cor, em toda a volta."""
    for f in FACES:
        w, h = q.medida(f)
        for x in range(w):
            for y in range(h):
                if q.cor(f, x, y)[3]:
                    n = y if f in LADOS and h > w else x
                    q.ponto(f, x, y, tom(AMARELO if n // passo % 2 == 0 else ROXO, q.r.choice((-.06, 0, .05))))
    return q


def cachecol(k, pontas=(9, 6), lado=1):
    """O cachecol dos três: a volta gorda no pescoço e as duas pontas compridas caídas do mesmo lado."""
    w, _, d = k.tronco
    q = _riscas(k.volta("cachecol", k.tronco[1] - 2, 3, 1.0).pintar(AMARELO, "pano"))
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "cima", 1, 1, w - 2, d - 2)
    for i, alto in enumerate(pontas):
        o = k.osso("cachecol%d" % i, "body", ((w / 2 - 2) * lado, k.topo - 1.5, -d / 2 - 1), (0, 0, (8 - 14 * i) * lado))
        x = (w / 2 - 2) * lado - 1.5
        q = _riscas(k.caixa(o, (x, k.topo - 1.5 - alto, -d / 2 - 1.9 - 0.3 * i), (3, alto, 1), "cachecol_ponta%d" % i).pintar(AMARELO, "pano"))
        q.franja("frente", sorte=i + 3, maximo=1), q.franja("tras", sorte=i + 3, maximo=1)
        k.balanca(o, "x", 3, 0.06, i, passo=10, vento=8)


def raminho(k, x=0, y=32, z=0, giro=0, folhas=5):
    """O disfarce: um galhinho espetado na cabeça, com meia dúzia de folhas. Ninguém confundiria com uma moita."""
    o = k.osso("raminho%d" % x, "hat", (x, y, z), (-6, 0, giro))
    q = k.caixa(o, (x - 0.5, y - 1, z - 0.5), (1, 7, 1), "galho%d" % x, -0.15).pintar(GALHO, "madeira")
    lugares = ((-3, 2, 0, 24), (1, 3, 20, -22), (-3, 4, -20, 30), (1, 5, 0, -34), (-1, 6, 90, 0))
    for i, (fx, fy, volta, cai) in enumerate(lugares[:folhas]):
        q = k.caixa(o, (x + fx, y + fy, z), (3, 2, 0), "folha%d_%d" % (x, i), 0, (0, volta, cai), (x, y + fy, z))
        q.desenho("frente", 0, 0, ["aba", "bab"] if i % 2 else ["bab", "aba"], {"a": tom(FOLHA, 0.18), "b": tom(FOLHA, -0.1)})
    k.balanca(o, "z", 3, 0.08, passo=9, vento=8)


# ---------------------------------------------------------------- Shirin, a alta

def casacao(k, cor="#1F7A78", forro="#E9B44C", barra="#C24A34"):
    """Um casacão que chega na canela, com fileira de guizos: quem quer passar despercebida não se veste assim."""
    calca(k, "#3A2E4A", 1)
    camisa(k, "#EADBC0", "longa", None, None, "linho")
    w, h, d = k.tronco
    saia = -(k.quadril - 5)
    q = k.volta("casaco", 0, h, 0.55).pintar(cor, "pano")
    m = w // 2
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "frente", m - 1, 0, m, h - 1), cortar(q, "cima", m - 2, 0, m + 1, d - 1)
    for x in (m - 2, m + 1):
        q.coluna("frente", x, barra)
    b = saiote(k, cor, 5, barra, 2, None, "pano", barra, None)
    for n, c in k.caixas.items():
        if n.startswith("saia"):
            for x in range(1, c.medida("frente")[0], 3):
                c.ponto("frente", x, -2, forro), c.ponto("tras", x, -2, forro)
    for c in k.mangas("manga_casaco", 0, k.braco[1] - 2, 0.45):
        c.pintar(cor, "pano").linha(-1, barra).linha(-2, forro, passo=2)
        cortar(c, "baixo", 0, 0, k.braco[0] - 1, k.braco[2] - 1)
    for i in range(4):  # os guizos
        for s in (-1, 1):
            k.caixa("body", (s * 2.1 - 0.5, k.topo - 5 - 2.6 * i, -d / 2 - 1.5), (1, 1, 1), "guizo%d%d" % (i, s), 0.12).pintar(forro, "metal")


def pala(k, cor="#1F7A78", forro="#E9B44C"):
    """O chapéu alto e estreito, que a faz ainda mais alta: é nele que o raminho está preso."""
    q = k.caixa("hat", (-4, 29.6, -4), (8, 5, 8), "alto", 0.35).pintar(cor, "pano").linha(-1, forro).linha(-2, "#C24A34", passo=2)
    cortar(q, "baixo", 0, 0, 7, 7)
    raminho(k, 3, 34, -2, -14)


# ---------------------------------------------------------------- Otto, o redondo

def macacao(k, cor="#5B7FA6", camisa_="#E8D9B4"):
    """Camisa xadrez, calça de suspensório e remendo em cima de remendo."""
    calca(k, cor, 2, material="linho")
    camisa(k, camisa_, "dobrada", None, None, "linho")
    for n in ("corpo", "bd", "be"):
        R.xadrez(k.c[n], "#C8553A", LADOS, 4)
    w, h, d = k.tronco
    q = k.volta("cos", -1, 5, 0.4).pintar(cor, "linho").linha(0, tom(cor, -0.3))
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "cima", 0, 0, w - 1, d - 1)
    for s in (-1, 1):
        x = s * (w / 2 - 3) - 1
        t = k.caixa("body", (x, k.quadril + 3, -d / 2), (2, h - 3, d), "suspensorio%d" % s, 0.42).pintar(tom(cor, -0.25), "couro")
        t.ponto("frente", 0, -2, "#E9C24C"), t.ponto("frente", 1, -2, "#E9C24C")
        cortar(t, "baixo", 0, 0, 1, d - 1)
    for lado, x, y, cor_ in (("frente", 1, 2, "#B5523A"), ("frente", w - 4, 1, "#7A9A4A"), ("tras", 3, 1, "#E0B040")):
        for i in range(3):
            for j in range(2):
                q.ponto(lado, x + i, y + j, tom(cor_, 0.12 if (i + j) % 2 else -0.06))


def amuletos(k):
    """Tudo o que dá sorte, pendurado no pescoço: um trevo, uma ferradura, um dado. Nenhum funcionou até hoje."""
    d, y = k.tronco[2] / 2, k.quadril + 5
    q = k.caixa("body", (-3, y - 1, -d - 1.1), (3, 3, 0), "trevo", 0)
    q.desenho("frente", 0, 0, ["a.a", ".b.", "a.a"], {"a": "#5FB04A", "b": "#3E7E34"})
    q = k.caixa("body", (1, y - 1, -d - 1.1), (3, 3, 0), "ferradura", 0)
    q.desenho("frente", 0, 0, ["a.a", "a.a", "bab"], {"a": "#B9C2CC", "b": "#8A939E"})


def curativo(k):
    """Um esparadrapo atravessado na bochecha e outro na testa."""
    q = k.c["cabeca"]
    for x, y, cor in ((1, 5, "#F2E4CC"), (2, 5, "#E2C9A4"), (3, 5, "#F2E4CC")):
        q.ponto("frente", x - 1, y, cor)


def saco_furado(k, grao="#F2C642"):
    """O saco às costas, maior que ele, com o furo por onde a trilha inteira cai."""
    o, d = nas_costas(k, "saco"), k.tronco[2] / 2
    y = k.quadril
    pano = "#C9A66B"
    q = k.caixa(o, (-6, y - 1, d + 0.6), (12, 12, 7), "saco").pintar(pano, "linho")
    for f in LADOS:
        w, h = q.medida(f)
        q.linha(0, tom(pano, -0.18), f), q.linha(-1, tom(pano, -0.22), f)
    q.desenho("tras", 4, 3, [".gg.", "gyyg", "gyyg", ".gg."], {"g": tom(pano, -0.35), "y": grao})
    k.caixa(o, (-3, y + 11, d + 2.4), (6, 2, 3), "boca_do_saco", 0.1).pintar(tom(pano, 0.08), "linho").linha(-1, "#8A5A2C")
    q = k.caixa(o, (1.6, y - 0.6, d + 6.2), (3, 3, 2), "furo", -0.2).pintar("#4A3520", "liso")
    q.desenho("tras", 0, 0, ["yoy", "oyo", "yoy"], {"y": grao, "o": tom(grao, -0.18)})
    o2 = k.osso("fio_de_grao", o, (3, y - 0.4, d + 7.4))
    q = k.caixa(o2, (2.5, y - 5, d + 7.4), (1, 5, 0), "fio")
    for i in range(5):
        if i != 2:
            q.ponto("frente", 0, i, tom(grao, (-1) ** i * 0.1))


# ---------------------------------------------------------------- Ndidi, a pequenina

def casaco_grande(k, cor="#D9803A", barra="#6B3F92"):
    """O casaco é de alguém maior: a manga engole a mão e a barra arrasta."""
    calca(k, "#2F5D50", 2)
    camisa(k, "#F3E7D2", "longa", None, None, "linho")
    w, h, d = k.tronco
    q = k.volta("casaco", -4, h + 4, 0.7).pintar(cor, "pano").linha(-1, barra)
    m = w // 2
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "frente", m - 1, 0, m, 4)
    q.coluna("frente", m - 1, tom(cor, -0.35), 5)
    for y in (6, 9):
        q.ponto("frente", m, y, "#F2D27A")
    for x in (1, w - 3):  # os bolsos, cheios de planos dobrados
        for i in range(2):
            q.ponto("frente", x + i, -5, tom(cor, -0.35))
        q.ponto("frente", x, -6, "#F6EFD8"), q.ponto("frente", x + 1, -6, "#E7DDBE")
    for c in k.mangas("manga_grande", 0, k.braco[1] + 1, 0.55):
        c.pintar(cor, "pano").linha(-1, barra).linha(-2, tom(cor, -0.18))


def coque_alto(k, cor="#241A18"):
    """O cabelo todo preso no alto, que a deixa quase do tamanho dos outros, com a fita do bando."""
    R.raiz(k.c, cor, 1, 4)
    import random
    r = random.Random(5)
    for i, (o, t) in enumerate((((-4, 30, -4), (8, 3, 8)), ((-3, 33, -3), (6, 2, 6)), ((-4, 35, -4), (8, 5, 8)), ((-3, 40, -3), (6, 1, 6)))):
        q = k.caixa("hat", o, t, "coque%d" % i, 0.25 if i == 0 else 0).pintar(cor, "cabelo")
        if i == 0:
            cortar(q, "baixo", 0, 0, 7, 7)
        for lado in FACES:
            w, h = q.medida(lado)
            for _ in range(w * h // 5):
                q.ponto(lado, r.randrange(w), r.randrange(h), tom(cor, r.choice((0.2, 0.12, -0.3))))
    _riscas(k.caixa("hat", (-3, 33.2, -3), (6, 2, 6), "fita", 0.5).pintar(AMARELO, "pano"), 1)
    raminho(k, -3, 38, -2, 18, 4)


def mapa_na_mao(k):
    """O mapa do plano infalível, de ponta-cabeça: a seta aponta para ela mesma."""
    osso, x, z, y = na_mao(k, 1)
    q = k.caixa(osso, (x - 4, y - 4, z - 2.6), (8, 7, 0), "mapa", 0, (-38, 0, 0), (x, y, z - 2))
    q.desenho("frente", 0, 0, ["ppppqppp", "pr.rpppp", "pprppggp", "pr.rpgpp", "pppptppp", "ppptttpp", "qpppppqp"],
        {"p": "#EBD9A8", "q": "#D2B97E", "r": "#B5382A", "g": "#5C8C46", "t": "#6E5232", ".": "#EBD9A8"})


FICHAS = [
    dict(idade="adulta", medidas=dict(tronco=(8, 14, 4), braco=(3, 14, 4), perna=(4, 14, 4)), pele="oliva", olho="mel", bravo=1, cabelo=("comprido", "preto", 17),
         roupa=[(sapatos, "#C24A34"), (casacao,), (brincos, "#E9B44C"), (cachecol, (11, 7), 1)], cabeca=(pala,)),
    dict(idade="adulto", medidas=dict(tronco=(12, 11, 8), braco=(4, 10, 4), perna=(5, 8, 5)), pele="rosada", olho="azul", cabelo=("curto", "ruivo"),
         barba=("bigode", "ruivo", 2), roupa=[(botas, "#6A4428", 4), (macacao,), (amuletos,), (curativo,), (cachecol, (7, 5), -1), (raminho, 2, 32, 0, -12)], leva=[(saco_furado,)]),
    dict(idade="adulta", medidas=dict(tronco=(8, 9, 4), braco=(3, 8, 4), perna=(4, 8, 4)), pele="negra", olho="castanho", cabelo=("raspado", "preto"), oculos="#F0C23C",
         roupa=[(botas, "#5A3A8A", 3), (casaco_grande,), (brincos, "#F0C23C"), (cachecol, (6, 4), 1)], cabeca=(coque_alto,), leva=[(mapa_na_mao,)]),
]


def trio():
    return [vestir("trio_%d" % i, f) for i, f in enumerate(FICHAS)]


def saco():
    """O saco do celeiro, para a tela do pedido: a espiga pintada e o furo no canto, por onde o jogo desenha cair o grão daquela vila."""
    pano, corda = "#CDA868", "#8A5A2C"
    i = Item("saco")
    i.bola(12.4, 19.6, 11, 10.2, pano, "pano")
    i.placa([(6.4, 2.2), (9.4, 4), (12.4, 1.8), (15.6, 4), (18.6, 2.2), (17, 9), (8, 9)], pano, "pano")
    i.cano([(7.4, 9.2), (17.6, 9.2)], 1.1, corda, "palha")
    i.cano([(16.6, 9.6), (19.6, 13)], 0.8, corda, "palha")
    for y in range(14, 25):
        i.ponto(12, y, corda)
    for y in (16, 19, 22):
        for k in (1, 2, 3):
            i.ponto(12 - k, y - k + 1, corda), i.ponto(12 + k, y - k + 1, corda)
    for x, y in ((19, 25), (20, 25), (21, 25), (18, 26), (19, 26), (20, 26), (21, 26), (19, 27), (20, 27)):
        i.ponto(x, y, "#3E2917")
    return i


if __name__ == "__main__":
    quem = trio()
    for k in quem:
        assert not k.idade == "crianca"
    if "--ver" in sys.argv:
        pasta = Path(sys.argv[sys.argv.index("--ver") + 1])
        pasta.mkdir(parents=True, exist_ok=True)
        roupeiro.folha(quem, pasta / "trio.png", 7)
        sys.exit()
    (RECURSOS / "textures/gui/trio").mkdir(parents=True, exist_ok=True)
    saco().imagem().save(RECURSOS / "textures/gui/trio/saco.png")
    import gerar_copa
    for k in quem:
        k.salvar("povos")
        gerar_copa.rosto_na_tela(k).save(RECURSOS / "textures/gui/rosto" / (k.nome + ".png"))
    print("os três do Trio")
