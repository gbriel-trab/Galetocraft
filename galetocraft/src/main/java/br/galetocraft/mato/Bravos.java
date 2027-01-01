package br.galetocraft.mato;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.VassouraBlock;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.vila.Vilas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Galetos bravos ({@code galetocraft_dados/bravos.json}): no escuro da noite, no fundo da caverna, no Nether e no Fim, parte dos que
 * chegam quer briga com a pessoa. É o que devolve função à tocha, à cama, à armadura, ao escudo e à espada num mundo sem monstros.
 * <p>
 * Dá para resolver de três jeitos: lançar um galeto (vira Rinha, e o raro dele vem em dobro), espantá-lo na mão (cansa, larga
 * carne e pena e foge; ninguém morre) ou jogar Quirera. Ao ar livre, o dia amansa todos.
 * <p>
 * Nunca atacam quem não tem galeto ainda, quem está numa Rinha, dentro de vila, perto de vassoura, no Pacífico ou com a regra do
 * mundo {@link ModRegras#BRAVOS} desligada.
 */
public final class Bravos {
	private static final JsonObject O = Leitura.ler("bravos.json");
	static final int LUZ = n("luz"), LUZ_NO_NETHER = n("luz_no_nether"), EM_CIMA = n("em_cima"), AVISO = n("aviso"), ESPERA = n("espera"), CANSA = n("cansa_de_correr"), TREGUA = n("tregua");
	static final int VE = O.getAsJsonArray("ve_a").get(0).getAsInt(), DESISTE = O.getAsJsonArray("ve_a").get(1).getAsInt();
	static final double CORRE = O.get("corre").getAsDouble();
	private static final int PRIMEIRA_NOITE = n("primeira_noite");

	/** Até que hora do mundo ninguém avança nesta pessoa: ela acabou de sair de uma Rinha. */
	private static final Map<UUID, Long> SOSSEGO = new HashMap<>();
	/** Quem está avançando em quem agora: galeto → pessoa. */
	private static final Map<GaloEntity, UUID> AVANCANDO = new HashMap<>();
	/** Donos de ninho mexido → até que hora do mundo o sol não os acalma. */
	private static final Map<GaloEntity, Long> OFENDIDOS = new WeakHashMap<>();
	private static final int OFENSA = 600;

	private Bravos() {}

	private static int n(String campo) {
		return O.get(campo).getAsInt();
	}

	private static int conta(String campo, int nivel) {
		final JsonObject c = O.getAsJsonObject(campo);
		return c.get("base").getAsInt() + nivel / c.get("um_a_cada").getAsInt();
	}

	static void registrar() {
		EventosRinha.TERMINOU.register(r -> {
			SOSSEGO.put(r.jogador().getUUID(), r.jogador().level().getGameTime() + TREGUA);
			// quem ganhou da pessoa já mostrou o que queria: agora espera a revanche, sem bicar
			if (r.fim() == EventosRinha.Fim.DERROTA && r.indomado() != null)
				r.indomado().embravecer(false);
		});
		ServerPlayerEvents.LEAVE.register(p -> SOSSEGO.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			SOSSEGO.clear();
			AVANCANDO.clear();
			OFENDIDOS.clear();
		});
	}

	/** Meios corações que a bicada de um galeto deste nível tira, na dificuldade Normal e sem armadura. */
	public static int bicada(int nivel) {
		return conta("bicada", nivel);
	}

	/** Quanto ele aguenta na mão antes de desistir. */
	public static int canseira(int nivel) {
		return conta("canseira", nivel);
	}

	/** Pode ficar bravo: só quem é comum no mato. Campeão, Encantado, Lenda e filhote não se misturam. */
	public static boolean deBriga(Especie e) {
		final String r = e == null || e.primeiraForma() ? "" : Nomes.raridade(e.raridade());
		return r.startsWith("Caipira") || r.startsWith("Raçudo");
	}

	static boolean ligado(ServerLevel mundo) {
		return mundo.getDifficulty() != Difficulty.PEACEFUL && mundo.getGameRules().get(ModRegras.BRAVOS);
	}

	/** De cada cem que chegam a um lugar assim, quantos vêm bravos. */
	static int chance(ServerLevel mundo, boolean subsolo) {
		final String onde = mundo.dimension() == Level.NETHER ? "nether" : mundo.dimension() == Level.END ? "fim" : subsolo ? "caverna"
				: mundo.dimensionType().hasSkyLight() && !mundo.dimensionType().hasFixedTime() && Visitas.noite(mundo.getDayTime()) ? "noite" : null;
		return onde == null ? 0 : O.getAsJsonObject("chance").get(onde).getAsInt();
	}

	/** Acabou de chegar perto de alguém: vem para brigar? Cantando para o dia que começa ou termina, ninguém vem bravo. */
	public static void sortear(ServerLevel mundo, GaloEntity g, boolean subsolo, boolean cantando) {
		final BlockPos pos = g.blockPosition();
		if (cantando || !ligado(mundo) || mundo.getDayTime() / 24000L < PRIMEIRA_NOITE || !deBriga(g.dadosEspecie()) || g.individuo().penaDourada()
				|| g.getRandom().nextInt(100) >= chance(mundo, subsolo) || mundo.getBrightness(LightLayer.BLOCK, pos) > (mundo.dimension() == Level.NETHER ? LUZ_NO_NETHER : LUZ)
				|| Vilas.daqui(mundo, pos) != null)
			return;
		g.embravecer(true);
	}

	/** Quanto ele aguenta passa a ser o de um bravo do nível dele. */
	public static void medir(GaloEntity g) {
		final var vida = g.getAttribute(Attributes.MAX_HEALTH);
		vida.setBaseValue(canseira(g.individuo().nivel()));
		g.setHealth(g.getMaxHealth());
	}

	/** Mexeram no ninho dele: vem bravo mesmo de dia, e o sol só o acalma depois de meio minuto. */
	static void ofender(GaloEntity g) {
		OFENDIDOS.put(g, g.level().getGameTime() + OFENSA);
		g.embravecer(true);
	}

	/** De tempos em tempos: o dia a céu aberto, o Pacífico e a regra desligada amansam. */
	public static void amansar(GaloEntity g, ServerLevel mundo) {
		final boolean dia = mundo.dimensionType().hasSkyLight() && !mundo.dimensionType().hasFixedTime() && !Visitas.noite(mundo.getDayTime());
		if (!ligado(mundo) || g.papel() != Papel.MATO || dia && mundo.canSeeSky(g.blockPosition()) && OFENDIDOS.getOrDefault(g, 0L) <= mundo.getGameTime())
			g.embravecer(false);
	}

	/** Dá para avançar nesta pessoa agora? */
	static boolean serve(GaloEntity g, ServerPlayer p, double ate) {
		final ServerLevel mundo = (ServerLevel) g.level();
		return p.isAlive() && p.level() == mundo && !p.isCreative() && !p.isSpectator() && g.closerThan(p, ate) && !GerenciadorRinhas.emRinha(p)
				&& mundo.getGameTime() >= SOSSEGO.getOrDefault(p.getUUID(), 0L);
	}

	/** Esta pessoa está a salvo onde está: numa vila, perto de uma vassoura, ou ainda sem galeto nenhum para se defender. */
	static boolean abrigada(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		return EquipeTreinador.de(p).equipe().isEmpty() || Vilas.daqui(mundo, p.blockPosition()) != null || VassouraBlock.espanta(mundo, p.blockPosition());
	}

	/** Há lugar para mais um em cima dela? */
	static boolean temVez(GaloEntity g, ServerPlayer p) {
		AVANCANDO.keySet().removeIf(o -> !o.isAlive() || !o.bravo());
		return AVANCANDO.entrySet().stream().filter(e -> e.getKey() != g && e.getValue().equals(p.getUUID())).count() < EM_CIMA;
	}

	static void avanca(GaloEntity g, ServerPlayer p) {
		if (p == null)
			AVANCANDO.remove(g);
		else
			AVANCANDO.put(g, p.getUUID());
	}

	/** Apanhou de alguém até cansar: larga carne e pena e foge para o mato. Ninguém morre. */
	public static void espantado(ServerLevel mundo, GaloEntity g, Player quem) {
		g.embravecer(false);
		g.setHealth(g.getMaxHealth());
		if (quem instanceof ServerPlayer p) {
			Despojos.largar(mundo, g, p, Despojos.carneEPenas(g.dadosEspecie(), p.getRandom()));
			ExperienceOrb.award(mundo, g.position().add(0, 0.5, 0), Despojos.XP_NA_MAO);
			Trilha.bravo(p);
		}
		g.irEmbora();
	}
}
