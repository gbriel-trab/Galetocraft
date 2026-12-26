package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Rodas;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.Chefe;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um galeto grande que várias pessoas enfrentam ao mesmo tempo: cada uma na sua roda, em volta dele, com o seu Bando e no seu nível, e uma
 * barra só. Quem o derruba, derruba para todos. Daqui saem o teimoso da estrada ({@link Mutirao}) e o que não dorme; cada um deles diz
 * quando está no mundo, quem pode entrar, de que tamanho é a barra e o que se ganha.
 */
public abstract class DeTodos implements ChefeNoMundo {
	/** Até aqui dá para falar com ele; até aqui quem não está em Rinha vê a barra e a placa aberta se acerta sozinha. */
	private static final double ALCANCE = 12, VE_A_BARRA = 48;
	/** Em ticks: de quanto em quanto a barra se acerta para quem assiste, e quanto valem as rodas escolhidas (alguém pode construir ali). */
	private static final int ACERTA = 10, RODAS_VALEM = 200;

	/** Por que esta pessoa não entra agora. */
	public enum Impede {
		NADA, JA_FOI, CHEIO, COCHILA, SEM_LUGAR;

		private static final StreamCodec<ByteBuf, Impede> CODEC = ByteBufCodecs.idMapper(i -> values()[i], Impede::ordinal);

		/** A frase que a placa mostra no lugar da regra. */
		public Component frase(String tipo) {
			return Textos.t(tipo + ".impede." + name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	/** Uma pessoa que está na roda agora. */
	public record Rosto(UUID quem, String nome) {
		private static final StreamCodec<ByteBuf, Rosto> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Rosto::quem, ByteBufCodecs.STRING_UTF8, Rosto::nome, Rosto::new);
	}

	/** A barra, contada em galetos de Vigor, e quem está batendo nela. */
	public record Agora(float resta, float inteiro, List<Rosto> dentro) {
		private static final StreamCodec<ByteBuf, Agora> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Agora::resta, ByteBufCodecs.FLOAT, Agora::inteiro,
				Rosto.CODEC.apply(ByteBufCodecs.list()), Agora::dentro, Agora::new);
	}

	/**
	 * Servidor → cliente: a placa dele.
	 *
	 * @param vila  a vila em que ele está
	 * @param falta quantos dias, ou noites, ele ainda fica, contando o de hoje
	 * @param cabem quantas pessoas lutam ao mesmo tempo aqui
	 */
	public record Abrir(int entidade, Component vila, Impede impede, int falta, int cabem, Agora agora) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("de_todos_abrir"));
		static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade, ComponentSerialization.STREAM_CODEC, Abrir::vila,
				Impede.CODEC, Abrir::impede, ByteBufCodecs.VAR_INT, Abrir::falta, ByteBufCodecs.VAR_INT, Abrir::cabem, Agora.CODEC, Abrir::agora, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: a barra mudou, ou alguém entrou ou saiu; para quem está com a placa aberta. */
	public record Mudou(int entidade, Agora agora) implements CustomPacketPayload {
		public static final Type<Mudou> TIPO = new Type<>(GaletocraftMod.id("de_todos_mudou"));
		static final StreamCodec<RegistryFriendlyByteBuf, Mudou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Mudou::entidade, Agora.CODEC, Mudou::agora, Mudou::new);

