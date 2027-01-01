package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rival.Rivais;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Bater num galeto solto, fora da Rinha: ele não perde vida, acorda, grita e corre uns blocos para longe, sem sumir. O rival e
 * o de crista baixa voltam para o lugar deles, a estreia continua de pé e quem dormia dorme de novo. O resto do mundo ainda
 * machuca.
 */
public final class SoFogeCena implements CenaNoJogo {
	private Palco palco;

	private static GaloEntity g(ServerPlayer p, UUID id) {
		return RinhaNoPalco.achar(p, id);
	}

	private <T> T dele(UUID id, Function<GaloEntity, T> f) {
		return palco.noServidor(p -> f.apply(g(p, id)));
	}

	private boolean inteiro(UUID id) {
		return dele(id, g -> g != null && g.isAlive() && g.getHealth() == g.getMaxHealth());
	}

	/** Machuca com esta fonte e devolve se tirou vida. */
	private boolean fere(UUID id, Function<ServerPlayer, DamageSource> fonte) {
		return palco.noServidor(p -> {
			final float antes = g(p, id).getHealth();
			g(p, id).hurtServer((ServerLevel) p.level(), fonte.apply(p), 3);
			return g(p, id).getHealth() < antes;
		});
	}

	private void soco(UUID id) {
		fere(id, p -> p.damageSources().playerAttack(p));
	}

	/** Espera ele parar de correr e devolve quanto andou desde este ponto. */
	private double correu(UUID id, Vec3 de) {
		palco.esperarAte(160, () -> !dele(id, GaloEntity::isAssustado));
		return dele(id, g -> g.position().distanceTo(de));
	}

