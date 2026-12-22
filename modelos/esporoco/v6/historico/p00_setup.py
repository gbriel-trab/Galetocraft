"""Esporocó #003 v6 — passo 0: copia o molde do Cocórrego oficial (lib, sessão) e troca id, caminhos e rampas."""
import shutil
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos'
O = R + '/cocorrego/oficial/blockbench/'
B = R + '/esporoco/v6/blockbench/'
for f in ('lib.js', 'sessao.js'):
    shutil.copy(O + f, B + f)


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


BS = chr(92) * 2          # as duas barras invertidas que separam as pastas dentro do sessao.js
troca(B + 'sessao.js', [
    ("window.PC_ID = 'cocorrego';", "window.PC_ID = 'esporoco';"),
    ("modelos" + BS + "cocorrego" + BS + "v6" + BS + "blockbench", "modelos" + BS + "esporoco" + BS + "v6" + BS + "blockbench"),
    ("modelos" + BS + "cocorrego" + BS + "v6" + BS + "saida", "modelos" + BS + "esporoco" + BS + "v6" + BS + "saida"),
    ("window.CRUZA = () => CRUZAM(/^(manga_|mao_)/, /^(saia|faixa|perna_|pe_)/);   // Cocórrego: mangas/mãos contra o corpo",
     "window.CRUZA = () => CRUZAM(/^(perna_|dedo_)/, /^(asa_|cauda_|ventre)/);   // Esporocó: pernas contra asas, cauda e ventre"),
    ("// Ajudantes da sessão do Blockbench (molde do Pirococó r57, adaptado para o Cocórrego #002 em 2026-11-19).",
     "// Ajudantes da sessão do Blockbench (molde do Cocórrego v25, adaptado para a Esporocó #003 em 2026-11-20)."),
])
troca(B + 'lib.js', [
    ("// Cocórrego #002 (molde do Pirococó r57) — biblioteca de construção e pintura que roda DENTRO do Blockbench (eval_code).",
     "// Esporocó #003 (molde do Cocórrego v25) — biblioteca de construção e pintura que roda DENTRO do Blockbench (eval_code)."),
    ('    olho: ["#fffaf0", "#ff4f3a", "#c0182a", "#3a0a1c", "#1c0410"],\n',
     '''    olho: ["#fffaf0", "#ff4f3a", "#c0182a", "#3a0a1c", "#1c0410"],
    // ESPOROCÓ #003 — rampas de 5 tons sobre os quadrados da paleta da ficha Galetário (medidos em 20/11):
    // creme #fbedce, sálvia #b5c187, verde-escuro #455c48, verde-médio #6f8542, vermelho #c7373f, vinho #66253b,
    // amarelo #fac44b, rosa #d175a4. A luz anda para o amarelo/creme e a sombra para o vinho/azulado.
    cre: ["#fffdf4", "#fbedce", "#ecd6ac", "#cfb28b", "#a5866c"],        // rosto, peito, botões das asas (tom 1 = ficha)
    crina: ["#ea5c5a", "#d8454e", "#c7373f", "#9d2738", "#701b31"],      // crina de pétalas, barbela
    vinho: ["#cf4a62", "#a93a50", "#852d44", "#66253b", "#451729"],      // flor, espinhos (tom 3 = ficha)
    vesc: ["#6a8a5c", "#557250", "#455c48", "#34493a", "#22332b"],       // asas, coxas
    vmed: ["#9aad5a", "#84994c", "#6f8542", "#566b38", "#3e5030"],       // ventre, folhas, halo das marcas de olho
    salvia: ["#d8e0aa", "#c6d197", "#b5c187", "#97a66c", "#7a8a58"],     // penas de baixo
    amar: ["#ffe58a", "#fdd565", "#fac44b", "#dd9a30", "#b47420"],       // bico, pernas, estames, esporos
    rosa: ["#f0a8cc", "#e08ab6", "#d175a4", "#a85584", "#7d3c66"],       // boca da flor
    cipo: ["#8c7742", "#716035", "#594a2b", "#453a23", "#302819"],       // cipó da cauda
    iris: ["#c8e070", "#9cc840", "#74a530", "#4b7a26", "#2c4d1c"],       // olho verde
'''),
])
print('ok')