		@Override
		public Type<Mudou> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: vou junto! Quem vai, na ordem em que entra. */
	public record Entrar(int entidade, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Entrar> TIPO = new Type<>(GaletocraftMod.id("de_todos_entrar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Entrar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Entrar::entidade,
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Entrar::vao, Entrar::new);

		@Override
		public Type<Entrar> type() {
			return TIPO;
		}
	}

	/** Quem está na roda: a barra que ele vê é a de todos, e daqui se sabe o que foi obra dele. */
	protected final class Dentro implements Chefe.Poco {
		final UUID quem;
		final String nome;
		final int nivel;
		final Rodas.Canto canto;
		private final Chefe.Poco barra;
		/** Em galetos de Vigor: o que ele pôs na barra ao entrar, e o que já tirou dela. */
		final double trouxe;
		double tirou;

		private Dentro(ServerPlayer p, int nivel, Rodas.Canto canto) {
			this.quem = p.getUUID();
			this.nome = p.getGameProfile().name();
			this.nivel = nivel;
			this.canto = canto;
			this.trouxe = traz(p, nivel);
			this.barra = barra();
		}

		@Override
		public double resta() {
			return barra.resta();
		}

		@Override
		public double inteiro() {
			return barra.inteiro();
		}

		@Override
		public void tirar(double galetos) {
			tirou += galetos;
			barra.tirar(galetos);
			tirou(this, galetos);
		}
	}

	private final Map<UUID, Dentro> dentro = new LinkedHashMap<>();
	private final ServerBossEvent faixa = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
	private List<Rodas.Canto> rodas = List.of();
	private long rodasDesde = Long.MIN_VALUE;
	private Vec3 rodasEm = Vec3.ZERO;

	// ---------------------------------------------------------------- o que cada um deles diz

	/** O desenho que ele dá para o estandarte. Vale nos dois lados. */
	public abstract String trofeu(String quem);

	/** O item que vem junto, para a placa mostrar ("" = é surpresa). Vale nos dois lados. */
	public abstract String premio(String quem);

	/** O começo dos textos dele: "mutirao", "insone". Vale nos dois lados. */
	public abstract String textos();

	protected abstract Desafio.Tipo tipo();

	protected abstract float tamanho();

	/** Quanto por cento os golpes dele machucam a mais. */
	protected abstract int teimosia();

	/** Quanto de Torcida os amigos ganham quando um galeto de alguém entra em Embalo. */
	protected abstract int torcida();

	/** Quantas pessoas lutam ao mesmo tempo, no máximo. */
	protected abstract int pessoas();

	/** A que distâncias dele se procura chão para uma roda, da melhor para a pior, e a menor distância entre duas. */
	protected abstract List<Integer> daRoda();

	protected abstract int entreRodas();

	/** A barra que é de todos, agora. */
	protected abstract Chefe.Poco barra();

	/** O que se tira dele fica tirado quando não há mais ninguém lutando? */
	protected abstract boolean guarda();

	/** Esta pessoa vai entrar: quantos galetos de Vigor ela põe na barra (0 = a barra não muda com ela). */
	protected abstract double traz(ServerPlayer p, int nivel);

	/** Esta pessoa acaba de tirar isto da barra. */
	protected void tirou(Dentro d, double galetos) {}

	/** Por que esta pessoa não pode entrar, sem contar o lugar nas rodas. */
	protected abstract Impede impede(ServerPlayer p);

	/** A placa dele: a vila em que está e quantos dias ainda fica. */
	protected abstract Component vila(ServerLevel mundo);

	protected abstract int falta(ServerLevel mundo);

	/** Esta pessoa entrou na roda com estes galetos. */
	protected abstract void entrou(ServerPlayer p, Dentro d, List<UUID> vao);

	/** Esta pessoa saiu sem lutar até o fim (fugiu, caiu a conexão, ou a Rinha nem começou). */
	protected abstract void desistiu(Dentro d);

	/** A barra acabou: foi esta pessoa quem o derrubou. Chamado uma vez em cada vitória de alguém; quem ganha o quê é com ele. */
	protected abstract void caiu(ServerPlayer p, EventosRinha.Resultado r);

	/** Esta pessoa caiu, ou desistiu; {@code ultima}: não ficou mais ninguém na roda. */
	protected abstract void perdeu(ServerPlayer p, EventosRinha.Resultado r, boolean ultima);

	@Override
	public final boolean comNivel(String quem) {
		return false;
	}

	@Override
	public final boolean noMapa(String quem) {
		return false; // ele já é um lugar do mapa, com a coroa
	}

	// ---------------------------------------------------------------- a placa

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Mudou.TIPO, Mudou.CODEC);
		PayloadTypeRegistry.playC2S().register(Entrar.TIPO, Entrar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Entrar.TIPO, (r, ctx) -> {
			final ServerPlayer p = ctx.player();
			if (p.level().getEntity(r.entidade()) instanceof GaloEntity g && ChefesNoMundo.de(g) instanceof DeTodos t && g.isAlive() && g.distanceTo(p) <= ALCANCE && p.isAlive() && !p.isSpectator()
					&& !GerenciadorRinhas.emRinha(p))
				t.entrar(p, g, r.vao());
		});
	}

	@Override
	public void lancar(ServerPlayer p, GaloEntity corpo, String quem) {
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final ServerLevel mundo = p.level();
		final int cabem = Math.min(pessoas(), rodas(mundo, corpo.position()).size());
		final Impede i = impede(p);
		ServerPlayNetworking.send(p, new Abrir(corpo.getId(), vila(mundo), i != Impede.NADA ? i : cabem == 0 ? Impede.SEM_LUGAR : dentro.size() >= cabem ? Impede.CHEIO : Impede.NADA,
				falta(mundo), Math.max(1, cabem), agora()));
	}

	private Agora agora() {
		final Chefe.Poco b = barra();
		final boolean cheia = dentro.isEmpty() && !guarda();
		return new Agora(cheia ? 1 : (float) b.resta(), cheia ? 1 : (float) b.inteiro(), dentro.values().stream().map(d -> new Rosto(d.quem, d.nome)).toList());
	}

	/** As rodas em volta dele, que mudam se ele anda. Enquanto alguém luta, são sempre as mesmas. */
	private List<Rodas.Canto> rodas(ServerLevel mundo, Vec3 ele) {
		if (dentro.isEmpty() && (rodasDesde == Long.MIN_VALUE || mundo.getGameTime() - rodasDesde > RODAS_VALEM || ele.distanceToSqr(rodasEm) > 1)) {
			rodas = Rodas.emVolta(mundo, ele, daRoda(), entreRodas(), pessoas());
			rodasDesde = mundo.getGameTime();
			rodasEm = ele;
		}
		return rodas;
	}

	// ---------------------------------------------------------------- a luta

	private void entrar(ServerPlayer p, GaloEntity g, List<UUID> pedidos) {
		final Map<UUID, EquipeTreinador.Guardado> bando = EquipeTreinador.de(p).equipe().stream().collect(Collectors.toMap(EquipeTreinador.Guardado::id, x -> x));
		final List<UUID> vao = pedidos.stream().filter(bando::containsKey).distinct().toList();
		if (vao.isEmpty() || impede(p) != Impede.NADA)
			return;
		final ServerLevel mundo = p.level();
		final Rodas.Canto canto = rodas(mundo, g.position()).stream().filter(c -> dentro.values().stream().noneMatch(d -> d.canto.equals(c)) && c.serve(mundo))
				.min(Comparator.comparingDouble(c -> c.pe().distanceToSqr(p.position()))).orElse(null);
		if (canto == null || dentro.size() >= pessoas()) {
			p.displayClientMessage(Impede.CHEIO.frase(textos()).copy().withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final int nivel = RuinasRegras.media(vao.stream().map(id -> bando.get(id).individuo().nivel()).toList());
		final Dentro d = new Dentro(p, nivel, canto);
		dentro.put(d.quem, d);
		final Vec3 de = p.position();
		pular(p, canto.pe());
		final String curto = DadosGaletocraft.get().especie(g.especie()).nome(), nome = Textos.em(p, textos() + ".nome", curto);
		final EquipeTreinador.Guardado ele = new EquipeTreinador.Guardado(UUID.randomUUID(), g.especie(), Individuo.novo(DadosGaletocraft.get().especie(g.especie()), p.getRandom(), nivel));
		final Desafio luta = new Desafio(tipo(), nome, curto, List.of(ele))
				.falando(Textos.em(p, textos() + ".abertura", nome))
				.nofim(Textos.em(p, textos() + ".fim.perdeu", nome), Textos.em(p, textos() + ".fim.deixou", nome))
				.aoVencer(Textos.em(p, textos() + ".fim.venceu", nome))
				.comChefe(Chefes.deTodos(curto, tamanho(), teimosia(), d, this::embalou, dentro::size))
				.comandadoPor(new Comandante(0.3, 0, 0))
				.em(canto.lugar())
				.aoTerminar(f -> saiu(f, d));
		if (GerenciadorRinhas.iniciar(p, luta, vao)) {
			entrou(p, d, vao);
			return;
		}
		dentro.remove(d.quem);
		desistiu(d);
		pular(p, de);
		p.displayClientMessage(Textos.t("galista.nao_cabe").withStyle(ChatFormatting.GOLD), true);
	}

	/** Um pulo até a roda. */
	private static void pular(ServerPlayer p, Vec3 onde) {
		p.stopRiding();
		p.level().sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 0.6, p.getZ(), 8, 0.2, 0.4, 0.2, 0.02);
		p.teleportTo(onde.x, onde.y, onde.z);
	}

	/** Um galeto desta pessoa entrou em Embalo: os amigos dela se animam. */
	private void embalou(ServerPlayer p) {
		for (UUID quem : List.copyOf(dentro.keySet()))
			if (!quem.equals(p.getUUID()))
				GerenciadorRinhas.torcerPor(quem, torcida(), amigo -> Textos.em(amigo, "chefe.todos.motivo", p.getGameProfile().name()));
	}

	private void saiu(EventosRinha.Resultado r, Dentro d) {
		if (!dentro.remove(d.quem, d))
			return;
		if (r.fim() == EventosRinha.Fim.FUGA || r.fim() == EventosRinha.Fim.INTERROMPIDA)
			desistiu(d);
		if (r.venceu())
			caiu(r.jogador(), r);
		else
			perdeu(r.jogador(), r, dentro.isEmpty());
	}

	/** Esta pessoa está na roda agora? */
	protected final boolean naRoda(UUID quem) {
		return dentro.containsKey(quem);
	}

	protected final List<UUID> naRoda() {
		return List.copyOf(dentro.keySet());
	}

	/** As praças conhecidas mais perto de alguém que já tenha um time, da mais perto para a mais longe. */
	protected static List<BlockPos> pracasPertoDeAlguem(ServerLevel mundo, int longe) {
		final Map<BlockPos, Double> todas = new HashMap<>();
		for (ServerPlayer p : mundo.players())
			if (p.isAlive() && !p.isSpectator() && EquipeTreinador.de(p).equipe().size() >= GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
				for (Vila v : Vilas.conhecidas(p, mundo))
					todas.merge(v.praca(), Math.hypot(v.praca().getX() - p.getX(), v.praca().getZ() - p.getZ()), Math::min);
		return todas.entrySet().stream().filter(e -> e.getValue() <= longe).sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).toList();
	}

	// ---------------------------------------------------------------- quem assiste

	/** Em cada tick, com o corpo dele (null = ele não está no mundo agora). */
	protected final void acertar(ServerLevel mundo, @Nullable GaloEntity g) {
		if (mundo.getServer().getTickCount() % ACERTA != 0)
			return;
		if (g == null || dentro.isEmpty()) {
			faixa.removeAllPlayers();
			return;
		}
		final Agora a = agora();
		faixa.setName(nome(g.chefe()));
		faixa.setProgress(a.inteiro() <= 0 ? 0 : Math.clamp(a.resta() / a.inteiro(), 0, 1));
		for (ServerPlayer p : mundo.getServer().getPlayerList().getPlayers())
			if (p.level() == mundo && p.distanceTo(g) < VE_A_BARRA && !GerenciadorRinhas.emRinha(p)) {
				faixa.addPlayer(p);
				ServerPlayNetworking.send(p, new Mudou(g.getId(), a));
			} else
				faixa.removePlayer(p);
	}

	/** O mundo fechou: não sobra ninguém na roda. */
	protected void fechou() {
		dentro.clear();
		faixa.removeAllPlayers();
		rodas = List.of();
		rodasDesde = Long.MIN_VALUE;
	}

	/** Ele mudou de lugar: as rodas de antes não servem. */
	protected final void mudouDeLugar() {
		rodasDesde = Long.MIN_VALUE;
	}

	// ---------------------------------------------------------------- para as provas

	/** Onde esta pessoa luta (null = não está na roda). */
	public final @Nullable Vec3 testeRoda(UUID quem) {
		return dentro.containsKey(quem) ? dentro.get(quem).canto.meio() : null;
	}

	/** O meio de cada roda em volta dele. */
	public final List<Vec3> testeRodas(ServerLevel mundo, Vec3 ele) {
		mudouDeLugar();
		return new ArrayList<>(rodas(mundo, ele).stream().map(Rodas.Canto::meio).toList());
	}

	/** Esta pessoa entra com estes galetos, sem passar pela placa. */
	public final void testeEntrar(ServerPlayer p, GaloEntity g, List<UUID> vao) {
		entrar(p, g, vao);
	}

	/** Só falta isto, em galetos, para ele cair. */
	public final void testeSoFalta(double galetos) {
		barra().tirar(barra().resta() - galetos);
	}

	/** Quanto resta da barra e de que tamanho ela é, em galetos. */
	public final double[] testeBarra() {
		return new double[] { barra().resta(), barra().inteiro() };
	}
}
