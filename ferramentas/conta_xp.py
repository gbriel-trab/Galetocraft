"""A conta da XP do Bando (cartão 15, De grão em grão), com as fórmulas e os dados do próprio jogo: quantas vitórias e
capturas leva cada nível, antes e depois, para quem luta e para quem assiste.

As partes de cada um ficam em galetocraft_dados/xp_bando.json (escrito à mão). Mudou um número num dos dois? Rode com --gravar: a
seção "XP do Bando" no fim do BALANCEAMENTO.md é refeita. O teste XpBandoTest confere as vitórias da tabela com o motor.

Contas contra um Caipira (raridade Comum, 9 em cada 10 encontros), no nível em que o jogo põe o indomado: sorteado pelas
faixas de galetocraft_dados/niveis_do_mato.json, sem olhar o Bando.

Uso: python3 ferramentas/conta_xp.py             (escreve a seção na tela)
     python3 ferramentas/conta_xp.py --niveis    (nível por nível, do 5 ao 100)
     python3 ferramentas/conta_xp.py --gravar    (refaz a seção do BALANCEAMENTO.md)
"""
import json
import math
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
DOCUMENTO = RAIZ / "BALANCEAMENTO.md"
INICIO, FIM = "<!-- xp-do-bando: gerado por ferramentas/conta_xp.py -->", "<!-- fim: xp-do-bando -->"

PARTES = json.loads((DADOS / "xp_bando.json").read_text(encoding="utf-8"))
PROGRESSAO = json.loads((DADOS / "progressao.json").read_text(encoding="utf-8"))
MATO = json.loads((DADOS / "niveis_do_mato.json").read_text(encoding="utf-8"))
TETO = MATO["faixas"][-1]["ate"]
CAIPIRA = MATO["tetos"]["Comum"]  # o que as faixas sorteiam acima dele é sorteado de novo
RARIDADE = PROGRESSAO["xp_rinha"]["fator_raridade"]
TOTAL = {n["nivel"]: n["xp_total"] for n in PROGRESSAO["niveis"]}
ESPECIES = json.loads((DADOS / "especies.json").read_text(encoding="utf-8"))["especies"]
NOME = {"Comum": "Caipira", "Raro": "Raçudo", "Épico": "Campeão", "Mítico": "Encantado", "Lendário": "Lenda"}
VAGAS_BANDO, NA_RINHA = 5, 3
# Cartela do terreiro: no ensaio com o motor (23/12/2026, 3000 Rinhas por Bando), quem mira nas metas fecha uma a cada 2 lutas, mais
# ou menos (1,7 a 2,1); quem repete sempre o melhor golpe, sem olhar para ela, quase nunca fecha. A tabela fica no meio.
LUTAS_POR_CARTELA = 3


def vitoria(nivel_indomado, maior, fator=1.0):
    """Regras.xpRinha: floor((25 + 15·o maior dos dois níveis) · raridade · C), com C entre 0,5 e 1,5 conforme a diferença de nível."""
    c = max(0.5, min(1.5, 1 + 0.03 * (nivel_indomado - maior)))
    return parte(math.floor((25 + 15 * max(nivel_indomado, maior)) * fator * c + 1e-9), PARTES["vitoria"])


def repetida(nivel_indomado, maior):
    """XpBando.captura de espécie repetida: uma parte da conta que só olha o nível dele (Regras.xpCapturaRepetida, C a partir de 0,25)."""
    c = max(0.25, min(1.5, 1 + 0.03 * (nivel_indomado - maior)))
    return parte(math.floor((25 + 15 * nivel_indomado) * c + 1e-9), PARTES["vitoria"], PARTES["captura_repetida"])


def parte(xp, *fracoes):
    """PartilhaXp.parte, uma vez para cada fração."""
    for f in fracoes:
        xp = 0 if f <= 0 or xp <= 0 else max(1, math.floor(xp * f + 1e-9))
    return xp


def media(maior, *fracoes, acima=100, conta=vitoria):
    """O que um encontro rende em média, pelo sorteio do mato, para quem só enfrenta até {acima} níveis acima do seu."""
    soma = peso = 0.0
    for f in MATO["faixas"]:
        cada = f["chance"] / (f["ate"] - f["de"] + 1)
        for n in range(f["de"], min(f["ate"], CAIPIRA) + 1):
            if n <= maior + acima:
                soma += cada * parte(conta(n, maior), *fracoes)
                peso += cada
    return soma / peso


def nivel(xp):
    n = 1
    while n < 100 and xp >= TOTAL[n + 1]:
        n += 1
    return n


