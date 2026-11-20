import sys
from PIL import Image, ImageDraw, ImageFont
T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
V18 = dict(frente=sys.argv[1], lado=sys.argv[2], costas=sys.argv[3], q34=sys.argv[4])
NOME = sys.argv[5] if len(sys.argv) > 5 else 'v18'
ALT = float(sys.argv[6]) if len(sys.argv) > 6 else 63.8


def limpa(i):
    img = Image.open(T + i + '.png').convert('RGBA')
    px = img.load(); w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if r > 245 and g > 245 and b > 245: px[x, y] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


f = ImageFont.truetype('arialbd.ttf', 24); f2 = ImageFont.truetype('arial.ttf', 20)

# ---------- 1. ficha | v17 | nova ----------
fic = Image.open(R + 'referencias/002_cocorrego_ficha_galetario.png').convert('RGB')
linhas = [
    ("frente", fic.crop((585, 186, 760, 392)), '1795136193966-cshjhd', V18['frente']),
    ("lado", fic.crop((760, 186, 870, 392)), '1795136194000-l3fstx', V18['lado']),
    ("costas", fic.crop((902, 186, 1080, 398)), '1795136194030-691674', V18['costas']),
    ("3/4", fic.crop((40, 20, 600, 720)), '1795136193985-i0bwfz', V18['q34']),
]
S = 400
im = Image.new('RGB', (S * 3 + 40, (S + 44) * 4), (238, 238, 238)); d = ImageDraw.Draw(im)


def cola(img, x, y, modo=Image.LANCZOS):
    img = img.convert('RGBA'); sc = min(S / img.width, S / img.height)
    img = img.resize((int(img.width * sc), int(img.height * sc)), modo)
    im.paste(img, (x + (S - img.width) // 2, y + (S - img.height) // 2), img)


for k, (t, a, b, c) in enumerate(linhas):
    y = k * (S + 44)
    d.text((8, y + 8), t + ":   ficha   |   v17 (antes)   |   " + NOME + " (refeito do zero)", fill='black', font=f)
    cola(a, 10, y + 40); cola(limpa(b), 10 + S + 10, y + 40, Image.NEAREST); cola(limpa(c), 10 + 2 * (S + 10), y + 40, Image.NEAREST)
im.save(R + 'cocorrego/v6/revisao/' + NOME + '_x_ficha.png')

# ---------- 2. escala no jogo ----------
itens = [
    ("Cocórrego v17 (antes)", '1795136499076-ld6ij6', 0.463 * 2, 2.75, 95, 2.16, 92),
    ("Cocórrego " + NOME + " (novo)", V18['q34'], 44 / ALT, 2.75, ALT, ALT / 44, int(sys.argv[7]) if len(sys.argv) > 7 else 63),
    ("Pirococó r57 (aprovado)", '1795136483670-h5dtrw', 0.568, 2.04, 57.5, 1.76, 155),
    ("Empoleon", '1795136456437-scv1cm', 0.80, 2.60, 52, 1.25, 106),
    ("Snorlax", '1795136466308-ycfye7', 1.00, 3.62, 58, 1.00, 63),
    ("Emboar", '1795136465355-2l4yfv', 1.15, 3.04, 42.3, 0.87, 106),
]
CW, CH = 600, 560
im = Image.new('RGB', (CW * 3, CH * 2 + 70), (238, 238, 238)); d = ImageDraw.Draw(im)
d.text((12, 10), "Todos no tamanho que têm DENTRO DO JOGO (mesma régua de blocos).", fill=(150, 20, 20), font=f)
for k, (nome, i, esc, blocos, u, dens, cubos) in enumerate(itens):
    img = limpa(i)
    img = img.resize((max(1, round(img.width * esc)), max(1, round(img.height * esc))), Image.NEAREST)
    cx = (k % 3) * CW; cy = 60 + (k // 3) * CH
    d.text((cx + 12, cy + 4), nome, fill='black', font=f)
    d.text((cx + 12, cy + 34), "%.2f blocos  |  modelo com %g unidades  |  %d cubos" % (blocos, round(u, 1), cubos), fill=(40, 40, 40), font=f2)
    cor = (170, 20, 20) if dens > 1.8 else (20, 110, 40)
    d.text((cx + 12, cy + 60), "%.2f pixel de textura por pixel do Minecraft" % dens, fill=cor, font=f2)
    im.paste(img, (cx + (CW - img.width) // 2, cy + CH - 12 - img.height), img)
im.save(R + 'cocorrego/v6/revisao/' + NOME + '_escala_no_jogo.png')
print('ok')
