"""O Curador (o ninho de cinco ovinhos que cura o Bando) e a Caixa de Galetos (o armário-galinheiro em que os outros moram).

    python3 gerar_curador.py                 grava modelos, texturas, estados, itens, quedas e receitas
    python3 gerar_curador.py --ver FOLHA.png só desenha a folha de conferência

De dentro de ferramentas/. A frente é o norte. O Curador tem seis modelos, um por quantidade de ovinhos acesos; a Caixa tem dois andares,
desenhados inteiros pelo de baixo, e a janelinha dela brilha.
"""
import json
import sys

from PIL import Image

from gente import RECURSOS, tom
from gerar_bancas import FERRO, LATAO
from gerar_postos import CLARA, CREME, ESCURA, MADEIRA, VERMELHO
from moveis import Movel, ver_bloco

PALHA, OVO, ACESO, BURACO = "#E3BC5A", "#EADFC4", "#FFE27A", "#2A1810"
TELHA, FUNDO = "#A83A2C", "#24140C"
DADOS = RECURSOS.parent.parent / "data"
CORACAO = [".XX.XX.",
           "XYXXXXX",
           "XXXXXXX",
           ".XXXXX.",
           "..XXX..",
           "...X..."]


def moldura(q, lado, cor, k=0.0):
    w, h = q.medida(lado)
    for x in range(w):
        for y in range(h):
            if x in (0, w - 1) or y in (0, h - 1):
                q.ponto(lado, x, y, tom(cor, k + (0.06 if (x + y) % 2 else -0.06)))


def tabuas(q, lado, cada=4, cor=MADEIRA):
    w, h = q.medida(lado)
    for y in range(h):
        for x in range(w):
            if y % cada == cada - 1:
                q.ponto(lado, x, y, tom(cor, -0.3))


def curador(acesos):
    m = Movel(f"curador_{acesos}", 128)
    q = m.peca((-7, 0, -7), (14, 10, 14), "caixote").pintar(MADEIRA, "madeira")
    for lado in ("frente", "tras", "direita", "esquerda"):
        tabuas(q, lado, 3)
        moldura(q, lado, ESCURA)
    # a tabuleta com o coração
    p = m.peca((-5, 1, -7.6), (10, 8, 1), "tabuleta").pintar(CREME, "liso")
    moldura(p, "frente", ESCURA)
    p.desenho("frente", 1, 1, ["." + l for l in CORACAO], {"X": VERMELHO, "Y": tom(VERMELHO, 0.45)})
    # o ninho: um rolo de palha em volta e o fundo macio
    m.peca((-8, 10, -8), (16, 2, 16), "palha").pintar(PALHA, "palha")
    for nome, o, t in (("n", (-8, 12, -8), (16, 2, 2)), ("s", (-8, 12, 6), (16, 2, 2)), ("o", (-8, 12, -6), (2, 2, 12)), ("l", (6, 12, -6), (2, 2, 12))):
        m.peca(o, t, "rolo_" + nome, 0.12).pintar(tom(PALHA, 0.05), "palha")
    # um ovinho para cada vaga do Bando, em arco. x cresce para a esquerda de quem está atrás: o primeiro é o da esquerda de quem olha
    for i in range(5):
        x, z = 4.6 - 2.3 * i, (-3.6, -1.4, -0.4, -1.4, -3.6)[i]
        luz = i < acesos
        ovo = m.peca((x - 1.0, 12.6, z - 1.0), (2, 2, 2), f"ovo{i}", 0.3).pintar(ACESO if luz else OVO, "liso", brilha=luz)
        for lado in ("frente", "tras", "direita", "esquerda"):
            ovo.ponto(lado, 0, 0, tom(ACESO if luz else OVO, 0.3), luz)
        m.peca((x - 1.0, 14.7, z - 1.0), (2, 1, 2), f"ponta{i}", -0.15).pintar(tom(ACESO if luz else OVO, 0.12), "liso", brilha=luz)
    # o encosto: uma casinha com o coração, que acende quando os cinco estão acesos
    cheio = acesos == 5
    e = m.peca((-6, 12, 5), (12, 9, 2), "encosto").pintar(CLARA, "madeira")
    moldura(e, "frente", ESCURA), moldura(e, "tras", ESCURA)
    cor = "#FF6B5E" if cheio else VERMELHO
    e.desenho("frente", 2, 1, ["." + l for l in CORACAO], {"X": cor, "Y": tom(cor, 0.5)}, brilha="XY" if cheio else "")
    m.peca((-7, 20.5, 4.5), (14, 1, 3), "beiral").pintar(TELHA, "madeira")
    for i, (x, h) in enumerate(((-3, 2), (-1, 3), (1, 2))):
        m.peca((x, 21.5, 5), (2, h, 2), f"crista{i}", -0.05 * i).pintar(VERMELHO, "liso")
    return m


