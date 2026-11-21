"""Pirococó v10: prancha ficha | modelo (frente, lado, costas e 3/4), todos na mesma altura.
Uso: python prancha_x_ficha.py <nome> <frente> <lado> <costas> <3-4>
Os argumentos das vistas são os identificadores dos renders do Blockbench (mcp-blockbench-blob-<id>.png)."""
import sys
from PIL import Image, ImageDraw, ImageFont

T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
nome, vistas = sys.argv[1], sys.argv[2:6]
FUNDO = (238, 238, 238)
H = 430          # altura comum da figura (da crista aos pés)


def limpa(i):
    img = Image.open(T + i + '.png').convert('RGBA')
    px = img.load(); w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if abs(r - 238) < 4 and abs(g - 238) < 4 and abs(b - 238) < 4: px[x, y] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


fic = Image.open(R + 'referencias/001_pirococo_ficha_galetario_v3.png').convert('RGBA')
# recortes da ficha: (caixa, topo da crista, base dos pés) em pixels da ficha
recortes = [("frente", (585, 140, 745, 425), 150, 417), ("lado", (790, 140, 1000, 425), 152, 412),
            ("costas", (1020, 140, 1215, 425), 150, 417), ("3/4 (arte)", (20, 110, 560, 945), 113, 935)]
f = ImageFont.truetype('arialbd.ttf', 22); f2 = ImageFont.truetype('arial.ttf', 17)
CW = 390
im = Image.new('RGB', (CW * 4 + 20, 2 * (H + 70) + 40), FUNDO); d = ImageDraw.Draw(im)
d.text((12, 8), "FICHA (em cima)  x  " + ("CANDIDATA " if nome.startswith("c") else "ESBOÇO ") + nome + " (embaixo), todos com a mesma altura", fill=(120, 20, 20), font=f)
for k, (rot, box, y0, y1) in enumerate(recortes):
    c = fic.crop(box); sc = H / (y1 - y0)
    c = c.resize((round(c.width * sc), round(c.height * sc)), Image.LANCZOS)
    if c.width > CW - 10:
        c = c.crop(((c.width - CW + 10) // 2, 0, (c.width + CW - 10) // 2, c.height))
    x = 10 + k * CW + (CW - c.width) // 2; y = 70 + H - round((y1 - box[1]) * sc)
    bg = Image.new('RGBA', c.size, FUNDO + (255,)); bg.alpha_composite(c)
    im.paste(bg.convert('RGB'), (x, max(40, y)))
    d.rectangle((10 + k * CW, 40, 10 + (k + 1) * CW - 4, 40 + H + 40), outline=(200, 200, 200))
    d.text((16 + k * CW, 44), rot, fill='black', font=f2)
base = 2 * (H + 70)
for k, i in enumerate(vistas):
    img = limpa(i)
    if k == 0: alt_frente = img.height
    sc = H / alt_frente if k < 3 else H / img.height * 0.98
    img = img.resize((max(1, round(img.width * sc)), max(1, round(img.height * sc))), Image.NEAREST)
    x = 10 + k * CW + (CW - img.width) // 2
    im.paste(img, (x, base + 10 - img.height), img)
    d.text((16 + k * CW, H + 120), ["frente", "lado", "costas", "3/4"][k], fill='black', font=f2)
saida = R + 'pirococo/oficial/pranchas/' + nome + '_x_ficha.png'
im.save(saida); print(saida, im.size)
