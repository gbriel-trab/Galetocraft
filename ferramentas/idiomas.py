"""Junta os textos do jogo e escreve os arquivos de idioma do mod (português e inglês).

Os textos moram em ferramentas/idiomas/*.json, um arquivo por parte do jogo, com as duas línguas lado a lado:

    {"rival.chegou": ["O %s quer revanche!", "%s wants a rematch!"]}

- Chave sem prefixo ganha "galetocraft." na frente (no código: Textos.t("rival.chegou", nome)). As chaves do próprio
  Minecraft (block., item., entity., key., gamerule., itemGroup., subtitles., stat., container., tag.) ficam como estão.
- As duas línguas precisam ter as mesmas lacunas (%s, %1$s...). Para escrever o sinal de porcentagem, use %%.
- Rinha, Galista e Embalo ficam em português em qualquer língua.

Saída: galetocraft/src/main/resources/assets/galetocraft/lang/{pt_br,pt_pt,en_us}.json. Não editar esses três à mão.

Uso: python3 ferramentas/idiomas.py             (escreve os arquivos)
     python3 ferramentas/idiomas.py --conferir  (só confere; sai com erro se algo faltar ou estiver desatualizado)
"""
import json
import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
TEXTOS = RAIZ / "ferramentas/idiomas"
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/lang"
DO_JOGO = ("block.", "item.", "entity.", "key.", "gamerule.", "itemGroup.", "subtitles.", "stat.", "container.", "tag.")
LACUNA = re.compile(r"%(?:(\d+)\$)?s")
PORCENTO_SOLTO = re.compile(r"%(?!(?:\d+\$)?s|%)")


def lacunas(texto):
    """As lacunas do texto, numeradas ("%s" conta 1, 2, 3...), para comparar as duas línguas."""
    n, achadas = 0, []
    for m in LACUNA.finditer(texto.replace("%%", "")):
        if m.group(1):
            achadas.append(int(m.group(1)))
        else:
            n += 1
            achadas.append(n)
    return sorted(set(achadas))


def juntar():
    pt, en, dono, erros = {}, {}, {}, []
    for arq in sorted(TEXTOS.glob("*.json")):
        def sem_repetir(pares, arq=arq):
            vistas = [k for k, _ in pares]
            for k in {k for k in vistas if vistas.count(k) > 1}:
                erros.append(f"{arq.name}: chave repetida: {k}")
            return dict(pares)

        for chave, par in json.loads(arq.read_text(encoding="utf-8"), object_pairs_hook=sem_repetir).items():
            if not isinstance(par, list) or len(par) != 2 or not all(isinstance(t, str) and t for t in par):
                erros.append(f'{arq.name}: "{chave}" precisa ser ["português", "inglês"]')
                continue
            cheia = chave if chave.startswith(DO_JOGO) else "galetocraft." + chave
            if cheia in dono:
                erros.append(f"{arq.name}: {chave} já existe em {dono[cheia]}")
            dono[cheia] = arq.name
            pt[cheia], en[cheia] = par
            if lacunas(par[0]) != lacunas(par[1]):
                erros.append(f"{arq.name}: {chave}: lacunas diferentes: {par[0]!r} e {par[1]!r}")
            for t in par:
                if PORCENTO_SOLTO.search(t.replace("%%", "")):
                    erros.append(f"{arq.name}: {chave}: escreva %% no lugar de %: {t!r}")
    return pt, en, erros


def main():
    pt, en, erros = juntar()
    if erros:
        raise SystemExit("\n".join(erros))
    certo = {nome: json.dumps(dict(sorted(d.items())), ensure_ascii=False, indent=2) + "\n"
             for nome, d in (("pt_br", pt), ("pt_pt", pt), ("en_us", en))}
    if "--conferir" in sys.argv:
        velhos = [n for n, t in certo.items() if not (SAIDA / f"{n}.json").exists() or (SAIDA / f"{n}.json").read_text(encoding="utf-8") != t]
        if velhos:
            raise SystemExit("desatualizados (rode ferramentas/idiomas.py): " + ", ".join(velhos))
    else:
        for n, t in certo.items():
            (SAIDA / f"{n}.json").write_text(t, encoding="utf-8")
    print(f"{len(pt)} textos em português e em inglês.")


if __name__ == "__main__":
    main()
