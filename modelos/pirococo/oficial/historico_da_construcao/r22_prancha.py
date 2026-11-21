"""Prancha r22: ficha | atual (r21) | opção 1 | opção 2 | opção 3 — chifres e crista em frente, lado e 3/4."""
from PIL import Image, ImageDraw, ImageFont

T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
V = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v10/revisao/'
FUNDO = (238, 238, 238)
c18 = Image.open(V + 'c18_para_revisor.png').convert('RGB')
COLS = [(30, 301), (311, 583), (593, 864)]
ELMO_F = (93, 364)


def ficha(col):
    x0, x1 = COLS[col]
    return c18.crop((x0, ELMO_F[0], x1, ELMO_F[1])).convert('RGBA')


def blob(i):
    im = Image.open(T + i + '.png').convert('RGBA')
    px = im.load(); w, h = im.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if abs(r - 238) < 4 and abs(g - 238) < 4 and abs(b - 238) < 4:
                px[x, y] = (0, 0, 0, 0)
    return im.crop(im.getbbox())


COLUNAS = ["FICHA", "ATUAL (r21)", "1 · RECORTE", "2 · BLOCOS", "3 · MISTO"]
SUB = ["", "", "chifre e crista desenhados em planos", "chifre e crista em blocos maciços", "chifre desenhado + crista em blocos"]
LINHAS = [
    ("de frente", [ficha(0), blob('1795226977878-rmxdks'), blob('1795227620708-bfrccc'), blob('1795227632429-d5nanv'), blob('1795227644140-4b2k15')]),
    ("de lado", [ficha(2), blob('1795227654709-q9flwr'), blob('1795227620716-sjw0do'), blob('1795227632486-mmn6ki'), blob('1795227644189-kq1l40')]),
    ("3/4", [ficha(1), blob('1795226977902-5kjscb'), blob('1795227620802-3iumep'), blob('1795227632528-8oyou6'), blob('1795227644226-8ppgp6')]),
]
CW, CH = 230, 230
f = ImageFont.truetype('arialbd.ttf', 19); f2 = ImageFont.truetype('arial.ttf', 13); f3 = ImageFont.truetype('arialbd.ttf', 16)
W = 5 * (CW + 8) + 16
H = 74 + len(LINHAS) * (CH + 30) + 6
im = Image.new('RGB', (W, H), FUNDO); d = ImageDraw.Draw(im)
for k, t in enumerate(COLUNAS):
    x = 8 + k * (CW + 8)
    d.text((x + 4, 10), t, fill=(120, 20, 20) if k >= 2 else (60, 60, 60), font=f)
    d.text((x + 4, 36), SUB[k], fill=(60, 60, 60), font=f2)
y = 64
for rot, imgs in LINHAS:
    d.text((10, y), rot, fill=(20, 20, 110), font=f3); y += 22
    for k, c in enumerate(imgs):
        s = min(CW / c.width, CH / c.height)
        c = c.resize((max(1, round(c.width * s)), max(1, round(c.height * s))), Image.LANCZOS if k == 0 else Image.NEAREST)
        x = 8 + k * (CW + 8) + (CW - c.width) // 2
        bg = Image.new('RGBA', c.size, FUNDO + (255,)); bg.alpha_composite(c)
        im.paste(bg.convert('RGB'), (x, y + (CH - c.height) // 2))
        if k >= 2:
            d.rectangle((8 + k * (CW + 8) - 2, y - 2, 8 + k * (CW + 8) + CW + 1, y + CH + 1), outline=(180, 40, 40), width=2)
    y += CH + 8
im.save(V + 'r22_opcoes_chifre_crista.png'); print(im.size)
