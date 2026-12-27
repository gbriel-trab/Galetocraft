"""Renderiza os nossos e os do Cobblemon com o MESMO renderizador e a MESMA escala de texel."""
import sys
from comum import *

lista = sys.argv[1].split(",")
saida = sys.argv[2]
esc = float(sys.argv[3]) if len(sys.argv) > 3 else 5
vistas = ((0, 0, "frente"), (35, -20, "3/4"), (90, 0, "perfil"), (180, 0, "costas"))
cel = []
for n in lista:
    m = nosso(n) if n in NOSSOS else cob(n)
    for y, p, r in vistas:
        try:
            im = render(m, y, p, esc)
        except Exception as e:
            print("ERRO", n, r, e)
            im = Image.new("RGB", (40, 40), (255, 0, 0))
        cel.append((im, ("NOSSO " if m["nosso"] else "cobblemon ") + n + " " + r))
grade(cel, len(vistas), SAIDA + "\\" + saida)
print("ok", saida)
