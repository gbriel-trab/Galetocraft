package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.client.golpe.Soltas;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.rinha.ParticulasRinha;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;

/** As coisas miúdas em 3D ({@link Miudos}) e as penas soltas, uma ao lado da outra: todas nascem, aparecem e somem. */
public final class MiudosCena implements CenaNoJogo {
	private static final List<ParticleOptions> TODOS = List.of(Miudos.NUVEM, Miudos.FUMACA, Miudos.CORACAO, Miudos.BRILHO, Miudos.ESTRELINHA, Miudos.NOTA, Miudos.CHAMA, Miudos.FAISCA, Miudos.GOTA,
			Miudos.PINGO, Miudos.BRASA, Miudos.RAIVA, ParticulasRinha.pena(0xC23B22), PenaDourada.TIPO);

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.contexto.getInput().resizeWindow(1280, 720);
		palco.comando("tp @p 0.5 -60 0.5 180 6");
		palco.esperar(10);
		for (int k = 0; k < TODOS.size(); k += 7) {
			final List<ParticleOptions> leva = TODOS.subList(k, Math.min(TODOS.size(), k + 7));
			palco.fazerNoServidor(p -> {
				for (int i = 0; i < leva.size(); i++)
					p.level().sendParticles(leva.get(i), -3.4 + i * 1.3, -58.7, -4.5, 9, 0.22, 0.25, 0.22, 0.05);
			});
			palco.esperar(2);
			palco.foto("leva" + k / 7 + "_a");
			palco.conferir(palco.noCliente(mc -> EfeitosDosGolpes.testePecas()) >= 9 * leva.size() * 0.95, "as " + leva.size() + " coisas da leva " + k / 7 + " estão no ar em 3D");
			palco.esperar(5);
			palco.foto("leva" + k / 7 + "_b");
			palco.esperar(90);
			palco.conferirIgual(0, palco.noCliente(mc -> EfeitosDosGolpes.testePecas()), "e somem sozinhas");
		}
		palco.fazerNoServidor(p -> {
			PenaDourada.voar(p.level(), new Vec3(-3, -58.4, -4), new Vec3(0.3, 0, 0));
			PenaDourada.voar(p.level(), new Vec3(3, -58.9, -4), new Vec3(-0.3, 0.02, 0));
		});
		palco.esperar(6);
		palco.foto("voando");
		palco.conferirIgual(2, palco.noCliente(mc -> Soltas.testeDouradas().size()), "as duas penas de ouro voam");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
	}
}
