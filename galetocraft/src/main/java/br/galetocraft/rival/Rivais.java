package br.galetocraft.rival;

import br.galetocraft.efeito.Miudos;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.NiveisDoMato;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Rival de topete (ideia 16). O indomado que vence um jogador sobe um nível (até o teto do mato), ganha apelido em cima da cabeça e fica ali,
 * cantando alto, à espera da revanche: é um por jogador, só ele pode desafiá-lo, e em três dias o rival desiste. Vencida a
 * revanche, o rival baixa a crista ({@link Papel#RIVAL_VENCIDO}) em vez de fugir, e a Pena do dono da rixa pega com certeza.
 * <p>
 * O que é do galeto (de quem é a rixa, o apelido, o prazo) mora no galeto e é salvo com ele. Quem está esperando quem mora
 * no mundo, para a rixa acabar mesmo com o jogador fora do jogo. Os números estão em {@code galetocraft_dados/rival.json}.
 */
public final class Rivais {
	private static final JsonObject NUMEROS = ler();
	private static final long DIA = 24000;
	/** Dias do jogo que ele espera a revanche, e os que fica por ali depois de perdê-la. */
	public static final int DIAS = NUMEROS.get("dias").getAsInt(), DIAS_DEPOIS = NUMEROS.get("dias_depois_da_revanche").getAsInt();
	/** Até quantos blocos do lugar da Rinha ele passeia. */
	public static final int PASSEIO = NUMEROS.get("passeio_blocos").getAsInt();
	/** De quantos em quantos segundos ele canta (de, até), com alguém a até tantos blocos. */
	private static final int CANTO_DE = NUMEROS.getAsJsonArray("canto_segundos").get(0).getAsInt(),
			CANTO_ATE = NUMEROS.getAsJsonArray("canto_segundos").get(1).getAsInt(), CANTO_BLOCOS = NUMEROS.get("canto_blocos").getAsInt();
	private static final float CANTO_VOLUME = NUMEROS.get("canto_volume").getAsFloat();
	/** O nome sobre a cabeça: dourado do bico à espera da revanche, palha depois de baixar a crista. */
	private static final int COR_RIVAL = 0xFFC23D, COR_VENCIDO = 0xDCC3A0;
	/** Os apelidos, na ordem em que cada jogador os encontra. */
	static final List<String> APELIDOS = apelidos();

	/**
	 * Até quando ele fica, no relógio do mundo e no calendário: vale o que vier primeiro. Dormir pula o dia sem mexer no
	 * relógio, e o jogador conta os dias pelas noites que passaram; já o calendário pode andar para trás com um comando.
	 */
	public record Prazo(long relogio, long calendario) {
		static final Codec<Prazo> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("relogio").forGetter(Prazo::relogio),
				Codec.LONG.fieldOf("calendario").forGetter(Prazo::calendario)).apply(i, Prazo::new));

		static Prazo daqui(Level mundo, int dias) {
			return daqui(mundo.getGameTime(), mundo.getDayTime(), dias);
		}

		static Prazo daqui(long relogio, long calendario, int dias) {
			return new Prazo(relogio + dias * DIA, calendario + dias * DIA);
		}

		boolean passou(Level mundo) {
			return passou(mundo.getGameTime(), mundo.getDayTime());
		}

		boolean passou(long relogioAgora, long calendarioAgora) {
			return relogioAgora >= relogio || calendarioAgora >= calendario;
		}
	}

	/** Guardado no galeto: de quem é a rixa, como ele é chamado, onde espera e até quando. */
	public record Rixa(UUID dono, String nomeDono, String apelido, BlockPos lugar, Prazo prazo) {
		static final Codec<Rixa> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.STRING_CODEC.fieldOf("dono").forGetter(Rixa::dono),
				Codec.STRING.fieldOf("nome_dono").forGetter(Rixa::nomeDono),
				Codec.STRING.fieldOf("apelido").forGetter(Rixa::apelido),
				BlockPos.CODEC.fieldOf("lugar").forGetter(Rixa::lugar),
				Prazo.CODEC.fieldOf("prazo").forGetter(Rixa::prazo)).apply(i, Rixa::new));
	}

	/** Guardado no mundo: o rival que espera a revanche de um jogador. O nome é para o mapa (vazio em mundo antigo). */
	private record Espera(UUID rival, ResourceKey<Level> mundo, BlockPos lugar, Prazo prazo, Component nome) {
		static final Codec<Espera> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.STRING_CODEC.fieldOf("rival").forGetter(Espera::rival),
				Level.RESOURCE_KEY_CODEC.fieldOf("mundo").forGetter(Espera::mundo),
				BlockPos.CODEC.fieldOf("lugar").forGetter(Espera::lugar),
				Prazo.CODEC.fieldOf("prazo").forGetter(Espera::prazo),
				ComponentSerialization.CODEC.optionalFieldOf("nome", Component.empty()).forGetter(Espera::nome)).apply(i, Espera::new));
	}

	/** O computador do dono da rixa também sabe dela: no mapa, o rival é só o dele. */
	private static final AttachmentType<Rixa> RIXA = AttachmentRegistry.create(GaletocraftMod.id("rixa"),
			b -> b.persistent(Rixa.CODEC).syncWith(ByteBufCodecs.fromCodec(Rixa.CODEC), Rivais::ehDono));
	/** No mundo principal: jogador → o rival que o espera. */
	private static final AttachmentType<Map<UUID, Espera>> ESPERAS = AttachmentRegistry.create(GaletocraftMod.id("rivais"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Espera.CODEC)));
	/** No jogador: quantos rivais já teve, para o apelido mudar de um para o outro. */
	private static final AttachmentType<Integer> QUANTOS = AttachmentRegistry.create(GaletocraftMod.id("rivais_que_teve"),
			b -> b.persistent(Codec.INT).initializer(() -> 0).copyOnDeath());

	/** Os rivais carregados agora e em que tick de vida cada um canta de novo. */
	private static final Map<UUID, Vivo> VIVOS = new HashMap<>();
	/** Carregaram com o prazo vencido ou sem rixa: somem no fim do tick (nunca no meio do carregamento). */
	private static final List<GaloEntity> DE_SAIDA = new ArrayList<>();

	private static final class Vivo {
		final GaloEntity galeto;
		int cantaEm;

		Vivo(GaloEntity galeto) {
			this.galeto = galeto;
			// espera a cena do fim da Rinha acabar
			this.cantaEm = galeto.tickCount + 160;
		}
	}

	private Rivais() {}

	public static void registrar() {
		EventosRinha.TERMINOU.register(Rivais::terminou);
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (!(e instanceof GaloEntity g) || !g.papel().rival())
				return;
			if (sobrou(g, mundo))
				DE_SAIDA.add(g);
			else
				VIVOS.put(g.getUUID(), new Vivo(g));
		});
		// morto, capturado ou apagado: a rixa acabou. Só descarregado: ela continua.
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> {
			if (VIVOS.remove(e.getUUID()) != null && e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy())
				liberar(mundo.getServer(), e.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> despachar());
		Lugares.fonte((p, saida) -> {
			final Espera e = esperas(p.level().getServer()).get(p.getUUID());
			if (e != null && !e.prazo().passou(p.level().getServer().overworld()))
				saida.accept(new Lugar("rival", e.mundo(), e.lugar(),
						e.nome().getString().isEmpty() ? Textos.t("mapa.lugar.rival.quem") : Textos.t("mapa.lugar.rival", e.nome())));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			VIVOS.clear();
			DE_SAIDA.clear();
		});
	}

	// ------------------------------------------------------------------ perguntas

	/** Este galeto é o rival deste jogador? Vale à espera da revanche e também depois dela, de crista baixa. */
	public static boolean ehRival(GaloEntity galeto, Player jogador) {
		if (galeto == null || jogador == null || !galeto.papel().rival())
			return false;
		final Rixa x = galeto.getAttached(RIXA);
		return x != null && x.dono().equals(jogador.getUUID());
	}

	/** Há um rival de topete à espera deste jogador, em algum lugar? */
	public static boolean espera(ServerPlayer jogador) {
		final Espera e = esperas(jogador.level().getServer()).get(jogador.getUUID());
		return e != null && !e.prazo().passou(jogador.level().getServer().overworld());
	}

	private static boolean ehDono(AttachmentTarget galeto, ServerPlayer jogador) {
		final Rixa x = galeto.getAttached(RIXA);
		return x != null && x.dono().equals(jogador.getUUID());
	}

	/** Como o rival é chamado ("#topetudo"), ou "" se este galeto não é rival de ninguém. */
	public static String apelidoDe(GaloEntity galeto) {
		if (galeto != null && !galeto.papel().rival())
			return galeto.apelidoDoMato();
		final Rixa x = galeto == null ? null : galeto.getAttached(RIXA);
		return x == null ? "" : x.apelido();
	}

	/** Venceu a revanche: a Pena deste jogador pega este galeto com certeza. */
	public static boolean entregue(GaloEntity galeto, Player jogador) {
		return galeto != null && galeto.papel() == Papel.RIVAL_VENCIDO && ehRival(galeto, jogador);
	}

	/** Serve de alvo para a tecla de lançar: quem pode lutar e o rival de crista baixa, que só ganha um aviso. */
	public static boolean naMira(GaloEntity galeto) {
		return galeto.desafiavel() || galeto.isAlive() && galeto.papel() == Papel.RIVAL_VENCIDO;
	}

	/** Em quantos ticks este rival canta de novo, ou −1 se ele não está à espera de uma revanche. */
	public static int cantaEm(GaloEntity galeto) {
		final Vivo v = galeto == null || galeto.papel() != Papel.RIVAL ? null : VIVOS.get(galeto.getUUID());
		return v == null ? -1 : Math.max(0, v.cantaEm - galeto.tickCount);
	}

	/** Avisa e devolve true se este jogador não pode lançar um galeto contra este (rival dos outros, ou de crista baixa). */
	public static boolean barrarRinha(ServerPlayer jogador, GaloEntity alvo) {
		if (barrarPena(jogador, alvo))
			return true;
		if (alvo.papel() != Papel.RIVAL_VENCIDO)
			return false;
		avisar(jogador, Textos.t("rival.ja_baixou." + Apelidos.sexo(alvo.individuo())), ChatFormatting.GRAY, true);
		return true;
	}

	/** Avisa e devolve true se este galeto é rival de outro jogador: ninguém mais o captura. */
	public static boolean barrarPena(ServerPlayer jogador, GaloEntity alvo) {
		final Rixa x = alvo.papel().rival() ? alvo.getAttached(RIXA) : null;
		if (x == null || x.dono().equals(jogador.getUUID()))
			return false;
		avisar(jogador, Textos.t(alvo.papel() == Papel.RIVAL ? "rival.de_outro" : "rival.de_outro_vencido", x.nomeDono()), ChatFormatting.GRAY, true);
		return true;
	}

	/**
	 * A Pena acabou de pegar o dono deste indivíduo: se era o rival do jogador, devolve o apelido que ele leva para o bando
	 * (senão, ""). Pegar no meio da revanche também resolve a rixa. A rixa em si acaba quando o galeto sai do mundo.
	 */
	public static String levarApelido(ServerPlayer jogador, Individuo ind, boolean naRinha) {
		for (Vivo v : VIVOS.values())
			if (v.galeto.individuo() == ind && ehRival(v.galeto, jogador)) {
				if (naRinha)
					Caderneta.marcar(jogador, Caderneta.Meta.REVANCHE);
				return apelidoDe(v.galeto);
			}
		return br.galetocraft.mato.Famosos.nomeDe(ind);
	}

	// ------------------------------------------------------------------ a rixa

	private static void terminou(EventosRinha.Resultado r) {
		final GaloEntity g = r.indomado();
		if (!r.noMato() || g == null)
			return;
		if (ehRival(g, r.jogador())) {
			if (r.venceu())
				baixarCrista(r.jogador(), g);
			else if (r.fim() == EventosRinha.Fim.DERROTA)
				avisar(r.jogador(), Textos.t("rival.venceu_de_novo", nome(g)), ChatFormatting.GOLD, false);
		} else if (r.fim() == EventosRinha.Fim.DERROTA)
			nascer(r.jogador(), g);
	}

	/**
	 * O indomado que venceu vira rival, se o jogador ainda não tem um à espera. Só o indomado comum: o da estreia e o que
	 * mora num reduto têm o que fazer ali, e a Lenda não guarda rixa de ninguém (dá para tentar de novo enquanto ela estiver lá).
	 */
	static boolean nascer(ServerPlayer jogador, GaloEntity g) {
		if (g.papel() != Papel.MATO || !g.isAlive() || Regras.lendario(g.dadosEspecie().raridade()) || esperando(jogador) != null)
			return false;
		final ServerLevel mundo = (ServerLevel) g.level();
		final MinecraftServer servidor = mundo.getServer();
		final int nivel = g.individuo().nivel();
		g.individuo().definirNivel(NiveisDoMato.depoisDeVencer(g.dadosEspecie(), nivel));
		final int vez = jogador.getAttachedOrElse(QUANTOS, 0);
		jogador.setAttached(QUANTOS, vez + 1);

		final Rixa x = new Rixa(jogador.getUUID(), jogador.getName().getString(), "#" + APELIDOS.get(vez % APELIDOS.size()),
				g.blockPosition(), Prazo.daqui(mundo, DIAS));
		g.setAttached(RIXA, x);
		g.definirPapel(Papel.RIVAL);
		g.setPersistenceRequired();
		g.setHomeTo(x.lugar(), PASSEIO);
		g.setDormindo(false);
		batizar(g, x, COR_RIVAL);
		final Map<UUID, Espera> m = new HashMap<>(esperas(servidor));
		m.put(x.dono(), new Espera(g.getUUID(), mundo.dimension(), x.lugar(), x.prazo(), nome(g)));
		servidor.overworld().setAttached(ESPERAS, Map.copyOf(m));
		VIVOS.put(g.getUUID(), new Vivo(g));

		mundo.sendParticles(Miudos.BRILHO, g.getX(), g.getY(0.7), g.getZ(), 14, g.getBbWidth() / 2, 0.4, g.getBbWidth() / 2, 0);
		mundo.playSound(null, g.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7f, 0.8f);
		Recados.avisar(jogador, Recados.Assunto.RIVAL, g.individuo().nivel() > nivel ? Textos.t("rival.nasceu", nome(g), g.individuo().nivel(), DIAS)
				: Textos.t("rival.nasceu_no_teto", nome(g), DIAS), ChatFormatting.GOLD, false, x.lugar());
		return true;
	}

	/** Perdeu a revanche: em vez de fugir, baixa a crista e espera a Pena. A rixa acabou; o jogador pode ter outro rival. */
	static void baixarCrista(ServerPlayer jogador, GaloEntity g) {
		final Rixa antes = g.getAttached(RIXA);
		if (antes == null || g.papel() == Papel.RIVAL_VENCIDO)
			return;
		final Rixa x = new Rixa(antes.dono(), jogador.getName().getString(), antes.apelido(), antes.lugar(), Prazo.daqui(g.level(), DIAS_DEPOIS));
		g.setAttached(RIXA, x);
		g.definirPapel(Papel.RIVAL_VENCIDO);
		g.getNavigation().stop();
		g.setDormindo(false);
		batizar(g, x, COR_VENCIDO);
		liberar(g.level().getServer(), g.getUUID());
		Caderneta.marcar(jogador, Caderneta.Meta.REVANCHE);
		avisar(jogador, Textos.t("rival.baixou_a_crista." + Apelidos.sexo(g.individuo()), nome(g)), ChatFormatting.GOLD, false);
	}

	/** Chamado a cada tick de um galeto: canta, volta para o lugar dele e, no fim do prazo, vai embora. */
	public static void tick(GaloEntity g, ServerLevel mundo) {
		if (!g.papel().rival() || g.emRinha())
			return;
		final Vivo v = VIVOS.get(g.getUUID());
		final Rixa x = g.getAttached(RIXA);
		if (v == null || x == null)
			return;
		if (g.tickCount % 20 == 0) {
			if (x.prazo().passou(mundo)) {
				avisarDono(mundo.getServer(), g, x);
				liberar(mundo.getServer(), g.getUUID());
				VIVOS.remove(g.getUUID());
				g.removeAttached(RIXA);
				g.clearHome();
				g.irEmbora();
				return;
			}
			if (!g.hasHome()) // soltaram a corda dele
				g.setHomeTo(x.lugar(), PASSEIO);
		}
		if (g.papel() == Papel.RIVAL && g.tickCount >= v.cantaEm) {
			v.cantaEm = g.tickCount + 20 * (CANTO_DE + g.getRandom().nextInt(CANTO_ATE - CANTO_DE + 1));
			if (!g.isAssustado() && !g.isVoando() && mundo.getNearestPlayer(g, CANTO_BLOCOS) != null)
				cantar(g, mundo);
		}
	}

	/** Canta alto, para provocar: dá para ouvir de longe e achar o caminho. */
	private static void cantar(GaloEntity g, ServerLevel mundo) {
		// o canto de corpo inteiro é só para quem está parado: andando, ele arrastaria os pés
		if (g.walkAnimation.speed() >= 0.12f || !g.tocar(GaloEntity.CANTO))
			g.tocar(GaloEntity.CANTAR);
		Vozes.cantar(mundo, g, g.especie(), CANTO_VOLUME);
		mundo.sendParticles(Miudos.NOTA, g.getX(), g.getEyeY() + 0.5, g.getZ(), 4, 0.3, 0.2, 0.3, 1);
	}

	// ------------------------------------------------------------------ por dentro

	private static void batizar(GaloEntity g, Rixa x, int cor) {
		g.setCustomName(Apelidos.nome(g.especie(), g.individuo(), x.apelido()).copy().withColor(cor));
		g.setCustomNameVisible(true);
	}

	private static Component nome(GaloEntity g) {
		return Apelidos.nome(g.especie(), g.individuo(), apelidoDe(g));
	}

	private static Map<UUID, Espera> esperas(MinecraftServer servidor) {
		return servidor.overworld().getAttachedOrElse(ESPERAS, Map.of());
	}

	/** O prazo dele passou, ou ninguém mais o espera (o jogador já ficou livre e a rixa mudou de galeto). */
	private static boolean sobrou(GaloEntity g, ServerLevel mundo) {
		final Rixa x = g.getAttached(RIXA);
		if (x == null || x.prazo().passou(mundo))
			return true;
		final Espera e = esperas(mundo.getServer()).get(x.dono());
		return g.papel() == Papel.RIVAL && (e == null || !e.rival().equals(g.getUUID()));
	}

	/** O rival que ainda espera este jogador, ou null. Se ele devia estar carregado e não está, ou se o prazo passou, a rixa acaba. */
	private static Espera esperando(ServerPlayer jogador) {
		final MinecraftServer servidor = jogador.level().getServer();
		final Espera e = esperas(servidor).get(jogador.getUUID());
		if (e == null)
			return null;
		final Vivo v = VIVOS.get(e.rival());
		final boolean existe = v != null ? v.galeto.isAlive() : !lugarCarregado(servidor.getLevel(e.mundo()), e.lugar());
		if (existe && !e.prazo().passou(servidor.overworld()))
			return e;
		liberar(servidor, e.rival());
		return null;
	}

	/** O canto inteiro por onde ele passeia está carregado, com as criaturas. */
	private static boolean lugarCarregado(ServerLevel mundo, BlockPos lugar) {
		if (mundo == null)
			return true;
		for (int dx = -PASSEIO; dx <= PASSEIO; dx += PASSEIO)
			for (int dz = -PASSEIO; dz <= PASSEIO; dz += PASSEIO)
				if (!mundo.areEntitiesLoaded(ChunkPos.asLong(lugar.offset(dx, 0, dz))))
					return false;
		return true;
	}

	/** Este rival não espera mais ninguém: quem estava preso a ele pode ter outro. */
	private static void liberar(MinecraftServer servidor, UUID rival) {
		final Map<UUID, Espera> m = new HashMap<>(esperas(servidor));
		if (m.values().removeIf(e -> e.rival().equals(rival)))
			servidor.overworld().setAttached(ESPERAS, m.isEmpty() ? null : Map.copyOf(m));
	}

	/** Fim do tick: tira do mundo os rivais que carregaram com o prazo vencido ou que ninguém espera. */
	private static void despachar() {
		if (DE_SAIDA.isEmpty())
			return;
		final List<GaloEntity> lista = List.copyOf(DE_SAIDA);
		DE_SAIDA.clear();
		for (GaloEntity g : lista) {
			if (g.isRemoved() || !(g.level() instanceof ServerLevel mundo))
				continue;
			if (!sobrou(g, mundo)) { // mudou de dimensão: a rixa chega um instante depois dele
				VIVOS.put(g.getUUID(), new Vivo(g));
				continue;
			}
			final Rixa x = g.getAttached(RIXA);
			if (x != null && x.prazo().passou(mundo))
				avisarDono(mundo.getServer(), g, x);
			liberar(mundo.getServer(), g.getUUID());
			g.discard();
		}
	}

	private static void avisarDono(MinecraftServer servidor, GaloEntity g, Rixa x) {
		final ServerPlayer dono = servidor.getPlayerList().getPlayer(x.dono());
		if (dono != null)
			avisar(dono, Textos.t(g.papel() == Papel.RIVAL ? "rival.cansou" : "rival.voltou_ao_mato", nome(g)), ChatFormatting.GRAY, false);
	}

	private static void avisar(ServerPlayer jogador, Component texto, ChatFormatting cor, boolean naBarra) {
		final Component linha = texto.copy().withStyle(cor);
		if (naBarra)
			jogador.displayClientMessage(linha, true);
		else
			GerenciadorRinhas.dizer(jogador, linha);
	}

	private static List<String> apelidos() {
		final JsonArray a = NUMEROS.getAsJsonArray("apelidos");
		final List<String> l = new ArrayList<>();
		a.forEach(e -> l.add(e.getAsString()));
		return List.copyOf(l);
	}

	private static JsonObject ler() {
		try (InputStream in = Rivais.class.getResourceAsStream("/galetocraft_dados/rival.json")) {
			if (in == null)
				throw new IllegalStateException("rival.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo rival.json", e);
		}
	}
}