	private void acabou(UUID id, EventosRinha.Fim fim) {
		palco.fazerNoServidor(p -> EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(p, null, fim, List.of(),
				List.of(g(p, id).dadosEspecie()), g(p, id).individuo().nivel(), g(p, id), 5)));
		palco.esperar(3);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		deEspada();
		outrasMaos();
		noAlto();
		deSaida();
		dormindo();
		rival();
		estreia();
		palco.limpar();
	}

	/** O clipe de andar que o galeto está tocando na tela. */
	private String passo(UUID id) {
		return palco.noCliente(mc -> {
			for (var e : mc.level.entitiesForRendering())
				if (e.getUUID().equals(id) && e instanceof GaloEntity g)
					return g.getAnimatableInstanceCache().getManagerForId(g.getId()).getAnimationControllers().get("movimento").getCurrentRawAnimation()
							.getAnimationStages().get(0).animationName();
			return "";
		});
	}

	/** Com o botão de verdade, de espada na mão. */
	private void deEspada() {
		palco.bando("cocorrego:30");
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 8.5);
		palco.fazerNoServidor(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD)));
		RinhaNoPalco.mirar(palco, id, 2.2);
		palco.esperar(12);
		RinhaNoPalco.mirar(palco, id, 2.2);
		final Vec3 de = dele(id, GaloEntity::position);
		palco.contexto.getInput().pressKey(o -> o.keyAttack);
		palco.conferir(palco.esperarAte(10, () -> dele(id, GaloEntity::isAssustado)), "a espada assusta");
		palco.esperar(4);
		palco.foto("1_susto");
		palco.esperar(8);
		RinhaNoPalco.mirar(palco, id, 0);
		palco.foto("1_correndo");
		// quem é pesado, como o Taturico, foge no trote apertado; os outros correm. Andando ou parado é que não pode
		final java.util.Set<String> clipes = new java.util.LinkedHashSet<>();
		palco.conferir(palco.esperarAte(20, () -> {
			clipes.add(passo(id));
			return clipes.stream().anyMatch(c -> c.endsWith("corrida") || c.endsWith("trote"));
		}), "foge depressa, no passo certo para a velocidade dele " + clipes);
		final double longe = correu(id, de);
		palco.conferir(longe >= 11 && longe < 24, "correu " + longe + " blocos");
		palco.conferir(inteiro(id), "sem perder vida");
		palco.conferir(dele(id, g -> g.papel() == Papel.MATO && g.desafiavel() && g.getTarget() == null), "continua do mato, pronto para a Rinha, e não revida");
		palco.esperar(100);
		palco.conferir(dele(id, g -> g != null && !g.isAssustado()), "não some e sossega");
		RinhaNoPalco.mirar(palco, id, 3);
		final Vec3 outra = dele(id, GaloEntity::position);
		soco(id);
		palco.esperar(20);
		soco(id);
		palco.conferir(correu(id, outra) >= 8 && inteiro(id), "bater de novo faz correr de novo");
		RinhaNoPalco.mirar(palco, id, 5);
		soco(id);
		palco.conferir(RinhaNoPalco.lancar(palco, id), "dá para desafiar no meio do susto");
		palco.conferir(!dele(id, GaloEntity::isAssustado), "e na Rinha o susto acaba");
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		RinhaNoPalco.ateOFim(palco, 20);
		palco.limpar();
	}

	/** Flecha, bola de neve, poção de veneno e TNT acesa por alguém também só assustam; o mundo e o /kill continuam machucando. */
	private void outrasMaos() {
		final UUID id = RinhaNoPalco.indomado(palco, "axococo:20", 0.5, 8.5);
		palco.fazerNoServidor(p -> {
			final var mundo = (ServerLevel) p.level();
			final var alvo = g(p, id);
			alvo.setNoAi(true);
			final var flecha = new net.minecraft.world.entity.projectile.arrow.Arrow(mundo, p, new ItemStack(Items.ARROW), null);
			flecha.setPos(alvo.getX(), alvo.getY(0.6), alvo.getZ() - 3);
			flecha.setDeltaMovement(0, 0, 2.5);
			mundo.addFreshEntity(flecha);
		});
		palco.conferir(palco.esperarAte(20, () -> dele(id, GaloEntity::isAssustado)) && inteiro(id), "flecha: só o susto");
		palco.esperarAte(150, () -> !dele(id, GaloEntity::isAssustado));
		palco.conferir(!dele(id, GaloEntity::isAssustado), "o susto acaba mesmo se ele não pode correr");
		palco.fazerNoServidor(p -> {
			final var alvo = g(p, id);
			final var bola = new net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball(p.level(), p, new ItemStack(Items.SNOWBALL));
			bola.setPos(alvo.getX(), alvo.getY(0.6), alvo.getZ() - 3);
			bola.setDeltaMovement(0, 0, 1.2);
			p.level().addFreshEntity(bola);
		});
		palco.conferir(palco.esperarAte(20, () -> dele(id, GaloEntity::isAssustado)) && inteiro(id), "bola de neve: só o susto");
		palco.esperarAte(150, () -> !dele(id, GaloEntity::isAssustado));
		palco.fazerNoServidor(p -> {
			final var alvo = g(p, id);
			final var frasco = new ThrownSplashPotion(p.level(), p, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_POISON));
			frasco.setPos(alvo.getX(), alvo.getY(1) + 1, alvo.getZ());
			frasco.setDeltaMovement(0, -0.5, 0);
			p.level().addFreshEntity(frasco);
		});
		palco.conferir(palco.esperarAte(20, () -> dele(id, GaloEntity::isAssustado)), "poção de veneno: o susto");
		palco.esperarAte(150, () -> !dele(id, GaloEntity::isAssustado));
		palco.conferir(inteiro(id) && dele(id, g -> g.getActiveEffects().isEmpty()), "e o veneno não pega");
		palco.fazerNoServidor(p -> {
			g(p, id).setNoAi(false);
			p.level().explode(null, p.damageSources().explosion(p, p), null, g(p, id).position().add(1, 0, 0), 2, false, Level.ExplosionInteraction.NONE);
		});
		palco.conferir(dele(id, GaloEntity::isAssustado), "TNT acesa por um jogador assusta");
		correu(id, Vec3.ZERO);
		palco.conferir(inteiro(id), "e não tira vida, nem com o tombo");
		palco.conferir(fere(id, p -> p.damageSources().lava()), "lava machuca");
		palco.esperar(12);
		palco.conferir(fere(id, p -> p.damageSources().fall()), "queda machuca");
		palco.comando("kill @e[type=galetocraft:axococo]");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> g(p, id) == null)), "o /kill mata");
	}

	/** Apanhou lá no alto: a Rinha desce com ele até o chão, e o tombo inteiro é sem dano, por mais longe que seja. */
	private void noAlto() {
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 8.5);
		final double y = palco.noServidor(p -> {
			final GaloEntity g = g(p, id);
			g.teleportTo(0.5, -56, 8.5);
			g.setOnGround(false);
			g.hurtServer((ServerLevel) p.level(), p.damageSources().playerAttack(p), 3);
			g.pousar();
			return g.getY();
		});
		palco.conferir(Math.abs(y + 60) < 0.01, "desafiado no ar, no meio do susto, pousa antes: y = " + y);
		palco.fazerNoServidor(p -> {
			final GaloEntity g = g(p, id);
			g.teleportTo(0.5, -30, 8.5);
			g.setOnGround(false);
			g.hurtServer((ServerLevel) p.level(), p.damageSources().playerAttack(p), 3);
		});
		palco.esperarAte(120, () -> dele(id, g -> g != null && g.onGround() && g.getY() < -59));
		palco.conferir(dele(id, g -> g != null && g.getY() < -59) && inteiro(id), "um tombo de 30 blocos no susto não machuca");
		palco.limpar();
	}

	/** Bater em quem acabou de ser solto e ainda canta para o dono: ele larga a despedida e corre (em tique par e em ímpar). */
	private void deSaida() {
		for (int impar = 0; impar < 2; impar++) {
			final int resto = impar;
			final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 6.5);
			palco.fazerNoServidor(p -> g(p, id).despedirDe(p));
			palco.esperar(6);
			if (dele(id, g -> (g.tickCount + g.getId()) % 2 != resto))
				palco.esperar(1);
			final Vec3 de = dele(id, GaloEntity::position);
			soco(id);
			palco.conferir(palco.esperarAte(80, () -> dele(id, g -> g == null || g.papel() == Papel.DESPEDIDA && g.position().distanceTo(de) > 3)),
					"quem se despedia leva o susto e vai embora correndo");
			palco.limpar();
		}
	}

	private void dormindo() {
		palco.comando("time set midnight");
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 8.5);
		palco.fazerNoServidor(p -> g(p, id).setCustomName(net.minecraft.network.chat.Component.literal("Bidu")));
		palco.fazerNoServidor(p -> g(p, id).setPersistenceRequired()); // como faz a etiqueta: não some por ficar longe
		Relogio.acelerar(palco, 20);
		boolean dormiu = false;
		for (int i = 0; i < 20 && !dormiu; i++, Relogio.acelerar(palco, 200))
			dormiu = dele(id, GaloEntity::isDormindo);
		palco.conferir(dormiu && dele(id, GaloEntity::isDormindo), "de noite, dorme");
		final Vec3 de = dele(id, GaloEntity::position);
		soco(id);
		palco.conferir(!dele(id, GaloEntity::isDormindo) && dele(id, GaloEntity::isAssustado), "acorda com o susto");
		palco.conferir(correu(id, de) >= 8, "e corre");
		dormiu = false;
		for (int i = 0; i < 20 && !dormiu; i++, Relogio.acelerar(palco, 200))
			dormiu = dele(id, GaloEntity::isDormindo);
		palco.conferir(dormiu, "depois volta a dormir");
		palco.conferir(dele(id, g -> g.hasCustomName() && g.getHealth() == g.getMaxHealth()), "com o nome da etiqueta e inteiro");
		palco.limpar();
	}

	private void rival() {
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 8.5);
		acabou(id, EventosRinha.Fim.DERROTA);
		palco.fazerNoServidor(p -> p.teleportTo(0.5, -60, 5.5));
		final Vec3 lugar = dele(id, g -> Vec3.atBottomCenterOf(g.getHomePosition()));
		soco(id);
		palco.esperar(30);
		soco(id);
		final double longe = correu(id, lugar);
		palco.conferir(longe > 8 && inteiro(id), "o rival foge: " + longe + " blocos do lugar dele");
		for (int i = 0; i < 40 && dele(id, g -> !g.isWithinHome()); i++)
			Relogio.acelerar(palco, 40);
		palco.conferir(dele(id, g -> g.isWithinHome() && g.papel() == Papel.RIVAL && Rivais.cantaEm(g) >= 0), "e volta para o lugar dele, ainda à espera");

		acabou(id, EventosRinha.Fim.VITORIA);
		final Vec3 espera = dele(id, GaloEntity::position);
		palco.fazerNoServidor(p -> p.teleportTo(espera.x, espera.y, espera.z - 3));
		soco(id);
		palco.esperar(25);
		final double saiu = dele(id, g -> g.position().distanceTo(espera));
		palco.conferir(saiu > 2.5, "o de crista baixa também foge: já está a " + saiu + " blocos");
		for (int i = 0; i < 50 && dele(id, GaloEntity::foraDoLugar); i++)
			Relogio.acelerar(palco, 40);
		palco.conferir(dele(id, g -> g.position().distanceTo(espera) < 2 && g.papel() == Papel.RIVAL_VENCIDO && g.getHealth() == g.getMaxHealth()),
				"e volta para onde esperava a Pena: a " + dele(id, g -> g.position().distanceTo(espera)) + " blocos");
		palco.limpar();
	}

	/** O jogador bate no atrevido que veio convidar: ele corre, volta, e a Rinha da estreia ainda acontece. */
	private void estreia() {
		palco.fazerNoServidor(p -> {
			final EquipeTreinador.Guardado eq = Palco.galeto("cocorrego:10", p.getRandom());
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(eq), List.of(), true, true));
			Estreia.comecar(p);
		});
		palco.conferir(palco.esperarAte(700, () -> palco.tela().equals("TelaConvite")), "o convite da estreia abre");
		palco.contexto.getInput().pressKey(256);
		palco.esperar(3);
		final List<UUID> ids = palco.noServidor(p -> Estreia.doJogador(p).stream().map(GaloEntity::getUUID).toList());
		final UUID atrevido = ids.get(0);
		ids.forEach(this::soco);
		palco.conferir(dele(atrevido, GaloEntity::isAssustado), "o atrevido leva o susto");
		palco.esperar(12);
		palco.foto("2_estreia_correndo");
		palco.esperarAte(160, () -> !dele(atrevido, GaloEntity::isAssustado));
		palco.conferir(palco.noServidor(p -> Estreia.doJogador(p).stream().map(GaloEntity::getUUID).toList()).equals(ids), "os três continuam sendo os da estreia");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> g(p, atrevido) != null && g(p, atrevido).distanceTo(p) < 9)), "o atrevido volta para perto do jogador");
		palco.esperar(60);
		palco.foto("2_estreia_voltou");
		palco.conferir(palco.noServidor(p -> Estreia.pendente(p)), "a estreia continua por fazer");
		palco.conferir(palco.esperarAte(300, () -> dele(atrevido, g -> g.getHomeRadius() == 1)), "e se põe de novo diante dele");
		soco(atrevido);
		palco.fazerNoServidor(Estreia::aceitar);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "aceitar no meio do susto também abre a Rinha");
		palco.fazerNoServidor(p -> Estreia.dispensar(p));
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof br.galetocraft.client.tela.TelaRinha t) {
				t.fecharBoasVindas();
				t.acelerarSempre(true);
			}
		});
		RinhaNoPalco.ateOFim(palco, 20);
	}
}
