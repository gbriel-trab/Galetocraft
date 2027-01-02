package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Nado;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;

/**
 * O mar: quem nada boia deitado e passeia pela superfície, o Polvocó muda de pele, e a Rinha na água funda acontece em cima de uma jangada, com
 * quem lançou sentado numa barrica. No fim ninguém fica preso nem se afoga. GALETO_PARTE=nadam,disfarce,jangada,beira roda só algumas partes.
 */
public final class MarCena implements CenaNoJogo {
	private static final List<String> NADAM = List.of("tartugalo", "polvoco", "baiaco", "martelion", "morsgard", "medusiria", "abissolume", "glacibala", "orcarrasco", "abissario");
	/** O tanque vai de −30 a 30 para os lados e de 0 a 60 para a frente; a água chega a esta altura. */
	private static final int TONA = -52;
	private final List<String> partes = List.of(System.getenv().getOrDefault("GALETO_PARTE", "nadam,disfarce,jangada,beira").split(","));
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		Relogio.comandos(palco, "time set noon", "gamerule minecraft:advance_time false");
		tanque("sandstone", "water");
		try {
			if (partes.contains("nadam"))
				nadam();
			if (partes.contains("disfarce"))
				disfarce();
			if (partes.contains("jangada"))
				jangada();
			if (partes.contains("beira"))
				daBeira();
		} finally {
			palco.semNinguem();
			palco.comando("gamemode survival @p");
			tanque("air", "air");
			palco.comando("tp @p 0.5 -60 0.5 0 0");
			palco.comando("gamerule minecraft:advance_time true");
			palco.limpar();
		}
	}

	/** Um pedaço de mar com oito blocos de fundo, em cima do chão liso do palco. */
	private void tanque(String parede, String dentro) {
		palco.comando("tp @p 0.5 -51 -1.5 0 20");
		for (int y = -60; y < TONA; y += 4) {
			palco.comando("fill -31 " + y + " -3 31 " + (y + 3) + " 61 minecraft:" + parede);
			palco.comando("fill -30 " + Math.max(y, -59) + " 0 30 " + (y + 3) + " 60 minecraft:" + dentro);
		}
		palco.esperar(10);
	}

	private UUID solta(String especie, double x, double z) {
		final List<UUID> antes = palco.noServidor(p -> Palco.galetos(p).stream().map(GaloEntity::getUUID).toList());
		palco.comando("summon galetocraft:" + especie + " " + x + " " + (TONA - 0.5) + " " + z + " {Rotation:[180f,0f]}");
		palco.esperar(3);
		return palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> !antes.contains(g.getUUID()) && g.especie().equals(especie)).findFirst().orElseThrow().getUUID());
	}

	/** Um olho solto no ar, a esta distância dele, deste lado e desta altura. */
	private void olhar(UUID id, double longe, double graus, double alto) {
		palco.fazerNoServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, id);
			final Vec3 v = g.position().add(new Vec3(0, 0, longe).yRot((float) Math.toRadians(-g.getYRot() - graus))).add(0, alto, 0);
			p.teleportTo(v.x, v.y - p.getEyeHeight(), v.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, g.position().add(0, g.alturaDoDesenho() * 0.3, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(3);
	}

	private void nadam() {
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (String e : NADAM) {
			palco.semNinguem();
			final UUID id = solta(e, 0.5, 24);
			palco.conferir(palco.noServidor(p -> Nado.sabe(e)), e + " sabe nadar");
			palco.esperar(50);
			final Vec3 de = palco.noServidor(p -> RinhaNoPalco.achar(p, id).position());
			palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, id).nadando()), e + ": está nadando");
			palco.conferir(de.y > TONA - 2.6 && de.y < TONA + 0.3, String.format(java.util.Locale.ROOT, "%s: boia na superfície (%.2f da tona)", e, de.y - TONA));
			final double longe = Math.max(3, palco.noServidor(p -> (double) RinhaNoPalco.achar(p, id).alturaDoDesenho()) * 1.7);
			olhar(id, longe, 50, longe * 0.45);
			palco.foto("1_" + e + "_boia");
			final double lado = de.x > 0 ? -9 : 9, fundo = de.z > 24 ? -6 : 6;
			double andou = 0;
			for (int i = 0; i < 12 && andou < 2; i++) { // ele passeia quando quer
				palco.fazerNoServidor(p -> {
					final GaloEntity g = RinhaNoPalco.achar(p, id);
					final Vec3 para = new Vec3(0.5 + lado, TONA - 0.5, 24 + fundo);
					g.getNavigation().moveTo(para.x, para.y, para.z, 1);
				});
				palco.esperar(20);
				andou = Math.max(andou, palco.noServidor(p -> RinhaNoPalco.achar(p, id).position()).distanceTo(de));
			}
			palco.conferir(andou >= 2, String.format(java.util.Locale.ROOT, "%s: nada de um lado para o outro (%.1f blocos)", e, andou));
			olhar(id, longe, 80, longe * 0.3);
			palco.foto("1_" + e + "_nada");
			palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, id).getAirSupply() >= 200), e + ": não se afoga");
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("gamemode survival @p");
	}

	/** O Polvocó: roxo na água aberta, verde perto das algas, rosado perto dos corais. */
	private void disfarce() {
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (String fundo : List.of("", "kelp_plant", "brain_coral_block")) {
			palco.semNinguem();
			if (!fundo.isEmpty())
				palco.comando("fill -2 " + (fundo.startsWith("kelp") ? -59 : -56) + " 22 3 -54 27 minecraft:" + fundo + " replace water"); // a alga nasce do fundo
			final UUID id = solta("polvoco", 0.5, 24);
			palco.esperar(140);
			olhar(id, 3, 40, 1.3);
			palco.foto("2_polvoco_" + (fundo.isEmpty() ? "mar" : fundo));
			palco.conferirIgual(fundo.isEmpty() ? "a dele" : fundo.startsWith("kelp") ? "alga" : "coral", pele(id), "a cor do Polvocó perto de " + (fundo.isEmpty() ? "nada" : fundo));
			if (!fundo.isEmpty()) { // alguém chega perto
				palco.comando("gamemode creative @p");
				palco.esperar(30);
				palco.conferirIgual("a dele", pele(id), "e com alguém por perto");
				palco.foto("2_polvoco_" + fundo + "_descoberto");
				palco.comando("gamemode spectator @p");
			}
			palco.comando("fill -2 -59 22 3 -54 27 minecraft:water");
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("gamemode survival @p");
	}

	private String pele(UUID id) {
		return palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g && g.disfarce() != null ? g.disfarce() : "a dele");
	}

	private boolean naAgua() {
		return palco.noServidor(p -> p.level().getFluidState(BlockPos.containing(p.position())).is(FluidTags.WATER));
	}

	/** Quem lança boiando no meio do mar. */
	private void jangada() {
		palco.semNinguem();
		palco.bando("cocorvolt:30", "esporoco:30", "cocorak:30");
		final UUID id = solta("baiaco", 0.5, 30);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).individuo().definirNivel(20));
		palco.comando("tp @p 0.5 " + (TONA - 1) + " 23 0 0");
		palco.esperar(5);
		palco.conferir(naAgua(), "o jogador está dentro da água");
		palco.conferir(lancar(id), "de dentro da água, a Rinha abre");
		palco.conferir(palco.noServidor(p -> p.isPassenger()), "e ele ganha uma barrica para sentar");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(AcessoRinha::guardar);
		palco.log("a Rinha: " + palco.noServidor(AcessoRinha::situacao));
		palco.esperar(50);
		palco.foto("3_jangada");
		final double[] pes = palco.noServidor(p -> java.util.Arrays.stream(AcessoRinha.emCampo(p)).mapToDouble(g -> g.getY()).toArray());
		for (double y : pes)
			palco.conferir(Math.abs(y - TONA - 0.1) < 0.15, String.format(java.util.Locale.ROOT, "quem luta pisa na jangada (%.2f da tona)", y - TONA));
		LutaDeTeste.jogar(palco, true);
		for (int i = 0; i < 4; i++) {
			palco.esperar(14);
			palco.foto("3_jangada_golpe" + i);
		}
		for (int rodada = 0; rodada < 30 && RinhaNoPalco.vez(palco); rodada++) {
			palco.fazerNoServidor(AcessoRinha::semForcas);
			RinhaNoPalco.agir(palco);
		}
		palco.conferir(AcessoRinha.venceu(), "venceu no mar");
		palco.esperar(20);
		palco.foto("3_jangada_fim");
		palco.conferir(palco.noServidor(p -> p.isAlive() && p.getY() > TONA - 3), "no fim, o jogador continua à tona");
		palco.conferir(palco.esperarAte(600, () -> !palco.noServidor(GerenciadorRinhas::emCena)), "a cena do fim acaba");
		palco.esperar(10);
		palco.foto("3_jangada_sumiu");
		palco.conferir(palco.noServidor(p -> !p.isPassenger() && p.isAlive()), "a barrica some, e ele volta para a água");
		CenaFinalCena.nadaSobrou(palco, "no mar");
		palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, id) == null || RinhaNoPalco.achar(p, id).getY() > TONA - 4), "e o Baiacó não afundou");
	}

	private boolean lancar(UUID id) {
		palco.fazerNoServidor(p -> {
			p.lookAt(EntityAnchorArgument.Anchor.EYES, RinhaNoPalco.achar(p, id).getBoundingBox().getCenter());
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(1);
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		final boolean abriu = palco.esperarAte(20, () -> palco.tela().equals("TelaRinha"));
		if (abriu)
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha t) {
					t.fecharBoasVindas();
					t.acelerarSempre(true);
				}
			});
		return abriu;
	}

	/** Da beira da praia, com os dois grandes: o da pessoa e o Orcarrasco, que é dos largos. */
	private void daBeira() {
		palco.semNinguem();
		palco.fazerNoServidor(br.galetocraft.cura.Saude::curar);
		palco.bando("glacibala:50", "esporoco:30");
		final UUID id = solta("orcarrasco", 0.5, 7);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).individuo().definirNivel(40));
		palco.comando("tp @p 0.5 " + TONA + " -1.5 0 10");
		palco.esperar(5);
		palco.conferir(lancar(id), "da beira, a Rinha abre");
		palco.conferir(!palco.noServidor(p -> p.isPassenger()), "em terra firme, sem barrica");
		LutaDeTeste.suaVez(palco);
		palco.esperar(50);
		palco.foto("4_beira");
		LutaDeTeste.jogar(palco, true);
		for (int i = 0; i < 3; i++) {
			palco.esperar(16);
			palco.foto("4_beira_golpe" + i);
		}
		RinhaNoPalco.vez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(400, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena)), "fugiu, e a jangada some");
		CenaFinalCena.nadaSobrou(palco, "da beira");
	}
}