def quantos(de, ate, *fracoes, acima=100, conta=vitoria):
    """Quantos encontros levam um galeto do nível {de} ao {ate}, num Bando do nível dele (None = nunca chega)."""
    if any(f <= 0 for f in fracoes):
        return None
    xp, n = TOTAL[de], 0
    while xp < TOTAL[ate]:
        xp += media(nivel(xp), *fracoes, acima=acima, conta=conta)
        n += 1
    return n


def com_cartela(de, ate):
    """No mato, vencendo quem vier e fechando uma cartela a cada LUTAS_POR_CARTELA: ela paga a vitória contra um Caipira do nível do mais forte."""
    xp, n = TOTAL[de], 0
    while xp < TOTAL[ate]:
        xp += media(nivel(xp), 1.0) + vitoria(nivel(xp), nivel(xp)) / LUTAS_POR_CARTELA
        n += 1
    return n


def contra_iguais(de, ate):
    """O mesmo, contra um Caipira sempre do nível do mais forte do Bando: cada um dos que um Mestre ou um galista traz."""
    xp, n = TOTAL[de], 0
    while xp < TOTAL[ate]:
        xp += vitoria(nivel(xp), nivel(xp))
        n += 1
    return n


def juntos(ate, comeco=5):
    """O mesmo galeto luta sempre, até o nível {ate}: quantas vitórias, e em que nível fica quem só assistiu a todas."""
    luta, assiste, n = TOTAL[comeco], TOTAL[comeco], 0
    while luta < TOTAL[ate]:
        maior = nivel(luta)
        luta += media(maior, PARTES["lutou"])
        assiste += media(maior, PARTES["assistiu"])
        n += 1
    return n, nivel(assiste)


def alcancar(novo, bando, ate, fracao):
    """Um novato no Bando de um galeto do nível {bando}: quantas vitórias do outro o levam do nível {novo} ao {ate}."""
    xp, n = TOTAL[novo], 0
    while xp < TOTAL[ate]:
        xp += media(bando, fracao)
        n += 1
    return n


def faixas_do_mato():
    """"do 1 ao 10, 40%; do 11 ao 20, 30%..." """
    cabem = [(f["de"], min(f["ate"], CAIPIRA), f["chance"] * (min(f["ate"], CAIPIRA) - f["de"] + 1) / (f["ate"] - f["de"] + 1))
             for f in MATO["faixas"] if f["de"] <= CAIPIRA]
    total = sum(c for _, _, c in cabem)
    return "; ".join(f"do {de} ao {ate}, {pct(c / total)}" for de, ate, c in cabem)


def num(x):
    """Do jeito que se escreve em português: 1.180, 39,5, 3 (sem casa decimal sobrando)."""
    if x is None:
        return "nunca"
    return f"{x:,}".replace(",", ".") if isinstance(x, int) else f"{round(x, 2):g}".replace(".", ",")


def pct(f):
    return f"{f * 100:g}%".replace(".", ",")


def tabela(faixas):
    lutou, assistiu = PARTES["lutou"], PARTES["assistiu"]
    linhas = ["| Do nível | XP que falta | Vitórias de quem luta | Vitórias de quem assiste | Capturas repetidas, quem lutou | Capturas repetidas, quem assistiu |",
              "|---|--:|--:|--:|--:|--:|"]
    for de, ate in faixas:
        linhas.append(f"| {de} ao {ate} | {num(TOTAL[ate] - TOTAL[de])} | {num(quantos(de, ate, lutou))} | {num(quantos(de, ate, assistiu))} | "
                      f"{num(quantos(de, ate, lutou, conta=repetida))} | {num(quantos(de, ate, assistiu, conta=repetida))} |")
    return linhas


