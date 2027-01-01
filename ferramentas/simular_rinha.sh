#!/bin/bash
# Mede o equilíbrio com o motor de verdade (SimuladorRinha, nos testes do mod), sem abrir o Minecraft.
#   ferramentas/simular_rinha.sh torneio [n] [quem]  a grande simulação: cada galeto contra todos os outros em duelo (com e sem a passiva),
#                                               no mato e em 3 contra 3; sai uma linha por galeto, com ponto e vírgula, para planilha
#   ferramentas/simular_rinha.sh especies [n]   1 contra 1 entre todas: vitórias, rodadas e lutas de 1 rodada
#   ferramentas/simular_rinha.sh elementos [n]  quanto vale cada elemento contra o elenco de hoje (o mesmo galeto com um de cada vez)
#   ferramentas/simular_rinha.sh golpes [n]     quanto a chance de vitória muda se a primeira ação for cada golpe
#   ferramentas/simular_rinha.sh bando [n]      o mesmo em 3 contra 3
#   ferramentas/simular_rinha.sh indomado [n]   o jogador contra cada indomado com a IA do jogo (hábitos)
#   ferramentas/simular_rinha.sh mestre [n]     um bando sorteado contra o trio de cada Mestre, com e sem a troca
#   ferramentas/simular_rinha.sh noite [n]      contra os trios da Noite dos Mestres: bando sorteado e time escolhido
#   ferramentas/simular_rinha.sh escada [n]     um time razoável contra o trio de cada degrau da escada do galinheiro
#   ferramentas/simular_rinha.sh facanhas [n]   em quantas vitórias cada façanha do nome de guerra acontece
#   ferramentas/simular_rinha.sh compadres [n]  quanto o golpe de um compadre muda a chance de cada espécie
#   ferramentas/simular_rinha.sh itens [n] [id] pontos de vitória que cada comida, marmita e adereço dá (n = 300 leva uns 5 minutos)
#   ferramentas/simular_rinha.sh laco [n]       um Caipira contra os que não são, com e sem o Laço do Ninho
#   ferramentas/simular_rinha.sh sangue [n]     quanto o Sangue de quem cria no ninho pesa contra um do mato
#   ferramentas/simular_rinha.sh chefes [n] [quem]  a Lenda, os Donos do Pedaço e a casa: bando comum e bando escolhido
# NIVEL=12 muda o nível (padrão 50); FICHA="vagalo:60/55/15/45/50/145;taturico:…" experimenta outros atributos (Vigor, Ataque Físico, Mágico, Defesa Física, Mágica, Agilidade) no modo torneio sem mexer nos dados. CLASSE=0 ou 1 limita a força do golpe de compadre no modo compadres. n = lutas por par (30 a 40 já dá resultado estável em cerca de 1 minuto).
# Precisa do Java 25 no JAVA_HOME, como o resto do projeto.
set -e
cd "$(dirname "$0")/../galetocraft"
CPF=build/simulador-classpath.txt
bash gradlew --no-daemon --no-configuration-cache -q testClasses
if [ ! -s $CPF ] || [ build.gradle -nt $CPF ] || [ gradle.properties -nt $CPF ]; then
	INI=$(mktemp --suffix=.gradle)
	cat > "$INI" <<'G'
allprojects { afterEvaluate {
	tasks.register('imprimirClasspath') { doLast { new File(buildDir, 'simulador-classpath.txt').text = sourceSets.test.runtimeClasspath.asPath } }
} }
G
	bash gradlew --no-daemon --no-configuration-cache -q -I "$INI" imprimirClasspath
	rm -f "$INI"
fi
TMP=$(mktemp -d); CP=$(cat $CPF)
cd "$TMP" # o Minecraft cria uma pasta logs/ onde é chamado
"${JAVA_HOME:+$JAVA_HOME/bin/}java" ${NIVEL:+-Dnivel=$NIVEL} ${CLASSE:+-Dclasse=$CLASSE} ${FICHA:+"-Dficha=$FICHA"} -cp "$CP" br.galetocraft.rinha.SimuladorRinha "$@" 2>&1 \
	| sed -u "s/^.*\[STDOUT\]: //" | grep -vE "SLF4J|WARN|INFO|^WARNING"
rm -rf "$TMP"
