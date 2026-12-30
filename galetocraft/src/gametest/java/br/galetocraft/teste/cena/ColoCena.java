package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Options;
import net.minecraft.server.level.ServerPlayer;

/** Um galeto debaixo do braço (cartão 9): pegar, guardar, pôr no chão, pegar de volta, a Rinha, a cama, o barco, a morte... */
public final class ColoCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final List<UUID> ids = palco.bando("taturico:12", "axococo:9", "pirococo:10", "vagalo:8", "faiscoco:8", "quartzalo:7");
		pegar(ids);
		telas(ids);
		mao();
		chao();
		lugares();
		rinha(ids);
		morte();
	}

	private void tecla() {
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LEVAR);
		palco.esperar(6);
	}

	private void usar() {
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
	}

	/** Quem está no braço, visto pelo cliente ("" = ninguém). */
	private String noBraco() {
		return palco.noCliente(mc -> Colo.de(mc.player) == null ? "" : Colo.de(mc.player).especie());
	}

	private List<GaloEntity> noMundo() {
		return palco.noServidor(Palco::galetos);
	}

	private String primeiro() {
		return palco.noServidor(p -> Escolhido.de(p).especie());
	}

	private void pegar(List<UUID> ids) {
		tecla();
		palco.conferirIgual("taturico", noBraco(), "a tecla pega o escolhido");
		palco.conferir(noMundo().isEmpty(), "no braço ele não é uma criatura no mundo");
		palco.conferir(palco.noServidor(p -> p.getAdvancements().getOrStartProgress(p.level().getServer().getAdvancements()
				.get(GaletocraftMod.id("caderneta/" + Caderneta.Meta.COLO.id()))).isDone()), "a caderneta marca COLO");
		palco.foto("1_olhos");
		tecla();
		palco.conferirIgual("", noBraco(), "a tecla de novo devolve ao Bando");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(3);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeToque("galeto1")));
		palco.esperar(2);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeToque("levar")));
		palco.conferirIgual("nenhuma", palco.tela(), "o botão de levar fecha a tela");
		palco.esperar(6);
		palco.conferirIgual("axococo", noBraco(), "e pega aquele galeto do Bando");
		palco.conferirIgual("axococo", primeiro(), "e ele é o escolhido");
		for (UUID mentira : List.of(UUID.randomUUID(), ids.get(5))) {
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new ColoEMontaria.Pedido(Optional.of(mentira))));
			palco.esperar(6);
			palco.conferirIgual("axococo", noBraco(), "quem não é do Bando não vem (de outro dono ou do Plantel)");
		}
		palco.conferir(Colo.TIPO.isPersistent() && palco.noServidor(p -> {
			final var nbt = Colo.TIPO.persistenceCodec().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, Colo.de(p)).getOrThrow();
			return Colo.TIPO.persistenceCodec().parse(net.minecraft.nbt.NbtOps.INSTANCE, nbt).getOrThrow().equals(Colo.de(p));
		}), "quem está no braço é salvo com o jogador");
		palco.fazerNoServidor(ColoEMontaria::testeCantar);
		palco.esperar(12);
		Olhar.deFora(palco, 150, 8, 2.4);
		palco.foto("2_canta");
		Olhar.deDentro(palco);
	}

	private void telas(List<UUID> ids) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(10);
		palco.foto("3_bando");
		for (int i : new int[] { 0, 1, 2 }) {
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, EquipeTreinador.de(mc.player).equipe().get(i))));
			palco.esperar(10);
			palco.foto("4_ficha" + i);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Com ele no braço, a mão continua servindo para tudo. */
	private void mao() {
		palco.comando("tp @p 0.5 -60 0.5 0 55");
		palco.comando("item replace entity @p weapon.mainhand with stone 4");
		palco.esperar(8);
		usar();
		palco.conferir(palco.noServidor(p -> p.getMainHandItem().getCount() == 3), "pôs um bloco");
		palco.conferirIgual("axococo", noBraco(), "com um bloco na mão ele não desce");
		palco.comando("clear @p");
		palco.comando("fill -1 -60 1 1 -60 4 air");
		palco.comando("setblock 0 -60 2 chest");
		palco.comando("tp @p 0.5 -60 0.5 0 45");
		palco.esperar(8);
		usar();
		palco.conferir(!palco.tela().equals("nenhuma"), "abriu o baú (" + palco.tela() + ")");
		palco.conferirIgual("axococo", noBraco(), "abrir o baú não o põe no chão");
		palco.fazerNoCliente(mc -> mc.player.closeContainer());
		palco.comando("setblock 0 -60 2 air");
		palco.esperar(6);
	}

	private void chao() {
		palco.comando("tp @p 0.5 -60 0.5 0 40");
		palco.esperar(8);
		usar();
		palco.conferirIgual("", noBraco(), "mão livre no chão: ele desce");
		palco.conferir(noMundo().size() == 1 && noMundo().getFirst().papel() == Papel.COMPANHIA && noMundo().getFirst().especie().equals("axococo"), "e fica no mundo como companhia");
		palco.conferir(noMundo().stream().noneMatch(g -> g.capturavel() || g.desafiavel()), "ninguém o captura nem desafia");
		palco.foto("5_desceu");
		Relogio.acelerar(palco, 400);
		palco.conferir(noMundo().size() == 1 && palco.noServidor(p -> noMundoPerto(p) < 14), "passeia por perto");
		mirar();
		palco.foto("6_passeia");
		usar();
		palco.conferirIgual("axococo", noBraco(), "clicar nele o pega de volta");
		palco.conferir(noMundo().isEmpty(), "sem deixar cópia para trás");
		palco.comando("tp @p 0.5 -60 0.5 0 40");
		palco.esperar(8);
		usar();
		palco.conferirIgual(1, noMundo().size(), "desceu de novo");
		palco.comando("tp @p 40 -60 0.5 0 0");
		palco.esperar(10);
		palco.conferir(noMundo().isEmpty() && noBraco().isEmpty(), "longe demais, voltou para o Bando");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(6);
	}

	private static double noMundoPerto(ServerPlayer p) {
		return Palco.galetos(p).stream().mapToDouble(g -> g.distanceTo(p)).min().orElse(99);
	}

	/** Chega a dois blocos do galeto que está no mundo, com ele na mira. */
	private void mirar() {
		palco.fazerNoServidor(p -> {
			final GaloEntity g = Palco.galetos(p).getFirst();
			g.setNoAi(true);
			g.setDormindo(false);
			p.connection.teleport(g.getX(), g.getY(), g.getZ() - 2.2, 0, 28);
		});
		palco.esperar(8);
	}

	private void lugares() {
		tecla();
		palco.conferirIgual("axococo", noBraco(), "de volta ao braço");
		palco.contexto.getInput().holdKey((Options o) -> o.keyShift);
		Olhar.deFora(palco, 130, 8, 2.4);
		palco.esperar(4);
		palco.foto("7_agachado");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyShift);
		palco.comando("fill 8 -63 -4 16 -60 12 water");
		palco.comando("tp @p 12 -61.5 -3 0 0");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.contexto.getInput().holdKey((Options o) -> o.keySprint);
		palco.esperar(25);
		palco.foto("7_nadando");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.contexto.getInput().releaseKey((Options o) -> o.keySprint);
		palco.conferirIgual("axococo", noBraco(), "nadar não o derruba");
		palco.comando("fill 8 -63 -4 16 -62 12 dirt");
		palco.comando("fill 8 -61 -4 16 -61 12 grass_block");
		palco.comando("fill 8 -60 -4 16 -60 12 air");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.comando("summon oak_boat 0.5 -60 2.5");
		palco.comando("ride @p mount @e[type=oak_boat,limit=1]");
		palco.esperar(8);
		palco.foto("7_barco");
		palco.conferirIgual("axococo", noBraco(), "nem o barco");
		palco.comando("kill @e[type=oak_boat]");
		palco.comando("execute in the_nether run tp @p 0 120 0");
		palco.esperar(20);
		palco.conferirIgual("axococo", noBraco(), "vai junto para outra dimensão");
		palco.comando("execute in overworld run tp @p 0.5 -60 0.5 0 5");
		palco.esperar(20);
		palco.conferirIgual("axococo", noBraco(), "e volta junto");
		Olhar.deDentro(palco);
	}

	private void rinha(List<UUID> ids) {
		palco.conferir(LutaDeTeste.contraIndomado(palco, "espinhoco:9"), "a Rinha abriu com ele no braço");
		palco.foto("8_pulo");
		palco.conferirIgual("", noBraco(), "ele saiu do braço para a arena");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> Palco.galetos(p).stream().anyMatch(g -> g.papel() == Papel.EM_CAMPO && g.especie().equals("axococo") && g.getY() == -60))),
				"e está no chão da arena " + palco.noServidor(p -> Palco.galetos(p).stream().map(g -> g.especie() + " " + g.position() + " " + g.onGround()).toList()));
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(12);
		palco.conferirIgual("axococo", noBraco(), "acabou a Rinha: voltou para o braço");
		Relogio.semGaletos(palco);
		// outro é o escolhido: o do braço some e volta depois
		palco.fazerNoServidor(p -> Escolhido.escolher(p, ids.get(3)));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "espinhoco:9"), "a Rinha abriu com outro escolhido");
		palco.conferirIgual("", noBraco(), "o do braço sumiu de vista");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.papel() == Papel.EM_CAMPO && g.especie().equals("axococo"))), "e não foi ele que entrou");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(12);
		palco.conferirIgual("axococo", noBraco(), "e voltou depois dela");
		Relogio.semGaletos(palco);
		// solto do Bando: não fica no braço
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).guardarNoPlantel(ids.get(1))));
		palco.esperar(26);
		palco.conferirIgual("", noBraco(), "saiu do Bando, saiu do braço");
	}

	private void morte() {
		tecla();
		palco.conferir(!noBraco().isEmpty(), "outro no braço");
		palco.comando("gamerule immediate_respawn true");
		palco.comando("kill @p");
		palco.esperar(30);
		palco.conferirIgual("", noBraco(), "morreu: ele voltou para o Bando");
		palco.conferirIgual(5, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()) + palco.noServidor(p -> EquipeTreinador.de(p).reservas().size()) - 1, "e ninguém se perdeu");
		palco.comando("gamerule immediate_respawn false");
	}
}