def secao():
    lutou, assistiu, nova, repete, amigo = (PARTES[k] for k in ("lutou", "assistiu", "captura_nova", "captura_repetida", "amigo"))
    por_raridade = {}
    for e in ESPECIES:
        r = "Lendário" if e["raridade"].startswith("Lendário") else e["raridade"]
        por_raridade[r] = por_raridade.get(r, 0) + 1
    todas = sum(q * RARIDADE[r] for r, q in por_raridade.items()) * nova
    ate50 = quantos(5, 50, lutou)
    um = lutou + (VAGAS_BANDO - 1) * assistiu
    tres = NA_RINHA * lutou + (VAGAS_BANDO - NA_RINHA) * assistiu
    faixas = [(n, n + 5) for n in range(5, 50, 5)] + [(n, n + 10) for n in range(50, 100, 10)] + [(5, 50), (5, 100)]

    linhas = [
        "## XP do Bando (31/12/2026)",
        "",
        "Conta do cartão 15, *De grão em grão* (`estudos/feedback_jogadores/ESTUDO.md`): quantas vitórias e capturas leva cada nível, antes e depois. "
        "Esta seção está em vigor e é gerada por `ferramentas/conta_xp.py --gravar`; os números que se podem mudar estão em "
        "`galetocraft_dados/xp_bando.json`.",
        "",
        f"**Subir de nível ficou {num(PARTES['vitoria'])} vezes mais fácil (31/12/2026, 0.21.0, pedido do dono: \"o xp está muito difícil de ganhar\").** Toda vitória, captura e cartela paga "
        f"{num(PARTES['vitoria'])} vezes o que pagava. A curva dos níveis é a mesma, e nenhum galeto que já existe muda de nível. Captura repetida passou de 25% para {pct(PARTES['captura_repetida'])}, "
        f"e trabalhar também ensina: cada serviço, na base ou ao lado da pessoa, vale {pct(PARTES['servico'])} da vitória contra um Caipira do nível dele. Cem blocos, uma vitória.",
        "",
        "**Pagar melhor no mato (24/12/2026, resposta do dono).** A vitória vale pelo nível do seu galeto, e não mais pelo de quem ele venceu: contra alguém do "
        f"mesmo nível nada mudou; contra alguém bem mais fraco ela paga a metade disso, em vez de quase nada. Um nível 100 que vence um Caipira do {TETO} ganha "
        f"{num(vitoria(TETO, 100))} de XP. E um trio paga os três: cada galeto que o Mestre, o galista ou o espantalho traz conta "
        "como uma vitória, como a Têmpera já contava. A conta: `(25 + 15 × o maior dos dois níveis) × raridade × ajuste × " + num(PARTES["vitoria"]) + "`, com o ajuste de 0,5 (17 níveis ou mais abaixo) a 1,5 "
        "(17 ou mais acima).",
        "",
        "| Quem | Antes | Agora |",
        "|---|---|---|",
        f"| Entrou em campo e venceu | 100% da vitória | {pct(lutou)} |",
        f"| Ficou de fora, no Bando | nada | {pct(assistiu)} (o jogador pode desligar) |",
        f"| Captura de espécie nova no Galetário | nada | {pct(nova)} de uma vitória contra aquele galeto |",
        f"| Captura de espécie repetida | nada | {pct(repete)} de uma conta menor, que só olha o nível dele |",
        f"| Um serviço, na base ou ao lado da pessoa | nada | {pct(PARTES['servico'])} da vitória contra um Caipira do nível dele |",
        "",
        f"Na captura vale a mesma divisão: quem lutou leva o valor cheio e o resto do Bando {pct(assistiu)} dele. Fora da Rinha, o primeiro do Bando conta "
        f"como quem lutou. O recém-capturado e quem está na Caixa não ganham. O amigo na arquibancada leva {pct(amigo)} da vitória, até o que ganharia vencendo um "
        "Caipira do nível do mais forte dele.",
        "",
        "A captura repetida não usa a conta da vitória porque não custa luta nenhuma: com ela, passar a Pena em galeto fraco seria o melhor treino do jogo.",
        "",
        f"**Como ler:** vitórias ou capturas contra um Caipira do nível que o jogo sorteia ({faixas_do_mato()}), na média das faixas e vencendo todas. Raçudo vale "
        f"{num(RARIDADE['Raro'])} vez, Campeão {num(RARIDADE['Épico'])}, Encantado {num(RARIDADE['Mítico'])} e Lenda {num(RARIDADE['Lendário'])}. "
        "Captura de espécie nova conta como uma vitória. **Antes** do cartão 15, quem assiste nunca subia, e captura não dava XP a ninguém.",
        "",
        *tabela(faixas),
        "",
        "**O Bando andando junto.** Todos começam no nível 5 e o mesmo galeto luta sempre:",
        "",
        "| Quem luta chega ao nível | Vitórias | Quem só assistiu, antes | Quem só assistiu, agora |",
        "|---|--:|--:|--:|",
    ]
    for ate in (10, 20, 30, 40, 50, 75, 100):
        n, fica = juntos(ate)
        linhas.append(f"| {ate} | {num(n)} | 5 | {fica} |")
    linhas += [
        "",
        f"### O teto do mato: {CAIPIRA} para o Caipira, até {TETO} para os mais raros",
        "",
        f"O nível do mato não acompanha mais o Bando: é sorteado, e o alto é raro. Quem está começando sobe depressa se vencer alguém mais forte. O Caipira nunca passa "
        f"do {CAIPIRA}; o Raçudo vai até o {MATO['tetos']['Raro']}, o Campeão até o {MATO['tetos']['Épico']} e o Encantado até o {MATO['tetos']['Mítico']}. As contas daqui são só contra "
        "Caipiras: quem já passou deles sobe mais depressa com os raros e os Mestres, mas a vitória contra o mais fraco ainda vale pelo menos a metade da de um igual.",
        "",
        f"A cartela paga a cada um do Bando a vitória contra um Caipira do nível do mais forte. A terceira coluna supõe uma cartela a cada {LUTAS_POR_CARTELA} lutas. "
        "No ensaio com o motor, quem mira nas metas fecha uma a cada 2; quem repete sempre o melhor golpe, sem olhar para ela, quase nunca fecha. "
        "As outras colunas, e as tabelas de cima, não contam a cartela.",
        "",
        "| Do nível | No mato, vencendo quem vier | No mato, só contra quem está até 5 níveis acima | No mato, vencendo quem vier, com a cartela | Contra alguém sempre do seu nível |",
        "|---|--:|--:|--:|--:|",
        *(f"| {de} ao {ate} | {num(quantos(de, ate, 1.0))} | {num(quantos(de, ate, 1.0, acima=5))} | {num(com_cartela(de, ate))} | {num(contra_iguais(de, ate))} |"
          for de, ate in [(5, 10), *((n, n + 10) for n in range(10, 100, 10)), (5, 50), (50, 100)]),
        "",
        f"A última coluna conta galetos vencidos, e é a dos adversários que acompanham o jogador: o Mestre (no nível do mais forte do Bando) e a cadeira de macarrão (uma "
        f"vez por noite, cada Mestre) trazem três por Rinha; o espantalho de um amigo, o trio dele, uma vez por dia; o galista, dois, na média dos três primeiros. Do 5 ao 50 "
        f"são {num(math.ceil(contra_iguais(5, 50) / 3))} Rinhas contra trios, e do 50 ao 100, {num(math.ceil(contra_iguais(50, 100) / 3))}. "
        f"A exceção do mato é a Lenda, sempre no {MATO['lenda']}: vencê-la vale {num(vitoria(MATO['lenda'], TETO, RARIDADE['Lendário']))} "
        f"de XP para quem está no {TETO}, contra {num(vitoria(TETO, TETO))} de um Caipira do {TETO}.",
        "",
        "### Por que esses valores",
        "",
        f"- **Quem luta leva a vitória inteira.** O {pct(lutou)} não mudou; o que mudou é que ninguém do Bando fica parado.",
        f"- **Somando o Bando inteiro, cada vitória rende no máximo {num(float(um))} vezes o que rendia,** e só quando um galeto luta sozinho. "
        f"Com três em campo, {num(round(tres / NA_RINHA, 1))} vez.",
        f"- **Trocar para dar XP já existia e continua melhor.** Um galeto do nível 5 no Bando de um nível 50 chega ao 30 em {num(alcancar(5, 50, 30, lutou))} "
        f"vitórias entrando em campo uma vez por Rinha (como antes) e em {num(alcancar(5, 50, 30, assistiu))} só assistindo.",
        "- **Captura não soma, troca.** O capturado sai do mundo e o vencido corre para o mato: cada indomado rende uma vitória ou uma captura, nunca as duas. "
        f"Do 5 ao 50 só capturando repetidos seriam {num(quantos(5, 50, lutou, conta=repetida))} capturas, contra {num(ate50)} vitórias.",
        f"- **Espécie nova acaba.** As {len(ESPECIES)} espécies juntas valem umas {round(todas)} vitórias contra Caipira, {round(100 * todas / ate50)}% do caminho do 5 ao 50, "
        "uma vez só por jogador.",
        "- **Fora da Rinha não há bônus de azarão.** A conta usa o nível mais alto do Bando, e não o do primeiro: sem isso, um galeto fraco na frente levaria "
        "1,5 vez a XP por uma captura sem luta nenhuma.",
        "- **Quem não paga continua não pagando:** Rinha de nível fixo e desafio sem XP não dão nada a ninguém, nem a quem assiste.",
        "",
    ]
    return linhas


def main():
    if "--niveis" in sys.argv:
        print("\n".join(tabela([(n, n + 1) for n in range(5, 100)])))
        return
    texto = "\n".join(secao())
    if "--gravar" not in sys.argv:
        print(texto)
        return
    doc = DOCUMENTO.read_text(encoding="utf-8")
    depois = doc.split(FIM, 1)[1] if FIM in doc else ""    # outras contas, escritas à mão
    if INICIO in doc:
        doc = doc[:doc.index(INICIO)]
    DOCUMENTO.write_text(f"{doc.rstrip()}\n\n{INICIO}\n{texto}{FIM}{depois or chr(10)}", encoding="utf-8")
    print("BALANCEAMENTO.md: seção da XP do Bando refeita")


if __name__ == "__main__":
    main()
