"""A ordem do Galetário: o número que a pessoa vê no jogo (001, 002, …) é o lugar de cada galeto nesta fila.

O pedido do dono (01/01/2027): os iniciais no começo, junto das formas pequenas; a pequena sempre logo antes da final; as Lendas sempre
por último. A regra que junta tudo isso:
  1. as famílias dos oito iniciais, um elemento de cada vez (Fogo, Água, Planta, Terra, Ar, Elétrico, Gelo e Escuridão);
  2. as outras famílias, da raridade mais comum à mais rara (a da forma final); na mesma raridade, pelo elemento, na mesma ordem;
  3. dentro da família, da menor forma para a maior.
Galeto novo entra no lugar dele sozinho: é só rodar outra vez (revisao_combate.py já roda).

O campo "numero" é outra coisa e não muda nunca: é o número de criação, o mesmo da pasta modelos/aprovados, e é por ele que os golpes de
cada espécie são guardados. O jogo mostra só o lugar, que fica no campo "galetario" de especies.json.
Uso: python3 ferramentas/galetario.py [--conferir | --tabela]
"""
import json
import sys
from pathlib import Path

ARQUIVO = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados/especies.json"
ELEMENTOS = ["Fogo", "Água", "Planta", "Terra", "Ar", "Elétrico", "Gelo", "Escuridão"]
RARIDADES = ["Comum", "Raro", "Épico", "Mítico", "Lendário"]
#: as primeiras formas que se pode escolher no começo do jogo (as de EscolhaInicial), uma de cada elemento
INICIAIS = ["cinerim", "marulino", "oleana", "dunico", "ventisco", "trovim", "cisneve", "corvino"]


def ordem(especies):
    """Os ids na ordem do Galetário."""
    por_id = {e["id"]: e for e in especies}
    menores = {}
    for e in especies:
        if e.get("forma_adulta"):
            menores.setdefault(e["forma_adulta"], []).append(e)

    def familia(final):
        """Da menor para a maior, terminando na final."""
        fila = []
        for menor in sorted(menores.get(final["id"], []), key=lambda e: e["numero"]):
            fila += familia(menor)
        return fila + [final["id"]]

    def chave(final):
        elementos = [ELEMENTOS.index(x) for x in final["elementos"]]
        raridade = next(k for k, r in enumerate(RARIDADES) if final["raridade"].startswith(r))  # "Lendário Original" é Lenda também
        return raridade, elementos[0], elementos[1] if len(elementos) > 1 else -1, final["numero"]
    dos_iniciais = [por_id[por_id[i]["forma_adulta"]] for i in INICIAIS]
    outras = sorted((e for e in especies if not e.get("forma_adulta") and e not in dos_iniciais), key=chave)
    return [i for final in dos_iniciais + outras for i in familia(final)]


def numerar(especies):
    """Grava em cada espécie o lugar dela."""
    lugar = {i: k + 1 for k, i in enumerate(ordem(especies))}
    assert len(lugar) == len(especies), "ficou alguém sem lugar no Galetário"
    for e in especies:
        # o campo fica logo depois do número de criação
        campos = {k: v for k, v in e.items() if k not in ("numero", "galetario")}
        numero = e["numero"]
        e.clear()
        e.update({"numero": numero, "galetario": lugar[campos["id"]], **campos})


def main():
    dados = json.loads(ARQUIVO.read_text(encoding="utf-8"))
    if "--tabela" in sys.argv:
        print("| Galetário | Nome | Raridade | Elementos | Nº de criação |\n|---|---|---|---|---|")
        for e in sorted(dados["especies"], key=lambda e: e["galetario"]):
            print(f"| {e['galetario']:03d} | {e['nome']} | {e['raridade'].split()[0]} | {' e '.join(e['elementos'])} | #{e['numero']:03d} |")
        return
    antes = [e.get("galetario") for e in dados["especies"]]
    numerar(dados["especies"])
    if "--conferir" in sys.argv:
        sys.exit(0 if antes == [e["galetario"] for e in dados["especies"]] else "especies.json não está na ordem do Galetário: rode sem --conferir")
    ARQUIVO.write_text(json.dumps(dados, ensure_ascii=False, indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
