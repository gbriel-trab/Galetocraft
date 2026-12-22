"""Aparência PROVISÓRIA dos 7 Mestres Elementais (o banco ainda não tem arte aprovada deles).

Cada Mestre vira uma textura 64×64 no formato de pele de jogador (modelo humano do Minecraft), pintada pixel a
pixel a partir da descrição oficial em Galetocraft_Mestres_Elementais_OFICIAL_v1_1.json ("visual").
Saída: galetocraft/src/main/resources/assets/galetocraft/textures/entity/mestre/<id>.png
Uso: python -I -X utf8 ferramentas/gerar_skins_mestres.py
"""
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/entity/mestre"

# faces de cada caixa no formato de pele 64×64: (u, v, largura, altura, profundidade)
CAIXAS = {
    "cabeca": (0, 0, 8, 8, 8), "chapeu": (32, 0, 8, 8, 8),
    "corpo": (16, 16, 8, 12, 4), "jaqueta": (16, 32, 8, 12, 4),
    "braco_d": (40, 16, 4, 12, 4), "manga_d": (40, 32, 4, 12, 4),
    "braco_e": (32, 48, 4, 12, 4), "manga_e": (48, 48, 4, 12, 4),
    "perna_d": (0, 16, 4, 12, 4), "calca_d": (0, 32, 4, 12, 4),
    "perna_e": (16, 48, 4, 12, 4), "calca_e": (0, 48, 4, 12, 4),
}


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def escurecer(c, f):
    return tuple(max(0, int(v * f)) for v in c[:3]) + (c[3],)


class Pele:
    def __init__(self):
        self.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def faces(self, caixa):
        u, v, w, h, d = CAIXAS[caixa]
        return {"cima": (u + d, v, w, d), "baixo": (u + d + w, v, w, d), "direita": (u, v + d, d, h),
                "frente": (u + d, v + d, w, h), "esquerda": (u + d + w, v + d, d, h), "costas": (u + d + w + d, v + d, w, h)}

    def pintar(self, caixa, cor, faces=None, linhas=None):
        """Pinta faces inteiras (ou só as linhas de cima para baixo dadas por (inicio, fim)), com sombra lateral."""
        for nome, (x, y, w, h) in self.faces(caixa).items():
            if faces and nome not in faces:
                continue
            c = cor if nome in ("frente", "cima") else escurecer(cor, 0.82 if nome != "costas" else 0.74)
            y0, y1 = (0, h) if linhas is None or nome in ("cima", "baixo") else linhas
            for yy in range(y + y0, y + min(h, y1)):
                for xx in range(x, x + w):
                    self.im.putpixel((xx, yy), c)

    def px(self, caixa, face, x, y, cor):
        fx, fy, w, h = self.faces(caixa)[face]
        if 0 <= x < w and 0 <= y < h:
            self.im.putpixel((fx + x, fy + y), rgb(cor) if isinstance(cor, str) else cor)

    def faixa(self, caixa, y, cor, faces=("frente", "direita", "esquerda", "costas")):
        for f in faces:
            _, _, w, _ = self.faces(caixa)[f]
            for x in range(w):
                self.px(caixa, f, x, y, cor)

    def vertical(self, caixa, face, x, y0, y1, cor):
        for y in range(y0, y1):
            self.px(caixa, face, x, y, cor)


