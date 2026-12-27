"""A conta da captura, com os números do próprio jogo (galetocraft_dados/penas.json e habitats.json): quantos galetos vêm em
cada situação e de quantas em quantas horas a Lenda aparece.

Mudou um número? Rode com --gravar: a seção "Captura com a Pena" do BALANCEAMENTO.md é refeita.

Uso: python3 ferramentas/conta_captura.py             (escreve a seção na tela)
     python3 ferramentas/conta_captura.py --gravar    (refaz a seção do BALANCEAMENTO.md)
"""
import json
import random
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
DOCUMENTO = RAIZ / "BALANCEAMENTO.md"
INICIO, FIM = "<!-- captura: gerado por ferramentas/conta_captura.py -->", "<!-- fim: captura -->"

P = json.loads((DADOS / "penas.json").read_text(encoding="utf-8"))
HABITATS = json.loads((DADOS / "habitats.json").read_text(encoding="utf-8"))["especies"]
RARIDADES = {"Caipira": "Comum", "Raçudo": "Raro", "Campeão": "Épico", "Encantado": "Mítico"}
MINUTO, HORA = 1200, 72000    # em ticks


def chance(raridade, nivel_da_pena=1, erros=0, ajuda=0, fosso=0):
    """A mesma soma de captura/ContaDaPena, em parte de 1. Menos que o mínimo, a Pena nem tenta."""
    soma = P["base"][RARIDADES[raridade]] + P["por_nivel_da_pena"] * (nivel_da_pena - 1) + P["por_erro"] * erros + ajuda - fosso
    return min(P["teto"], soma) / 100 if soma >= P["minimo"] else 0


def em_seguida(raridade, nivel_da_pena, ajuda=0, vezes=P["tentativas"], erros=0):
    """A chance de ele vir numa destas tentativas, uma depois da outra."""
    escapa = 1
    for i in range(vezes):
        escapa *= 1 - chance(raridade, nivel_da_pena, erros + i, ajuda)
    return 1 - escapa


def com_a_ultima(raridade, nivel_da_pena):
    """Três no mato e, se ele cismou, a Rinha ganha e a última Pena."""
    return 1 - (1 - em_seguida(raridade, nivel_da_pena)) * (1 - chance(raridade, nivel_da_pena, P["tentativas"], P["ultima_pena"]["soma"]))


def cento(x):
    """Em porcentagem, sem dizer 100% do que não é certo."""
    return f"{min(100 * x, 99 if x < 1 else 100):.0f}%"


def tabela():
    linhas = ["| Galeto | Pena | Uma Pena | As três no mato | Três na Rinha, com o Vigor num quarto | Cismou, venceu a Rinha e usou a última Pena |",
              "|---|--:|--:|--:|--:|--:|"]
    for r in RARIDADES:
        for n in (1, 3, 5):
            linhas.append(f"| {r} | {n} | {cento(chance(r, n))} | {cento(em_seguida(r, n))} | "
                          f"{cento(em_seguida(r, n, P['na_rinha']['vigor_num_quarto']))} | {cento(com_a_ultima(r, n))} |")
    return linhas


