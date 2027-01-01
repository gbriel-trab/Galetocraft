package br.galetocraft.teste.cena;

import java.util.UUID;

import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Lutar uma Rinha de verdade numa cena: põe o indomado no mundo, mira, lança o galeto e joga até a tela fechar. */
final class RinhaNoPalco {
	private RinhaNoPalco() {}

	/** Um indomado desta espécie e nível ("taturico:12"), solto em x −60 z. Devolve o id dele. */
	static UUID indomado(Palco palco, String especieENivel, double x, double z) {
		final String[] e = especieENivel.split(":");
		final java.util.Set<UUID> antes = palco.noServidor(p -> Palco.galetos(p).stream().map(GaloEntity::getUUID).collect(java.util.stream.Collectors.toSet()));
		palco.comando("summon galetocraft:" + e[0] + " " + x + " -60 " + z + " {Rotation:[180f,0f]}");
		palco.esperar(3);
		return palco.noServidor(p -> {
			final GaloEntity g = Palco.galetos(p).stream().filter(o -> !antes.contains(o.getUUID()) && o.papel() == br.galetocraft.entidade.Papel.MATO && o.especie().equals(e[0])).findFirst().orElseThrow();
			g.individuo().definirNivel(Integer.parseInt(e[1]));
			return g.getUUID();
		});
	}

	static GaloEntity achar(net.minecraft.server.level.ServerPlayer p, UUID id) {
		return p.level().getEntity(id) instanceof GaloEntity g ? g : null;
	}

	/** Olha para o galeto. O jogador fica a esta distância dele, ao norte. */
	static void mirar(Palco palco, UUID id, double distancia) {
		palco.fazerNoServidor(p -> {
			final GaloEntity g = achar(p, id);
			if (distancia > 0) {
				final net.minecraft.world.phys.Vec3 v = deOndeSeVe(p, g, distancia);
				p.teleportTo(v.x, v.y, v.z);
			}
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(2);
	}

	/** Um lugar a esta distância do galeto, sem nada no meio: ao norte dele, ou, se há um poste ou uma parede ali, no primeiro lado livre e com chão. */
	private static net.minecraft.world.phys.Vec3 deOndeSeVe(net.minecraft.server.level.ServerPlayer p, GaloEntity g, double distancia) {
		final net.minecraft.world.phys.Vec3 norte = g.position().add(0, 0, -distancia);
		for (int i = 0; i < 8; i++) {
			final net.minecraft.world.phys.Vec3 v = i == 0 ? norte : g.position().add(new net.minecraft.world.phys.Vec3(0, 0, -distancia).yRot((float) Math.PI / 4 * i));
			final net.minecraft.world.phys.AABB corpo = p.getDimensions(p.getPose()).makeBoundingBox(v);
			if (tapa(p, v.add(0, p.getEyeHeight(), 0), g) == null && p.level().noCollision(p, corpo.deflate(0.01)) && (i == 0 || !p.level().noCollision(p, corpo.move(0, -1, 0))))
				return v;
		}
		return norte;
	}

	/** O que está entre estes olhos e o meio do galeto, ou null. */
	private static net.minecraft.core.BlockPos tapa(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.phys.Vec3 olhos, GaloEntity g) {
		final net.minecraft.world.phys.BlockHitResult b = p.level().clip(new net.minecraft.world.level.ClipContext(olhos, g.getBoundingBox().getCenter(),
				net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
		return b.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : b.getBlockPos();
	}

	/** Mira e aperta a tecla de lançar. Devolve se a Rinha abriu. */
	static boolean lancar(Palco palco, UUID alvo) {
		palco.fazerNoCliente(mc -> { // a façanha da luta anterior pode ter posto na tela a tábua do nome de guerra
			TelaNome.ouvir(null);
			if (mc.screen instanceof TelaNome)
				mc.setScreen(null);
		});
		LutaDeTeste.pularFesta(palco);
		mirar(palco, alvo, 5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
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

	/** Espera a linha do tempo parar numa escolha (ou a tela fechar). Devolve false se a Rinha acabou. */
	static boolean vez(Palco palco) {
		palco.esperarAte(900, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
		return palco.tela().equals("TelaRinha");
	}

	/** Manda o golpe mais forte que dá para usar (ou, se o de campo caiu, o próximo galeto de pé). */
	static void agir(Palco palco) {
		palco.fazerNoCliente(mc -> {
			if (!(mc.screen instanceof TelaRinha t))
				return;
			final JsonObject e = t.estado();
			if (e.get("trocaObrigatoria").getAsBoolean()) {
				final JsonArray eq = e.getAsJsonArray("equipe");
				for (int i = 0; i < eq.size(); i++)
					if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0) {
						t.enviar("troca", i);
						return;
					}
			}
			int melhor = 0, poder = -1;
			final JsonArray gs = e.getAsJsonArray("golpes");
			for (int i = 0; i < gs.size(); i++) {
				final JsonObject g = gs.get(i).getAsJsonObject();
				if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
					poder = g.get("poder").getAsInt();
					melhor = i;
				}
			}
			t.enviar("golpe", melhor);
		});
		palco.esperar(6);
	}

	/** Joga até a tela fechar. Devolve quantas rodadas levou (−1 = não acabou). */
	static int ateOFim(Palco palco, int limite) {
		for (int rodada = 0; rodada < limite; rodada++) {
			if (!vez(palco))
				return rodada;
			agir(palco);
		}
		return vez(palco) ? -1 : limite;
	}

	/** Lança e vence: em toda rodada o outro lado está por um fio e sem fôlego. Só conta a vitória, não a Rinha que acabou. */
	static boolean vencer(Palco palco, UUID alvo) {
		// se ele andou ou outro passou na frente, a mira erra: mira de novo
		if (!lancar(palco, alvo) && !lancar(palco, alvo) && !lancar(palco, alvo)) {
			palco.log("a Rinha não abriu: tela " + palco.tela() + ", " + palco.noServidor(p -> br.galetocraft.rinha.AcessoRinha.situacao(p) + ", na mira "
					+ br.galetocraft.captura.CapturaPena.alvoNaMira(p, 16, br.galetocraft.rival.Rivais::naMira) + ", ele " + achar(p, alvo) + ", jogador em " + p.position()
					+ (achar(p, alvo) == null || tapa(p, p.getEyePosition(), achar(p, alvo)) == null ? ", vista livre" : ", no meio há " + p.level().getBlockState(tapa(p, p.getEyePosition(), achar(p, alvo))))));
			return false;
		}
		for (int rodada = 0; rodada < 30 && vez(palco); rodada++) {
			palco.fazerNoServidor(br.galetocraft.rinha.AcessoRinha::semForcas);
			agir(palco);
		}
		final boolean venceu = !vez(palco) && palco.noServidor(p -> br.galetocraft.rinha.AcessoRinha.venceu());
		if (!venceu)
			palco.log("não venceu: tela " + palco.tela() + ", " + palco.noServidor(br.galetocraft.rinha.AcessoRinha::situacao));
		return venceu;
	}
}
