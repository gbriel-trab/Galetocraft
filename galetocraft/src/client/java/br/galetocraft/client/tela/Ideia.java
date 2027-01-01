package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.foto.Quadrinho;
import br.galetocraft.client.mapa.Radar;
import br.galetocraft.client.mapa.Rumo;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.Fundos;
import br.galetocraft.foto.Pose;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.meta.Caminhos.Resposta;
import br.galetocraft.meta.Proximo;
import br.galetocraft.mato.NinhoDoMatoBlock;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.NinhoDeChocoBlock;
import br.galetocraft.ninho.Ovo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Uma ideia do {@link Compadre} em desenho: a terra em que ela acontece, o que ele aponta com o bico e, se há um lugar certo, o caminho
 * até lá. O que a pessoa ainda não sabe continua sem se mostrar: de uma espécie que ela não encontrou, só o vulto.
 *
 * @param quadro  a terra, com quem está nela
 * @param coisa   o que ele aponta, se não é ninguém do quadro
 * @param caminho aonde as penas douradas levam; null = não há um lugar só
 * @param procura o servidor ainda está procurando o lugar
 * @param abre    a tela em que isto se faz, se não é lá fora
 */
record Ideia(Agora.Passo passo, Quadrinho quadro, @Nullable Coisa coisa, @Nullable Caminho caminho, boolean procura, @Nullable Supplier<Screen> abre) {
	/** O meio do que ele aponta e o chão da terra pintada, contados na foto inteira ({@link br.galetocraft.client.foto.Revelar}). */
	static final int MEIO = 119, CHAO = 110;
	/** A caixa em que cabe um galeto apontado, e onde pisa uma pessoa: mais perto de quem olha, só do joelho para cima. */
	private static final int LARGO = 76, ALTO = 64, PERTO = 142;
	/** O papel com um sinal desenhado. */
	private static final int PAPEL = 40, SINAL = 32;

	/** @param pe onde fica o chão, na tela */
	interface Coisa {
		void desenhar(GuiGraphics g, Font font, int x, int pe);
	}

	/** @param seguir marca o lugar no mapa */
	record Caminho(Vec3 onde, Component nome, Runnable seguir) {}

	static Ideia de(LocalPlayer eu, Proximo.Caminho c, Proximo qual) {
		final Rascunho r = new Rascunho(eu, Agora.passo(eu, c, qual));
		switch (qual) {
			case INICIAL -> r.iniciais();
			case RINHA -> r.doMato(Agora.porPerto(null), () -> r.sinal("rinha/galo"));
			case AJUDA -> r.sinal("trabalho/" + Dupla.Convite.de(eu).t().id());
			case BANDO -> r.bando();
			case POLEIRO -> r.noPoleiro(PoleiroBlock.POLEIRO);
			case VILA -> r.vila(Agora.vilaPerto(eu), Agora.lugar(eu, l -> l.tipo().equals("vila")));
			case MESTRE, PLUMAS -> r.mestre();
			case NOITE -> {
				r.hora = Foto.Hora.NOITE;
				r.coisa = Ideia::leque;
				r.abre = r.passo.abre();
			}
			case DONO -> r.dono();
			case GALETARIO -> r.falta(Agora.quemFalta(eu));
			case ESCADA -> r.item(EscadaBlock.ESCADA);
			case LENDA -> {
				r.fundo = "selva";
				r.hora = Foto.Hora.NOITE;
				DadosGaletocraft.get().especies().forEach(e -> {
					if (Regras.lendario(e.raridade()))
						r.galeto(e.id());
				});
			}
			case FESTA -> {
				r.item(Items.FIREWORK_ROCKET);
				r.abre = r.passo.abre() == null ? TelaCaderneta::new : r.passo.abre();
			}
			case POVO -> r.vila(Agora.povo(eu), null);
			case FOTO -> {
				r.item(ModItens.MAQUINA_EMPRESTADA);
				r.abre = r.passo.abre();
			}
			case NINHO -> r.item(NinhoDoMatoBlock.BLOCO);
			case NINHADA -> {
				r.item(NinhoDeChocoBlock.BLOCO);
				final Ovo pronto = Ninhada.pronto(eu);
				if (pronto != null)
					r.lugar(Agora.lugar(eu, l -> l.tipo().equals("ninho") && l.onde().equals(pronto.onde().orElseThrow().pos())));
			}
			case BASE -> r.noPoleiro(PostosDaBase.ESTACA);
			case PEDIDO -> {
				r.sinal("mapa/lugar_pedido");
				final Lugar pegou = Agora.lugar(eu, l -> l.tipo().equals("pedido"));
				r.lugar(pegou != null ? pegou : Agora.lugar(eu, l -> l.tipo().equals("vila")));
			}
			case REGIAO -> {
				r.item(Items.FILLED_MAP);
				r.abre = r.passo.abre();
			}
			case VIAGEM -> r.noPoleiro(Items.BUNDLE);
			case OBRA -> {
				r.item(PostosDaBase.PRANCHETA);
				r.abre = r.passo.abre();
			}
		}
		return new Ideia(r.passo, new Quadrinho(r.fundo, r.hora, List.copyOf(r.quem)), r.coisa, r.caminho, r.procura, r.abre);
	}