def rosto(p, pele, cabelo, olhos="#2A1A10", barba=None, cabelo_longo=False, sobrancelha=None):
    p.pintar("cabeca", rgb(pele))
    sob = sobrancelha or cabelo
    # cabelo: topo, nuca e laterais
    p.pintar("cabeca", rgb(cabelo), faces=("cima",))
    p.pintar("cabeca", rgb(cabelo), faces=("costas",), linhas=(0, 8 if cabelo_longo else 6))
    for f in ("direita", "esquerda"):
        p.pintar("cabeca", rgb(cabelo), faces=(f,), linhas=(0, 3))
        if cabelo_longo:
            for y in range(3, 8):
                p.px("cabeca", f, 6 if f == "direita" else 1, y, rgb(cabelo))
                p.px("cabeca", f, 7 if f == "direita" else 0, y, rgb(cabelo))
    for x in range(8):
        p.px("cabeca", "frente", x, 0, cabelo)
        p.px("cabeca", "frente", x, 1, cabelo if x not in (3, 4) or cabelo_longo else cabelo)
    p.px("cabeca", "frente", 0, 2, cabelo)
    p.px("cabeca", "frente", 7, 2, cabelo)
    if cabelo_longo:
        for y in range(2, 8):
            p.px("cabeca", "frente", 0, y, cabelo)
            p.px("cabeca", "frente", 7, y, cabelo)
    # sobrancelhas, olhos pequenos (estilo do projeto), nariz e boca
    for x in (1, 2, 5, 6):
        p.px("cabeca", "frente", x, 3, escurecer(rgb(sob), 0.8))
    p.px("cabeca", "frente", 1, 4, "#F4F0E8")
    p.px("cabeca", "frente", 2, 4, olhos)
    p.px("cabeca", "frente", 5, 4, olhos)
    p.px("cabeca", "frente", 6, 4, "#F4F0E8")
    p.px("cabeca", "frente", 3, 5, escurecer(rgb(pele), 0.85))
    p.px("cabeca", "frente", 4, 5, escurecer(rgb(pele), 0.85))
    for x in (3, 4):
        p.px("cabeca", "frente", x, 6, escurecer(rgb(pele), 0.62))
    if barba:
        for x in range(1, 7):
            p.px("cabeca", "frente", x, 7, barba)
        for x in (1, 2, 5, 6):
            p.px("cabeca", "frente", x, 6, barba)
        for f in ("direita", "esquerda"):
            p.px("cabeca", f, 0 if f == "direita" else 7, 6, barba)
            p.px("cabeca", f, 0 if f == "direita" else 7, 7, barba)


def bracos(p, roupa, pele, luva=None, bracelete=None):
    for b in ("braco_d", "braco_e"):
        p.pintar(b, rgb(roupa))
        p.pintar(b, rgb(pele), faces=("baixo",))
        p.pintar(b, rgb(luva or pele), linhas=(9, 12))
        if bracelete:
            p.faixa(b, 8, bracelete, faces=("frente", "direita", "esquerda", "costas"))


def pernas(p, calca, bota, cano=4):
    for pe in ("perna_d", "perna_e"):
        p.pintar(pe, rgb(calca))
        p.pintar(pe, rgb(bota), linhas=(12 - cano, 12))
        p.pintar(pe, rgb(bota), faces=("baixo",))


def braseiro():
    p = Pele()
    rosto(p, "#B98560", "#1E1410", barba="#2A1A12")
    p.pintar("corpo", rgb("#6E1A14"))
    # peitoral de cobre envelhecido com borda dourada
    for y in range(1, 6):
        for x in range(1, 7):
            p.px("corpo", "frente", x, y, "#B0663A" if (x + y) % 3 else "#8E4E2A")
    for x in range(1, 7):
        p.px("corpo", "frente", x, 1, "#E0B040")
    # faixa com chamas na cintura
    p.faixa("corpo", 7, "#2A0E0A")
    for x, c in enumerate(["#F08A24", "#FFD24A", "#F08A24", "#E05A1A", "#FFD24A", "#F08A24", "#E05A1A", "#FFD24A"]):
        p.px("corpo", "frente", x, 8, c)
    p.faixa("corpo", 9, "#2A0E0A")
    # capa curta nas costas
    p.pintar("jaqueta", rgb("#4A0E0C"), faces=("costas",), linhas=(0, 9))
    for x in range(8):
        p.px("jaqueta", "costas", x, 9 if x % 2 else 8, "#4A0E0C")
    bracos(p, "#6E1A14", "#B98560", luva="#8E4E2A", bracelete="#E0B040")
    # ombreiras de cobre
    for b in ("manga_d", "manga_e"):
        p.pintar(b, rgb("#B0663A"), faces=("cima",))
        p.pintar(b, rgb("#B0663A"), linhas=(0, 3), faces=("frente", "direita", "esquerda", "costas"))
        p.faixa(b, 2, "#E0B040")
    pernas(p, "#2A1A16", "#5A3A22")
    return p


