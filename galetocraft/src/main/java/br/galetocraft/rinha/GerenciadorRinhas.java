package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Começo e fim das Rinhas: o treinador arremessa o primeiro galeto da equipe (tecla R) num galeto selvagem
 * na mira; o seu galeto surge diante do outro e a Rinha abre. O treinador fica parado e protegido até o fim.
 */
public final class GerenciadorRinhas {
	/** Alcance do arremesso do galeto. PROVISÓRIO (o banco não define). */
	public static final double ALCANCE_ARREMESSO = 20.0;
	/** Galetos do treinador que entram na Rinha (formato oficial 3v3). */
	public static final int TAMANHO_EQUIPE_RINHA = 3;

	/** Quanto o treinador gira para a direita no início, para a luta ficar fora da coluna da interface. */
	public static final double GIRO_CAMERA_GRAUS = 28.0;

	private static final Map<UUID, Rinha> RINHAS = new HashMap<>();

	private GerenciadorRinhas() {}

	public static void registrar() {
		RedeRinha.registrar();
		ServerPlayNetworking.registerGlobalReceiver(RedeRinha.Lancar.TIPO, (p, ctx) -> lancar(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(RedeRinha.Acao.TIPO, (p, ctx) -> {
			final Rinha r = RINHAS.get(ctx.player().getUUID());
			if (r != null)
				r.acao(p);
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> new ArrayList<>(RINHAS.values()).forEach(GerenciadorRinhas::vigiar));
		ServerTickEvents.END_SERVER_TICK.register(s -> limparSobras());
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
			final Rinha r = RINHAS.get(h.getPlayer().getUUID());
			if (r != null)
				r.encerrar(null, false);
		});
		// peças da arena e galinhas da Torcida que sobraram de uma Rinha interrompida (servidor fechado no meio) vão
		// embora. Nunca na hora do carregamento: no servidor, execute() roda na mesma hora e apagar uma entidade no meio
		// do carregamento mexe na lista que o mundo está percorrendo (derrubou o servidor em 07/12). Vão para uma fila
		// esvaziada no fim do tick.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e.getTags().contains(ArenaTerreiro.MARCA) && !ArenaTerreiro.ativa(e)
					|| e.getTags().contains(Plateia.MARCA) && !Plateia.ativa(e.getUUID()))
				SOBRAS.add(e);
		});
		// o treinador não leva dano durante a Rinha
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, fonte, qtd) -> !(e instanceof ServerPlayer p && emRinha(p)));
	}

	/** Sobras de Rinhas interrompidas, apagadas no fim do tick (fora de qualquer percurso das entidades). */
	private static final java.util.List<net.minecraft.world.entity.Entity> SOBRAS = new ArrayList<>();

	private static void limparSobras() {
		if (SOBRAS.isEmpty())
			return;
		final var lista = new ArrayList<>(SOBRAS);
		SOBRAS.clear();
		for (var e : lista)
			if (e.isAlive() && !(e.getTags().contains(ArenaTerreiro.MARCA) ? ArenaTerreiro.ativa(e) : Plateia.ativa(e.getUUID())))
				e.discard();
	}

	public static boolean emRinha(ServerPlayer p) {
		return RINHAS.containsKey(p.getUUID());
	}

	static void remover(ServerPlayer p) {
		RINHAS.remove(p.getUUID());
	}

	/** Mantém o treinador parado e encerra a Rinha se algo sumir (galeto morto por fora, jogador morto...). */
	private static void vigiar(Rinha r) {
		if (r.encerrada())
			return;
		r.tick();
		if (r.encerrada())
			return;
		if (!r.finalizando() && (!r.jogador.isAlive() || !r.entAdv.isAlive() || r.entMeu == null || !r.entMeu.isAlive())) {
			r.encerrar("A Rinha foi interrompida.", false);
			return;
		}
		if (r.jogador.position().distanceToSqr(r.posJogador) > 0.04)
			r.jogador.teleportTo(r.posJogador.x, r.posJogador.y, r.posJogador.z);
	}

	static void lancar(ServerPlayer jogador) {
		if (emRinha(jogador))
			return;
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		if (equipe.equipe().isEmpty()) {
			aviso(jogador, "Seu bando está vazio. Capture um galeto com a Pena de Captura.");
			return;
		}
		final GaloEntity alvo = CapturaPena.alvoNaMira(jogador, ALCANCE_ARREMESSO);
		if (alvo == null) {
			aviso(jogador, "Mire num galeto indomado para arremessar o seu.");
			return;
		}
		final Especie espAlvo = alvo.dadosEspecie();
		if (espAlvo == null)
			return;

		// até 3 galetos da equipe, na ordem dela (HP cheio: o banco ainda não define cura entre Rinhas)
		final List<Combatente> meus = new ArrayList<>();
		for (EquipeTreinador.Guardado g : equipe.equipe()) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null && meus.size() < TAMANHO_EQUIPE_RINHA)
				meus.add(new Combatente(e, g.individuo(), g));
		}
		if (meus.isEmpty())
			return;
		final Combatente adv = new Combatente(espAlvo, alvo.individuo(), null);

		// arremesso: arco de partículas da mão até o selvagem
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Vec3 mao = jogador.getEyePosition().add(jogador.getViewVector(1f).scale(0.5)).subtract(0, 0.3, 0);
		final Vec3 destino = alvo.position();
		final Vec3 dir = new Vec3(mao.x - destino.x, 0, mao.z - destino.z).normalize();
		// o seu galeto fica ao lado do selvagem (um pouco mais perto do treinador), para a câmera ver os dois
		final Vec3 lado = new Vec3(-dir.z, 0, dir.x);
		final double afastamento = alvo.getBbWidth() / 2 + 1.6;
		final Vec3 pouso = destino.add(dir.scale(1.4)).add(lado.scale(-(afastamento + 0.8)));
		for (int i = 0; i <= 16; i++) {
			final double t = i / 16.0;
			final Vec3 p = mao.lerp(pouso.add(0, 0.6, 0), t).add(0, Math.sin(Math.PI * t) * 1.6, 0);
			mundo.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		mundo.playSound(null, jogador.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 1.0f, 0.8f);

		final GaloEntity meu = criarEntidade(mundo, meus.get(0), pouso, destino);
		if (meu == null)
			return;
		alvo.definirEmRinha(true);
		olharUmParaOOutro(meu, alvo);
		jogador.stopUsingItem();
		virarCamera(jogador, meu, alvo, GIRO_CAMERA_GRAUS);

		final Rinha r = new Rinha(jogador, meus, adv, meu, alvo);
		RINHAS.put(jogador.getUUID(), r);
		GaletocraftMod.LOGGER.debug("Rinha: {} x {}", meus.get(0).nome(), adv.nome());
	}

	/** Quanto (graus) do centro à borda esquerda da tela ainda mostra um galeto: 16:9 no campo de visão padrão (51°), com folga. */
	private static final double MEIA_TELA_GRAUS = 47;

	/** Quantos graus a câmera pode girar para a direita sem cortar este galeto (corpo e cauda) na borda esquerda. */
	private static double folgaEsquerda(Vec3 olho, double dx, double dz, GaloEntity g) {
		final double gx = g.getX() - olho.x, gz = g.getZ() - olho.z;
		final double angulo = Math.toDegrees(Math.atan2(-gx, gz) - Math.atan2(-dx, dz)); // negativo = à esquerda do meio
		final double corpo = Math.toDegrees(Math.atan2(0.65 * g.getBbHeight(), Math.sqrt(gx * gx + gz * gz)));
		return MEIA_TELA_GRAUS + net.minecraft.util.Mth.wrapDegrees(angulo) - corpo;
	}

	/** O treinador olha para o meio da luta, girado {@code giro} graus para a direita (a interface fica embaixo). */
	private static void virarCamera(ServerPlayer jogador, GaloEntity meu, GaloEntity alvo, double giro) {
		final Vec3 meio = meu.position().lerp(alvo.position(), 0.5).add(0, 0.9, 0);
		final Vec3 olho = jogador.getEyePosition();
		final double dx = meio.x - olho.x, dz = meio.z - olho.z, dist = Math.sqrt(dx * dx + dz * dz);
		final double yaw = Math.atan2(-dx, dz) + Math.toRadians(Math.max(0, Math.min(giro, Math.min(folgaEsquerda(olho, dx, dz, meu), folgaEsquerda(olho, dx, dz, alvo)))));
		jogador.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(olho.x - Math.sin(yaw) * dist, meio.y, olho.z + Math.cos(yaw) * dist));
	}

	/**
	 * Treino com Mestre Elemental (formato oficial 3 × 3, um de cada lado em campo): o aprendiz entra primeiro, com
	 * mais até 2 do bando; o Mestre leva 3 galetos das espécies parceiras, todos no maior nível que o jogador tem
	 * (bando e plantel), e cada um pode demonstrar o golpe escolhido. Os galetos surgem entre o jogador e o Mestre.
	 */
	public static boolean iniciarTreino(ServerPlayer jogador, br.galetocraft.dados.Aprendizado.Mestre mestre, Entity npc,
			UUID aprendizId, br.galetocraft.dados.Golpe golpe, List<Especie> especiesMestre) {
		final Vec3 posMestre = npc.position();
		if (emRinha(jogador) || especiesMestre.isEmpty())
			return false;
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final List<Combatente> meus = new ArrayList<>();
		for (EquipeTreinador.Guardado g : equipe.equipe())
			if (g.id().equals(aprendizId)) {
				final Especie e = DadosGaletocraft.get().especie(g.especie());
				if (e != null)
					meus.add(new Combatente(e, g.individuo(), g));
			}
		if (meus.isEmpty())
			return false;
		for (EquipeTreinador.Guardado g : equipe.equipe()) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null && !g.id().equals(aprendizId) && meus.size() < TAMANHO_EQUIPE_RINHA)
				meus.add(new Combatente(e, g.individuo(), g));
		}
		int nivel = 1;
		for (EquipeTreinador.Guardado g : equipe.equipe())
			nivel = Math.max(nivel, g.individuo().nivel());
		for (EquipeTreinador.Guardado g : equipe.reservas())
			nivel = Math.max(nivel, g.individuo().nivel());
		final net.minecraft.util.RandomSource rnd = jogador.getRandom();
		final List<Combatente> advs = new ArrayList<>();
		for (int i = 0; i < TAMANHO_EQUIPE_RINHA; i++) {
			final Especie e = especiesMestre.get(rnd.nextInt(especiesMestre.size()));
			advs.add(new Combatente(e, br.galetocraft.galo.Individuo.novo(e, rnd, nivel), null, golpe));
		}

		// arena: os dois galetos entre o jogador e o Mestre, um pouco de lado para a câmera ver os dois
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Vec3 pj = jogador.position();
		Vec3 dir = new Vec3(posMestre.x - pj.x, 0, posMestre.z - pj.z);
		dir = dir.lengthSqr() < 0.01 ? jogador.getViewVector(1f).multiply(1, 0, 1).normalize() : dir.normalize();
		final Vec3 lado = new Vec3(-dir.z, 0, dir.x);
		// a arena fica à esquerda da linha até o Mestre, para ele assistir de lado sem tapar a briga
		final Vec3 pMeu = chao(mundo, pj.add(dir.scale(2.4)).add(lado.scale(-3.2)));
		final Vec3 pAdv = chao(mundo, pj.add(dir.scale(5.4)).add(lado.scale(-3.6)));
		final GaloEntity meu = criarEntidade(mundo, meus.get(0), pMeu, pAdv);
		final GaloEntity adv = criarEntidade(mundo, advs.get(0), pAdv, pMeu);
		if (meu == null || adv == null) {
			if (meu != null)
				meu.discard();
			if (adv != null)
				adv.discard();
			return false;
		}
		olharUmParaOOutro(meu, adv);
		// o Mestre vai para trás do galeto dele, de frente para a luta (como o treinador comandando)
		final Vec3 atras = chao(mundo, pAdv.add(dir.scale(2.4)).add(lado.scale(-0.4)));
		npc.teleportTo(atras.x, atras.y, atras.z);
		npc.lookAt(EntityAnchorArgument.Anchor.EYES, meu.getEyePosition());
		mundo.playSound(null, jogador.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 1.0f, 0.8f);
		jogador.stopUsingItem();
		virarCamera(jogador, meu, adv, 0);
		final Rinha r = new Rinha(jogador, meus, advs, meu, adv, new Rinha.Treino(mestre, golpe, meus.get(0)));
		RINHAS.put(jogador.getUUID(), r);
		return true;
	}

	/** Só para o teste automático: deixa a equipe adversária com 1 de Vigor (para conferir a vitória do treino). */
	public static void testeEnfraquecerAdversario(ServerPlayer p) {
		final Rinha r = RINHAS.get(p.getUUID());
		if (r != null)
			r.advs.forEach(c -> c.hp = Math.min(c.hp, 1));
	}

	/** O ponto no chão (topo do terreno) na coluna da posição. */
	private static Vec3 chao(ServerLevel mundo, Vec3 p) {
		final int y = mundo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				net.minecraft.util.Mth.floor(p.x), net.minecraft.util.Mth.floor(p.z));
		return new Vec3(p.x, y, p.z);
	}

	/** Troca o galeto do Mestre em campo (o anterior caiu). */
	static GaloEntity trocarEntidadeAdv(Rinha r, GaloEntity antigo, Combatente entra) {
		final Vec3 pos = antigo.position();
		r.mundo.sendParticles(ParticleTypes.POOF, pos.x, pos.y + 0.8, pos.z, 12, 0.3, 0.5, 0.3, 0.02);
		antigo.discard();
		final GaloEntity novo = criarEntidade(r.mundo, entra, pos, r.entMeu.position());
		if (novo != null)
			olharUmParaOOutro(novo, r.entMeu);
		return novo;
	}

	/** Troca o modelo do galeto do treinador em campo (troca voluntária ou obrigatória). */
	static GaloEntity trocarEntidade(Rinha r, GaloEntity antigo, Combatente entra) {
		final Vec3 pos = antigo.position();
		r.mundo.sendParticles(ParticleTypes.POOF, pos.x, pos.y + 0.8, pos.z, 12, 0.3, 0.5, 0.3, 0.02);
		antigo.discard();
		final GaloEntity novo = criarEntidade(r.mundo, entra, pos, r.entAdv.position());
		if (novo != null)
			olharUmParaOOutro(novo, r.entAdv);
		return novo;
	}

	private static GaloEntity criarEntidade(ServerLevel mundo, Combatente c, Vec3 pos, Vec3 olharPara) {
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(c.especie.id()));
		final Entity e = tipo.create(mundo, EntitySpawnReason.MOB_SUMMONED);
		if (!(e instanceof GaloEntity g))
			return null;
		g.tornarDoTreinador(c.individuo);
		g.snapTo(pos.x, pos.y, pos.z, 0, 0);
		g.definirEmRinha(true);
		mundo.addFreshEntity(g);
		mundo.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.6, pos.z, 16, 0.4, 0.4, 0.4, 0.02);
		return g;
	}

	private static void olharUmParaOOutro(GaloEntity a, GaloEntity b) {
		virar(a, b.position());
		virar(b, a.position());
	}

	private static void virar(GaloEntity e, Vec3 alvo) {
		final double dx = alvo.x - e.getX(), dz = alvo.z - e.getZ();
		final float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		e.setYRot(yaw);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
	}

	private static void aviso(ServerPlayer p, String texto) {
		GaletocraftMod.LOGGER.info("Rinha não começou: {}", texto);
		p.displayClientMessage(Component.literal(texto).withStyle(ChatFormatting.GRAY), true);
	}
}