def temporais(por_minuto, horas=300000):
    """O relógio do clima do Minecraft: chuva e trovoada andam separadas, e só troveja de verdade quando as duas estão ligadas.
    Uma Lenda por temporal, sorteada a cada minuto. Devolve a parte do tempo que troveja, os temporais a cada 10 h, quanto dura
    cada um, em quantos ela vem e as horas de espera até a metade e até 9 em cada 10 das vezes."""
    dado = random.Random(7)
    chove = troveja = False
    ate_chuva, ate_trovao = dado.randint(12000, 180000), dado.randint(12000, 180000)
    t = juntos = quantos = desde = 0
    veio, esperas = True, []
    while t < horas * HORA:
        passo = min(ate_chuva, ate_trovao, MINUTO - t % MINUTO)
        temporal = chove and troveja
        juntos += passo if temporal else 0
        t, ate_chuva, ate_trovao = t + passo, ate_chuva - passo, ate_trovao - passo
        if temporal and not veio and t % MINUTO == 0 and dado.random() < por_minuto:
            veio = True
            esperas.append((t - desde) / HORA)
            desde = t
        if ate_chuva == 0:
            chove = not chove
            ate_chuva = dado.randint(12000, 24000) if chove else dado.randint(12000, 180000)
        if ate_trovao == 0:
            troveja = not troveja
            ate_trovao = dado.randint(3600, 15600) if troveja else dado.randint(12000, 180000)
        if chove and troveja and not temporal:
            quantos += 1
            veio = False
    vieram = len(esperas)
    esperas.sort()
    return {"tempo": juntos / (horas * HORA), "a_cada_10h": 10 * quantos / horas, "minutos": juntos / quantos / MINUTO,
            "vem_em": vieram / quantos, "metade": esperas[vieram // 2], "quase_todas": esperas[vieram * 9 // 10], "media": sum(esperas) / vieram}


def virgula(x, casas=1):
    return f"{x:.{casas}f}".replace(".", ",")


def secao():
    e, u, r = P["especiais"], P["ultima_pena"], P["na_rinha"]
    chance_da_lenda = HABITATS["quetzalcoco"]["encontro"]["chance_por_minuto"]
    lenda, antes = temporais(chance_da_lenda), temporais(0.002)
    base = ", ".join(f"{nome} {P['base'][chave]}" for nome, chave in RARIDADES.items())
    return [
        "## Captura com a Pena (24/12/2026)",
        "",
        "Pedido do dono: penas \"mais bonitas visualmente e equilibradas na gameplay\". Esta seção está em vigor e é gerada por "
        "`ferramentas/conta_captura.py --gravar`; os números que se podem mudar estão em `galetocraft_dados/penas.json`. A soma aparece só aqui: no jogo não "
        "há porcentagem na mira.",
        "",
        "**O que mudou.** Antes a Pena podia ser usada no mesmo galeto quantas vezes o jogador quisesse, sem espera: todo mundo vinha, era só continuar clicando. "
        f"Agora são {P['tentativas']} tentativas em cada galeto. Cada uma vale alguma coisa, o erro ajuda a próxima, e quem errou as {P['tentativas']} ainda tem a Rinha.",
        "",
        "| A soma, de 10 em 10 | Quanto |",
        "|---|--:|",
        f"| Base, com a Pena no nível 1 | {base} |",
        f"| Cada nível da Pena acima do 1 (sobe a cada {P['especies_por_nivel']} espécies diferentes capturadas) | +{P['por_nivel_da_pena']} |",
        f"| Cada vez que o mesmo galeto já escapou de você hoje | +{P['por_erro']} |",
        f"| Pena especial na hora certa (a de Primeira: +{e['soma_de_primeira']}) | +{e['soma']} |",
        f"| Na Rinha, com o Vigor dele na metade ou menos | +{r['vigor_na_metade']} |",
        f"| Na Rinha, com o Vigor dele num quarto ou menos (vale só o maior) | +{r['vigor_num_quarto']} |",
        f"| Na Rinha, com qualquer estado ruim nele | +{r['estado_ruim']} |",
        f"| Última Pena: ele perdeu a Rinha e está tonto | +{u['soma']} |",
        f"| A cada {P['fosso']['a_cada_niveis']} níveis inteiros que ele tem acima do mais forte do seu Bando | −{P['fosso']['tira']} |",
        "",
        f"A soma nunca passa de {P['teto']}. Com menos de {P['minimo']}, a Pena nem tenta, avisa e não gasta tentativa. Captura certa, sem soma: rival de crista baixa, "
        "estreia do inicial, Lenda vencida e Pena Mestra (menos em Lenda).",
        "",
        "**O que isso dá,** contra um galeto que não é mais forte que o Bando e sem pena especial:",
        "",
        *tabela(),
        "",
        "**Como ler:** a coluna das três no mato já conta que cada erro ajuda a tentativa seguinte. Com uma Pena especial na hora certa, um Encantado e a Pena no nível 1 passam de "
        f"{cento(chance('Encantado'))} para {cento(chance('Encantado', ajuda=e['soma']))} na primeira tentativa.",
        "",
        "### De quantas em quantas horas vem a Lenda",
        "",
        f"O Quetzalcocó aparece com {cento(chance_da_lenda)} de chance por minuto enquanto troveja, para quem está em selva ou montanha e já tem galetos dos seis elementos. "
        f"Contado com o relógio do clima do Minecraft: troveja {virgula(100 * lenda['tempo'])}% do tempo, são {virgula(lenda['a_cada_10h'])} temporais a cada 10 horas de jogo, de {virgula(lenda['minutos'], 0)} "
        f"minutos em média, e ele vem em {10 * lenda['vem_em']:.0f} de cada 10.",
        "",
        "| Chance por minuto de temporal | Metade das vezes, em até | Média | 9 em cada 10 vezes, em até |",
        "|---|--:|--:|--:|",
        f"| 0,2% (como era) | {antes['metade']:.0f} h | {antes['media']:.0f} h | {antes['quase_todas']:.0f} h |",
        f"| **{cento(chance_da_lenda)} (como ficou)** | **{lenda['metade']:.0f} h** | **{lenda['media']:.0f} h** | **{lenda['quase_todas']:.0f} h** |",
        "",
        "São horas de jogo no lugar certo: quem corre para a montanha quando o tempo fecha gasta menos, e quem está longe perde aquele temporal. "
        f"A Pena não pega a Lenda no mato. Quem vence a Rinha contra ela tem {u['segundos_da_lenda']} segundos para usar a Pena, que pega com certeza em qualquer nível. Depois que alguém a captura, ela "
        "não aparece mais naquele mundo.",
        "",
    ]


def main():
    texto = "\n".join(secao())
    if "--gravar" not in sys.argv:
        print(texto)
        return
    doc = DOCUMENTO.read_text(encoding="utf-8")
    if INICIO in doc:
        antes, resto = doc.split(INICIO, 1)
        doc = f"{antes}{INICIO}\n{texto}{FIM}{resto.split(FIM, 1)[1]}"
    else:
        doc = f"{doc.rstrip()}\n\n{INICIO}\n{texto}{FIM}\n"
    DOCUMENTO.write_text(doc, encoding="utf-8")
    print("BALANCEAMENTO.md: seção da captura refeita")


if __name__ == "__main__":
    main()
