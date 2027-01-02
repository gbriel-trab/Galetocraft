package br.galetocraft;

import br.galetocraft.captura.EventosTreinador;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.mundo.SemBichos;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Encontros;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ponto de entrada do mod (lado comum: servidor e cliente). */
public class GaletocraftMod implements ModInitializer {
	public static final String MOD_ID = "galetocraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String caminho) {
		return Identifier.fromNamespaceAndPath(MOD_ID, caminho);
	}

	@Override
	public void onInitialize() {
		ModEntidades.registrar();
		ModItens.registrar();
		ModSons.registrar();
		ModRegras.registrar();

		// dados salvos do jogador (registrados antes de qualquer mundo carregar)
		PenaDoJogador.registrar();
		Preferencias.registrar();
		br.galetocraft.jogador.AjustesDoMundo.registrar();
		Recados.registrar();
		Plumas.registrar();
		br.galetocraft.rinha.Estandarte.registrar();
		br.galetocraft.rinha.Trofeus.registrar();

		// dados do banco vigente (espécies, golpes, regras) e o habitat de cada espécie
		DadosGaletocraft.get();
		HabitatGaletos.registrar(ModEntidades.GALOS);

		// Pena de Captura, equipe do treinador e /galetos
		EventosTreinador.registrar();
		br.galetocraft.captura.CoisasDoMato.registrar();

		// Rinha: arremessar o galeto (tecla R) num selvagem abre o combate por turnos
		GerenciadorRinhas.registrar();
		br.galetocraft.itens.Itens.registrar();
		br.galetocraft.itens.Uteis.registrar();
		br.galetocraft.itens.Premios.registrar();
		// Mestres Elementais: surgem pelo habitat e ensinam golpes em treino
		Mestres.registrar();
		// só galetos: nenhum bicho do próprio Minecraft
		SemBichos.registrar();
		Caderneta.registrar();
		br.galetocraft.meta.Caminhos.registrar();

		// Cada parte do jogo registra o que é dela (blocos, criaturas, pacotes, avisos). A ordem não importa.
		// ---- mundo: visitas, cantos e vozes ----
		br.galetocraft.mundo.Dia.registrar();
		br.galetocraft.mundo.LuaCheia.registrar();
		PenaDourada.registrar();
		CantoRaro.registrar();
		br.galetocraft.mundo.GaloDoTelhado.registrar();
		Visitas.registrar();
		Encontros.registrar();
		br.galetocraft.evento.encantado.Encantados.registrar();
		br.galetocraft.terra.Terras.registrar();
		br.galetocraft.terra.Maravilhas.registrar();
		br.galetocraft.terra.CasasDosMestres.registrar();
		br.galetocraft.guia.Guia.registrar();

		// ---- sobrevivência: despojos, bravos, ninhos, milho e a trilha ----
		br.galetocraft.mato.VidaNoMato.registrar();

		// ---- depois da Rinha: rival, nome de guerra, XP do Bando ----
		br.galetocraft.rinha.ParticulasRinha.registrar();
		br.galetocraft.efeito.Miudos.registrar();
		br.galetocraft.rinha.XpBando.registrar();
		br.galetocraft.rival.Rivais.registrar();
		br.galetocraft.captura.NomeDeGuerra.registrar();
		br.galetocraft.captura.Renomear.registrar();
		br.galetocraft.meta.Cartelas.registrar();

		// ---- Mestres: fogueira e galista de passagem ----
		br.galetocraft.galista.Galistas.registrar();

		// ---- Bando: bandos prontos e a Pena que renasce ----

		// ---- casa: poleiro, colo e montaria ----
		PoleiroBlock.registrar();
		br.galetocraft.cura.CuradorBlock.registrar();
		br.galetocraft.regiao.MarcoBlock.registrar();
		br.galetocraft.cura.Saude.registrar();
		br.galetocraft.casa.Saudade.registrar();
		br.galetocraft.casa.ColoEMontaria.registrar();
		br.galetocraft.casa.RedeBlock.registrar();
		br.galetocraft.ninho.NinhoDeChocoBlock.registrar();
		br.galetocraft.balanca.Balanca.registrar();
		br.galetocraft.corrida.Corrida.registrar();
		br.galetocraft.rasgado.Rasgado.registrar();
		br.galetocraft.foto.Estudio.registrar();

		// ---- trabalho: os postos da base ----
		br.galetocraft.trabalho.base.Postos.registrar();
		br.galetocraft.trabalho.base.PostosDaBase.registrar();
		br.galetocraft.trabalho.obraprima.ObraPrima.registrar();
		br.galetocraft.efeito.EfeitoNoLugar.registrar();
		br.galetocraft.trabalho.base.Turma.registrar();
		br.galetocraft.trabalho.area.AreaNaTela.registrar();
		br.galetocraft.trabalho.companheiro.Companheiro.registrar();
		br.galetocraft.trabalho.Tombo.registrar();
		br.galetocraft.trabalho.obra.Prancheta.registrar();

		// ---- desafios: cadeira, Noite dos Mestres, escada, espantalho e Copa ----
		br.galetocraft.mestre.Cadeiras.registrar();
		br.galetocraft.mestre.NoiteDosMestres.registrar();
		br.galetocraft.mestre.Historia.registrar();
		br.galetocraft.desafio.Escada.registrar();
		br.galetocraft.desafio.Espantalhos.registrar();
		br.galetocraft.desafio.Copa.registrar();

		// ---- festa: estreia, bandinha e arquibancada ----
		br.galetocraft.estreia.Estreia.registrar();

		// ---- laços: compadres, de volta ao mato e troca ----
		br.galetocraft.lacos.Compadres.registrar();
		br.galetocraft.lacos.Mato.registrar();
		br.galetocraft.lacos.Redutos.registrar();
		br.galetocraft.lacos.Troca.registrar();

		// ---- chefes: os Donos do Pedaço ----
		br.galetocraft.chefe.Donos.registrar();
		br.galetocraft.chefe.Chefoes.registrar();
		br.galetocraft.chefe.CasaDaMata.registrar();
		br.galetocraft.registro.EnfeitesDoDia.registrar();
		br.galetocraft.chefe.Ruinas.registrar();
		br.galetocraft.chefe.Mutirao.registrar();
		br.galetocraft.chefe.Insone.registrar();
		br.galetocraft.evento.Revoada.registrar();
		br.galetocraft.evento.Trio.registrar();
		br.galetocraft.evento.Canto.registrar();
		br.galetocraft.chefe.VelhoDoFim.registrar();

		// ---- gente: comércio, vilas e os lugares do mapa ----
		br.galetocraft.comercio.Comercio.registrar();
		br.galetocraft.vila.Vilas.registrar();
		br.galetocraft.mapa.Lugares.registrar();

		// depois de todos os blocos e itens: o que as lojas vendem e a aba do modo criativo
		br.galetocraft.comercio.DadosComercio.get();
		ModBlocos.registrar();

		LOGGER.info("Galetocraft carregado: {} galos prontos!", ModEntidades.GALOS.size());
	}
}