def mare():
    p = Pele()
    rosto(p, "#D8A882", "#1C2230", cabelo_longo=True)
    # concha no cabelo
    p.px("chapeu", "frente", 6, 1, "#F4E6D0")
    p.px("chapeu", "frente", 7, 1, "#E8C8B0")
    p.pintar("corpo", rgb("#2E5E9E"))
    # gola do quimono em "V"
    for y in range(0, 5):
        p.px("corpo", "frente", 3 - y // 2, y, "#E8EEF4")
        p.px("corpo", "frente", 4 + y // 2, y, "#E8EEF4")
    # ondas claras
    for x in range(8):
        p.px("corpo", "frente", x, 10 if x % 4 < 2 else 11, "#8CB8E8")
    # faixa prateada com conchas
    p.faixa("corpo", 6, "#C8D0D8")
    p.faixa("corpo", 7, "#A8B0B8")
    p.px("corpo", "frente", 2, 6, "#F4E6D0")
    p.px("corpo", "frente", 5, 6, "#F4E6D0")
    bracos(p, "#2E5E9E", "#D8A882")
    for b in ("braco_d", "braco_e"):
        for x in range(4):
            p.px(b, "frente", x, 8 if x % 2 else 7, "#8CB8E8")
    pernas(p, "#244C82", "#C8A070", cano=1)
    for pe in ("perna_d", "perna_e"):
        p.faixa(pe, 10, "#244C82")
    return p


def verdejar():
    p = Pele()
    rosto(p, "#C99A74", "#5A3A1E", cabelo_longo=True)
    # folhas no cabelo
    for x, y in ((1, 0), (2, 1), (6, 0)):
        p.px("chapeu", "frente", x, y, "#6BBF3A")
    p.pintar("chapeu", rgb("#4E8A2E"), faces=("cima",))
    p.pintar("corpo", rgb("#4E6B2E"))
    # manto: bordas mais escuras, broche de madeira e bolsos de sementes
    for y in range(12):
        p.px("corpo", "frente", 0, y, "#3A5222")
        p.px("corpo", "frente", 7, y, "#3A5222")
    p.px("corpo", "frente", 3, 1, "#7A5230")
    p.px("corpo", "frente", 4, 1, "#9A6A40")
    p.faixa("corpo", 7, "#7A5230")
    for x in (1, 2, 5, 6):
        p.px("corpo", "frente", x, 9, "#8A6A3A")
    p.px("corpo", "frente", 1, 10, "#C8A050")
    p.px("corpo", "frente", 6, 10, "#C8A050")
    bracos(p, "#4E6B2E", "#C99A74", bracelete="#7A5230")
    pernas(p, "#3A3020", "#5A3A1E")
    return p


def cascalho():
    p = Pele()
    rosto(p, "#A87450", "#3A2A1C", barba="#4A3424")
    p.pintar("corpo", rgb("#6B4A2E"))
    # couro com costuras e cinturão
    for y in range(0, 12, 3):
        p.px("corpo", "frente", 3, y, "#4A3220")
    p.faixa("corpo", 8, "#3A2614")
    p.px("corpo", "frente", 3, 8, "#B0A090")
    p.px("corpo", "frente", 4, 8, "#B0A090")
    bracos(p, "#6B4A2E", "#A87450", luva="#4A3220")
    for b in ("braco_d", "braco_e"):
        p.pintar(b, rgb("#4A3220"), linhas=(6, 12))
        p.faixa(b, 6, "#7A7A78")
    # ombreiras de pedra
    for b in ("manga_d", "manga_e"):
        p.pintar(b, rgb("#7A7A78"), faces=("cima",))
        p.pintar(b, rgb("#7A7A78"), linhas=(0, 3), faces=("frente", "direita", "esquerda", "costas"))
        p.px(b, "frente", 1, 1, "#5A5A58")
        p.px(b, "frente", 2, 0, "#9A9A96")
    pernas(p, "#4A3A2A", "#2E2218", cano=5)
    return p


def ventania():
    p = Pele()
    rosto(p, "#E0B898", "#D8D0C0", cabelo_longo=True, sobrancelha="#A89880")
    # pena no cabelo
    for y in range(0, 4):
        p.px("chapeu", "direita", 2, y, "#F4F4F0" if y % 2 else "#B8C8D8")
    p.pintar("corpo", rgb("#E8E4D8"))
    # lenço comprido azul-céu claro
    for x in range(8):
        p.px("corpo", "frente", x, 0, "#9CC4E4")
        p.px("corpo", "frente", x, 1, "#9CC4E4")
    for y in range(2, 9):
        p.px("corpo", "frente", 5, y, "#9CC4E4")
        p.px("corpo", "frente", 6, y, "#7AAED8")
    p.faixa("corpo", 7, "#C8C0B0")
    bracos(p, "#E8E4D8", "#E0B898", bracelete="#C8D0D8")
    pernas(p, "#D8D0C0", "#8A7A68", cano=3)
    return p


def faisca():
    p = Pele()
    rosto(p, "#C08A64", "#22180E")
    # óculos de proteção na testa
    for x in range(8):
        p.px("chapeu", "frente", x, 2, "#3A2A1A")
    for x in (1, 2, 5, 6):
        p.px("chapeu", "frente", x, 2, "#E8C040")
    p.pintar("corpo", rgb("#1E2A4A"))
    # padrões amarelos em raio
    for (x, y) in ((1, 2), (2, 3), (1, 4), (2, 5), (6, 6), (5, 7), (6, 8), (5, 9)):
        p.px("corpo", "frente", x, y, "#F0D040")
    for y in range(12):
        p.px("corpo", "frente", 4 if y < 10 else 3, y, "#141C34")
    bracos(p, "#1E2A4A", "#C08A64", luva="#B0663A", bracelete="#F0D040")
    pernas(p, "#2A2A30", "#1A1A1E")
    return p


def terreiro():
    p = Pele()
    rosto(p, "#B07A54", "#2A1E14", barba=None)
    p.pintar("corpo", rgb("#EDE6D6"))
    # gola cruzada marrom e faixa preta
    for y in range(0, 6):
        p.px("corpo", "frente", 2 + y // 2, y, "#8A6A48")
    p.faixa("corpo", 7, "#1A1614")
    p.faixa("corpo", 8, "#1A1614")
    p.px("corpo", "frente", 5, 9, "#1A1614")
    bracos(p, "#EDE6D6", "#B07A54", bracelete="#8A6A48")
    pernas(p, "#EDE6D6", "#6A4A30", cano=2)
    # bandana branca e marrom
    p.faixa("chapeu", 2, "#EDE6D6")
    p.px("chapeu", "costas", 3, 3, "#EDE6D6")
    p.px("chapeu", "costas", 4, 4, "#EDE6D6")
    return p


MESTRES = {"braseiro": braseiro, "mare": mare, "verdejar": verdejar, "cascalho": cascalho, "ventania": ventania,
           "faisca": faisca, "terreiro": terreiro}

if __name__ == "__main__":
    SAIDA.mkdir(parents=True, exist_ok=True)
    for nome, f in MESTRES.items():
        f().im.save(SAIDA / f"{nome}.png")
    # prancha para conferir (8× ampliada)
    prancha = Image.new("RGBA", (64 * 4 * 4, 64 * 4 * 2), (40, 30, 20, 255))
    for i, nome in enumerate(MESTRES):
        im = Image.open(SAIDA / f"{nome}.png").resize((256, 256), Image.NEAREST)
        prancha.alpha_composite(im, ((i % 4) * 256, (i // 4) * 256))
    print("7 aparências em", SAIDA)