	/** A ideia enquanto se monta: começa pela terra em que a pessoa está, na hora de agora. */
	private static final class Rascunho {
		private final LocalPlayer eu;
		private final Agora.Passo passo;
		private final List<Quadrinho.Quem> quem = new ArrayList<>();
		private String fundo;
		private Foto.Hora hora;
		private @Nullable Coisa coisa;
		private @Nullable Caminho caminho;
		private boolean procura;
		private @Nullable Supplier<Screen> abre;

		Rascunho(LocalPlayer eu, Agora.Passo passo) {
			this.eu = eu;
			this.passo = passo;
			this.fundo = Fundos.de(eu.level().getBiome(eu.blockPosition()));
			this.hora = Foto.Hora.de(eu.level().getDayTime());
		}

		void item(ItemLike oQue) {
			final ItemStack item = new ItemStack(oQue);
			coisa = (g, font, x, pe) -> {
				sombra(g, x, pe, 17);
				g.pose().pushMatrix();
				g.pose().translate(x - 20, pe - 37);
				g.pose().scale(2.5f, 2.5f);
				g.renderItem(item, 0, 0);
				g.pose().popMatrix();
			};
		}

		void sinal(String sprite) {
			coisa = (g, font, x, pe) -> {
				final int x0 = x - PAPEL / 2, y0 = pe - PAPEL - 9;
				g.fill(x0 + 2, y0 + 2, x0 + PAPEL + 2, y0 + PAPEL + 2, 0x48000000);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), x0, y0, PAPEL, PAPEL);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id(sprite), x - SINAL / 2, y0 + (PAPEL - SINAL) / 2 + 1, SINAL, SINAL);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("tachinha"), x - 4, y0 - 3, 8, 8);
			};
		}

		/** Um galeto olhando para o compadre; de quem a pessoa nunca encontrou, o vulto. */
		void galeto(String especie) {
			galeto(especie, Descobertas.de(eu).conhecimento(especie) == Conhecimento.DESCONHECIDA);
		}

		private void galeto(String especie, boolean vulto) {
			quem.add(Quadrinho.galeto(especie, Pose.OLHANDO, MEIO, CHAO + 1, LARGO, ALTO, true, vulto));
			if (vulto)
				coisa = Ideia::quemSera;
		}

		/** Os oito de quem se escolhe o primeiro, juntos como numa foto de turma. */
		void iniciais() {
			fundo = "campo";
			hora = Foto.Hora.DIA;
			final List<Especie> todos = EscolhaInicial.iniciais().stream().filter(EscolhaInicial::disponivel).toList();
			for (int i = 0; i < todos.size(); i++) // os quatro de trás primeiro
				quem.add(Quadrinho.galeto(todos.get(i).id(), Pose.OLHANDO, 22 + 39 * (i % 4), i < 4 ? 85 : 117, 46, i < 4 ? 38 : 43, i % 4 > 1, false));
			abre = passo.abre();
		}

		/** @param senao não há ninguém do mato por perto */
		void doMato(Radar.@Nullable Visto v, Runnable senao) {
			if (v == null) {
				senao.run();
				return;
			}
			galeto(v.especie.id());
			caminho = new Caminho(v.quem.position(), NivelNaMira.nome(v.especie.id()), () -> Rumo.seguir(v));
		}

		/** Quem está no Plantel vem primeiro; se não há ninguém, um do mato, ou a terra de um que ela conhece. */
		void bando() {
			final List<EquipeTreinador.Guardado> plantel = EquipeTreinador.de(eu).reservas();
			if (!plantel.isEmpty()) {
				galeto(plantel.getFirst().especie(), false);
				abre = passo.abre();
				return;
			}
			doMato(Agora.porPerto(null), () -> {
				final Especie e = Agora.quemFalta(eu);
				if (e == null)
					item(ModItens.PENA_CAPTURA);
				else
					mora(e);
			});
		}

		void falta(@Nullable Especie e) {
			if (e != null) {
				doMato(Agora.porPerto(e.id()), () -> mora(e));
				return;
			}
			final List<Especie> faltam = new ArrayList<>();
			for (Especie x : DadosGaletocraft.get().especies())
				if (Descobertas.de(eu).conhecimento(x.id()) != Conhecimento.CAPTURADA && !Regras.lendario(x.raridade()))
					faltam.add(x);
			if (!faltam.isEmpty())
				galeto(faltam.get(Agora.vezDoDia(eu, faltam.size())).id());
		}

		/** A terra mais perto em que esta espécie mora. */
		private void mora(Especie e) {
			galeto(e.id());
			if (HabitatGaletos.noturno(e.id()))
				hora = Foto.Hora.NOITE;
			la(Agora.terraDe(eu, e.id()), Textos.t("agora.lugar.falta." + Agora.artigo(e), e.nome()));
		}

		/** A resposta do servidor: a terra de lá e o caminho. */
		private void la(@Nullable Resposta r, Component nome) {
			procura = r == null;
			if (r == null || r.onde().isEmpty())
				return;
			fundo = r.terra();
			if (!Agora.aqui(eu, r))
				indicar(r.onde().get(), nome);
		}

		private void indicar(BlockPos onde, Component nome) {
			final BlockPos la = onde.atY(eu.getBlockY());
			caminho = new Caminho(Vec3.atBottomCenterOf(la), nome, () -> Rumo.indicar(eu.level().dimension(), la, nome));
		}

		/** Um lugar que já está no mapa dela. */
		void lugar(@Nullable Lugar l) {
			if (l != null)
				caminho = new Caminho(Vec3.atBottomCenterOf(l.onde()), l.nome(), () -> Rumo.seguir(l));
		}

		void noPoleiro(ItemLike oQue) {
			item(oQue);
			lugar(Agora.lugar(eu, l -> l.tipo().equals("poleiro")));
		}

		void mestre() {
			final Lugar fogueira = Agora.fogueira(eu);
			if (fogueira != null) {
				item(Items.CAMPFIRE);
				lugar(fogueira);
				return;
			}
			final Identifier pluma = GaletocraftMod.id("textures/gui/plumas/em_pe_" + Agora.quemEspera(eu) + ".png");
			coisa = (g, font, x, pe) -> {
				sombra(g, x, pe, 9);
				g.blit(RenderPipelines.GUI_TEXTURED, pluma, x - 14, pe - 61, 0, 0, 28, 62, 28, 62);
			};
			la(Agora.mestre(eu), Textos.t("agora.lugar.mestre"));
		}

		void dono() {
			final Resposta r = Agora.dono(eu);
			if (r == null || r.onde().isEmpty())
				sinal("mapa/lugar_chefe");
			else {
				galeto(r.quem());
				if (HabitatGaletos.noturno(r.quem()))
					hora = Foto.Hora.NOITE;
			}
			la(r, Textos.t("agora.lugar.dono"));
		}

		/**
		 * Alguém da vila, com ela atrás.
		 *
		 * @param falaram a de que ela só ouviu falar, se não há nenhuma por perto
		 */
		void vila(@Nullable Resposta r, @Nullable Lugar falaram) {
			final boolean achou = r != null && r.onde().isPresent();
			quem.add(Quadrinho.pessoa(alguem(achou ? r.terra() : null, achou ? r.onde().get().hashCode() : 0), MEIO, PERTO));
			if (achou || falaram == null)
				la(r, achou ? r.nome() : Component.empty());
			else {
				fundo = "fazenda";
				lugar(falaram);
			}
		}
	}

	/** Uma pessoa adulta deste povo: a mesma vila mostra sempre a mesma. */
	private static String alguem(@Nullable String estilo, int semente) {
		final PovoDoMundo povo = estilo == null ? null : Povos.de(estilo);
		final List<String> l = povo == null ? IntStream.range(0, Oficio.MORADOR.corpos).filter(c -> !NomesDeGente.crianca(Oficio.MORADOR, c)).mapToObj(c -> "morador_" + c).toList()
				: povo.gente().stream().filter(c -> !c.crianca()).map(c -> c.cara().substring(c.cara().indexOf('/') + 1)).toList();
		return l.get(Math.floorMod(HashCommon.murmurHash3(semente), l.size()));
	}

	/** O "?" em cima do vulto. */
	private static void quemSera(GuiGraphics g, Font font, int x, int pe) {
		g.pose().pushMatrix();
		g.pose().translate(x - 5, pe - 38);
		g.pose().scale(2, 2);
		g.drawString(font, "?", 0, 0, Terreiro.DOURADO, true);
		g.pose().popMatrix();
	}

	/** As sete plumas abertas em leque. */
	private static void leque(GuiGraphics g, Font font, int x, int pe) {
		sombra(g, x, pe, 12);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/gui/plumas/leque.png"), x - 45, pe - 46, 0, 0, 90, 47, 90, 47);
	}

	/** A sombra de uma coisa no chão. */
	static void sombra(GuiGraphics g, int x, int pe, int raio) {
		for (int i = -2; i <= 2; i++) {
			final int l = (int) Math.round(raio * Math.sqrt(1 - i * i / 6.3));
			g.fill(x - l, pe + i, x + l, pe + i + 1, 0x4A140C06);
		}
	}
}