def buraco(q, x0, y0, tem):
    """Um ninho redondo na frente do armário: escuro, com palha embaixo; às vezes, um ovo ou dois olhinhos."""
    forma = [".XXXX.", "XXXXXX", "XXXXXX", "XXXXXX", "PPPPPP"]
    for y, l in enumerate(forma):
        for x, c in enumerate(l):
            if c != ".":
                q.ponto("frente", x0 + x, y0 + y, tom(PALHA, 0.08 if x % 2 else -0.08) if c == "P" else tom(BURACO, 0.04 if (x + y) % 2 else 0))
    if tem == "ovo":
        for x, y in ((2, 2), (3, 2), (2, 3), (3, 3)):
            q.ponto("frente", x0 + x, y0 + y, tom(OVO, 0.1 if y == 2 else -0.05))
    elif tem == "olhos":
        for x in (1, 4):
            q.ponto("frente", x0 + x, y0 + 2, "#FFE9A8", True)
        q.ponto("frente", x0 + 2, y0 + 3, "#E8902E"), q.ponto("frente", x0 + 3, y0 + 3, "#E8902E")


def caixa():
    m = Movel("caixa", 128)
    m.peca((-8, 0, -7), (16, 2, 14), "pe").pintar(ESCURA, "madeira")
    q = m.peca((-7, 2, -6), (14, 23, 12), "armario").pintar(MADEIRA, "madeira")
    for lado in ("tras", "direita", "esquerda"):
        tabuas(q, lado, 4)
        moldura(q, lado, ESCURA)
    moldura(q, "frente", ESCURA)
    # a janelinha acesa, com o ovo: é ali que se procura quem está guardado
    for x in range(2, 12):
        for y in range(2, 9):
            beira = x in (2, 11) or y in (2, 8)
            q.ponto("frente", x, y, tom(LATAO, 0.1 if (x + y) % 2 else -0.05) if beira else tom("#7FD4E8", 0.12 if (x + y) % 3 == 0 else 0), not beira)
    for x, y, c in ((6, 3, "#FFFDF2"), (7, 3, "#FFFDF2"), (5, 4, "#FFFDF2"), (6, 4, "#FFFFFF"), (7, 4, "#F6EBCB"), (8, 4, "#F6EBCB"), (5, 5, "#FFFDF2"), (6, 5, "#FFFDF2"),
                    (7, 5, "#F6EBCB"), (8, 5, "#E8D7A6"), (5, 6, "#F6EBCB"), (6, 6, "#F6EBCB"), (7, 6, "#E8D7A6"), (8, 6, "#E8D7A6"), (6, 7, "#E8D7A6"), (7, 7, "#E8D7A6")):
        q.ponto("frente", x, y, c, True)
    # seis ninhos, três fileiras de dois
    for i, tem in enumerate(("olhos", "ovo", "", "olhos", "ovo", "")[:4]):
        buraco(q, 1 + 6 * (i % 2), 10 + 6 * (i // 2), tem)
    # as prateleiras saem um pouco
    for y in (9, 15, 2.4):
        m.peca((-6.5, y - 0.4, -7), (13, 1, 1), f"prateleira{y}").pintar(CLARA, "madeira")
    # os botões de latão, ao lado da janela
    for i in range(2):
        m.peca((-6 + 0.2, 20.5 - 2.2 * i, -6.6), (1, 1, 1), f"botao{i}").pintar((VERMELHO, LATAO)[i], "metal")
    # o telhado de duas águas, com a cumeeira e a crista
    for s in (-1, 1):
        t = m.peca((-9 if s < 0 else 0, 27.2, -8), (9, 1, 16), f"agua{s}", 0.1, (0, 0, 24 * s), (0, 28.2, 0)).pintar(TELHA, "madeira")
        w, h = t.medida("cima")
        for x in range(w):
            for y in range(h):
                if x % 3 == 2:
                    t.ponto("cima", x, y, tom(TELHA, -0.25))
    m.peca((-5, 25, -5.6), (10, 1, 11), "sotao").pintar(MADEIRA, "madeira")
    m.peca((-3, 26, -5.5), (6, 1, 11), "sotao2").pintar(MADEIRA, "madeira")
    m.peca((-1, 27.6, -8.4), (2, 1, 17), "cumeeira", 0.1).pintar(tom(TELHA, -0.1), "madeira")
    for i, (z, h) in enumerate(((-4, 2), (-1, 3), (2, 2))):
        m.peca((-1, 28.6, z), (2, h, 3), f"crista{i}", -0.1).pintar(VERMELHO, "liso")
    return m


# ---------------------------------------------------------------- os arquivos do jogo

GIROS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def escrever(arq, d):
    arq.parent.mkdir(parents=True, exist_ok=True)
    arq.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def item(pasta, nome, m, gui, sobe, mao):
    """O desenho do bloco, do tamanho certo para a mochila e para a mão."""
    arq = RECURSOS / "models/item" / f"{nome}.json"
    arq.write_text(json.dumps({"parent": f"galetocraft:block/{pasta}/{m.nome}", "display": {
        "gui": {"rotation": [22, 208, 0], "translation": [0, sobe, 0], "scale": [gui] * 3}, "fixed": {"rotation": [0, 180, 0], "translation": [0, sobe, 0], "scale": [gui] * 3},
        "ground": {"translation": [0, 2, 0], "scale": [mao * 0.85] * 3}, "thirdperson_righthand": {"rotation": [70, 215, 0], "translation": [0, 2, 1], "scale": [mao] * 3},
        "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 1, 0], "scale": [mao] * 3},
        "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 1, 0], "scale": [mao] * 3}}}, indent=2) + "\n", encoding="utf-8")
    escrever(RECURSOS / "items" / f"{nome}.json", {"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}})


def receita(nome, linhas, chaves, soltam):
    escrever(DADOS / "galetocraft/recipe" / f"{nome}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": chaves, "pattern": linhas,
                                                            "result": {"id": f"galetocraft:{nome}", "count": 1}})
    criterios = {"tem_a_receita": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": f"galetocraft:{nome}"}}}
    for k, i in soltam.items():
        criterios[k] = {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": i}]}}
    escrever(DADOS / "galetocraft/advancement/recipes" / f"{nome}.json", {"parent": "minecraft:recipes/root", "criteria": criterios, "requirements": [list(criterios)],
                                                                        "rewards": {"recipes": [f"galetocraft:{nome}"]}})


def queda(nome, **estado):
    entrada = {"type": "minecraft:item", "name": f"galetocraft:{nome}"}
    if estado:
        entrada["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"galetocraft:{nome}", "properties": estado}]
    escrever(DADOS / "galetocraft/loot_table/blocks" / f"{nome}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entrada],
                                                                                                             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def gravar():
    for n in range(6):
        curador(n).salvar_bloco("curador")
    escrever(RECURSOS / "blockstates/curador.json", {"variants": {f"acesos={n},facing={l}": {"model": f"galetocraft:block/curador/curador_{n}"} | ({"y": y} if y else {})
                                                                  for n in range(6) for l, y in GIROS}})
    item("curador", "curador", curador(5), 0.62, -1.6, 0.4)
    receita("curador", ["GGG", "TFT", "TTT"], {"G": "galetocraft:graos", "F": "minecraft:iron_ingot", "T": "#minecraft:planks"},
            {"tem_graos": "galetocraft:graos", "tem_tabuas": "#minecraft:planks"})
    queda("curador")
    c = caixa().salvar_bloco("caixa")
    escrever(RECURSOS / "models/block/caixa/vazio.json", {"textures": {"particle": "galetocraft:block/caixa/caixa"}})
    escrever(RECURSOS / "blockstates/caixa.json", {"variants": {f"facing={l},half={h}": {"model": f"galetocraft:block/caixa/{'caixa' if h == 'lower' else 'vazio'}"}
                                                                | ({"y": y} if y and h == "lower" else {}) for l, y in GIROS for h in ("lower", "upper")}})
    item("caixa", "caixa", c, 0.5, -3.8, 0.3)
    receita("caixa", ["TTT", "TBT", "TFT"], {"B": "minecraft:chest", "F": "minecraft:iron_ingot", "T": "#minecraft:planks"},
            {"tem_bau": "minecraft:chest", "tem_tabuas": "#minecraft:planks"})
    queda("caixa", half="lower")
    arq = DADOS / "minecraft/tags/block/mineable/axe.json"
    d = json.loads(arq.read_text())
    for n in ("curador", "caixa"):
        if f"galetocraft:{n}" not in d["values"]:
            d["values"].append(f"galetocraft:{n}")
    escrever(arq, d)


def ver(saida):
    ims = [ver_bloco(m, saida, 8, ((0, 0), (32, -22), (-32, -28), (180, -15))) for m in (curador(0), curador(3), curador(5), caixa())]
    f = Image.new("RGB", (max(i.width for i in ims), sum(i.height for i in ims)), (150, 176, 140))
    y = 0
    for i in ims:
        f.paste(i, (0, y))
        y += i.height
    f.save(saida)


if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        ver(sys.argv[2])
    else:
        gravar()
