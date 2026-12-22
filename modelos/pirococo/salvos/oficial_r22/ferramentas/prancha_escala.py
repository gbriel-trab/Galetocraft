"""Pirococó v10: prancha "tamanho no jogo" — o Pirococó ao lado de 3 comparáveis do Cobblemon e dos 2 galetos aprovados.
Todos renderizados na MESMA câmera (ortográfica, position [-100, 60, -120], target [0, 24, 0], resolução 640) e
multiplicados pela escala que têm no jogo.
Uso: python prancha_escala.py <nome> <id do render da Esporocó> <cubos> [altura em unidades] [blocos]"""
import sys
from PIL import Image, ImageDraw, ImageFont

T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
nome, rid, cubos = sys.argv[1], sys.argv[2], int(sys.argv[3])
ALT = float(sys.argv[4]) if len(sys.argv) > 4 else 48.5
BLOCOS = float(sys.argv[5]) if len(sys.argv) > 5 else 2.0
K = 2.6          # ampliação comum, só para a prancha ficar legível


def limpa(i):
    img = Image.open(T + i + '.png').convert('RGBA')
    px = img.load(); w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if abs(r - 238) < 4 and abs(g - 238) < 4 and abs(b - 238) < 4: px[x, y] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


itens = [
    ("Pirococó " + nome, rid, BLOCOS * 16 / ALT, BLOCOS, ALT, ALT / (BLOCOS * 16), cubos),
    ("Cocórrego v25 (a régua)", '1795147436527-pe23ck', 44 / 64, 2.75, 64, 1.45, 64),
    ("Pirococó r57 (o antigo)", '1795147443903-74rrrh', 0.568, 2.04, 57.5, 1.76, 155),
    ("Decidueye (Cobblemon)", '1795147407631-gv7bkm', 0.65, 1.97, 48.5, 1.54, 246),
    ("Lilligant (Cobblemon)", '1795147417743-lqvlco', 0.60, 1.53, 40.8, 1.67, 128),
    ("Tsareena (Cobblemon)", '1795147426017-s191yw', 0.60, 1.52, 40.5, 1.67, 56),
]
f = ImageFont.truetype('arialbd.ttf', 22); f2 = ImageFont.truetype('arial.ttf', 18)
CW, CH = 600, 620
im = Image.new('RGB', (CW * 3, CH * 2 + 60), (238, 238, 238)); d = ImageDraw.Draw(im)
d.text((12, 12), "Todos no tamanho que têm DENTRO DO JOGO (mesma régua de blocos).", fill=(150, 20, 20), font=f)
for k, (rot, i, esc, blocos, u, dens, n) in enumerate(itens):
    img = limpa(i)
    img = img.resize((max(1, round(img.width * esc * K)), max(1, round(img.height * esc * K))), Image.NEAREST)
    cx = (k % 3) * CW; cy = 54 + (k // 3) * CH
    d.text((cx + 12, cy + 4), rot, fill='black', font=f)
    d.text((cx + 12, cy + 32), "%.2f blocos  |  modelo com %g unidades  |  %d cubos" % (blocos, round(u, 1), n), fill=(40, 40, 40), font=f2)
    cor = (170, 20, 20) if dens > 1.8 else (20, 110, 40)
    d.text((cx + 12, cy + 56), "%.2f pixel de textura por pixel do Minecraft" % dens, fill=cor, font=f2)
    if img.width > CW - 8:
        img = img.crop(((img.width - CW + 8) // 2, 0, (img.width + CW - 8) // 2, img.height))
    im.paste(img, (cx + (CW - img.width) // 2, cy + CH - 10 - img.height), img)
saida = R + 'pirococo/oficial/pranchas/' + nome + '_escala_no_jogo.png'
im.save(saida); print(saida, im.size)
