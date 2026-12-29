package br.galetocraft.vila;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.Papo;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.itens.Itens;
import br.galetocraft.lacos.Mato;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O papel do quadro que pede um filhote de ninho: a vila diz a espécie e, às vezes, o que ele precisa ter. Quem o leva é pago em Grãos,
 * mais por mais gerações de ninho, e o filhote passa a morar no poleiro de lá, com o nome que tem.
 *
 * @param atributo o que ele precisa ter de {@link Numeros#sangue} para cima ({@code Atributo#ordinal}), ou −1
 * @param quem     quem pediu
 * @param dias     por quantos dias, contando hoje, o papel ainda fica no quadro
 * @param feito    alguém já trouxe
 */
public record PedeFilhote(String especie, int atributo, Pessoa quem, int dias, boolean feito) {
	/**
	 * Os números de galetocraft_dados/pedidos.json, em "filhote".
	 *
	 * @param dias       de quantos em quantos dias a vila pede outro
	 * @param paga       Grãos por um filhote de pais do mato
	 * @param porGeracao e a mais por geração conhecida além dessa
	 * @param caprichado e a mais se o papel diz o que ele precisa ter
	 * @param chance     de cada 100 papéis, quantos dizem
	 * @param moram      quantos dos que vieram assim cabem num poleiro
	 */
	public record Numeros(int dias, int paga, int porGeracao, int caprichado, int chance, int sangue, int moram) {
		static Numeros ler(JsonObject o) {
			return new Numeros(o.get("dias").getAsInt(), o.get("paga").getAsInt(), o.get("por_geracao").getAsInt(), o.get("caprichado").getAsInt(), o.get("chance").getAsInt(),
					o.get("sangue").getAsInt(), o.get("moram").getAsInt());
		}
	}

	public static final int TANTO_FAZ = -1;

	static final StreamCodec<RegistryFriendlyByteBuf, PedeFilhote> NA_REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PedeFilhote::especie, ByteBufCodecs.INT, PedeFilhote::atributo,
			Pessoa.NA_REDE, PedeFilhote::quem, ByteBufCodecs.VAR_INT, PedeFilhote::dias, ByteBufCodecs.BOOL, PedeFilhote::feito, PedeFilhote::new);

	/** Cliente → servidor: este galeto vai morar na vila deste quadro. O pedido vai junto, porque ele pode ter mudado com a tela aberta. */
	public record Entregar(BlockPos quadro, String especie, int atributo, UUID galeto) implements CustomPacketPayload {
		public static final Type<Entregar> TIPO = new Type<>(GaletocraftMod.id("filhote_entregar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Entregar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Entregar::quadro, ByteBufCodecs.STRING_UTF8, Entregar::especie,
				ByteBufCodecs.INT, Entregar::atributo, UUIDUtil.STREAM_CODEC, Entregar::galeto, Entregar::new);

		@Override
		public Type<Entregar> type() {
			return TIPO;
		}
	}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Entregar.TIPO, Entregar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Entregar.TIPO, (e, ctx) -> entregar(ctx.player(), e));
	}

	private static Numeros n() {
		return Pedido.FILHOTE;
	}

	// ---------------------------------------------------------------- o que se pede

	/** A que vez isto pertence neste lugar: as vilas não trocam o papel todas no mesmo dia. */
	static long vez(long dia, long lugar) {
		return Math.floorDiv(dia + Math.floorMod(lugar, n().dias()), n().dias());
	}

	/** Por quantos dias, contando hoje, ainda vale. */
	static int faltam(long dia, long lugar) {
		return n().dias() - (int) Math.floorMod(dia + Math.floorMod(lugar, n().dias()), (long) n().dias());
	}

	/** O que a vila pede desta vez (null = nenhum galeto da terra faz ninho). */
	static @Nullable PedeFilhote sortear(List<String> daTerra, Pessoa quem, int dias, boolean feito, RandomSource sorte) {
		final List<Especie> podem = daTerra.stream().map(DadosGaletocraft.get()::especie).filter(e -> e != null && NinhoRegras.fazNinho(e)).toList();
		if (podem.isEmpty())
			return null;
		final Especie e = DadosGaletocraft.get().primeiraFormaDe(podem.get(sorte.nextInt(podem.size())));
		final int atributo = sorte.nextInt(100) < n().chance() ? sorte.nextInt(Atributo.values().length) : TANTO_FAZ;
		return new PedeFilhote(e.id(), atributo, quem, dias, feito);
	}

	/** O atributo que ele precisa ter alto (null = tanto faz). */
	public @Nullable Atributo precisa() {
		return atributo < 0 || atributo >= Atributo.values().length ? null : Atributo.values()[atributo];
	}

	/** Este serve? Só quem saiu de um ovo, pequeno ou já evoluído. */
	public boolean serve(Guardado g) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return d.primeiraFormaDe(d.especie(g.especie())) == d.primeiraFormaDe(d.especie(especie)) && g.linhagem().doNinho() && (precisa() == null || g.individuo().sangue(precisa()) >= n().sangue());
	}

	/** Quantos Grãos a vila dá por um com tantas gerações conhecidas. */
	public int paga(int geracoes) {
		return n().paga() + n().porGeracao() * Math.max(0, geracoes - 2) + (precisa() == null ? 0 : n().caprichado());
	}

	public int paga(Guardado g) {
		return paga(g.linhagem().geracoes());
	}

	/** O Sangue que se pede no atributo que o papel diz. */
	public static int sangue() {
		return n().sangue();
	}

	/** O mais que ela pode pagar. */
	public int pagaMais() {
		return paga(3);
	}

	/** Por que este não pode ir embora agora: o de estrela, o último do Bando. O lugar não importa. */
	public static Mato.Trava trava(EquipeTreinador eq, Guardado g) {
		return !g.podeSair() ? Mato.Trava.FAVORITO : eq.sem(g.id()) == null ? Mato.Trava.ULTIMO : Mato.Trava.NENHUMA;
	}

	// ---------------------------------------------------------------- a entrega

	/** Tudo o que a tela mostrou é conferido de novo aqui. */
	static boolean entregar(ServerPlayer p, Entregar e) {
		final ServerLevel mundo = p.level();
		final QuadroMemoria q = QuadroMemoria.abertos(mundo).filter(x -> x.getBlockPos().equals(e.quadro())).findFirst().orElse(null);
		final PedeFilhote pede = q == null || !p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p)
				|| !p.blockPosition().closerThan(e.quadro(), Quadro.ALCANCE) ? null : q.filhote(mundo);
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.achar(e.galeto());
		if (pede == null || g == null || pede.feito || !pede.especie.equals(e.especie()) || pede.atributo != e.atributo() || !pede.serve(g) || trava(eq, g) != Mato.Trava.NENHUMA)
			return false;
		final PoleiroMemoria casa = poleiro(mundo, q).orElse(null);
		if (casa == null)
			return false;
		final int graos = pede.paga(g);
		EquipeTreinador.gravar(p, eq.sem(g.id()));
		Itens.devolver(p, g.leva());
		ColoEMontaria.deixou(p, g.id());
		final Guardado saiu = casa.receber(new Guardado(g.id(), g.especie(), g.individuo().copia(), g.memoria()).comLinhagem(g.linhagem()), n().moram());
		q.trouxeram(mundo);
		Papo.guardar(p, graos);
		PenaDourada.soltar(mundo, p.position().add(0, 2, 0), 12);
		mundo.playSound(null, p.blockPosition(), Comercio.NO_PAPO, SoundSource.PLAYERS, 0.8f, 1);
		GerenciadorRinhas.dizer(p, Textos.t("pedido.filhote.mora", Apelidos.nome(g), graos).withStyle(ChatFormatting.GOLD));
		if (saiu != null)
			GerenciadorRinhas.dizer(p, Textos.t("pedido.filhote.mudou", Apelidos.nome(saiu)).withStyle(ChatFormatting.GRAY));
		Quadro.agradecer(mundo, q.quemPedeFilhote(mundo), p, Textos.t("pedido.filhote.obrigado", Apelidos.nome(g)));
		return true;
	}

	/** O poleiro da vila deste quadro, de preferência o do largo. */
	static Optional<PoleiroMemoria> poleiro(ServerLevel mundo, QuadroMemoria q) {
		final LugarMemoria largo = q.largo();
		return largo == null || largo.vila() == null ? Optional.empty() : Moradores.poleiros(mundo)
				.filter(x -> x.daVila() && x.vila() != null && x.vila().praca().equals(largo.vila().praca())).min(java.util.Comparator.comparing(x -> !x.doLargo()));
	}
}
