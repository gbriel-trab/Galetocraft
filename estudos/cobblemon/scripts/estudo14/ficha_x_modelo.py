"""Prancha ficha 2D × modelo 3D (frente, 3/4, perfil, costas) para a auditoria de fidelidade."""
import sys
from PIL import Image
from comum import NOSSOS, SAIDA, cob, grade, nosso, render

n, ficha, saida = sys.argv[1], sys.argv[2], sys.argv[3]
esc = float(sys.argv[4]) if len(sys.argv) > 4 else 7
alt = int(sys.argv[5]) if len(sys.argv) > 5 else 1150
m = nosso(n) if n in NOSSOS else cob(n)
f = Image.open(ficha).convert("RGB")
if len(sys.argv) > 6:
    x0, y0, x1, y1 = [float(v) for v in sys.argv[6].split(",")]
    f = f.crop((int(x0 * f.width), int(y0 * f.height), int(x1 * f.width), int(y1 * f.height)))
f = f.resize((int(f.width * alt / f.height), alt), Image.LANCZOS)
cel = [(render(m, y, p, esc), r) for y, p, r in ((0, 0, "frente"), (35, -20, "3/4"), (90, 0, "perfil"), (180, 0, "costas"))]
g = grade(cel, 2, SAIDA + "\\_tmp.png")
g = g.resize((int(g.width * alt / g.height), alt), Image.LANCZOS) if g.height > alt else g
out = Image.new("RGB", (f.width + g.width + 10, alt), (235, 235, 230))
out.paste(f, (0, 0)); out.paste(g, (f.width + 10, 0))
out.save(SAIDA + "\\" + saida)
print("ok", out.size)
